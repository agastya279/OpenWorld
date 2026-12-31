package openworld.core;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Player inventory: 9 hotbar slots, 27 backpack slots, 4 armor slots and a crafting grid. */
public final class Inventory implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final int HOTBAR_SIZE = 9;
    public static final int MAIN_SIZE = 36;
    public static final int CRAFT_MAX = 9;

    public final ItemStack[] slots = new ItemStack[MAIN_SIZE];
    public final ItemStack[] armor = new ItemStack[4]; // helmet, chest, legs, boots
    public final ItemStack[] craft = new ItemStack[CRAFT_MAX];
    public int craftSize = 2; // 2x2 normally, 3x3 near a crafting table
    public int selected = 0;

    public Inventory() {
        for (int i = 0; i < MAIN_SIZE; i++) slots[i] = ItemStack.empty();
        for (int i = 0; i < 4; i++) armor[i] = ItemStack.empty();
        for (int i = 0; i < CRAFT_MAX; i++) craft[i] = ItemStack.empty();
    }

    public ItemStack held() { return slots[selected]; }

    public void select(int index) {
        if (index >= 0 && index < HOTBAR_SIZE) selected = index;
    }

    public void setCraftingTableNearby(boolean nearby) {
        int newSize = nearby ? 3 : 2;
        if (craftSize == newSize) return;
        if (craftSize == 3 && newSize == 2) compactCraftGrid();
        craftSize = newSize;
    }

    /**
     * Shrinking from a 3x3 grid to 2x2 must never strand items in slots 4..8 (which a 2x2
     * matcher and UI cannot see). Keep up to 4 stacks in craft[0..3], return extra stacks to
     * the backpack, and park any overflow (only when the backpack is full) in craft[4..8].
     */
    private void compactCraftGrid() {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < CRAFT_MAX; i++) {
            if (!craft[i].isEmpty()) items.add(craft[i]);
            craft[i] = ItemStack.empty();
        }
        int slot = 0;
        for (ItemStack s : items) {
            if (slot < 4) {
                craft[slot++] = s;
            } else {
                int left = addItem(s.itemId, s.count);
                if (left > 0) {
                    while (slot < CRAFT_MAX && !craft[slot].isEmpty()) slot++;
                    if (slot < CRAFT_MAX) craft[slot] = new ItemStack(s.itemId, left, s.durability);
                }
            }
        }
    }

    /** Adds items into existing stacks first, then empty slots. Returns leftover count. */
    public int addItem(int itemId, int count) {
        if (itemId <= 0 || count <= 0) return count;
        Item def = Items.get(itemId);
        if (def == null) return count;
        int left = count;
        for (int i = 0; i < MAIN_SIZE && left > 0; i++) {
            ItemStack s = slots[i];
            if (!s.isEmpty() && s.itemId == itemId && s.count < def.maxStack) {
                left = s.add(left);
            }
        }
        for (int i = 0; i < MAIN_SIZE && left > 0; i++) {
            if (slots[i].isEmpty()) {
                slots[i] = new ItemStack(itemId, Math.min(left, def.maxStack));
                left -= Math.min(left, def.maxStack);
            }
        }
        return left;
    }

    public int count(int itemId) {
        int total = 0;
        for (ItemStack s : slots) if (!s.isEmpty() && s.itemId == itemId) total += s.count;
        return total;
    }

    /** How many more of itemId could be added to the backpack/hotbar via addItem without loss. */
    public int spaceFor(int itemId) {
        Item def = Items.get(itemId);
        if (def == null || itemId <= 0) return 0;
        int space = 0;
        for (ItemStack s : slots) {
            if (s == null || s.isEmpty()) space += def.maxStack;
            else if (s.itemId == itemId && s.count < def.maxStack) space += def.maxStack - s.count;
        }
        return space;
    }

    public boolean canFit(int itemId, int count) { return spaceFor(itemId) >= count; }

    /** True if stack is armor belonging in the given armor slot (0=helmet, 1=chest, 2=legs, 3=boots). */
    public static boolean fitsArmorSlot(ItemStack stack, int slotIndex) {
        if (stack == null || stack.isEmpty() || slotIndex < 0 || slotIndex >= 4) return false;
        Item def = stack.item();
        return def != null && def.isArmor() && armorIndex(def.armorSlot) == slotIndex;
    }

    public boolean consume(int itemId, int count) {
        if (count(itemId) < count) return false;
        int left = count;
        for (int i = 0; i < MAIN_SIZE && left > 0; i++) {
            ItemStack s = slots[i];
            if (!s.isEmpty() && s.itemId == itemId) {
                int take = Math.min(left, s.count);
                s.count -= take;
                left -= take;
                if (s.count <= 0) slots[i] = ItemStack.empty();
            }
        }
        return true;
    }

    /** Equips an armor stack from a slot index; returns the previous armor stack. */
    public ItemStack equipArmor(int slotIndex) {
        if (slotIndex < 0 || slotIndex >= MAIN_SIZE || slots[slotIndex].isEmpty()) return ItemStack.empty();
        ItemStack stack = slots[slotIndex];
        Item item = stack.item();
        if (!item.isArmor()) return ItemStack.empty();
        int idx = armorIndex(item.armorSlot);
        if (idx < 0) return ItemStack.empty();
        ItemStack prev = armor[idx];
        armor[idx] = stack.copy();
        slots[slotIndex] = prev;
        return prev;
    }

    public static int armorIndex(String slot) {
        if ("helmet".equals(slot)) return 0;
        if ("chest".equals(slot)) return 1;
        if ("legs".equals(slot)) return 2;
        if ("boots".equals(slot)) return 3;
        return -1;
    }

    public int totalDefense() {
        int d = 0;
        for (ItemStack s : armor) if (!s.isEmpty()) d += s.item().defense;
        return d;
    }

    /** Consumes one item from the current held stack, returning true if successful. */
    public boolean consumeHeld(int amount) {
        ItemStack s = held();
        if (s.isEmpty() || s.count < amount) return false;
        s.count -= amount;
        if (s.count <= 0) slots[selected] = ItemStack.empty();
        return true;
    }

    public void damageHeld(int amount) {
        ItemStack s = held();
        if (!s.isEmpty() && s.damageTool(amount)) slots[selected] = ItemStack.empty();
    }

    /** Applies the recipe to the crafting grid. Returns result stack or empty. */
    public ItemStack applyCraft(Recipe recipe) {
        if (recipe == null || !matches(recipe)) return ItemStack.empty();
        if (recipe.shapeless) {
            for (int i = 0; i < craftSize * craftSize; i++) {
                if (!craft[i].isEmpty()) {
                    craft[i].count--;
                    if (craft[i].count <= 0) craft[i] = ItemStack.empty();
                }
            }
        } else {
            for (int i = 0; i < craftSize * craftSize; i++) {
                if (!craft[i].isEmpty()) craft[i] = ItemStack.empty();
            }
        }
        return new ItemStack(recipe.outputId, recipe.outputCount);
    }

    /** Returns the first matching recipe for the current crafting grid. */
    public Recipe findRecipe() {
        return Recipes.find(craft, craftSize);
    }

    public boolean matches(Recipe recipe) {
        return Recipes.matches(recipe, craft, craftSize);
    }

    public List<ItemStack> nonEmptyStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : slots) if (!s.isEmpty()) out.add(s);
        return out;
    }
}
