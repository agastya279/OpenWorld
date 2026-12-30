package openworld.world;

import openworld.core.Chunk;
import openworld.core.Tiles;
import openworld.util.MathUtil;

/** Deterministic, seeded terrain generation with biomes, caves, ores, trees and ruins. */
public final class WorldGenerator {
    public static final int SEA_LEVEL = 44;

    private final long seed;
    private final Noise temp, moist, cont, hills, mountain, caveA, caveB, detail, ore;

    public WorldGenerator(long seed) {
        this.seed = seed;
        this.temp = new Noise(seed + 11);
        this.moist = new Noise(seed + 29);
        this.cont = new Noise(seed + 47);
        this.hills = new Noise(seed + 71);
        this.mountain = new Noise(seed + 97);
        this.caveA = new Noise(seed + 131);
        this.caveB = new Noise(seed + 173);
        this.detail = new Noise(seed + 211);
        this.ore = new Noise(seed + 257);
    }

    public long seed() { return seed; }

    public Biome biomeAt(int x) {
        double c = cont.fbm(x * 0.0035, 31.3, 3);
        if (c < 0.38) return Biome.OCEAN;
        double t = temp.fbm(x * 0.0045, 7.1, 3);
        double m = moist.fbm(x * 0.005, 99.5, 3);
        double mn = mountain.ridged(x * 0.0055, 55.5, 3);
        if (mn > 0.65 && c > 0.50) return Biome.MOUNTAINS;
        if (t < 0.34) return Biome.TUNDRA;
        if (t > 0.67 && m < 0.46) return Biome.DESERT;
        if (m > 0.63) return Biome.SWAMP;
        if (m > 0.47) return Biome.FOREST;
        return Biome.PLAINS;
    }

    public int surfaceHeight(int x) {
        Biome b = biomeAt(x);
        double h = b.baseHeight + (hills.fbm(x * 0.018, 4.2, 4) - 0.5) * b.heightAmp * 2.0;
        if (b == Biome.MOUNTAINS) {
            h += (mountain.ridged(x * 0.008, 12.9, 3) - 0.4) * 24;
        }
        return MathUtil.clamp((int) Math.round(h), 18, 98);
    }

    public Chunk generate(int cx, int height) {
        Chunk chunk = new Chunk(cx, height);
        int x0 = cx * Chunk.SIZE;
        for (int lx = 0; lx < Chunk.SIZE; lx++) {
            int x = x0 + lx;
            Biome biome = biomeAt(x);
            int surface = surfaceHeight(x);
            for (int y = 0; y < height; y++) {
                int tile = Tiles.AIR;
                if (y >= height - 1) {
                    tile = Tiles.BEDROCK;
                } else if (y == height - 2 && MathUtil.rand2(x, y, seed + 5) > 0.25) {
                    tile = Tiles.BEDROCK;
                } else if (y > surface) {
                    if (y <= SEA_LEVEL) {
                        tile = (biome == Biome.TUNDRA && y == SEA_LEVEL) ? Tiles.ICE : Tiles.WATER;
                    } else {
                        tile = Tiles.STONE;
                        if (y > surface + 3 && y < height - 4) {
                            double ca = caveA.fbm(x * 0.085, y * 0.11, 2);
                            double cb = caveB.value(x * 0.075 + 300, y * 0.095 + 100);
                            if (ca > 0.58 && cb > 0.44) {
                                tile = (y > 94 && MathUtil.rand2(x, y, seed + 61) < 0.04)
                                        ? Tiles.LAVA : Tiles.AIR;
                            }
                        }
                        if (tile == Tiles.STONE) tile = oreAt(x, y);
                        else if (tile == Tiles.AIR && y > 90 && MathUtil.rand2(x, y, seed + 71) < 0.01)
                            tile = Tiles.MOSS_STONE;
                    }
                } else if (y == surface) {
                    boolean underwater = surface < SEA_LEVEL - 1;
                    tile = underwater
                            ? (biome == Biome.TUNDRA ? Tiles.GRAVEL : Tiles.SAND)
                            : biome.surfaceTile;
                } else if (y >= surface - 3) {
                    tile = surface < SEA_LEVEL - 1 ? Tiles.SAND : biome.subTile;
                    if (tile == Tiles.DIRT && MathUtil.rand2(x, y, seed + 83) < 0.12) tile = Tiles.GRAVEL;
                } else {
                    tile = Tiles.STONE;
                    double ca = caveA.fbm(x * 0.085, y * 0.11, 2);
                    double cb = caveB.value(x * 0.075 + 300, y * 0.095 + 100);
                    if (ca > 0.58 && cb > 0.44) {
                        tile = (y > 94 && MathUtil.rand2(x, y, seed + 61) < 0.04)
                                ? Tiles.LAVA : Tiles.AIR;
                    } else {
                        tile = oreAt(x, y);
                    }
                }
                chunk.tiles[y * Chunk.SIZE + lx] = tile;
            }
        }
        decorate(chunk, height);
        return chunk;
    }

    private int oreAt(int x, int y) {
        double cluster = ore.value(x * 0.24, y * 0.24);
        if (cluster < 0.42) return Tiles.STONE;
        double r = MathUtil.rand2(x, y, seed + 301);
        if (y >= 95 && r < 0.0055) return Tiles.DIAMOND_ORE;
        if (y >= 72 && r < 0.010) return Tiles.GOLD_ORE;
        if (y >= 44 && r < 0.022) return Tiles.IRON_ORE;
        if (y >= 18 && r < 0.040) return Tiles.COAL_ORE;
        return Tiles.STONE;
    }

    private void decorate(Chunk chunk, int height) {
        int x0 = chunk.cx * Chunk.SIZE;
        for (int x = x0 - 5; x < x0 + Chunk.SIZE + 5; x++) {
            Biome biome = biomeAt(x);
            int surface = surfaceHeight(x);
            if (surface <= SEA_LEVEL || surface >= height - 8) continue;

            // Trees with local-maximum spacing check so canopies don't overlap excessively.
            double trunkRoll = MathUtil.rand2(x, 0, seed + 777);
            boolean isTree = trunkRoll < biome.treeDensity && isLocalMax(x, seed + 778);
            if (isTree && (biome.surfaceTile == Tiles.GRASS || biome.surfaceTile == Tiles.SNOW)) {
                int trunkH = 4 + (int) (MathUtil.rand2(x, 1, seed + 777) * 3);
                for (int dy = 1; dy <= trunkH; dy++) {
                    putIfAir(chunk, x, surface - dy, Tiles.WOOD, height);
                }
                for (int ly = surface - trunkH - 2; ly <= surface - trunkH + 1; ly++) {
                    int radius = (ly <= surface - trunkH - 1) ? 1 : 2;
                    for (int lx = -radius; lx <= radius; lx++) {
                        if (Math.abs(lx) == radius && ly == surface - trunkH + 1
                                && MathUtil.rand2(x + lx, ly, seed + 909) < 0.5) continue;
                        putIfAir(chunk, x + lx, ly, Tiles.LEAVES, height);
                    }
                }
                continue;
            }
            if (biome == Biome.DESERT && trunkRoll < 0.04 && isLocalMax(x, seed + 555)) {
                int h = 2 + (int) (MathUtil.rand2(x, 2, seed + 555) * 2);
                for (int dy = 1; dy <= h; dy++) putIfAir(chunk, x, surface - dy, Tiles.CACTUS, height);
                continue;
            }
            double flora = MathUtil.rand2(x, 2, seed + 999);
            if (flora < biome.grassDensity && biome.surfaceTile == Tiles.GRASS) {
                int t = flora < biome.grassDensity * 0.16 ? Tiles.FLOWER : Tiles.TALL_GRASS;
                putIfAir(chunk, x, surface - 1, t, height);
            }
        }
        maybeRuin(chunk, height);
    }

    private boolean isLocalMax(int x, long s) {
        double v = MathUtil.rand2(x, 0, s);
        for (int dx = -2; dx <= 2; dx++) {
            if (dx != 0 && MathUtil.rand2(x + dx, 0, s) > v) return false;
        }
        return true;
    }

    private void putIfAir(Chunk chunk, int x, int y, int tile, int height) {
        int lx = x - chunk.cx * Chunk.SIZE;
        if (lx < 0 || lx >= Chunk.SIZE || y < 1 || y >= height - 1) return;
        int existing = chunk.tiles[y * Chunk.SIZE + lx];
        if (existing == Tiles.AIR || existing == Tiles.TALL_GRASS || existing == Tiles.FLOWER
                || (tile == Tiles.LEAVES && existing == Tiles.LEAVES)) {
            chunk.tiles[y * Chunk.SIZE + lx] = tile;
        }
    }

    private void maybeRuin(Chunk chunk, int height) {
        if (MathUtil.rand2(chunk.cx, 3, seed + 1234) > 0.09) return;
        int center = chunk.cx * Chunk.SIZE + 8 + (int) (MathUtil.rand2(chunk.cx, 4, seed + 1234) * 16);
        int surface = surfaceHeight(center);
        Biome biome = biomeAt(center);
        if (surface <= SEA_LEVEL + 1 || biome == Biome.OCEAN || biome == Biome.MOUNTAINS) return;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 3; dy++) {
                int y = surface - dy;
                if (dy == 0) {
                    putSolid(chunk, center + dx, y, Tiles.COBBLESTONE, height);
                } else if (Math.abs(dx) == 2 && dy <= 2) {
                    putSolid(chunk, center + dx, y, Tiles.MOSS_STONE, height);
                }
            }
        }
        putSolid(chunk, center, surface - 1, Tiles.CRAFTING_TABLE, height);
        putSolid(chunk, center - 2, surface - 3, Tiles.TORCH, height);
        putSolid(chunk, center + 2, surface - 3, Tiles.TORCH, height);
    }

    private void putSolid(Chunk chunk, int x, int y, int tile, int height) {
        int lx = x - chunk.cx * Chunk.SIZE;
        if (lx < 0 || lx >= Chunk.SIZE || y < 1 || y >= height - 1) return;
        chunk.tiles[y * Chunk.SIZE + lx] = tile;
    }
}
