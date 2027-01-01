package openworld.world;

import openworld.core.Chunk;
import openworld.core.Tiles;
import openworld.util.MathUtil;

/** Deterministic seeded generator for an infinite top-down RPG overworld. */
public final class WorldGenerator {
    private final long seed;
    private final Noise temp, moist, cont, hills, mountain, lake, detail, ore;

    public WorldGenerator(long seed) {
        this.seed = seed;
        this.temp = new Noise(seed + 11);
        this.moist = new Noise(seed + 29);
        this.cont = new Noise(seed + 47);
        this.hills = new Noise(seed + 71);
        this.mountain = new Noise(seed + 97);
        this.lake = new Noise(seed + 131);
        this.detail = new Noise(seed + 211);
        this.ore = new Noise(seed + 257);
    }

    public long seed() { return seed; }

    public Biome biomeAt(int x, int y) {
        double c = cont.fbm(x * 0.0042, y * 0.0042, 3);
        if (c < 0.35) return Biome.OCEAN;
        double t = temp.fbm(x * 0.0038, y * 0.0038, 3);
        double m = moist.fbm(x * 0.0044, y * 0.0044, 3);
        double mn = mountain.ridged(x * 0.0048, y * 0.0048, 3);
        if (mn > 0.68 && c > 0.49) return Biome.MOUNTAINS;
        if (t < 0.32) return Biome.TUNDRA;
        if (t > 0.67 && m < 0.46) return Biome.DESERT;
        if (m > 0.63) return Biome.SWAMP;
        if (m > 0.47) return Biome.FOREST;
        return Biome.PLAINS;
    }

    /** Generates one square chunk of the overhead map, including trees, ores and ruins. */
    public Chunk generate(int cx, int cy) {
        Chunk chunk = new Chunk(cx, cy);
        int x0 = cx * Chunk.SIZE, y0 = cy * Chunk.SIZE;
        for (int ly = 0; ly < Chunk.SIZE; ly++) {
            int y = y0 + ly;
            for (int lx = 0; lx < Chunk.SIZE; lx++) {
                chunk.tiles[ly * Chunk.SIZE + lx] = baseTile(x0 + lx, y);
            }
        }
        decorate(chunk);
        return chunk;
    }

    private int baseTile(int x, int y) {
        Biome b = biomeAt(x, y);
        double d = detail.value(x * 0.11, y * 0.11);
        double pond = lake.fbm(x * 0.045, y * 0.045, 2);
        int tile;

        switch (b) {
            case OCEAN:
                tile = cont.fbm(x * 0.0042, y * 0.0042, 3) > 0.31 ? Tiles.SAND : Tiles.WATER;
                break;
            case DESERT:
                tile = d > 0.72 ? Tiles.SANDSTONE : Tiles.SAND;
                break;
            case TUNDRA:
                tile = pond > 0.76 ? Tiles.ICE : (d > 0.74 ? Tiles.SNOW_BLOCK : Tiles.SNOW);
                break;
            case MOUNTAINS:
                tile = d > 0.72 ? Tiles.MOSS_STONE : (d < 0.25 ? Tiles.COBBLESTONE : Tiles.STONE);
                break;
            case SWAMP:
                tile = pond > 0.70 ? Tiles.WATER : (d > 0.62 ? Tiles.CLAY : Tiles.GRASS);
                break;
            case FOREST:
            case PLAINS:
            default:
                tile = pond > 0.78 ? Tiles.WATER : (d > 0.74 ? Tiles.DIRT : Tiles.GRASS);
                break;
        }

        // Rocky outcrops with ore deposits; rarer ores appear further from the origin.
        double cluster = ore.fbm(x * 0.105, y * 0.105, 2);
        if (tile != Tiles.WATER && tile != Tiles.ICE && cluster > 0.63) {
            double r = MathUtil.rand2(x, y, seed + 301);
            double dist = Math.hypot(x, y);
            if (dist > 74 && r < 0.018) tile = Tiles.DIAMOND_ORE;
            else if (dist > 42 && r < 0.042) tile = Tiles.GOLD_ORE;
            else if (dist > 12 && r < 0.095) tile = Tiles.IRON_ORE;
            else if (r < 0.20) tile = Tiles.COAL_ORE;
            else tile = (b == Biome.DESERT) ? Tiles.SANDSTONE
                    : (b == Biome.TUNDRA ? Tiles.STONE : Tiles.STONE);
        }
        if (tile == Tiles.WATER && biomeAt(x, y) == Biome.TUNDRA
                && MathUtil.rand2(x, y, seed + 64) < 0.35) tile = Tiles.ICE;
        return tile;
    }

    private void decorate(Chunk chunk) {
        int x0 = chunk.cx * Chunk.SIZE - 3;
        int y0 = chunk.cy * Chunk.SIZE - 3;
        for (int y = y0; y < y0 + Chunk.SIZE + 6; y++) {
            for (int x = x0; x < x0 + Chunk.SIZE + 6; x++) {
                Biome b = biomeAt(x, y);
                int base = baseTile(x, y);
                if (!Tiles.isGround(base)) continue;
                double roll = MathUtil.rand2(x, y, seed + 777);

                // Trees: spaced out so canopies form natural groves without complete overlap.
                boolean treeBiome = b == Biome.FOREST || b == Biome.PLAINS || b == Biome.SWAMP
                        || b == Biome.TUNDRA;
                double density = b == Biome.FOREST ? 0.13 : b == Biome.SWAMP ? 0.08 : 0.035;
                if (treeBiome && (base == Tiles.GRASS || base == Tiles.SNOW)
                        && roll < density && isLocalMax(x, y, seed + 778)) {
                    if (put(chunk, x, y, Tiles.WOOD, false)) {
                        for (int dy = -1; dy <= 1; dy++) {
                            for (int dx = -1; dx <= 1; dx++) {
                                if (dx == 0 && dy == 0) continue;
                                if (Math.abs(dx) + Math.abs(dy) == 2
                                        && MathUtil.rand2(x + dx, y + dy, seed + 909) < 0.35) continue;
                                put(chunk, x + dx, y + dy, Tiles.LEAVES, true);
                            }
                        }
                    }
                    continue;
                }
                if (b == Biome.DESERT && base == Tiles.SAND && roll < 0.025
                        && isLocalMax(x, y, seed + 555)) {
                    put(chunk, x, y, Tiles.CACTUS, false);
                    continue;
                }
                // Rare buried treasure chests in the wild.
                if (roll < 0.0009 && MathUtil.rand2(x, y, seed + 2468) < 0.35
                        && isLocalMax(x, y, seed + 2469)) {
                    if (put(chunk, x, y, Tiles.CHEST, false)) continue;
                }
                if (base == Tiles.GRASS) {
                    double flora = MathUtil.rand2(x, y, seed + 999);
                    if (flora < b.grassDensity) {
                        put(chunk, x, y, flora < b.grassDensity * 0.18 ? Tiles.FLOWER : Tiles.TALL_GRASS, true);
                    }
                }
            }
        }
        maybeRuin(chunk);
    }

    private boolean isLocalMax(int x, int y, long s) {
        double v = MathUtil.rand2(x, y, s);
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                if ((dx != 0 || dy != 0) && MathUtil.rand2(x + dx, y + dy, s) > v) return false;
            }
        }
        return true;
    }

    /** Writes into the chunk if the cell is still replaceable ground/decoration. */
    private boolean put(Chunk chunk, int x, int y, int tile, boolean decorOnly) {
        int lx = x - chunk.cx * Chunk.SIZE, ly = y - chunk.cy * Chunk.SIZE;
        if (lx < 0 || lx >= Chunk.SIZE || ly < 0 || ly >= Chunk.SIZE) return true;
        int existing = chunk.tiles[ly * Chunk.SIZE + lx];
        if (Tiles.isGround(existing) || Tiles.isDecoration(existing)) {
            if (!decorOnly || !Tiles.isSolid(tile) || existing != Tiles.WATER) {
                chunk.tiles[ly * Chunk.SIZE + lx] = tile;
                return true;
            }
        }
        return false;
    }

    private void maybeRuin(Chunk chunk) {
        if (MathUtil.rand2(chunk.cx, chunk.cy, seed + 1234) > 0.14) return;
        int cx = chunk.cx * Chunk.SIZE + 10 + (int) (MathUtil.rand2(chunk.cx, chunk.cy, seed + 1235) * 12);
        int cy = chunk.cy * Chunk.SIZE + 10 + (int) (MathUtil.rand2(chunk.cx, chunk.cy, seed + 1236) * 12);
        int ground = baseTile(cx, cy);
        if (!Tiles.isGround(ground)) return;
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                int tile = (Math.abs(dx) == 2 || Math.abs(dy) == 2)
                        ? ((dx + dy) % 2 == 0 ? Tiles.MOSS_STONE : Tiles.COBBLESTONE)
                        : Tiles.COBBLESTONE;
                put(chunk, cx + dx, cy + dy, tile, false);
            }
        }
        put(chunk, cx, cy, Tiles.CRAFTING_TABLE, false);
        put(chunk, cx - 2, cy - 2, Tiles.TORCH, false);
        put(chunk, cx + 2, cy + 2, Tiles.TORCH, false);
        if (MathUtil.rand2(chunk.cx, chunk.cy, seed + 1237) < 0.55) {
            put(chunk, cx + 1, cy, Tiles.FURNACE, false);
        }
        if (MathUtil.rand2(chunk.cx, chunk.cy, seed + 1238) < 0.65) {
            put(chunk, cx, cy + 1, Tiles.CHEST, false);
        }
    }
}
