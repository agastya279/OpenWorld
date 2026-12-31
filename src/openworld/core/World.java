package openworld.core;

import openworld.entity.DroppedItem;
import openworld.entity.Entity;
import openworld.entity.Mob;
import openworld.entity.MobType;
import openworld.entity.Particle;
import openworld.entity.Player;
import openworld.entity.Projectile;
import openworld.util.MathUtil;
import openworld.world.WorldGenerator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** A live world: chunks, entities, day/night cycle, mining, building and RPG progression. */
public final class World implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int HEIGHT = 128;
    public static final double DAY_LENGTH = 600.0; // seconds per full day

    public String name;
    public final long seed;
    public final GameMode mode;
    public final transient WorldGenerator generator;
    public final Player player = new Player();
    public final QuestBook quests = new QuestBook();
    public final Map<Integer, Chunk> chunks = new HashMap<>();
    public final Map<Integer, Map<Integer, Integer>> edits = new HashMap<>();

    public final List<Mob> mobs = new ArrayList<>();
    public final List<DroppedItem> drops = new ArrayList<>();
    public final List<Projectile> projectiles = new ArrayList<>();
    public final List<Particle> particles = new ArrayList<>();
    public final List<String> notifications = new ArrayList<>();

    public double time = 0.12; // 0 = dawn, 0.25 = noon, 0.5 = dusk, 0.75 = midnight
    public int day = 1;
    public int tick = 0;
    public boolean gameOver = false;
    public String deathReason = "";
    private double spawnTimer = 1;

    public transient WorldListener listener;

    public World(String name, long seed, GameMode mode) {
        this.name = name;
        this.seed = seed;
        this.mode = mode;
        this.generator = new WorldGenerator(seed);
        spawnPlayer();
    }

    /** Re-attaches transient services after deserialization. */
    public void restore() {
        // generator is recreated lazily via ensureGenerator()
    }

    private WorldGenerator gen() {
        // generator is transient to keep saves compact; seed is enough to rebuild it.
        return generator != null ? generator : new WorldGenerator(seed);
    }

    public interface WorldListener {
        void onEvent(String type, double x, double y, int value);
    }

    public void spawnPlayer() {
        int sx = 0;
        int best = surfaceY(sx);
        for (int x = -24; x <= 24; x++) {
            int h = surfaceY(x);
            // Smaller y = higher elevation; pick dry land above SEA_LEVEL
            if (h < WorldGenerator.SEA_LEVEL - 1 && (best >= WorldGenerator.SEA_LEVEL - 1 || Math.abs(x) < Math.abs(sx))) {
                best = h;
                sx = x;
            }
        }
        // Clear 4 blocks ABOVE feet (best - 4 to best - 1), NOT best itself
        for (int y = best - 4; y < best; y++) {
            setTile(sx, y, Tiles.AIR, false);
        }
        // Guarantee solid ground directly under your feet
        if (!isSolid(sx, best)) {
            setTile(sx, best, Tiles.GRASS, false);
        }
        player.spawnAt(sx, best);
        player.flying = mode.flight;
        player.inventory.setCraftingTableNearby(false);
        giveStarterKit();
    }

    private void giveStarterKit() {
        if (mode == GameMode.CREATIVE) {
            player.inventory.addItem(Items.DIAMOND_PICKAXE, 1);
            player.inventory.addItem(Items.DIAMOND_AXE, 1);
            player.inventory.addItem(Items.DIAMOND_SWORD, 1);
            player.inventory.addItem(Items.PLANKS, 64);
            player.inventory.addItem(Items.COBBLESTONE, 64);
            player.inventory.addItem(Items.DIRT, 64);
            player.inventory.addItem(Items.GLASS, 64);
            player.inventory.addItem(Items.TORCH, 64);
            player.inventory.addItem(Items.CRAFTING_TABLE, 1);
            player.inventory.addItem(Items.FURNACE, 1);
            player.inventory.addItem(Items.BREAD, 16);
            player.flying = true;
        } else {
            player.inventory.addItem(Items.WOOD_PICKAXE, 1);
            player.inventory.addItem(Items.TORCH, 4);
            player.inventory.addItem(Items.APPLE, 3);
        }
    }

    public Chunk chunk(int cx) {
        Chunk c = chunks.get(cx);
        if (c != null) return c;
        c = gen().generate(cx, HEIGHT);
        Map<Integer, Integer> delta = edits.get(cx);
        if (delta != null) {
            for (Map.Entry<Integer, Integer> e : delta.entrySet()) {
                c.tiles[e.getKey()] = e.getValue();
            }
        }
        chunks.put(cx, c);
        if (chunks.size() > 220) trimChunks();
        return c;
    }

    private void trimChunks() {
        int pcx = Math.floorDiv((int) Math.floor(player.x), Chunk.SIZE);
        Iterator<Map.Entry<Integer, Chunk>> it = chunks.entrySet().iterator();
        while (it.hasNext() && chunks.size() > 180) {
            Map.Entry<Integer, Chunk> e = it.next();
            if (Math.abs(e.getKey() - pcx) > 5) it.remove();
        }
    }

    public int getTile(int x, int y) {
        if (y < 0 || y >= HEIGHT) return Tiles.AIR;
        int cx = Math.floorDiv(x, Chunk.SIZE);
        int lx = x - cx * Chunk.SIZE;
        return chunk(cx).tiles[y * Chunk.SIZE + lx];
    }

    public void setTile(int x, int y, int tile, boolean record) {
        if (y < 0 || y >= HEIGHT) return;
        int cx = Math.floorDiv(x, Chunk.SIZE);
        int lx = x - cx * Chunk.SIZE;
        int idx = y * Chunk.SIZE + lx;
        chunk(cx).tiles[idx] = tile;
        if (record) {
            edits.computeIfAbsent(cx, k -> new HashMap<>()).put(idx, tile);
        }
    }

    public boolean isSolid(int x, int y) { return Tiles.isSolid(getTile(x, y)); }

    public int surfaceY(int x) {
        for (int y = 0; y < HEIGHT; y++) {
            if (Tiles.isOpaque(getTile(x, y))) return y;
        }
        return HEIGHT - 1;
    }

    public boolean skyExposed(int x, int y) {
        for (int yy = Math.max(0, y - 1); yy >= 0; yy--) {
            if (Tiles.isOpaque(getTile(x, yy))) return false;
        }
        return true;
    }

    /** Smooth sunlight intensity in [0.08, 1]. */
    public double skyBrightness() {
        double sun = Math.sin(time * Math.PI * 2);
        return MathUtil.clamp((sun + 0.22) / 0.85, 0.10, 1.0);
    }

    public boolean isDaylight() { return Math.sin(time * Math.PI * 2) > 0.02; }

    public String timeString() {
        double hours = ((time + 0.25) % 1.0) * 24;
        int h = (int) hours;
        int m = (int) ((hours - h) * 60);
        return String.format("%02d:%02d", h, m);
    }

    public void update(double dt, InputState in) {
        if (gameOver) return;
        tick++;
        double prev = time;
        time = (time + dt / DAY_LENGTH) % 1.0;
        if (time < prev) day++;
        player.inventory.setCraftingTableNearby(nearCraftingStation());
        player.update(dt, this, in);
        if (player.dead && !mode.permadeath) {
            // Death screen pauses simulation; Game handles respawn.
            return;
        }
        for (Mob m : mobs) m.update(dt, this);
        mobs.removeIf(m -> m.dead);
        for (Projectile p : projectiles) p.update(dt, this);
        projectiles.removeIf(p -> p.dead);
        for (DroppedItem d : drops) d.update(dt, this);
        drops.removeIf(d -> d.dead);
        for (Particle p : particles) p.update(dt);
        particles.removeIf(p -> p.life <= 0);

        spawnTimer -= dt;
        if (spawnTimer <= 0) {
            spawnTimer = 2.0;
            trySpawnMobs();
        }
        quests.update(this);
        streamChunks();
    }

    private void streamChunks() {
        int pcx = Math.floorDiv((int) Math.floor(player.x), Chunk.SIZE);
        for (int dx = -3; dx <= 3; dx++) chunk(pcx + dx);
    }

    private void trySpawnMobs() {
        int passive = 0, hostile = 0;
        for (Mob m : mobs) {
            if (m.type.hostile) hostile++; else passive++;
        }
        int px = (int) Math.floor(player.x);
        int spawnX = px + (int) ((MathUtil.rand2(tick, 1, seed) * 2 - 1) * 34);
        if (Math.abs(spawnX - px) < 13) return;
        int surface = gen().surfaceHeight(spawnX);
        boolean dark = !isDaylight() || skyBrightness() < 0.35;
        boolean cave = false;
        int spawnY = surface;
        if (mode.hostileMobs && dark && MathUtil.rand2(tick, 2, seed) < 0.35) {
            spawnY = 58 + (int) (MathUtil.rand2(tick, 3, seed) * 55);
            cave = !skyExposed(spawnX, spawnY);
            if (!cave) return;
        }
        if (spawnY <= 1 || spawnY >= HEIGHT - 3) return;
        int below = getTile(spawnX, spawnY);
        if (!Tiles.isSolid(below) || below == Tiles.WATER || below == Tiles.LAVA) return;
        if (getTile(spawnX, spawnY - 1) != Tiles.AIR || getTile(spawnX, spawnY - 2) != Tiles.AIR) return;

        MobType type;
        if (mode.hostileMobs && (cave || dark) && hostile < 14) {
            double r = MathUtil.rand2(tick, 4, seed);
            type = r < 0.40 ? MobType.ZOMBIE
                    : r < 0.65 ? MobType.SKELETON
                    : r < 0.86 ? MobType.SLIME : MobType.BOOMER;
            if (!cave && isDaylight()) return;
        } else if (!cave && passive < 10 && Tiles.isSolid(below)) {
            double r = MathUtil.rand2(tick, 5, seed);
            type = r < 0.30 ? MobType.PIG : r < 0.58 ? MobType.COW
                    : r < 0.82 ? MobType.SHEEP : MobType.CHICKEN;
            if (below == Tiles.SAND || below == Tiles.STONE || below == Tiles.SNOW) return;
        } else return;
        mobs.add(new Mob(type, spawnX + 0.5, spawnY));
    }

    public boolean nearCraftingStation() {
        int px = (int) Math.floor(player.x), py = (int) Math.floor(player.y);
        for (int y = py - 3; y <= py + 1; y++) {
public boolean nearCraftingStation() {
        int px = (int) Math.floor(player.x), py = (int) Math.floor(player.y);
        for (int y = py - 3; y <= py + 1; y++) {
            for (int x = px - 2; x <= px + 2; x++) {
                int t = getTile(x, y);
                if (t == Tiles.CRAFTING_TABLE || t == Tiles.FURNACE) return true;
            }
        }
        return false;
    }

    /** Called by the game when a held tool finishes breaking a block. */
    public boolean breakTile(int x, int y, boolean force) {
        if (y < 1 || y >= HEIGHT - 1) return false;
        int tile = getTile(x, y);
        Tile def = Tiles.get(tile);
        if (!def.isBreakable() || def.liquid) return false;
        ItemStack held = player.inventory.held();
        int toolTier = held.isEmpty() ? 0 : held.item().tier;
        String toolType = held.isEmpty() ? null : held.item().toolType;
        boolean wrongToolType = def.toolType != null && def.minToolTier > 0
                && !def.toolType.equals(toolType);
        if (!force && (def.minToolTier > toolTier || wrongToolType)) {
            String tierName = def.minToolTier >= 4 ? "Diamond" : def.minToolTier == 3 ? "Iron"
                    : def.minToolTier == 2 ? "Stone" : "Wooden";
            String need = def.minToolTier > 0 ? tierName + " " + (def.toolType != null ? def.toolType : "tool")
                    : def.toolType != null ? def.toolType : "tool";
            notify("Needs a " + need);
            return false;
        }
        setTile(x, y, Tiles.AIR, true);
        player.blocksMined++;
        int color = def.colors.length > 0 ? def.colors[0] : 0x888888;
        particles(x + 0.5, y + 0.5, 10, color);
        if (def.dropItem > 0) {
            int count = def.dropCount;
            if (tile == Tiles.LEAVES && MathUtil.rand2(x, y, tick) > 0.65) count = 0;
            if (count > 0) spawnDropAt(x + 0.5, y + 0.5, new ItemStack(def.dropItem, count));
        }
        int xp = 0;
        if (tile == Tiles.COAL_ORE) xp = 2;
        else if (tile == Tiles.IRON_ORE) xp = 3;
        else if (tile == Tiles.GOLD_ORE) xp = 5;
        else if (tile == Tiles.DIAMOND_ORE) { xp = 8; quests.event("mine_diamond", 1); }
        if (tile == Tiles.WOOD) quests.event("mine_wood", 1);
        if (tile == Tiles.STONE || tile == Tiles.COBBLESTONE) quests.event("mine_stone", 1);
        if (xp > 0) player.addXP(xp);
        if (!force && !held.isEmpty() && held.item().isTool()) player.inventory.damageHeld(1);
        if (listener != null) listener.onEvent("mine", x, y, tile);
        return true;
    }

    public boolean placeTile(int x, int y, int tile, boolean force) {
        if (y < 1 || y >= HEIGHT - 1) return false;
        Tile def = Tiles.get(tile);
        if (def.id == Tiles.AIR) return false;
        int existing = getTile(x, y);
        if (existing != Tiles.AIR && existing != Tiles.WATER && existing != Tiles.TALL_GRASS
                && existing != Tiles.FLOWER) return false;
        boolean hasSupport = def.id == Tiles.TORCH
                ? (Tiles.isSolid(getTile(x, y + 1)) || Tiles.isSolid(getTile(x - 1, y))
                   || Tiles.isSolid(getTile(x + 1, y)) || Tiles.isSolid(getTile(x, y - 1)))
                : (Tiles.isSolid(getTile(x, y + 1)) || Tiles.isSolid(getTile(x - 1, y))
                   || Tiles.isSolid(getTile(x + 1, y)) || Tiles.isSolid(getTile(x, y - 1))
                   || Tiles.isLiquid(getTile(x, y + 1)));
        if (!force && !hasSupport) return false;
        if (def.solid) {
            Entity p = player;
            if (x + 1 > p.left() && x < p.right() && y + 1 > p.top() && y < p.bottom()) return false;
            for (Mob m : mobs) {
                if (x + 1 > m.left() && x < m.right() && y + 1 > m.top() && y < m.bottom()) return false;
            }
        }
        setTile(x, y, tile, true);
        player.blocksPlaced++;
        quests.event("place", 1);
        if (listener != null) listener.onEvent("place", x, y, tile);
        return true;
    }

    public void spawnDropAt(double x, double y, ItemStack stack) {
        drops.add(new DroppedItem(x, y, stack,
                (MathUtil.rand2(tick, (int) (x * 7), 43) - 0.5) * 2, -2.5));
    }

    public void spawnArrow(double x, double y, double vx, double vy, double damage, boolean fromPlayer) {
        projectiles.add(new Projectile(x, y, vx, vy, damage, fromPlayer));
    }

    public void particles(double x, double y, int count, int color) {
        for (int i = 0; i < count; i++) {
            double a = MathUtil.rand2(tick, i, (long) (x * 31 + y)) * Math.PI * 2;
            double sp = 1 + MathUtil.rand2(tick, i, 88) * 3.5;
            particles.add(new Particle(x, y, Math.cos(a) * sp, -1 - Math.abs(Math.sin(a)) * sp,
                    0.45 + MathUtil.rand2(tick, i, 91) * 0.4,
                    color, 0.08 + MathUtil.rand2(tick, i, 93) * 0.10));
        }
        if (particles.size() > 300) particles.subList(0, particles.size() - 300).clear();
    }

    public void explode(double x, double y, double radius, double power) {
        int r = (int) Math.ceil(radius);
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int tx = (int) Math.floor(x) + dx, ty = (int) Math.floor(y) + dy;
                double dist = Math.hypot(dx, dy);
                if (dist > radius) continue;
                int t = getTile(tx, ty);
                if (t != Tiles.AIR && t != Tiles.BEDROCK && t != Tiles.OBSIDIAN
                        && t != Tiles.WATER && Tiles.get(t).isBreakable()) {
                    setTile(tx, ty, Tiles.AIR, true);
                }
            }
        }
        particles(x, y, 35, 0xFFB23B);
        if (Math.hypot(player.x - x, player.y - y) < radius + 2) {
            double d = Math.max(1, Math.hypot(player.x - x, player.y - y));
            damagePlayer(power * (1 - d / (radius + 2.5)), "Boomer");
            player.vx += Math.signum(player.x - x) * 7;
            player.vy -= 6;
        }
        for (Mob m : mobs) {
            double d = Math.hypot(m.x - x, m.y - y);
            if (d < radius + 2) m.damage(power * (1 - d / (radius + 2.5)), this, player);
        }
        if (listener != null) listener.onEvent("explode", x, y, 0);
    }

    public void damagePlayer(double amount, String source) {
        double dealt = player.damage(amount, this, source);
        if (dealt > 0 && listener != null) listener.onEvent("hurt", player.x, player.y, (int) dealt);
    }

    public void onPlayerDeath(String source) {
        deathReason = source;
        if (mode.permadeath) gameOver = true;
        if (listener != null) listener.onEvent("death", player.x, player.y, 0);
    }

    public void respawnPlayer() {
        player.dead = false;
        player.health = player.maxHealth();
        player.hunger = 20;
        player.vx = player.vy = 0;
        player.flying = mode.flight;
        int sx = player.spawnX;
        int surface = surfaceY(sx);
        if (surface <= 2 || getTile(sx, surface) == Tiles.WATER || getTile(sx, surface) == Tiles.LAVA) {
            sx += 8;
            surface = surfaceY(sx);
        }
        for (int y = surface - 3; y < surface; y++) if (y > 0) setTile(sx, y, Tiles.AIR, false);
        if (!isSolid(sx, surface)) setTile(sx, surface, Tiles.GRASS, false);
        player.spawnAt(sx, surface);
    }

    public void onMobKilled(Mob m) {
        if (m.type.hostile) quests.event("kills", 1);
        if (listener != null) listener.onEvent("kill", m.x, m.y, m.type.xp);
    }

    public void onMobAttack(Mob m) {
        if (listener != null) listener.onEvent("hit", m.x, m.y, 0);
    }

    public void onPlayerHurt(String source) {
        if (listener != null) listener.onEvent("hurt", player.x, player.y, 1);
    }

    public void onArrowHit() {
        if (listener != null) listener.onEvent("hit", player.x, player.y, 0);
    }

    public void onPickup(int itemId, int count) {
        if (listener != null) listener.onEvent("pickup", player.x, player.y, itemId);
    }

    public void notify(String text) { notifications.add(text); }
}
