package openworld.core;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Registry of every item in OpenWorld!. */
public final class Items {
    public static final int WOOD_LOG = 1, PLANKS = 2, STICK = 3, COAL = 4;
    public static final int IRON_ORE = 5, IRON_INGOT = 6, GOLD_ORE = 7, GOLD_INGOT = 8, DIAMOND = 9;
    public static final int WOOD_PICKAXE = 10, STONE_PICKAXE = 11, IRON_PICKAXE = 12, DIAMOND_PICKAXE = 13;
    public static final int WOOD_AXE = 14, STONE_AXE = 15, IRON_AXE = 16, DIAMOND_AXE = 17;
    public static final int WOOD_SWORD = 18, STONE_SWORD = 19, IRON_SWORD = 20, DIAMOND_SWORD = 21;
    public static final int TORCH = 22, CRAFTING_TABLE = 23, FURNACE = 24, GLASS = 25, BRICK = 26;
    public static final int OBSIDIAN = 27, DIRT = 28, SAND = 29, STONE = 30, COBBLESTONE = 31;
    public static final int SANDSTONE = 32, GRAVEL = 33, CLAY = 34, SNOW_BLOCK = 35, CACTUS = 36;
    public static final int APPLE = 37, BREAD = 38, RAW_PORK = 39, COOKED_PORK = 40;
    public static final int RAW_BEEF = 41, COOKED_BEEF = 42, WOOL = 43, LEATHER = 44;
    public static final int WHEAT = 45, BONE = 46, SLIME_BALL = 47, ARROW = 48, BOW = 49;
    public static final int LEATHER_HELM = 50, LEATHER_CHEST = 51, LEATHER_LEGS = 52, LEATHER_BOOTS = 53;
    public static final int IRON_HELM = 54, IRON_CHEST = 55, IRON_LEGS = 56, IRON_BOOTS = 57;
    public static final int DIAMOND_HELM = 58, DIAMOND_CHEST = 59, DIAMOND_LEGS = 60, DIAMOND_BOOTS = 61;
    public static final int GOLDEN_APPLE = 62, COAL_BLOCK = 63, IRON_BLOCK = 64, DIAMOND_BLOCK = 65;
    public static final int COOKED_CHICKEN = 66, RAW_CHICKEN = 67, FEATHER = 68;
    public static final int CHEST = 69;

    private static final Map<Integer, Item> REGISTRY = new HashMap<>();
    static {
        block(WOOD_LOG, "Oak Log", Tiles.WOOD, "wood", 0x7A5631, 0x997146);
        block(PLANKS, "Oak Planks", Tiles.PLANKS, "planks", 0xB88B52, 0x9C713F);
        block(DIRT, "Dirt", Tiles.DIRT, "dirt", 0x8A5A34, 0x744A2A);
        block(SAND, "Sand", Tiles.SAND, "sand", 0xE2D096, 0xD2BE83);
        block(STONE, "Stone", Tiles.STONE, "stone", 0x83878C, 0x72767B);
        block(COBBLESTONE, "Cobblestone", Tiles.COBBLESTONE, "cobble", 0x787C81, 0x5F6368);
        block(SANDSTONE, "Sandstone", Tiles.SANDSTONE, "sandstone", 0xDEC98F, 0xCCB57B);
        block(GRAVEL, "Gravel", Tiles.GRAVEL, "gravel", 0x8D8983, 0x6F6B66);
        block(CLAY, "Clay", Tiles.CLAY, "clay", 0xA5ADB8, 0x8D96A3);
        block(SNOW_BLOCK, "Snow Block", Tiles.SNOW_BLOCK, "snow", 0xF2F6FA, 0xE3EBF3);
        block(CACTUS, "Cactus", Tiles.CACTUS, "cactus", 0x3F9B48, 0x2D7835);
        block(GLASS, "Glass", Tiles.GLASS, "glass", 0xBFE6F2, 0x9FCADB);
        block(BRICK, "Bricks", Tiles.BRICK, "brick", 0xA65242, 0xC9B9A7);
        block(OBSIDIAN, "Obsidian", Tiles.OBSIDIAN, "obsidian", 0x2A223B, 0x4A3268);
        block(COAL_BLOCK, "Coal Block", -1, "stone", 0x292B2F, 0x1B1D20);
        block(IRON_BLOCK, "Iron Block", -1, "ingot", 0xD6D9DE, 0xA2A7AF);
        block(DIAMOND_BLOCK, "Diamond Block", -1, "gem", 0x4CE6E0, 0x25B8C4);
        reg(new Item(STICK, "Stick", 64, null, 0, 0, -1, 0, -1, null, 0, "stick", 0x9C713F, 0x7B562C));
        reg(new Item(COAL, "Coal", 64, null, 0, 0, -1, 0, -1, null, 0, "gem", 0x292B2F, 0x45484E));
        reg(new Item(IRON_ORE, "Raw Iron", 64, null, 0, 0, -1, 0, -1, null, 0, "chunk", 0xC69A76, 0x9B7556));
        reg(new Item(IRON_INGOT, "Iron Ingot", 64, null, 0, 0, -1, 0, -1, null, 0, "ingot", 0xD6D9DE, 0xA2A7AF));
        reg(new Item(GOLD_ORE, "Raw Gold", 64, null, 0, 0, -1, 0, -1, null, 0, "chunk", 0xF5CD45, 0xC9A128));
        reg(new Item(GOLD_INGOT, "Gold Ingot", 64, null, 0, 0, -1, 0, -1, null, 0, "ingot", 0xFFD94D, 0xD6A927));
        reg(new Item(DIAMOND, "Diamond", 64, null, 0, 0, -1, 0, -1, null, 0, "gem", 0x4CE6E0, 0x25B8C4));
        reg(new Item(ARROW, "Arrow", 64, null, 0, 0, -1, 0, -1, null, 0, "arrow", 0xB9A383, 0x6F7780));
        reg(new Item(FEATHER, "Feather", 64, null, 0, 0, -1, 0, -1, null, 0, "feather", 0xF2F2F2, 0xC8C8C8));
        reg(new Item(BONE, "Bone", 64, null, 0, 0, -1, 0, -1, null, 0, "bone", 0xEFE9D6, 0xCBC2AB));
        reg(new Item(SLIME_BALL, "Slime Ball", 64, null, 0, 0, -1, 0, -1, null, 0, "gem", 0x74D65C, 0x4FA63C));
        reg(new Item(WHEAT, "Wheat", 64, null, 0, 0, -1, 0, -1, null, 0, "wheat", 0xE6C65C, 0xC4A03A));
        reg(new Item(WOOL, "Wool", 64, null, 0, 0, -1, 0, -1, null, 0, "wool", 0xF0EFE8, 0xD4D2C7));
        reg(new Item(LEATHER, "Leather", 64, null, 0, 0, -1, 0, -1, null, 0, "leather", 0xA96B3D, 0x80502C));
        reg(new Item(TORCH, "Torch", 64, null, 0, 0, -1, 0, Tiles.TORCH, null, 0, "torch", 0xFFD152, 0x9B6B36));
        reg(new Item(CRAFTING_TABLE, "Crafting Table", 64, null, 0, 0, -1, 0, Tiles.CRAFTING_TABLE, null, 0,
                "table", 0xB7884E, 0x6E4C2A));
        reg(new Item(FURNACE, "Furnace", 64, "pickaxe", 1, 0, -1, 0, Tiles.FURNACE, null, 0,
                "furnace", 0x777B80, 0x3C3E42));
        block(CHEST, "Treasure Chest", Tiles.CHEST, "chest", 0x9A6636, 0xE8C14A);
        tool(WOOD_PICKAXE, "Wooden Pickaxe", "pickaxe", 1, 2, 60, 0xB88B52);
        tool(STONE_PICKAXE, "Stone Pickaxe", "pickaxe", 2, 3, 132, 0x888C91);
        tool(IRON_PICKAXE, "Iron Pickaxe", "pickaxe", 3, 4, 251, 0xD6D9DE);
        tool(DIAMOND_PICKAXE, "Diamond Pickaxe", "pickaxe", 4, 5, 1562, 0x4CE6E0);
        tool(WOOD_AXE, "Wooden Axe", "axe", 1, 3, 60, 0xB88B52);
        tool(STONE_AXE, "Stone Axe", "axe", 2, 4, 132, 0x888C91);
        tool(IRON_AXE, "Iron Axe", "axe", 3, 5, 251, 0xD6D9DE);
        tool(DIAMOND_AXE, "Diamond Axe", "axe", 4, 6, 1562, 0x4CE6E0);
        reg(new Item(WOOD_SWORD, "Wooden Sword", 1, "sword", 1, 4, 60, 0, -1, null, 0, "sword", 0xB88B52, 0xCFA567));
        reg(new Item(STONE_SWORD, "Stone Sword", 1, "sword", 2, 5, 132, 0, -1, null, 0, "sword", 0x888C91, 0xA9ADB2));
        reg(new Item(IRON_SWORD, "Iron Sword", 1, "sword", 3, 6, 251, 0, -1, null, 0, "sword", 0xD6D9DE, 0xF0F2F5));
        reg(new Item(DIAMOND_SWORD, "Diamond Sword", 1, "sword", 4, 8, 1562, 0, -1, null, 0, "sword", 0x4CE6E0, 0x9BF5F0));
        reg(new Item(BOW, "Bow", 1, "bow", 2, 2, 384, 0, -1, null, 0, "bow", 0x9C713F, 0xE8E8E8));
        food(APPLE, "Apple", 4, 0xE84D4D, 0x3E9A3E);
        food(GOLDEN_APPLE, "Golden Apple", 10, 0xFFD94D, 0xE89B27);
        food(BREAD, "Bread", 5, 0xD9A657, 0xA97735);
        food(RAW_PORK, "Raw Porkchop", 3, 0xE89595, 0xC46B6B);
        food(COOKED_PORK, "Cooked Porkchop", 8, 0xAC6A3B, 0x7E4724);
        food(RAW_BEEF, "Raw Beef", 3, 0xC94D4D, 0x993434);
        food(COOKED_BEEF, "Steak", 8, 0x8A4B2C, 0x5E301A);
        food(RAW_CHICKEN, "Raw Chicken", 2, 0xEBC5A5, 0xC69C7D);
        food(COOKED_CHICKEN, "Cooked Chicken", 6, 0xC58A4B, 0x8E5F2D);
        armor(LEATHER_HELM, "Leather Cap", "helmet", 1, 0xA96B3D);
        armor(LEATHER_CHEST, "Leather Tunic", "chest", 3, 0xA96B3D);
        armor(LEATHER_LEGS, "Leather Pants", "legs", 2, 0xA96B3D);
        armor(LEATHER_BOOTS, "Leather Boots", "boots", 1, 0xA96B3D);
        armor(IRON_HELM, "Iron Helmet", "helmet", 2, 0xD6D9DE);
        armor(IRON_CHEST, "Iron Chestplate", "chest", 6, 0xD6D9DE);
        armor(IRON_LEGS, "Iron Leggings", "legs", 5, 0xD6D9DE);
        armor(IRON_BOOTS, "Iron Boots", "boots", 2, 0xD6D9DE);
        armor(DIAMOND_HELM, "Diamond Helmet", "helmet", 3, 0x4CE6E0);
        armor(DIAMOND_CHEST, "Diamond Chestplate", "chest", 8, 0x4CE6E0);
        armor(DIAMOND_LEGS, "Diamond Leggings", "legs", 6, 0x4CE6E0);
        armor(DIAMOND_BOOTS, "Diamond Boots", "boots", 3, 0x4CE6E0);
    }

    private static void reg(Item i) { REGISTRY.put(i.id, i); }

    private static void block(int id, String name, int tile, String icon, int c1, int c2) {
        reg(new Item(id, name, 64, null, 0, 0, -1, 0, tile, null, 0, icon, c1, c2));
    }

    private static void tool(int id, String name, String type, int tier, int damage, int durability, int color) {
        reg(new Item(id, name, 1, type, tier, damage, durability, 0, -1, null, 0, type, color, darken(color, 0.72)));
    }

    private static void food(int id, String name, int hunger, int c1, int c2) {
        reg(new Item(id, name, 64, null, 0, 0, -1, hunger, -1, null, 0, "food", c1, c2));
    }

    private static void armor(int id, String name, String slot, int defense, int color) {
        reg(new Item(id, name, 1, null, 0, 0, 120 + defense * 30, 0, -1, slot, defense, "armor", color, darken(color, 0.7)));
    }

    private static int darken(int rgb, double factor) {
        int r = (int) (((rgb >> 16) & 0xFF) * factor);
        int g = (int) (((rgb >> 8) & 0xFF) * factor);
        int b = (int) ((rgb & 0xFF) * factor);
        return (r << 16) | (g << 8) | b;
    }

    public static Item get(int id) { return REGISTRY.get(id); }
    public static int count() { return REGISTRY.size(); }
    public static Map<Integer, Item> all() { return Collections.unmodifiableMap(REGISTRY); }
}
