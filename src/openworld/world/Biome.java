package openworld.world;

import openworld.core.Tiles;

/** World biomes with terrain, flora and palette settings. */
public enum Biome {
    PLAINS("Plains", Tiles.GRASS, Tiles.DIRT, 52, 4, 0.08, 0.10, 0x7DBB50),
    FOREST("Forest", Tiles.GRASS, Tiles.DIRT, 54, 7, 0.35, 0.14, 0x4E9A42),
    DESERT("Desert", Tiles.SAND, Tiles.SANDSTONE, 51, 6, 0.015, 0.0, 0xE2CD8A),
    TUNDRA("Snowy Tundra", Tiles.SNOW, Tiles.DIRT, 53, 6, 0.08, 0.02, 0xDCEAF2),
    MOUNTAINS("Highlands", Tiles.STONE, Tiles.STONE, 64, 22, 0.04, 0.03, 0x8A8D93),
    SWAMP("Swamp", Tiles.GRASS, Tiles.CLAY, 46, 3, 0.20, 0.14, 0x5C7A46),
    OCEAN("Ocean", Tiles.SAND, Tiles.DIRT, 39, 5, 0.0, 0.0, 0x3A78C2);

    public final String name;
    public final int surfaceTile;
    public final int subTile;
    public final int baseHeight;
    public final int heightAmp;
    public final double treeDensity;
    public final double grassDensity;
    public final int mapColor;

    Biome(String name, int surfaceTile, int subTile, int baseHeight, int heightAmp,
          double treeDensity, double grassDensity, int mapColor) {
        this.name = name;
        this.surfaceTile = surfaceTile;
        this.subTile = subTile;
        this.baseHeight = baseHeight;
        this.heightAmp = heightAmp;
        this.treeDensity = treeDensity;
        this.grassDensity = grassDensity;
        this.mapColor = mapColor;
    }
}
