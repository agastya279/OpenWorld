package openworld.core;

/** Immutable definition of a world block. */
public final class Tile {
    public final int id;
    public final String name;
    public final boolean solid;
    public final boolean liquid;
    public final boolean transparent;
    public final float hardness;
    public final int minToolTier;
    public final String toolType;
    public final int dropItem;
    public final int dropCount;
    public final int light;
    public final int[] colors;
    public final String texture;

    public Tile(int id, String name, boolean solid, boolean liquid, boolean transparent,
                float hardness, int minToolTier, String toolType, int dropItem,
                int dropCount, int light, String texture, int... colors) {
        this.id = id;
        this.name = name;
        this.solid = solid;
        this.liquid = liquid;
        this.transparent = transparent;
        this.hardness = hardness;
        this.minToolTier = minToolTier;
        this.toolType = toolType;
        this.dropItem = dropItem;
        this.dropCount = dropCount;
        this.light = light;
        this.texture = texture;
        this.colors = colors;
    }

    public boolean isAir() { return id == Tiles.AIR; }
    public boolean isOpaque() { return solid && !transparent; }
    public boolean isBreakable() { return id != Tiles.BEDROCK && id != Tiles.AIR; }
}
