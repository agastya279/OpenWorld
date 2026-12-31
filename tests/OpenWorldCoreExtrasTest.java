package openworld.test;

import openworld.audio.SoundEngine;
import openworld.core.Chunk;
import openworld.core.GameMode;
import openworld.core.InputState;
import openworld.core.Inventory;
import openworld.core.ItemStack;
import openworld.core.Items;
import openworld.core.Quest;
import openworld.core.Recipes;
import openworld.core.SaveManager;
import openworld.core.Settings;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.world.Biome;
import openworld.world.WorldGenerator;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.zip.GZIPOutputStream;
import java.io.ObjectOutputStream;

/**
 * Regression tests for non-collision quality fixes: top-down invariants, distance-gated ores,
 * crafting-grid shrinking, armor slot matching, recipe station rules, save safety,
 * settings volume clamping, quest reward overflow and async audio submission.
 *
 * Run via ./test.sh or directly: java -cp build:build-test openworld.test.OpenWorldCoreExtrasTest
 */
public final class OpenWorldCoreExtrasTest {
    private static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("OpenWorld! Core Extras Regression Suite");
        System.out.println("---------------------------------------");
        testTopDownMovementAndTiles();
        testOreDistanceProgressionAndBiomes();
        testCraftGridShrinkConservation();
        testArmorSlotMatching();
        testRecipeStationRules();
        testSettingsAndAsyncAudio();
        testQuestExplorationAndOverflow();
        testSaveManagerSafety();
        System.out.printf("%nCore Extras Results: %d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    private static void check(boolean cond, String message) {
        if (cond) passed++;
        else { failed++; System.out.println("  FAIL: " + message); }
    }

    private static void testTopDownMovementAndTiles() {
        System.out.println("[Top-down movement & world layout]");
        eqInt(32, Chunk.SIZE, "square 32x32 chunks");
        check(Tiles.isGround(Tiles.GRASS), "grass is walkable ground");
        check(!Tiles.isGround(Tiles.WOOD), "tree trunk blocks movement (not ground)");
        check(Tiles.isSolid(Tiles.WOOD), "tree trunk is a solid obstacle");

        World w = new World("topdown-move", 99L, GameMode.CREATIVE);
        for (int y = -6; y <= 6; y++) {
            for (int x = -6; x <= 6; x++) w.setTile(x, y, Tiles.GRASS, false);
        }
        w.player.spawnAt(0, 0);
        w.player.flying = false;
        double startX = w.player.x, startY = w.player.y;
        InputState in = new InputState();
        in.right = true;
        for (int i = 0; i < 120; i++) w.player.update(1.0 / 60.0, w, in);
        check(w.player.x - startX > 5.0, "holding right moves player east across top-down plane");
        check(Math.abs(w.player.y - startY) < 1e-6, "no gravity pulls player down y-axis");
    }

    private static void testOreDistanceProgressionAndBiomes() {
        System.out.println("[Biomes & distance-gated ores]");
        WorldGenerator gen = new WorldGenerator(2027L);
        Biome[] values = Biome.values();
        eqInt(7, values.length, "seven overworld biomes");

        boolean okDist = true;
        boolean sawCoal = false, sawIron = false;
        for (int cx = -2; cx <= 2; cx++) {
            for (int cy = -2; cy <= 2; cy++) {
                Chunk ch = gen.generate(cx, cy);
                for (int ly = 0; ly < Chunk.SIZE; ly++) {
                    for (int lx = 0; lx < Chunk.SIZE; lx++) {
                        int t = ch.tiles[ly * Chunk.SIZE + lx];
                        int wx = cx * Chunk.SIZE + lx;
                        int wy = cy * Chunk.SIZE + ly;
                        double dist = Math.hypot(wx, wy);
                        if (t == Tiles.DIAMOND_ORE && dist <= 74) okDist = false;
                        if (t == Tiles.GOLD_ORE && dist <= 42) okDist = false;
                        if (t == Tiles.IRON_ORE && dist <= 12) okDist = false;
                        if (t == Tiles.COAL_ORE) {
                            sawCoal = true;
                            if (dist < 0) okDist = false;
                        }
                        if (t == Tiles.IRON_ORE && dist > 12) sawIron = true;
                    }
                }
            }
        }
        check(okDist, "ores respect radial distance thresholds (iron>12, gold>42, diamond>74)");
        check(sawCoal, "coal spawns near the origin");
        check(sawIron, "iron spawns in outer ring (>12 tiles)");
    }

    private static void testCraftGridShrinkConservation() {
        System.out.println("[Crafting grid shrink conservation]");
        int[] items = {Items.WOOD_LOG, Items.PLANKS, Items.STICK, Items.COBBLESTONE, Items.SAND,
                Items.COAL, Items.APPLE, Items.TORCH, Items.BREAD};
        Inventory inv = new Inventory();
        inv.setCraftingTableNearby(true);
        eqInt(3, inv.craftSize, "table nearby gives 3x3 grid");
        for (int i = 0; i < 9; i++) inv.craft[i] = new ItemStack(items[i], 1);

        inv.setCraftingTableNearby(false);
        eqInt(2, inv.craftSize, "leaving table shrinks to 2x2 grid");
        for (int i = 4; i < 9; i++) {
            check(inv.craft[i].isEmpty(), "visible 2x2 slots spill over cleanly (slot " + i + " not stranded)");
        }
        int total = 0;
        for (ItemStack s : inv.slots) if (!s.isEmpty()) total += s.count;
        for (ItemStack s : inv.craft) if (!s.isEmpty()) total += s.count;
        eqInt(9, total, "no ingredients lost when shrinking 3x3 -> 2x2");

        // Full backpack overflow case: overflow must be parked, never destroyed.
        Inventory full = new Inventory();
        for (int i = 0; i < Inventory.MAIN_SIZE; i++) full.slots[i] = new ItemStack(Items.DIRT, 64);
        full.setCraftingTableNearby(true);
        for (int i = 0; i < 9; i++) full.craft[i] = new ItemStack(items[i], 1);
        full.setCraftingTableNearby(false);
        int totalAfter = 0;
        for (ItemStack s : full.slots) totalAfter += s.isEmpty() ? 0 : s.count;
        for (ItemStack s : full.craft) totalAfter += s.isEmpty() ? 0 : s.count;
        eqInt(36 * 64 + 9, totalAfter, "overflow items survive even with a full backpack");
    }

    private static void testArmorSlotMatching() {
        System.out.println("[Armor slot validation]");
        check(Inventory.fitsArmorSlot(new ItemStack(Items.IRON_HELM, 1), 0), "iron helmet fits slot 0");
        check(Inventory.fitsArmorSlot(new ItemStack(Items.IRON_CHEST, 1), 1), "iron chestplate fits slot 1");
        check(Inventory.fitsArmorSlot(new ItemStack(Items.IRON_LEGS, 1), 2), "iron leggings fit slot 2");
        check(Inventory.fitsArmorSlot(new ItemStack(Items.IRON_BOOTS, 1), 3), "iron boots fit slot 3");
        check(!Inventory.fitsArmorSlot(new ItemStack(Items.IRON_HELM, 1), 1), "helmet rejected in chest slot");
        check(!Inventory.fitsArmorSlot(new ItemStack(Items.IRON_SWORD, 1), 0), "sword rejected in armor slot");
        check(!Inventory.fitsArmorSlot(ItemStack.empty(), 0), "empty stack rejected");
    }

    private static void testRecipeStationRules() {
        System.out.println("[Recipe station & size rules]");
        boolean smeltFound = false, threeByThreeFound = false, twoByTwoOk = true;
        for (openworld.core.Recipe r : Recipes.ALL) {
            if (r.requiresFurnace) smeltFound = true;
            if (Recipes.needsCraftingTable(r)) {
                threeByThreeFound = true;
                if (r.requiresFurnace) twoByTwoOk = false;
            }
        }
        check(smeltFound, "furnace smelting recipes exist and carry requiresFurnace flag");
        check(threeByThreeFound, "3x3 recipes correctly detected as needing crafting table");
        check(!Recipes.needsCraftingTable(Recipes.ALL.get(0)), "planks recipe fits in 2x2 grid");
        Inventory inv = new Inventory();
        check(inv.canFit(Items.WOOD_LOG, 36), "empty backpack fits 36 logs");
        check(!inv.canFit(Items.WOOD_LOG, 36 * 64 + 1), "backpack cannot hold more than its stack capacity");
    }

    private static void testSettingsAndAsyncAudio() {
        System.out.println("[Settings volume & async sound]");
        eqInt(0, Settings.clampVolume(-10), "negative volume clamped to 0");
        eqInt(100, Settings.clampVolume(150), "volume over 100 clamped to 100");
        eqInt(42, Settings.clampVolume(42), "in-range volume preserved");

        boolean oldSound = Settings.sound;
        int oldVol = Settings.volume;
        try {
            Settings.sound = true;
            Settings.volume = 80;
            String[] types = {"mine", "place", "pickup", "hurt", "hit", "kill", "levelup",
                    "eat", "explode", "bow", "craft", "death", "click", "nonexistent"};
            long t0 = System.nanoTime();
            for (int round = 0; round < 5; round++) {
                for (String t : types) SoundEngine.play(t);
            }
            long ms = (System.nanoTime() - t0) / 1_000_000L;
            check(ms < 2000, "70 play() submissions return without blocking caller (took " + ms + " ms)");
        } finally {
            Settings.sound = oldSound;
            Settings.volume = oldVol;
        }
    }

    private static void testQuestExplorationAndOverflow() {
        System.out.println("[Quests: exploration & full-backpack rewards]");
        World w = new World("quests-extras", 555L, GameMode.CREATIVE);
        eqInt(8, w.quests.quests.size(), "eight quests in adventurer journal");

        Quest explore = null;
        for (Quest q : w.quests.quests) if (q.id.equals("deep")) explore = q;
        check(explore != null, "pathfinder quest present");
        if (explore != null) {
            check("explore".equals(explore.metric), "pathfinder tracks radial exploration, not depth");
            check(!explore.description.toLowerCase().contains("descend"), "quest text has no side-view wording");
            w.player.x = 60.0;
            w.player.y = 0.0;
            w.quests.update(w);
            check(explore.isComplete(), "travelling 60 tiles from origin completes 45-tile exploration goal");
        }

        // Lumberjack reward overflow goes to ground drops when backpack is full.
        Quest wood = w.quests.quests.get(0);
        for (int i = 0; i < Inventory.MAIN_SIZE; i++) {
            w.player.inventory.slots[i] = new ItemStack(Items.DIRT, 64);
        }
        w.quests.event("mine_wood", 10);
        check(wood.isComplete(), "lumberjack completes after mining 10 wood");
        check(w.quests.claim(wood, w), "claim succeeds");
        check(!w.drops.isEmpty(), "overflow reward dropped at player's feet instead of vanishing");
        check(!w.quests.claim(wood, w), "quest cannot be claimed twice");
    }

    private static void testSaveManagerSafety() {
        System.out.println("[SaveManager safety & round-trip]");
        File origDir = SaveManager.directory();
        Path tmp = null;
        try {
            Files.createDirectories(Path.of("/tmp/opencode"));
            tmp = Files.createTempDirectory(Path.of("/tmp/opencode"), "ow-extras-test-");
            SaveManager.setDirectory(tmp.toFile());

            eq("World", SaveManager.safeName("!!!"), "punctuation-only name falls back to World");
            eq("CON_world", SaveManager.safeName("CON"), "Windows reserved name CON is made safe");
            eq("My World", SaveManager.safeName("My  World!"), "spaces normalized and punctuation stripped");
            check(!SaveManager.safeName("trailing...").endsWith("."), "trailing dots stripped for Windows");

            World w = new World("Extras Save", 424242L, GameMode.SURVIVAL);
            w.player.inventory.addItem(Items.WOOD_LOG, 12);
            w.setTile(2, 2, Tiles.PLANKS, true);
            SaveManager.save(w);
            File saveFile = SaveManager.fileFor("Extras Save");
            check(saveFile.isFile(), "save file written");
            check(!new File(saveFile.getParent(), saveFile.getName() + ".tmp").exists(), "temp file cleaned up after atomic move");

            World loaded = SaveManager.load(saveFile);
            eq("Extras Save", loaded.name, "loaded world name matches");
            check(loaded.seed == 424242L, "loaded seed matches");
            eqInt(12, loaded.player.inventory.count(Items.WOOD_LOG), "loaded inventory stack preserved");
            eqInt(Tiles.PLANKS, loaded.getTile(2, 2), "loaded tile edit preserved");

            File garbage = new File(tmp.toFile(), "corrupt.ow");
            try (FileOutputStream out = new FileOutputStream(garbage)) {
                out.write(new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
            }
            check(throwsIO(() -> SaveManager.load(garbage)), "corrupt save rejected with IOException");

            File foreign = new File(tmp.toFile(), "foreign.ow");
            try (ObjectOutputStream out = new ObjectOutputStream(
                    new GZIPOutputStream(new FileOutputStream(foreign)))) {
                out.writeObject("not a world header");
            }
            check(throwsIO(() -> SaveManager.load(foreign)), "foreign payload rejected with IOException");

            check(SaveManager.delete(garbage) && !garbage.exists(), "delete removes save file");
        } catch (Exception e) {
            failed++;
            System.out.println("  FAIL: unexpected exception in SaveManager tests: " + e);
            e.printStackTrace(System.out);
        } finally {
            SaveManager.setDirectory(origDir);
            if (tmp != null) {
                try (java.util.stream.Stream<Path> walk = Files.walk(tmp)) {
                    walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                        try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                    });
                } catch (IOException ignored) {}
            }
        }
    }

    private interface IOAction { void run() throws Exception; }

    private static boolean throwsIO(IOAction action) {
        try {
            action.run();
            return false;
        } catch (IOException e) {
            return e.getMessage() != null && !e.getMessage().isEmpty();
        } catch (Exception other) {
            return false;
        }
    }

    private static void eq(Object actual, Object expected, String msg) {
        boolean ok = actual == null ? expected == null : actual.equals(expected);
        if (ok) passed++;
        else { failed++; System.out.println("  FAIL: " + msg + " (expected " + expected + ", got " + actual + ")"); }
    }

    private static void eqInt(int actual, int expected, String msg) {
        if (actual == expected) passed++;
        else { failed++; System.out.println("  FAIL: " + msg + " (expected " + expected + ", got " + actual + ")"); }
    }

    private OpenWorldCoreExtrasTest() {}
}
