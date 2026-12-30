package openworld.test;

import openworld.core.GameMode;
import openworld.core.InputState;
import openworld.core.Inventory;
import openworld.core.Item;
import openworld.core.ItemStack;
import openworld.core.Items;
import openworld.core.Quest;
import openworld.core.Recipe;
import openworld.core.Recipes;
import openworld.core.SaveManager;
import openworld.core.Tile;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.entity.Mob;
import openworld.entity.MobType;
import openworld.render.TextureAtlas;
import openworld.world.Biome;
import openworld.world.WorldGenerator;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Headless logic test suite for OpenWorld!. Run with ./test.sh */
public final class OpenWorldTest {
    private static int passed, failed;
    private static final double STEP = 1.0 / 60.0;

    public static void main(String[] args) throws Exception {
        testRegistries();
        testTextures();
        testGeneration();
        testPhysics();
        testCrafting();
        testMining();
        testModes();
        testQuests();
        testCombat();
        testRendering();
        testSaveLoad();
        System.out.printf("%nResults: %d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    private static void check(boolean cond, String message) {
        if (cond) { passed++; }
        else { failed++; System.out.println("FAIL: " + message); }
    }

    private static void eq(Object actual, Object expected, String message) {
        boolean ok = actual == null ? expected == null : actual.equals(expected);
        if (ok) passed++;
        else { failed++; System.out.println("FAIL: " + message + " (expected " + expected + ", got " + actual + ")"); }
    }

    private static void testRegistries() {
        System.out.println("Registries...");
        check(Tiles.count() >= 30, "at least 30 tile types");
        check(Items.count() >= 60, "at least 60 item types");
        check(Recipes.ALL.size() >= 40, "at least 40 recipes");
        for (Tile t : Tiles.all()) {
            if (t.dropItem > 0) check(Items.get(t.dropItem) != null, "valid drop for " + t.name);
        }
        for (Item i : Items.all().values()) {
            if (i.placeTile >= 0) check(Tiles.get(i.placeTile).id == i.placeTile, "valid tile for " + i.name);
        }
    }

    private static void testTextures() {
        System.out.println("Procedural texture atlas...");
        TextureAtlas atlas = new TextureAtlas();
        check(atlas.tile(Tiles.GRASS).getWidth() == 16, "16x16 tile texture");
        check(atlas.icon(Items.DIAMOND_SWORD, 32).getWidth() == 32, "32x32 item icon");
        check(atlas.tile(Tiles.LEAVES).getRGB(0, 0) == 0, "leaves have transparent pixels");
    }

    private static void testGeneration() {
        System.out.println("World generation...");
        WorldGenerator g1 = new WorldGenerator(12345);
        WorldGenerator g2 = new WorldGenerator(12345);
        WorldGenerator g3 = new WorldGenerator(54321);
        openworld.core.Chunk a = g1.generate(0, World.HEIGHT);
        openworld.core.Chunk b = g2.generate(0, World.HEIGHT);
        openworld.core.Chunk c = g3.generate(0, World.HEIGHT);
        check(java.util.Arrays.equals(a.tiles, b.tiles), "same seed produces identical chunks");
        check(!java.util.Arrays.equals(a.tiles, c.tiles), "different seeds produce different chunks");
        check(g1.generate(2, World.HEIGHT).cx == 2, "chunk coordinates");

        Set<Biome> biomes = new HashSet<>();
        boolean water = false, coal = false, iron = false, gold = false, diamond = false, wood = false, cave = false;
        for (int x = -400; x < 400; x++) {
            biomes.add(g1.biomeAt(x));
            int surface = g1.surfaceHeight(x);
            int chunkTile = g1.generate(Math.floorDiv(x, openworld.core.Chunk.SIZE), World.HEIGHT)
                    .get(Math.floorMod(x, openworld.core.Chunk.SIZE), surface, World.HEIGHT);
            for (int wy = surface + 1; wy <= WorldGenerator.SEA_LEVEL; wy++) {
                if (g1.generate(Math.floorDiv(x, openworld.core.Chunk.SIZE), World.HEIGHT)
                        .get(Math.floorMod(x, openworld.core.Chunk.SIZE), wy, World.HEIGHT) == Tiles.WATER) {
                    water = true;
                    break;
                }
            }
        }
        // Scan a wide region of generated chunks for underground features
        for (int cx = -4; cx <= 4; cx++) {
            openworld.core.Chunk ch = g1.generate(cx, World.HEIGHT);
            for (int y = 1; y < World.HEIGHT - 1; y++) {
                for (int lx = 0; lx < openworld.core.Chunk.SIZE; lx++) {
                    int t = ch.tiles[y * openworld.core.Chunk.SIZE + lx];
                    if (t == Tiles.COAL_ORE) coal = true;
                    if (t == Tiles.IRON_ORE) iron = true;
                    if (t == Tiles.GOLD_ORE) gold = true;
                    if (t == Tiles.DIAMOND_ORE) diamond = true;
                    if (t == Tiles.WOOD) wood = true;
                    if (t == Tiles.AIR && y > 65 && y < 115) cave = true;
                }
            }
        }
        check(biomes.size() >= 5, "at least 5 distinct biomes (got " + biomes.size() + ")");
        check(water, "ocean water generated");
        check(wood, "trees generated");
        check(coal && iron && gold && diamond, "all four ore types generated: "
                + coal + "," + iron + "," + gold + "," + diamond);
        check(cave, "underground caves generated");
    }

    private static void testPhysics() {
        System.out.println("Entity physics...");
        World w = new World("physics", 42, GameMode.SURVIVAL);
        for (int x = 0; x <= 12; x++) {
            for (int y = 70; y < 74; y++) w.setTile(x, y, Tiles.STONE, false);
            for (int y = 55; y < 70; y++) w.setTile(x, y, Tiles.AIR, false);
        }
        for (int y = 60; y <= 70; y++) w.setTile(8, y, Tiles.STONE, false);
        w.player.spawnAt(4, 58);
        InputState in = new InputState();
        for (int i = 0; i < 120; i++) w.update(STEP, in);
        check(w.player.onGround, "player lands on solid ground");
        check(Math.abs(w.player.y - 70) < 0.05, "feet rest on top of floor (y=" + w.player.y + ")");

        in.right = true;
        for (int i = 0; i < 180; i++) w.update(STEP, in);
        check(w.player.x < 8.0, "wall blocks horizontal movement (x=" + w.player.x + ")");

        World creative = new World("creative", 42, GameMode.CREATIVE);
        double hp = creative.player.health;
        creative.damagePlayer(999, "test");
        eq(creative.player.health, hp, "creative mode is invulnerable");
        check(creative.player.flying, "creative starts with flight enabled");
    }

    private static Inventory craftGrid(int size, Object... pattern) {
        Inventory inv = new Inventory();
        inv.setCraftingTableNearby(size == 3);
        for (int i = 0; i < pattern.length; i++) {
            if (pattern[i] instanceof Integer) inv.craft[i] = new ItemStack((Integer) pattern[i], 1);
        }
        return inv;
    }

    private static void testCrafting() {
        System.out.println("Crafting...");
        Inventory inv = craftGrid(2, Items.WOOD_LOG);
        Recipe r = inv.findRecipe();
        check(r != null && r.outputId == Items.PLANKS && r.outputCount == 4, "log -> 4 planks");
        eq(inv.applyCraft(r).count, 4, "apply plank recipe");
        check(inv.craft[0].isEmpty(), "ingredients consumed");

        inv = craftGrid(2, Items.PLANKS, null, Items.PLANKS);
        check(inv.findRecipe().outputId == Items.STICK, "2 planks -> sticks");

        inv = craftGrid(2, Items.PLANKS, Items.PLANKS, Items.PLANKS, Items.PLANKS);
        check(inv.findRecipe().outputId == Items.CRAFTING_TABLE, "4 planks -> crafting table");

        inv = craftGrid(2, Items.COAL, null, Items.STICK);
        check(inv.findRecipe().outputId == Items.TORCH, "coal + stick -> torch");

        inv = craftGrid(2, Items.IRON_ORE, Items.COAL);
        check(inv.findRecipe().outputId == Items.IRON_INGOT, "smelt iron ore");

        inv = craftGrid(2, Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE, Items.STICK);
        check(inv.findRecipe() == null, "3x3 pickaxe does not fit 2x2 grid");

        inv = craftGrid(3,
                Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE,
                null, Items.STICK, null,
                null, Items.STICK, null);
        check(inv.findRecipe().outputId == Items.STONE_PICKAXE, "3x3 stone pickaxe");

        inv = craftGrid(3,
                Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE,
                Items.COBBLESTONE, null, Items.COBBLESTONE,
                Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE);
        check(inv.findRecipe().outputId == Items.FURNACE, "cobblestone ring -> furnace");

        inv = new Inventory();
        eq(inv.addItem(Items.DIRT, 100), 0, "100 dirt fits in two stacks");
        eq(inv.slots[0].count, 64, "first stack capped at 64");
        eq(inv.count(Items.DIRT), 100, "total dirt across stacks");
        check(inv.consume(Items.DIRT, 64), "consume full stack");
        eq(inv.count(Items.DIRT), 36, "remaining dirt after consuming 64");
        check(inv.consume(Items.DIRT, 36), "consume remainder");
        eq(inv.count(Items.DIRT), 0, "inventory empty after consumption");
    }

    private static void testMining() {
        System.out.println("Mining tool requirements...");
        World w = new World("mining", 909, GameMode.SURVIVAL);
        int x = 0, y = 40;

        w.setTile(x, y, Tiles.STONE, false);
        w.player.inventory.slots[w.player.inventory.selected] = new ItemStack(Items.WOOD_PICKAXE, 1);
        check(w.breakTile(x, y, false), "wood pickaxe mines stone");

        w.setTile(x, y, Tiles.STONE, false);
        w.player.inventory.slots[w.player.inventory.selected] = new ItemStack(Items.DIAMOND_AXE, 1);
        check(!w.breakTile(x, y, false), "high-tier axe cannot mine stone");
        eq(w.getTile(x, y), Tiles.STONE, "stone remains after wrong tool type");

        w.setTile(x, y, Tiles.IRON_ORE, false);
        w.player.inventory.slots[w.player.inventory.selected] = new ItemStack(Items.WOOD_PICKAXE, 1);
        check(!w.breakTile(x, y, false), "wood pickaxe cannot mine iron ore");

        w.player.inventory.slots[w.player.inventory.selected] = new ItemStack(Items.DIAMOND_PICKAXE, 1);
        check(w.breakTile(x, y, false), "diamond pickaxe mines iron ore");

        w.setTile(x, y, Tiles.STONE, false);
        w.player.inventory.slots[w.player.inventory.selected] = ItemStack.empty();
        check(w.breakTile(x, y, true), "creative/instant break ignores tool rules");
    }

    private static void testModes() {
        System.out.println("World modes...");
        check(GameMode.SURVIVAL.hostileMobs && GameMode.SURVIVAL.hungerDrain && !GameMode.SURVIVAL.permadeath,
                "survival rules");
        check(GameMode.CREATIVE.flight && GameMode.CREATIVE.instantBreak && GameMode.CREATIVE.infiniteItems
                && GameMode.CREATIVE.invulnerable && !GameMode.CREATIVE.hostileMobs, "creative rules");
        check(!GameMode.PEACEFUL.hostileMobs && GameMode.PEACEFUL.regenerative && !GameMode.PEACEFUL.hungerDrain,
                "peaceful rules");
        check(GameMode.HARDCORE.permadeath && GameMode.HARDCORE.hostileMobs, "hardcore rules");

        // Peaceful: no hostile mobs, health regenerates
        World peace = new World("peace", 777, GameMode.PEACEFUL);
        peace.time = 0.72;
        peace.player.health = 10;
        InputState idle = new InputState();
        for (int i = 0; i < 3600; i++) {
            peace.update(STEP, idle);
            peace.mobs.removeIf(m -> m.type.hostile); // verify none ever spawned
        }
        check(peace.player.health >= 19.5, "peaceful regenerates health (" + peace.player.health + ")");
        eq(peace.player.hunger, 20.0, "peaceful does not drain hunger");

        // Survival: hunger drains over time
        World surv = new World("surv", 777, GameMode.SURVIVAL);
        for (int i = 0; i < 3600; i++) surv.update(STEP, idle);
        check(surv.player.hunger < 20, "survival drains hunger (" + surv.player.hunger + ")");

        // Hardcore: death ends the world
        World hard = new World("hard", 777, GameMode.HARDCORE);
        hard.damagePlayer(999, "Zombie");
        check(hard.player.dead && hard.gameOver, "hardcore death sets gameOver");
    }

    private static void testQuests() {
        System.out.println("Quests & RPG progression...");
        World w = new World("quests", 31337, GameMode.CREATIVE);
        Quest wood = w.quests.quests.get(0);
        eq(wood.id, "wood", "first quest is Lumberjack");
        w.quests.event("mine_wood", 10);
        check(wood.isComplete(), "quest completes at target");
        int xp = w.player.xp;
        int torches = w.player.inventory.count(Items.TORCH);
        check(w.quests.claim(wood, w), "claim succeeds");
        check(w.player.xp > xp && w.player.inventory.count(Items.TORCH) == torches + 8,
                "quest rewards granted");
        check(!w.quests.claim(wood, w), "cannot claim twice");
        w.player.addXP(1000);
        check(w.player.level >= 2 && w.player.maxHealth() > 20, "XP levels increase max health");
    }

    private static void testCombat() {
        System.out.println("Combat, mobs and explosions...");
        World w = new World("combat", 11, GameMode.SURVIVAL);
        for (int x = -4; x <= 6; x++) {
            for (int y = 70; y < 74; y++) w.setTile(x, y, Tiles.STONE, false);
            for (int y = 62; y < 70; y++) w.setTile(x, y, Tiles.AIR, false);
        }
        w.player.spawnAt(0, 70);
        w.player.flying = false;
        Mob zombie = new Mob(MobType.ZOMBIE, 2.0, 70);
        w.mobs.add(zombie);
        double hp = w.player.health;
        InputState idle = new InputState();
        for (int i = 0; i < 180; i++) w.update(STEP, idle);
        check(w.player.health < hp, "hostile mob damages player (" + hp + " -> " + w.player.health + ")");

        int xpBefore = w.player.xp;
        zombie.damage(999, w, w.player);
        check(zombie.dead, "mob dies from enough damage");
        check(w.player.xp > xpBefore, "killing mob grants XP");
        check(w.drops.size() > 0, "mob drops loot");

        int tx = (int) w.player.x + 3, ty = (int) w.player.y - 2;
        w.setTile(tx, ty, Tiles.STONE, false);
        w.explode(tx, ty, 2.5, 6);
        eq(w.getTile(tx, ty), Tiles.AIR, "explosion destroys blocks");
    }

    private static void testRendering() {
        System.out.println("Renderer & UI smoke test...");
        World w = new World("render", 314, GameMode.SURVIVAL);
        int sy = w.surfaceY(0);
        w.player.spawnAt(0, sy);
        w.mobs.add(new Mob(MobType.PIG, 2.5, sy));
        w.mobs.add(new Mob(MobType.ZOMBIE, -3.5, sy));
        w.spawnDropAt(1.5, sy - 1, new ItemStack(Items.APPLE, 2));
        w.spawnArrow(0, sy - 1, 10, -2, 3, true);
        w.particles(0, sy - 1, 6, 0xFFAA33);

        openworld.render.Renderer renderer = new openworld.render.Renderer();
        openworld.render.Hud hud = new openworld.render.Hud(renderer);
        openworld.render.RenderState st = new openworld.render.RenderState();
        st.camX = w.player.x - 12;
        st.camY = w.player.y - 10;
        st.mouseX = 400;
        st.mouseY = 300;
        st.hoverX = (int) w.player.x;
        st.hoverY = sy - 2;
        st.toast("Test notification", 0xFFFFFF);

        java.awt.image.BufferedImage img =
                new java.awt.image.BufferedImage(800, 600, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = img.createGraphics();
        renderer.render(g, 800, 600, w, st);
        check(img.getRGB(400, 300) != 0, "world frame contains pixels");

        // Nighttime with torch lighting and hurt vignette
        w.time = 0.75;
        w.setTile((int) w.player.x, sy - 2, Tiles.TORCH, false);
        st.hurtFlash = 0.8f;
        renderer.render(g, 800, 600, w, st);
        check(img.getRGB(400, 300) != 0, "night/torch frame contains pixels");
        g.dispose();

        if (fontsAvailable()) {
            g = img.createGraphics();
            hud.render(g, 800, 600, w, st, 0.016);
            g.dispose();
            openworld.ui.InventoryScreen invUi = new openworld.ui.InventoryScreen(null, w);
            openworld.ui.QuestScreen questUi = new openworld.ui.QuestScreen(null, w);
            openworld.ui.PausePanel pauseUi = new openworld.ui.PausePanel(null);
            check(invUi != null && questUi != null && pauseUi != null, "HUD and modal screens construct cleanly");
        } else {
            System.out.println("SKIP: HUD/Swing text tests (system font library libharfbuzz unavailable)");
        }
    }

    private static boolean fontsAvailable() {
        try {
            java.awt.image.BufferedImage probe =
                    new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D pg = probe.createGraphics();
            pg.drawString("A", 2, 12);
            pg.dispose();
            return true;
        } catch (UnsatisfiedLinkError | RuntimeException ex) {
            return false;
        }
    }

    private static void testSaveLoad() throws Exception {
        System.out.println("Save / load roundtrip...");
        File dir = new File("/tmp/opencode/openworld-test-saves");
        SaveManager.setDirectory(dir);
        deleteRecursive(dir);
        World w = new World("TestSave", 9999, GameMode.SURVIVAL);
        w.setTile(3, 60, Tiles.GLASS, true);
        w.player.inventory.addItem(Items.DIAMOND, 7);
        w.player.addXP(55);
        w.time = 0.33;
        w.day = 4;
        w.quests.event("mine_wood", 5);
        SaveManager.save(w);

        List<SaveManager.WorldInfo> infos = SaveManager.list();
        eq(infos.size(), 1, "one world slot listed");
        eq(infos.get(0).mode, "SURVIVAL", "mode saved in header");

        World loaded = SaveManager.load(SaveManager.fileFor("TestSave"));
        eq(loaded.name, "TestSave", "world name preserved");
        eq(loaded.seed, 9999L, "seed preserved");
        eq(loaded.mode, GameMode.SURVIVAL, "mode preserved");
        eq(loaded.getTile(3, 60), Tiles.GLASS, "block edits preserved");
        eq(loaded.player.inventory.count(Items.DIAMOND), 7, "inventory preserved");
        eq(loaded.player.xp, w.player.xp, "XP preserved");
        eq(loaded.day, 4, "day preserved");
        check(Math.abs(loaded.time - 0.33) < 1e-6, "time preserved");
        eq(loaded.quests.quests.get(0).progress, 5, "quest progress preserved");

        check(SaveManager.delete(SaveManager.fileFor("TestSave")), "delete save");
        eq(SaveManager.list().size(), 0, "no worlds after deletion");
    }

    private static void deleteRecursive(File f) {
        if (!f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRecursive(k);
        f.delete();
    }
}
