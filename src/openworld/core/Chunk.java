package openworld.core;

import java.io.Serializable;

/** A vertical column chunk of SIZE x World.HEIGHT tiles. */
public final class Chunk implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int SIZE = 32;

    public final int cx;
    public final int[] tiles;
    public boolean dirty;

    public Chunk(int cx, int height) {
        this.cx = cx;
        this.tiles = new int[SIZE * height];
    }

    public int get(int lx, int y, int height) {
        if (lx < 0 || lx >= SIZE || y < 0 || y >= height) return Tiles.AIR;
        return tiles[y * SIZE + lx];
    }

    public void set(int lx, int y, int height, int tile) {
        if (lx < 0 || lx >= SIZE || y < 0 || y >= height) return;
        tiles[y * SIZE + lx] = tile;
        dirty = true;
    }
}
