package openworld.core;

import java.util.HashMap;
import java.util.Map;

/** Registry of every block type in OpenWorld!. */
public final class Tiles {
    public static final int AIR = 0;
    public static final int GRASS = 1;
    public static final int DIRT = 2;
    public static final int STONE = 3;
    public static final int SAND = 4;
    public static final int SNOW = 5;
    public static final int WATER = 6;
    public static final int LAVA = 7;
    public static final int WOOD = 8;
    public static final int LEAVES = 9;
    public static final int COAL_ORE = 10;
    public static final int IRON_ORE = 11;
    public static final int GOLD_ORE = 12;
    public static final int DIAMOND_ORE = 13;
    public static final int BEDROCK = 14;
    public static final int COBBLESTONE = 15;
    public static final int PLANKS = 16;
    public static final int TORCH = 17;
    public static final int CRAFTING_TABLE = 18;
    public static final int FURNACE = 19;
    public static final int GLASS = 20;
    public static final int BRICK = 21;
    public static final int GRAVEL = 22;
    public static final int CACTUS = 23;
    public static final int FLOWER = 24;
    public static final int TALL_GRASS = 25;
    public static final int ICE = 26;
    public static final int SNOW_BLOCK = 27;
    public static final int CLAY = 28;
    public static final int MOSS_STONE = 29;
    public static final int OBSIDIAN = 30;
    public static final int SANDSTONE = 31;
    public static final int CHEST = 32;

    private static final Map<Integer, Tile> REGISTRY = new HashMap<>();
    /** Obstacles that block movement in the top-down overworld. Ground tiles are walkable. */
    private static final boolean[] OBSTACLE = new boolean[64];
    static {
        for (int id : new int[]{WOOD, LEAVES, COAL_ORE, IRON_ORE, GOLD_ORE, DIAMOND_ORE,
                BEDROCK, CRAFTING_TABLE, FURNACE, GLASS, OBSIDIAN, CACTUS, CHEST}) {
            OBSTACLE[id] = true;
        }
        reg(new Tile(AIR, "Air", false, false, true, 0, 0, null, 0, 0, 0, "air", 0));
        reg(new Tile(GRASS, "Grass Block", true, false, false, 0.6f, 0, "shovel", Items.DIRT, 1, 0,
                "grass", 0x6BA746, 0x7DBC4E, 0x8A5A34, 0x6F4729));
        reg(new Tile(DIRT, "Dirt", true, false, false, 0.5f, 0, "shovel", Items.DIRT, 1, 0,
                "dirt", 0x8A5A34, 0x744A2A, 0x9A6740));
        reg(new Tile(STONE, "Stone", true, false, false, 1.5f, 1, "pickaxe", Items.COBBLESTONE, 1, 0,
                "stone", 0x83878C, 0x72767B, 0x95999E));
        reg(new Tile(SAND, "Sand", true, false, false, 0.5f, 0, "shovel", Items.SAND, 1, 0,
                "sand", 0xE2D096, 0xD2BE83, 0xEEDDA8));
        reg(new Tile(SNOW, "Snowy Grass", true, false, false, 0.6f, 0, "shovel", Items.DIRT, 1, 0,
                "snowgrass", 0xF2F6FA, 0xE2EAF2, 0x8A5A34));
        reg(new Tile(WATER, "Water", false, true, true, 0, 0, null, 0, 0, 0,
                "water", 0x3878C8, 0x2E6BB8, 0x4C8CD8));
        reg(new Tile(LAVA, "Lava", false, true, true, 0, 0, null, 0, 0, 14,
                "lava", 0xF2641E, 0xFF9B2F, 0xD94112));
        reg(new Tile(WOOD, "Oak Log", true, false, false, 1.2f, 0, "axe", Items.WOOD_LOG, 1, 0,
                "wood", 0x7A5631, 0x5E4023, 0x997146));
        reg(new Tile(LEAVES, "Oak Leaves", true, false, true, 0.3f, 0, null, Items.APPLE, 1, 0,
                "leaves", 0x3D8A38, 0x2E6F2C, 0x57A448, 0x347A32));
        reg(new Tile(COAL_ORE, "Coal Ore", true, false, false, 2.0f, 1, "pickaxe", Items.COAL, 1, 0,
                "ore", 0x83878C, 0x2A2A2E, 0x72767B));
        reg(new Tile(IRON_ORE, "Iron Ore", true, false, false, 2.5f, 2, "pickaxe", Items.IRON_ORE, 1, 0,
                "ore", 0x83878C, 0xC69A76, 0x72767B));
        reg(new Tile(GOLD_ORE, "Gold Ore", true, false, false, 3.0f, 3, "pickaxe", Items.GOLD_ORE, 1, 0,
                "ore", 0x83878C, 0xF5CD45, 0x72767B));
        reg(new Tile(DIAMOND_ORE, "Diamond Ore", true, false, false, 3.5f, 3, "pickaxe", Items.DIAMOND, 1, 0,
                "ore", 0x83878C, 0x4CE6E0, 0x72767B));
        reg(new Tile(BEDROCK, "Bedrock", true, false, false, -1, 99, null, 0, 0, 0,
                "stone", 0x303236, 0x222427, 0x404348));
        reg(new Tile(COBBLESTONE, "Cobblestone", true, false, false, 1.8f, 1, "pickaxe", Items.COBBLESTONE, 1, 0,
                "cobble", 0x787C81, 0x5F6368, 0x92969B));
        reg(new Tile(PLANKS, "Oak Planks", true, false, false, 1.0f, 0, "axe", Items.PLANKS, 1, 0,
                "planks", 0xB88B52, 0x9C713F, 0xCBA065));
        reg(new Tile(TORCH, "Torch", false, false, true, 0.1f, 0, null, Items.TORCH, 1, 14,
                "torch", 0xFFD152, 0x9B6B36, 0xFFF0A8));
        reg(new Tile(CRAFTING_TABLE, "Crafting Table", true, false, false, 1.2f, 0, "axe", Items.CRAFTING_TABLE, 1, 0,
                "table", 0xB7884E, 0x6E4C2A, 0xD7AE72));
        reg(new Tile(FURNACE, "Furnace", true, false, false, 2.0f, 1, "pickaxe", Items.FURNACE, 1, 0,
                "furnace", 0x777B80, 0x3C3E42, 0x9A9EA3));
        reg(new Tile(GLASS, "Glass", true, false, true, 0.4f, 0, null, Items.GLASS, 1, 0,
                "glass", 0xBFE6F2, 0xE8F8FF, 0x9FCADB));
        reg(new Tile(BRICK, "Bricks", true, false, false, 1.8f, 1, "pickaxe", Items.BRICK, 1, 0,
                "brick", 0xA65242, 0xC9B9A7, 0x8E4436));
        reg(new Tile(GRAVEL, "Gravel", true, false, false, 0.6f, 0, "shovel", Items.GRAVEL, 1, 0,
                "gravel", 0x8D8983, 0x6F6B66, 0xA8A39C));
        reg(new Tile(CACTUS, "Cactus", true, false, true, 0.5f, 0, null, Items.CACTUS, 1, 0,
                "cactus", 0x3F9B48, 0x2D7835, 0x57B55D));
        reg(new Tile(FLOWER, "Wildflower", false, false, true, 0.05f, 0, null, 0, 0, 0,
                "flower", 0xE84D6A, 0x3E9A3E, 0xFFD65C));
        reg(new Tile(TALL_GRASS, "Tall Grass", false, false, true, 0.05f, 0, null, 0, 0, 0,
                "tallgrass", 0x5CA340, 0x477D31, 0x76BA55));
        reg(new Tile(ICE, "Ice", true, false, true, 0.5f, 0, "pickaxe", 0, 0, 0,
                "ice", 0xA9D8F5, 0xCDE9FA, 0x8FC2E8));
        reg(new Tile(SNOW_BLOCK, "Snow Block", true, false, false, 0.4f, 0, "shovel", Items.SNOW_BLOCK, 1, 0,
                "snow", 0xF2F6FA, 0xE3EBF3, 0xFFFFFF));
        reg(new Tile(CLAY, "Clay", true, false, false, 0.6f, 0, "shovel", Items.CLAY, 1, 0,
                "clay", 0xA5ADB8, 0x8D96A3, 0xB9C1CC));
        reg(new Tile(MOSS_STONE, "Mossy Stone", true, false, false, 1.5f, 1, "pickaxe", Items.COBBLESTONE, 1, 0,
                "moss", 0x83878C, 0x4F8A42, 0x72767B));
        reg(new Tile(OBSIDIAN, "Obsidian", true, false, false, 8.0f, 4, "pickaxe", Items.OBSIDIAN, 1, 0,
                "obsidian", 0x2A223B, 0x1C162A, 0x4A3268));
        reg(new Tile(SANDSTONE, "Sandstone", true, false, false, 1.0f, 1, "pickaxe", Items.SANDSTONE, 1, 0,
                "sandstone", 0xDEC98F, 0xCCB57B, 0xEBD9A6));
        reg(new Tile(CHEST, "Treasure Chest", true, false, false, 0.8f, 0, "axe", Items.CHEST, 1, 0,
                "chest", 0x9A6636, 0xE8C14A, 0x6B4322));
    }

    private static void reg(Tile t) { REGISTRY.put(t.id, t); }

    public static Tile get(int id) {
        Tile t = REGISTRY.get(id);
        return t != null ? t : REGISTRY.get(AIR);
    }

    public static int count() { return REGISTRY.size(); }
    public static Iterable<Tile> all() { return REGISTRY.values(); }

    /** True if an entity standing inside this tile should be in water/lava. */
    public static boolean isLiquid(int id) { return get(id).liquid; }
    /** True for a solid obstacle in the top-down world (tree, ore deposit, wall, structure). */
    public static boolean isSolid(int id) { return id >= 0 && id < OBSTACLE.length && OBSTACLE[id]; }
    public static boolean isOpaque(int id) { return isSolid(id); }
    public static boolean isTransparent(int id) { return get(id).transparent; }
    /** True for walkable terrain/floor (grass, dirt, sand, stone, planks, ...). */
    public static boolean isGround(int id) { return get(id).solid && !isSolid(id) && !get(id).liquid; }
    public static boolean isDecoration(int id) {
        return id == TORCH || id == FLOWER || id == TALL_GRASS;
    }
}
