package openworld.core;

/** Immutable definition of an inventory item (block, tool, weapon, food or armor). */
public final class Item {
    public final int id;
    public final String name;
    public final int maxStack;
    public final String toolType;   // pickaxe / axe / shovel / sword / bow
    public final int tier;          // 0 hand, 1 wood, 2 stone, 3 iron, 4 diamond
    public final int damage;        // extra attack damage
    public final int durability;    // -1 = unbreakable
    public final int food;          // hunger restored when eaten
    public final int placeTile;     // -1 = not placeable
    public final String armorSlot;  // helmet / chest / legs / boots
    public final int defense;       // armor points
    public final int[] colors;
    public final String icon;

    public Item(int id, String name, int maxStack, String toolType, int tier,
                int damage, int durability, int food, int placeTile,
                String armorSlot, int defense, String icon, int... colors) {
        this.id = id;
        this.name = name;
        this.maxStack = maxStack;
        this.toolType = toolType;
        this.tier = tier;
        this.damage = damage;
        this.durability = durability;
        this.food = food;
        this.placeTile = placeTile;
        this.armorSlot = armorSlot;
        this.defense = defense;
        this.icon = icon;
        this.colors = colors;
    }

    public boolean isTool() { return "pickaxe".equals(toolType) || "axe".equals(toolType) || "shovel".equals(toolType); }
    public boolean isWeapon() { return "sword".equals(toolType) || "bow".equals(toolType); }
    public boolean isArmor() { return armorSlot != null; }
    public boolean isFood() { return food > 0; }
    public boolean isPlaceable() { return placeTile >= 0; }
}
