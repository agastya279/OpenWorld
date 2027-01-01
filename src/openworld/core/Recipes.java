package openworld.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Crafting and furnace recipes. Patterns are trimmed to their bounding box before matching. */
public final class Recipes {
    public static final List<Recipe> ALL = new ArrayList<>();

    private static final Map<Character, Integer> KEYS = new HashMap<>();
    static {
        KEYS.put('P', Items.PLANKS);
        KEYS.put('S', Items.STICK);
        KEYS.put('C', Items.COBBLESTONE);
        KEYS.put('I', Items.IRON_INGOT);
        KEYS.put('D', Items.DIAMOND);
        KEYS.put('L', Items.LEATHER);
        KEYS.put('O', Items.COAL);
        KEYS.put('G', Items.GOLD_INGOT);
        KEYS.put('F', Items.FEATHER);
        KEYS.put('Y', Items.WHEAT);
        KEYS.put('U', Items.WOOL);
        KEYS.put('A', Items.APPLE);

        add(Recipe.shapeless("Planks", Items.PLANKS, 4, Items.WOOD_LOG));
        add(Recipe.shapeless("Sticks", Items.STICK, 4, Items.PLANKS, Items.PLANKS));
        add(Recipe.shapeless("Golden Apple", Items.GOLDEN_APPLE, 1,
                Items.APPLE, Items.GOLD_INGOT, Items.GOLD_INGOT, Items.GOLD_INGOT));
        add(Recipe.shaped("Crafting Table", Items.CRAFTING_TABLE, 1, "PP", "PP"));
        add(Recipe.shaped("Treasure Chest", Items.CHEST, 1, "PPP", "P P", "PPP"));
        add(Recipe.shaped("Furnace", Items.FURNACE, 1, "CCC", "C C", "CCC"));
        add(Recipe.shaped("Torch", Items.TORCH, 4, "O", "S"));
        add(Recipe.shaped("Bread", Items.BREAD, 1, "YYY"));
        add(Recipe.shaped("Arrow", Items.ARROW, 4, "S", "F", "C"));
        add(Recipe.shaped("Bow", Items.BOW, 1, " SU", "S U", " SU"));

        tool("Wooden", 'P', Items.WOOD_PICKAXE, Items.WOOD_AXE, Items.WOOD_SWORD);
        tool("Stone", 'C', Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SWORD);
        tool("Iron", 'I', Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SWORD);
        tool("Diamond", 'D', Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SWORD);

        armor("Leather", 'L', Items.LEATHER_HELM, Items.LEATHER_CHEST, Items.LEATHER_LEGS, Items.LEATHER_BOOTS);
        armor("Iron", 'I', Items.IRON_HELM, Items.IRON_CHEST, Items.IRON_LEGS, Items.IRON_BOOTS);
        armor("Diamond", 'D', Items.DIAMOND_HELM, Items.DIAMOND_CHEST, Items.DIAMOND_LEGS, Items.DIAMOND_BOOTS);

        // Furnace smelting
        add(Recipe.smelt("Smelt Iron", Items.IRON_INGOT, 2, Items.IRON_ORE, Items.COAL));
        add(Recipe.smelt("Smelt Gold", Items.GOLD_INGOT, 2, Items.GOLD_ORE, Items.COAL));
        add(Recipe.smelt("Cook Pork", Items.COOKED_PORK, 1, Items.RAW_PORK, Items.COAL));
        add(Recipe.smelt("Cook Beef", Items.COOKED_BEEF, 1, Items.RAW_BEEF, Items.COAL));
        add(Recipe.smelt("Cook Chicken", Items.COOKED_CHICKEN, 1, Items.RAW_CHICKEN, Items.COAL));
        add(Recipe.smelt("Glass", Items.GLASS, 1, Items.SAND, Items.COAL));
        add(Recipe.smelt("Brick", Items.BRICK, 2, Items.CLAY, Items.COAL));
        add(Recipe.smelt("Smooth Stone", Items.STONE, 1, Items.COBBLESTONE, Items.COAL));

        add(Recipe.shaped("Coal Block", Items.COAL_BLOCK, 1, "OOO", "OOO", "OOO"));
        add(Recipe.shaped("Iron Block", Items.IRON_BLOCK, 1, "III", "III", "III"));
        add(Recipe.shaped("Diamond Block", Items.DIAMOND_BLOCK, 1, "DDD", "DDD", "DDD"));
    }

    private Recipes() {}

    private static void add(Recipe r) { ALL.add(r); }

    private static void tool(String prefix, char mat, int pickaxe, int axe, int sword) {
        add(Recipe.shaped(prefix + " Pickaxe", pickaxe, 1,
                "" + mat + mat + mat, " S ", " S "));
        add(Recipe.shaped(prefix + " Axe", axe, 1,
                "" + mat + mat, "" + mat + "S", " S"));
        add(Recipe.shaped(prefix + " Sword", sword, 1,
                "" + mat, "" + mat, "S"));
    }

    private static void armor(String prefix, char mat, int helm, int chest, int legs, int boots) {
        add(Recipe.shaped(prefix + " Helmet", helm, 1,
                "" + mat + mat + mat, "" + mat + " " + mat));
        add(Recipe.shaped(prefix + " Chestplate", chest, 1,
                "" + mat + " " + mat, "" + mat + mat + mat, "" + mat + mat + mat));
        add(Recipe.shaped(prefix + " Leggings", legs, 1,
                "" + mat + mat + mat, "" + mat + " " + mat, "" + mat + " " + mat));
        add(Recipe.shaped(prefix + " Boots", boots, 1,
                "" + mat + " " + mat, "" + mat + " " + mat));
    }

    public static int itemForChar(char c) { return KEYS.getOrDefault(c, 0); }

    /** True if this recipe needs a 3x3 crafting-table grid (pattern exceeds 2x2 bounding box). */
    public static boolean needsCraftingTable(Recipe r) {
        if (r == null) return false;
        if (r.shapeless) return r.ingredients != null && r.ingredients.length > 4;
        String[] t = trim(r.pattern);
        if (t.length > 2) return true;
        for (String row : t) if (row.length() > 2) return true;
        return false;
    }

    public static Recipe find(ItemStack[] grid, int size) {
        for (Recipe r : ALL) if (matches(r, grid, size)) return r;
        return null;
    }

    public static boolean matches(Recipe recipe, ItemStack[] grid, int size) {
        if (recipe == null) return false;
        if (recipe.shapeless) {
            int[] need = recipe.ingredients.clone();
            int count = 0;
            for (int i = 0; i < size * size; i++) if (!grid[i].isEmpty()) count++;
            if (count != need.length) return false;
            for (int i = 0; i < size * size; i++) {
                if (grid[i].isEmpty()) continue;
                int idx = -1;
                for (int j = 0; j < need.length; j++) {
                    if (need[j] == grid[i].itemId) { idx = j; break; }
                }
                if (idx < 0) return false;
                need[idx] = 0;
            }
            return true;
        }
        String[] pattern = trim(recipe.pattern);
        String[] input = trim(toRows(grid, size));
        if (pattern.length != input.length) return false;
        for (int y = 0; y < pattern.length; y++) {
            if (pattern[y].length() != input[y].length()) return false;
            for (int x = 0; x < pattern[y].length(); x++) {
                char p = pattern[y].charAt(x);
                char c = input[y].charAt(x);
                if (p == ' ' || c == ' ') {
                    if (p != c) return false;
                } else {
                    Integer pi = KEYS.get(p), ci = KEYS.get(c);
                    if (pi == null || ci == null || !pi.equals(ci)) return false;
                }
            }
        }
        return true;
    }

    private static String[] toRows(ItemStack[] grid, int size) {
        String[] rows = new String[size];
        for (int y = 0; y < size; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < size; x++) {
                ItemStack s = grid[y * size + x];
                char key = ' ';
                if (!s.isEmpty()) {
                    for (Map.Entry<Character, Integer> e : KEYS.entrySet()) {
                        if (e.getValue() == s.itemId) { key = e.getKey(); break; }
                    }
                    if (key == ' ') return new String[0];
                }
                row.append(key);
            }
            rows[y] = row.toString();
        }
        return rows;
    }

    private static String[] trim(String[] rows) {
        if (rows.length == 0) return new String[0];
        int minX = rows[0].length(), maxX = -1, minY = rows.length, maxY = -1;
        for (int y = 0; y < rows.length; y++) {
            String row = rows[y];
            for (int x = 0; x < row.length(); x++) {
                if (row.charAt(x) != ' ') {
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y); maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) return new String[0];
        String[] out = new String[maxY - minY + 1];
        for (int y = minY; y <= maxY; y++) out[y - minY] = rows[y].substring(minX, maxX + 1);
        return out;
    }
}
