package openworld.entity;

import openworld.core.Items;

/** Mob archetypes with stats, drops and colors. */
public enum MobType {
    PIG("Pig", false, 10, 2.5, 0, 0.9, 0.9, 2, new int[]{Items.RAW_PORK}, 2, 0xEE9B9B, 0xF5B5B5, 0xD97676),
    COW("Cow", false, 12, 2.2, 0, 1.1, 1.3, 3, new int[]{Items.RAW_BEEF, Items.LEATHER}, 3, 0x6B4A36, 0xE8E0D5, 0x4B3426),
    SHEEP("Sheep", false, 9, 2.2, 0, 0.95, 1.15, 2, new int[]{Items.WOOL, Items.RAW_BEEF}, 2, 0xF0EFE8, 0xD8C9B4, 0x8A7A68),
    CHICKEN("Chicken", false, 5, 2.6, 0, 0.65, 0.75, 2, new int[]{Items.RAW_CHICKEN, Items.FEATHER}, 2, 0xF5F3EC, 0xE84D4D, 0xF0B93B),
    ZOMBIE("Zombie", true, 20, 2.7, 3, 0.8, 1.85, 4, new int[]{Items.BONE, Items.IRON_ORE}, 5, 0x4C8A46, 0x66A85B, 0x3B6B38),
    SKELETON("Skeleton", true, 16, 2.9, 2, 0.75, 1.85, 9, new int[]{Items.BONE, Items.ARROW}, 5, 0xE4E0D2, 0xF4F1E6, 0x9A9A9A),
    SLIME("Slime", true, 12, 2.4, 2, 1.1, 0.95, 6, new int[]{Items.SLIME_BALL}, 4, 0x74D65C, 0x9CF080, 0x4FA63C),
    BOOMER("Boomer", true, 18, 2.4, 0, 0.95, 1.5, 3, new int[]{Items.COAL, Items.GOLD_ORE}, 6, 0x4AD14A, 0x2C9A2C, 0x182218);

    public final String name;
    public final boolean hostile;
    public final double maxHealth, speed, damage;
    public final double width, height;
    public final double detectRange;
    public final int[] drops;
    public final int xp;
    public final int bodyColor, headColor, accentColor;

    MobType(String name, boolean hostile, double maxHealth, double speed, double damage,
            double width, double height, double detectRange, int[] drops, int xp,
            int bodyColor, int headColor, int accentColor) {
        this.name = name;
        this.hostile = hostile;
        this.maxHealth = maxHealth;
        this.speed = speed;
        this.damage = damage;
        this.width = width;
        this.height = height;
        this.detectRange = detectRange;
        this.drops = drops;
        this.xp = xp;
        this.bodyColor = bodyColor;
        this.headColor = headColor;
        this.accentColor = accentColor;
    }
}
