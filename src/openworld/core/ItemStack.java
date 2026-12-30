package openworld.core;

import java.io.Serializable;

/** A stack of items, optionally tracking tool/armor durability. */
public final class ItemStack implements Serializable {
    private static final long serialVersionUID = 1L;

    public int itemId;
    public int count;
    public int durability; // remaining durability for tools/armor, -1 if unused

    public ItemStack(int itemId, int count) {
        this(itemId, count, -1);
    }

    public ItemStack(int itemId, int count, int durability) {
        this.itemId = itemId;
        this.count = count;
        Item item = Items.get(itemId);
        this.durability = (item != null && item.durability > 0)
                ? (durability < 0 ? item.durability : durability) : -1;
    }

    public static ItemStack empty() { return new ItemStack(0, 0); }

    public boolean isEmpty() { return itemId <= 0 || count <= 0; }

    public Item item() { return Items.get(itemId); }

    public ItemStack copy() {
        return isEmpty() ? empty() : new ItemStack(itemId, count, durability);
    }

    /** Adds as many items as fit; returns the leftover amount. */
    public int add(int amount) {
        Item item = item();
        if (item == null || amount <= 0) return amount;
        int max = item.maxStack;
        int space = max - count;
        int added = Math.min(space, amount);
        count += added;
        return amount - added;
    }

    /** Returns true when the tool breaks. */
    public boolean damageTool(int amount) {
        if (durability < 0 || amount <= 0) return false;
        durability -= amount;
        return durability <= 0;
    }

    @Override
    public String toString() {
        return isEmpty() ? "empty" : count + "x " + item().name;
    }
}
