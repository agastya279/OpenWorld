package openworld.core;

import java.io.Serializable;

/** A square SIZE x SIZE chunk of the top-down world map. */
public final class Chunk implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int SIZE = 32;

    public final int cx, cy;
    public final int[] tiles;
    public boolean dirty;

    public Chunk(int cx, int cy) {
        this.cx = cx;
        this.cy = cy;
        this.tiles = new int[SIZE * SIZE];
    }

    public int get(int lx, int ly) {
        if (lx < 0 || lx >= SIZE || ly < 0 || ly >= SIZE) return Tiles.AIR;
        return tiles[ly * SIZE + lx];
    }

    public void set(int lx, int ly, int tile) {
        if (lx < 0 || lx >= SIZE || ly < 0 || ly >= SIZE) return;
        tiles[ly * SIZE + lx] = tile;
        dirty = true;
    }
}
