package openworld.core;

import openworld.entity.DroppedItem;
import openworld.entity.Entity;
import openworld.entity.Mob;
import openworld.entity.MobType;
import openworld.entity.Particle;
import openworld.entity.Player;
import openworld.entity.Projectile;
import openworld.util.MathUtil;
import openworld.world.Biome;
import openworld.world.WorldGenerator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** A live top-down world: chunks, entities, day/night cycle, weather, mining, building and RPG progression. */
public final class World implements Serializable {
    private static final long serialVersionUID = 2L;
    public static final int HEIGHT = 128; // kept for save-format and minimap compatibility
    public static final double DAY_LENGTH = 600.0;

    public enum Weather { CLEAR, RAIN, STORM }

    public String name;
    public final long seed;
    public final GameMode mode;
    public final transient WorldGenerator generator;
    public final Player player = new Player();
    public final QuestBook quests = new QuestBook();
    public final Map<Long, Chunk> chunks = new HashMap<>();
    public final Map<Long, Map<Integer, Integer>> edits = new HashMap<>();

    public final List<Mob> mobs = new ArrayList<>();
    public final List<DroppedItem> drops = new ArrayList<>();
    public final List<Projectile> projectiles = new ArrayList<>();
    public final List<Particle> particles = new ArrayList<>();
    public final List<String> notifications = new ArrayList<>();
    public final List<Waypoint> waypoints = new ArrayList<>();

    public double time = 0.12;
    public int day = 1;
    public int tick = 0;
    public boolean gameOver = false;
    public String deathReason = "";
    public Weather weather = Weather.CLEAR;
    public double weatherTimer = 110;
    public double lightningFlash = 0;
    public int activeWaypoint = -1;
    private double spawnTimer = 1;
    private double lightningTimer = 5;

    public transient WorldListener listener;

    public World(String name, long seed, GameMode mode) {
        this.name = name;
        this.seed = seed;
        this.mode = mode;
        this.generator = new WorldGenerator(seed);
        spawnPlayer();
    }

    public void restore() { /* generator is recreated lazily via gen() */ }

    private WorldGenerator gen() {
        return generator != null ? generator : new WorldGenerator(seed);
    }

    public interface WorldListener {
        void onEvent(String type, double x, double y, int value);
    }

    public static long chunkKey(int cx, int cy) {
        return (((long) cx) << 32) ^ (cy & 0xffffffffL);
    }

    public void spawnPlayer() {
        for (int r = 0; r < 64; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int x = dx, y = dy;
                    int t = getTile(x, y);
                    if (t == Tiles.GRASS || t == Tiles.SAND || t == Tiles.DIRT
                            || t == Tiles.SNOW || t == Tiles.COBBLESTONE) {
                        player.spawnAt(x, y);
                        player.flying = mode.flight;
                        player.inventory.setCraftingTableNearby(false);
                        giveStarterKit();
                        return;
                    }
                }
            }
        }
        player.spawnAt(0, 0);
        player.flying = mode.flight;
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

    /** Already-loaded chunk or null; avoids generating chunks during rendering. */
    public Chunk loadedChunk(int cx, int cy) { return chunks.get(chunkKey(cx, cy)); }

    public Chunk chunk(int cx, int cy) {
        long key = chunkKey(cx, cy);
        Chunk c = chunks.get(key);
        if (c != null) return c;
        c = gen().generate(cx, cy);
        Map<Integer, Integer> delta = edits.get(key);
        if (delta != null) {
            for (Map.Entry<Integer, Integer> e : delta.entrySet()) {
                c.tiles[e.getKey()] = e.getValue();
            }
        }
        chunks.put(key, c);
        if (chunks.size() > 80) trimChunks();
        return c;
    }

    private void trimChunks() {
        int pcx = Math.floorDiv((int) Math.floor(player.x), Chunk.SIZE);
        int pcy = Math.floorDiv((int) Math.floor(player.y), Chunk.SIZE);
        Iterator<Map.Entry<Long, Chunk>> it = chunks.entrySet().iterator();
        while (it.hasNext() && chunks.size() > 49) {
            Map.Entry<Long, Chunk> e = it.next();
            Chunk c = e.getValue();
            if (Math.abs(c.cx - pcx) > 3 || Math.abs(c.cy - pcy) > 3) it.remove();
        }
    }

    public int getTile(int x, int y) {
        if (x < -500000 || x > 500000 || y < -500000 || y > 500000) return Tiles.AIR;
        int cx = Math.floorDiv(x, Chunk.SIZE);
        int cy = Math.floorDiv(y, Chunk.SIZE);
        return chunk(cx, cy).tiles[(y - cy * Chunk.SIZE) * Chunk.SIZE + (x - cx * Chunk.SIZE)];
    }

    public void setTile(int x, int y, int tile, boolean record) {
        if (x < -500000 || x > 500000 || y < -500000 || y > 500000) return;
        int cx = Math.floorDiv(x, Chunk.SIZE);
        int cy = Math.floorDiv(y, Chunk.SIZE);
        long key = chunkKey(cx, cy);
        int idx = (y - cy * Chunk.SIZE) * Chunk.SIZE + (x - cx * Chunk.SIZE);
        chunk(cx, cy).tiles[idx] = tile;
        if (record) edits.computeIfAbsent(key, k -> new HashMap<>()).put(idx, tile);
    }

    public boolean isSolid(int x, int y) { return Tiles.isSolid(getTile(x, y)); }

    public Biome biomeAt(int x, int y) { return gen().biomeAt(x, y); }

    /** True when the tile is not covered by a canopy or wall. */
    public boolean skyExposed(int x, int y) {
        return !Tiles.isOpaque(getTile(x, y)) || Tiles.isGround(getTile(x, y));
    }

    /** Smooth sunlight intensity in [0.10, 1]. */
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
        updateWeather(dt);
        player.inventory.setCraftingTableNearby(nearCraftingStation());
        player.update(dt, this, in);
        if (player.dead && !mode.permadeath) return;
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

    /** Deterministic, gently changing rain/thunderstorm cycle. */
    private void updateWeather(double dt) {
        lightningFlash = Math.max(0, lightningFlash - dt * 2.6);
        weatherTimer -= dt;
        if (weatherTimer <= 0) {
            double roll = MathUtil.rand2(tick / 120, day, seed + 881);
            weather = roll < 0.62 ? Weather.CLEAR : (roll < 0.88 ? Weather.RAIN : Weather.STORM);
            weatherTimer = 70 + MathUtil.rand2(tick / 120, day, seed + 882) * 110;
            if (weather != Weather.CLEAR) notify(weather == Weather.STORM ? "A thunderstorm rolls in" : "Rain begins to fall");
            else notify("The sky clears");
        }
        if (weather == Weather.STORM) {
            lightningTimer -= dt;
            if (lightningTimer <= 0) {
                lightningTimer = 5 + MathUtil.rand2(tick / 60, day, seed + 883) * 8;
                lightningFlash = 0.55;
                if (listener != null) listener.onEvent("thunder", player.x, player.y, 0);
            }
        } else lightningTimer = 4;
    }

    public boolean isRaining() { return weather != Weather.CLEAR; }

    public void setWeather(Weather w) {
        weather = w;
        weatherTimer = 90;
        lightningTimer = 3;
    }

    /** Drops the oldest marker beyond five and makes the new waypoint active. */
    public void addWaypoint(String label, double x, double y) {
        if (waypoints.size() >= 5) waypoints.remove(0);
        String name = (label == null || label.trim().isEmpty()) ? "Waypoint" : label.trim();
        waypoints.add(new Waypoint(name, x, y));
        activeWaypoint = waypoints.size() - 1;
        notify("Waypoint set: " + name);
    }

    public Waypoint activeWaypoint() {
        if (activeWaypoint < 0 || activeWaypoint >= waypoints.size()) return null;
        return waypoints.get(activeWaypoint);
    }

    public void cycleWaypoint() {
        if (waypoints.isEmpty()) { notify("No waypoints yet — press B to set one"); return; }
        activeWaypoint = (activeWaypoint + 1) % waypoints.size();
        Waypoint w = waypoints.get(activeWaypoint);
        notify("Tracking: " + w.name + " (" + (int) w.distanceTo(player.x, player.y) + "m)");
    }

    public void clearWaypoints() {
        waypoints.clear();
        activeWaypoint = -1;
        notify("Waypoints cleared");
    }

    private void streamChunks() {
        int pcx = Math.floorDiv((int) Math.floor(player.x), Chunk.SIZE);
        int pcy = Math.floorDiv((int) Math.floor(player.y), Chunk.SIZE);
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) chunk(pcx + dx, pcy + dy);
        }
    }

    private void trySpawnMobs() {
        int passive = 0, hostile = 0;
        for (Mob m : mobs) {
            if (m.type.hostile) hostile++; else passive++;
        }
        double angle = MathUtil.rand2(tick, 1, seed) * Math.PI * 2;
        double radius = 15 + MathUtil.rand2(tick, 2, seed) * 20;
        int sx = (int) Math.floor(player.x + Math.cos(angle) * radius);
        int sy = (int) Math.floor(player.y + Math.sin(angle) * radius);
        int ground = getTile(sx, sy);
        if (!Tiles.isGround(ground) || Tiles.isLiquid(ground)) return;
        Biome b = biomeAt(sx, sy);
        boolean dark = !isDaylight() || skyBrightness() < 0.35;
        boolean shaded = !skyExposed(sx, sy);

        MobType type;
        if (mode.hostileMobs && (dark || shaded) && hostile < 14) {
            double r = MathUtil.rand2(tick, 4, seed);
            type = r < 0.40 ? MobType.ZOMBIE
                    : r < 0.65 ? MobType.SKELETON
                    : r < 0.86 ? MobType.SLIME : MobType.BOOMER;
            if (isDaylight() && !shaded) return;
        } else if (!dark && passive < 10) {
            double r = MathUtil.rand2(tick, 5, seed);
            type = r < 0.30 ? MobType.PIG : r < 0.58 ? MobType.COW
                    : r < 0.82 ? MobType.SHEEP : MobType.CHICKEN;
            if (ground == Tiles.SAND || ground == Tiles.STONE || ground == Tiles.SNOW) return;
        } else return;
        mobs.add(new Mob(type, sx + 0.5, sy + 0.5));
    }

    public boolean nearCraftingStation() {
        int px = (int) Math.floor(player.x), py = (int) Math.floor(player.y);
        for (int y = py - 4; y <= py + 4; y++) {
            for (int x = px - 4; x <= px + 4; x++) {
                int t = getTile(x, y);
                if (t == Tiles.CRAFTING_TABLE || t == Tiles.FURNACE) return true;
            }
        }
        return false;
    }

    /** Called by the game when a held tool finishes breaking a block. */
    public boolean breakTile(int x, int y, boolean force) {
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
        particles(x + 0.5, y + 0.5, tile == Tiles.CHEST ? 18 : 10,
                tile == Tiles.CHEST ? 0xFFD65C : color);
        if (tile == Tiles.CHEST) {
            double roll = MathUtil.rand2(x, y, seed + 4242);
            if (roll < 0.34) {
                spawnDropAt(x + 0.5, y + 0.5,
                        new ItemStack(Items.DIAMOND, 1 + (int) (MathUtil.rand2(x, y, seed + 4243) * 2)));
            } else if (roll < 0.70) {
                spawnDropAt(x + 0.5, y + 0.5,
                        new ItemStack(Items.GOLD_INGOT, 2 + (int) (MathUtil.rand2(x, y, seed + 4244) * 3)));
            } else {
                spawnDropAt(x + 0.5, y + 0.5, new ItemStack(Items.GOLDEN_APPLE, 1));
            }
            spawnDropAt(x + 0.5, y + 0.5, new ItemStack(Items.TORCH, 4));
            player.addXP(12);
            notify("Treasure chest opened! +12 XP");
            if (listener != null) listener.onEvent("loot", x, y, 12);
            return true;
        }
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
        Tile def = Tiles.get(tile);
        if (def.id == Tiles.AIR) return false;
        int existing = getTile(x, y);
        if (existing != Tiles.AIR && existing != Tiles.WATER && existing != Tiles.TALL_GRASS
                && existing != Tiles.FLOWER) return false;
        if (!force && !Tiles.isSolid(tile)) {
            boolean hasSupport = Tiles.isSolid(getTile(x, y + 1)) || Tiles.isSolid(getTile(x - 1, y))
                    || Tiles.isSolid(getTile(x + 1, y)) || Tiles.isSolid(getTile(x, y - 1))
                    || Tiles.isGround(getTile(x, y + 1)) || Tiles.isGround(getTile(x - 1, y))
                    || Tiles.isGround(getTile(x + 1, y)) || Tiles.isGround(getTile(x, y - 1));
            if (!hasSupport) return false;
        }
        if (Tiles.isSolid(tile)) {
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
                (MathUtil.rand2(tick, (int) (x * 7), 43) - 0.5) * 2,
                (MathUtil.rand2(tick, (int) (y * 7), 47) - 0.5) * 2));
    }

    public void spawnArrow(double x, double y, double vx, double vy, double damage, boolean fromPlayer) {
        projectiles.add(new Projectile(x, y, vx, vy, damage, fromPlayer));
    }

    public void particles(double x, double y, int count, int color) {
        for (int i = 0; i < count; i++) {
            double a = MathUtil.rand2(tick, i, (long) (x * 31 + y)) * Math.PI * 2;
            double sp = 1 + MathUtil.rand2(tick, i, 88) * 3.5;
            particles.add(new Particle(x, y, Math.cos(a) * sp, Math.sin(a) * sp,
                    0.35 + MathUtil.rand2(tick, i, 91) * 0.35,
                    color, 0.08 + MathUtil.rand2(tick, i, 93) * 0.10));
        }
        if (particles.size() > 300) particles.subList(0, particles.size() - 300).clear();
    }

    public void explode(double x, double y, double radius, double power) {
        int r = (int) Math.ceil(radius);
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int tx = (int) Math.floor(x) + dx, ty = (int) Math.floor(y) + dy;
                if (Math.hypot(dx, dy) > radius) continue;
                int t = getTile(tx, ty);
                if (t != Tiles.AIR && t != Tiles.BEDROCK && t != Tiles.OBSIDIAN
                        && t != Tiles.WATER && Tiles.get(t).isBreakable()) {
                    setTile(tx, ty, Tiles.AIR, true);
                }
            }
        }
        particles(x, y, 35, 0xFFB23B);
        double dp = Math.hypot(player.x - x, player.y - y);
        if (dp < radius + 2) {
            double d = Math.max(0.1, dp);
            damagePlayer(power * (1 - d / (radius + 2.5)), "Boomer");
            player.vx += (player.x - x) / d * 7;
            player.vy += (player.y - y) / d * 7;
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
        int sx = player.spawnX, sy = player.spawnY;
        for (int r = 0; r < 24; r++) {
            int tx = sx + r, ty = sy;
            if (Tiles.isGround(getTile(tx, ty))) { sx = tx; sy = ty; break; }
        }
        player.spawnAt(sx, sy);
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
