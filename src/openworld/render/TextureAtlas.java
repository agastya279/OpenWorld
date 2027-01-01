package openworld.render;

import openworld.core.Item;
import openworld.core.ItemStack;
import openworld.core.Items;
import openworld.core.Tile;
import openworld.core.Tiles;
import openworld.util.MathUtil;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Procedurally generated 16x16 pixel-art textures for tiles and item icons. */
public final class TextureAtlas {
    public static final int TEX = 16;
    private final Map<Integer, BufferedImage> tiles = new HashMap<>();
    private final Map<Integer, BufferedImage> tiles32 = new HashMap<>();
    private final Map<Integer, BufferedImage> icons = new HashMap<>();
    private final Map<Long, BufferedImage> scaled = new HashMap<>();

    public TextureAtlas() {
        for (Tile t : Tiles.all()) {
            BufferedImage img = makeTile(t);
            tiles.put(t.id, img);
            tiles32.put(t.id, scale(img, 32));
        }
        for (Item i : Items.all().values()) icons.put(i.id, makeItem(i));
    }

    public BufferedImage tile(int id) { return tiles.getOrDefault(id, tiles.get(Tiles.AIR)); }
    public BufferedImage tile32(int id) { return tiles32.getOrDefault(id, tiles32.get(Tiles.AIR)); }
    public BufferedImage icon(int id) { return icons.getOrDefault(id, new BufferedImage(TEX, TEX, BufferedImage.TYPE_INT_ARGB)); }

    public BufferedImage icon(int id, int size) {
        long key = ((long) id << 16) | size;
        BufferedImage cached = scaled.get(key);
        if (cached != null) return cached;
        BufferedImage out = scale(icon(id), size);
        if (scaled.size() < 1200) scaled.put(key, out);
        return out;
    }

    public BufferedImage icon(ItemStack stack, int size) { return icon(stack.itemId, size); }

    private static BufferedImage scale(BufferedImage src, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, size, size, null);
        g.dispose();
        return out;
    }

    private BufferedImage blank() { return new BufferedImage(TEX, TEX, BufferedImage.TYPE_INT_ARGB); }

    private void px(Graphics2D g, int x, int y, int rgb) {
        g.setColor(new Color(rgb));
        g.fillRect(x, y, 1, 1);
    }

    private int shade(int rgb, double f) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * f));
        int gg = Math.min(255, (int) (((rgb >> 8) & 0xFF) * f));
        int b = Math.min(255, (int) ((rgb & 0xFF) * f));
        return (r << 16) | (gg << 8) | b;
    }

    private int noiseAt(int x, int y, int seed) {
        double r = MathUtil.rand2(x, y, seed);
        return r < 0.33 ? 0 : (r < 0.66 ? 1 : 2);
    }

    private BufferedImage makeTile(Tile t) {
        BufferedImage img = blank();
        Graphics2D g = img.createGraphics();
        int[] c = t.colors;
        int c0 = c.length > 0 ? c[0] : 0x888888;
        int c1 = c.length > 1 ? c[1] : shade(c0, 0.8);
        int c2 = c.length > 2 ? c[2] : shade(c0, 1.15);
        int seed = t.id * 101 + 17;

        switch (t.texture) {
            case "air": break;
            case "grass":
            case "snowgrass":
                int dirt2 = c.length > 3 ? c[3] : shade(c[2], 0.85);
                int dirt3 = c.length > 3 ? c[2] : shade(c[1], 1.12);
                for (int y = 0; y < TEX; y++) {
                    for (int x = 0; x < TEX; x++) {
                        int n = noiseAt(x, y, seed);
                        int edge = 3 + (int) (MathUtil.rand2(x, 0, seed + 5) * 3);
                        if (y < edge) px(g, x, y, n == 0 ? c0 : (n == 1 ? c1 : shade(c0, 1.1)));
                        else px(g, x, y, n == 0 ? dirt3 : (n == 1 ? dirt2 : shade(dirt3, 1.1)));
                    }
                }
                break;
            case "ore":
                fillStone(g, c0, c2, seed);
                for (int y = 2; y < TEX - 2; y++) {
                    for (int x = 2; x < TEX - 2; x++) {
                        if (MathUtil.rand2(x, y, seed + 99) < 0.14) {
                            px(g, x, y, c1);
                            if (MathUtil.rand2(x, y, seed + 100) < 0.4) px(g, x + 1, y, shade(c1, 0.8));
                        }
                    }
                }
                break;
            case "stone":
                fillStone(g, c0, c1, seed);
                break;
            case "cobble":
                g.setColor(new Color(c1));
                g.fillRect(0, 0, TEX, TEX);
                for (int by = 0; by < 4; by++) {
                    for (int bx = 0; bx < 4; bx++) {
                        int ox = (by % 2 == 0 ? 0 : 2);
                        int x = (bx * 4 + ox) % TEX;
                        int col = noiseAt(bx, by, seed) == 0 ? c0 : c2;
                        g.setColor(new Color(col));
                        g.fillRect(x + 1, by * 4 + 1, 3, 3);
                    }
                }
                break;
            case "dirt":
            case "sand":
            case "snow":
            case "clay":
            case "gravel":
            case "sandstone":
            case "moss":
            default:
                for (int y = 0; y < TEX; y++) {
                    for (int x = 0; x < TEX; x++) {
                        int n = noiseAt(x, y, seed);
                        px(g, x, y, n == 0 ? c0 : (n == 1 ? c1 : c2));
                    }
                }
                if (t.texture.equals("moss")) {
                    for (int i = 0; i < 16; i++) {
                        int x = (int) (MathUtil.rand2(i, 3, seed) * TEX);
                        int y = (int) (MathUtil.rand2(i, 4, seed) * TEX);
                        px(g, x, y, c1);
                    }
                }
                if (t.texture.equals("sandstone")) {
                    g.setColor(new Color(shade(c1, 0.85)));
                    g.fillRect(0, 4, TEX, 1);
                    g.fillRect(0, 11, TEX, 1);
                }
                break;
            case "wood":
                for (int y = 0; y < TEX; y++) {
                    for (int x = 0; x < TEX; x++) {
                        int n = noiseAt(x / 2, y, seed);
                        px(g, x, y, x % 5 == 0 ? c1 : (n == 0 ? c0 : c2));
                    }
                }
                break;
            case "planks":
                for (int y = 0; y < TEX; y++) {
                    int plank = y / 4;
                    for (int x = 0; x < TEX; x++) {
                        int n = noiseAt(x / 3, plank, seed);
                        px(g, x, y, y % 4 == 0 ? c1 : (n == 0 ? c0 : c2));
                    }
                }
                break;
            case "leaves":
                for (int y = 0; y < TEX; y++) {
                    for (int x = 0; x < TEX; x++) {
                        double r = MathUtil.rand2(x, y, seed);
                        if (r < 0.14) continue;
                        px(g, x, y, r < 0.45 ? c0 : (r < 0.75 ? c1 : c2));
                    }
                }
                break;
            case "water":
                for (int y = 0; y < TEX; y++) {
                    for (int x = 0; x < TEX; x++) {
                        int band = (x + y * 2) % 7;
                        px(g, x, y, band == 0 ? c2 : (band == 1 ? c0 : c1));
                    }
                }
                break;
            case "lava":
                for (int y = 0; y < TEX; y++) {
                    for (int x = 0; x < TEX; x++) {
                        double r = MathUtil.rand2(x / 2, y / 2, seed);
                        px(g, x, y, r < 0.35 ? c2 : (r < 0.7 ? c0 : c1));
                    }
                }
                break;
            case "torch":
                g.setColor(new Color(c1));
                g.fillRect(7, 7, 2, 9);
                g.setColor(new Color(0xFFB32B));
                g.fillRect(6, 4, 4, 4);
                g.setColor(new Color(c0));
                g.fillRect(7, 2, 2, 4);
                g.setColor(new Color(c2));
                px(g, 7, 3, c2);
                break;
            case "table":
                for (int y = 0; y < TEX; y++)
                    for (int x = 0; x < TEX; x++) px(g, x, y, y < 4 ? c2 : (y % 4 == 0 ? c1 : c0));
                g.setColor(new Color(c1));
                g.fillRect(3, 6, 10, 1);
                g.fillRect(7, 6, 1, 9);
                break;
            case "furnace":
                for (int y = 0; y < TEX; y++)
                    for (int x = 0; x < TEX; x++) px(g, x, y, noiseAt(x, y, seed) == 0 ? c0 : c2);
                g.setColor(new Color(c1));
                g.fillRect(3, 7, 10, 7);
                g.setColor(new Color(0xFF8A2B));
                g.fillRect(5, 10, 6, 3);
                g.setColor(new Color(0xFFD65C));
                g.fillRect(6, 11, 4, 1);
                break;
            case "chest":
                g.setColor(new Color(c0));
                g.fillRect(1, 2, 14, 12);
                g.setColor(new Color(c2));
                g.fillRect(2, 3, 12, 10);
                g.setColor(new Color(c0));
                g.fillRect(3, 4, 10, 3);
                g.setColor(new Color(c1));
                g.fillRect(1, 6, 14, 2);
                g.fillRect(2, 12, 12, 2);
                g.fillRect(2, 2, 2, 12);
                g.fillRect(12, 2, 2, 12);
                g.fillRect(7, 7, 2, 4);
                break;
            case "glass":
                g.setColor(new Color(0x9FCADB));
                g.fillRect(0, 0, TEX, 1); g.fillRect(0, 15, TEX, 1);
                g.fillRect(0, 0, 1, TEX); g.fillRect(15, 0, 1, TEX);
                for (int i = 2; i < 13; i++) {
                    px(g, i, 14 - i, c2);
                    px(g, i + 1, 14 - i, c2);
                }
                break;
            case "brick":
                g.setColor(new Color(c1));
                g.fillRect(0, 0, TEX, TEX);
                for (int row = 0; row < 4; row++) {
                    int off = (row % 2) * 4;
                    for (int b = -1; b < 3; b++) {
                        g.setColor(new Color((row + b) % 2 == 0 ? c0 : c2));
                        g.fillRect(b * 8 + off + 1, row * 4 + 1, 6, 3);
                    }
                }
                break;
            case "cactus":
                for (int y = 0; y < TEX; y++)
                    for (int x = 3; x < 13; x++) px(g, x, y, x == 3 || x == 12 ? c1 : (y % 4 == 0 ? c1 : c0));
                for (int y = 1; y < TEX; y += 4) { px(g, 2, y, c2); px(g, 13, y, c2); }
                break;
            case "flower":
                g.setColor(new Color(c1));
                g.fillRect(7, 8, 2, 8);
                g.fillRect(5, 11, 2, 1); g.fillRect(9, 12, 2, 1);
                g.setColor(new Color(c0));
                g.fillRect(5, 4, 6, 5);
                g.setColor(new Color(c2));
                g.fillRect(7, 5, 2, 3);
                break;
            case "tallgrass":
                for (int x = 2; x < 14; x += 2) {
                    int h = 4 + (int) (MathUtil.rand2(x, 1, seed) * 8);
                    g.setColor(new Color(x % 4 == 0 ? c0 : c2));
                    g.fillRect(x, TEX - h, 1, h);
                }
                break;
            case "ice":
                for (int y = 0; y < TEX; y++)
                    for (int x = 0; x < TEX; x++) px(g, x, y, (x + y) % 6 == 0 ? c2 : c0);
                break;
            case "obsidian":
                for (int y = 0; y < TEX; y++)
                    for (int x = 0; x < TEX; x++) px(g, x, y, noiseAt(x / 2, y / 2, seed) == 0 ? c1 : c0);
                for (int i = 1; i < 14; i++) px(g, i, 12 - i / 2, c2);
                break;
        }
        g.dispose();
        return img;
    }

    private void fillStone(Graphics2D g, int c0, int c1, int seed) {
        for (int y = 0; y < TEX; y++)
            for (int x = 0; x < TEX; x++) px(g, x, y, noiseAt(x, y, seed) == 0 ? c0 : c1);
    }

    private BufferedImage makeItem(Item item) {
        if (item.placeTile >= 0 && item.icon != null && !isSpecialIcon(item.icon)) {
            return tile(item.placeTile);
        }
        BufferedImage img = blank();
        Graphics2D g = img.createGraphics();
        int c0 = item.colors.length > 0 ? item.colors[0] : 0xCCCCCC;
        int c1 = item.colors.length > 1 ? item.colors[1] : shade(c0, 0.7);
        g.setColor(new Color(c1));

        switch (item.icon) {
            case "pickaxe":
                drawHandle(g, c1);
                g.setColor(new Color(c0));
                g.fillRect(2, 2, 12, 3);
                g.fillRect(1, 4, 2, 2);
                g.fillRect(13, 4, 2, 2);
                break;
            case "axe":
                drawHandle(g, c1);
                g.setColor(new Color(c0));
                g.fillRect(8, 2, 5, 7);
                g.fillRect(12, 4, 2, 4);
                break;
            case "sword":
                g.setColor(new Color(c0));
                for (int i = 0; i < 9; i++) g.fillRect(3 + i, 12 - i, 2, 2);
                g.setColor(new Color(c1));
                g.fillRect(2, 11, 5, 2);
                g.fillRect(2, 12, 2, 3);
                break;
            case "bow":
                g.setColor(new Color(c0));
                g.fillRect(3, 2, 2, 2); g.fillRect(2, 4, 2, 8); g.fillRect(3, 12, 2, 2);
                g.setColor(new Color(c1));
                g.fillRect(5, 3, 1, 10);
                break;
            case "arrow":
                g.setColor(new Color(c0));
                g.fillRect(3, 12, 9, 2);
                g.fillRect(11, 10, 2, 2);
                g.setColor(new Color(c1));
                g.fillRect(2, 10, 2, 2); g.fillRect(3, 12, 2, 3);
                break;
            case "ingot":
                g.setColor(new Color(c0));
                g.fillRect(2, 6, 12, 6);
                g.fillRect(4, 4, 8, 2);
                g.setColor(new Color(c1));
                g.fillRect(2, 11, 12, 2);
                break;
            case "gem":
                g.setColor(new Color(c0));
                g.fillRect(6, 2, 4, 2); g.fillRect(4, 4, 8, 3);
                g.fillRect(2, 7, 12, 3); g.fillRect(4, 10, 8, 3); g.fillRect(6, 13, 4, 1);
                g.setColor(new Color(shade(c0, 1.35)));
                g.fillRect(6, 4, 2, 6);
                break;
            case "chunk":
                g.setColor(new Color(c0));
                g.fillRect(3, 6, 10, 7); g.fillRect(5, 4, 6, 2);
                g.setColor(new Color(c1));
                g.fillRect(4, 11, 8, 2);
                break;
            case "stick":
                g.setColor(new Color(c0));
                for (int i = 0; i < 11; i++) g.fillRect(3 + i, 12 - i, 2, 2);
                break;
            case "bone":
                g.setColor(new Color(c0));
                g.fillRect(4, 7, 8, 3);
                g.fillRect(2, 5, 3, 3); g.fillRect(2, 10, 3, 3);
                g.fillRect(11, 5, 3, 3); g.fillRect(11, 10, 3, 3);
                break;
            case "feather":
                g.setColor(new Color(c0));
                for (int i = 0; i < 9; i++) g.fillRect(4 + i, 12 - i, 3, 1);
                g.setColor(new Color(c1));
                g.fillRect(3, 12, 8, 1);
                break;
            case "wheat":
                g.setColor(new Color(c1));
                g.fillRect(7, 8, 2, 7);
                g.setColor(new Color(c0));
                for (int y = 2; y < 9; y += 2) { g.fillRect(5, y, 3, 2); g.fillRect(8, y + 1, 3, 2); }
                break;
            case "food":
                if (item.id == Items.BREAD || item.id == Items.COOKED_PORK || item.id == Items.COOKED_BEEF
                        || item.id == Items.COOKED_CHICKEN || item.id == Items.RAW_PORK
                        || item.id == Items.RAW_BEEF || item.id == Items.RAW_CHICKEN) {
                    g.setColor(new Color(c0));
                    g.fillRect(2, 6, 12, 7);
                    g.fillRect(4, 4, 8, 2);
                    g.setColor(new Color(c1));
                    g.fillRect(3, 11, 10, 2);
                } else {
                    g.setColor(new Color(c0));
                    g.fillOval(3, 5, 10, 9);
                    g.setColor(new Color(c1));
                    g.fillRect(7, 2, 3, 3);
                    g.fillRect(9, 3, 3, 2);
                }
                break;
            case "armor":
                g.setColor(new Color(c0));
                if ("helmet".equals(item.armorSlot)) {
                    g.fillRect(3, 4, 10, 8); g.fillRect(3, 11, 10, 2);
                } else if ("chest".equals(item.armorSlot)) {
                    g.fillRect(3, 2, 10, 12); g.fillRect(1, 3, 2, 5); g.fillRect(13, 3, 2, 5);
                } else if ("legs".equals(item.armorSlot)) {
                    g.fillRect(3, 2, 10, 5); g.fillRect(3, 7, 4, 7); g.fillRect(9, 7, 4, 7);
                } else {
                    g.fillRect(3, 3, 4, 9); g.fillRect(9, 3, 4, 9); g.fillRect(3, 11, 10, 3);
                }
                g.setColor(new Color(c1));
                g.fillRect(3, 11, 10, 2);
                break;
            case "wool":
                g.setColor(new Color(c0));
                g.fillRect(2, 3, 12, 10);
                g.setColor(new Color(c1));
                g.fillRect(4, 5, 3, 3); g.fillRect(9, 8, 3, 3);
                break;
            case "leather":
                g.setColor(new Color(c0));
                g.fillRect(3, 4, 10, 8); g.fillRect(5, 3, 6, 1);
                g.setColor(new Color(c1));
                g.fillRect(4, 10, 8, 2);
                break;
            case "torch":
                g.setColor(new Color(c1));
                g.fillRect(7, 7, 2, 8);
                g.setColor(new Color(c0));
                g.fillRect(6, 3, 4, 5);
                break;
            default:
                g.setColor(new Color(c0));
                g.fillOval(3, 3, 10, 10);
        }
        g.dispose();
        return img;
    }

    private boolean isSpecialIcon(String icon) {
        return "torch".equals(icon) || "table".equals(icon) || "furnace".equals(icon);
    }

    private void drawHandle(Graphics2D g, int color) {
        g.setColor(new Color(0x8D6233));
        for (int i = 0; i < 9; i++) g.fillRect(3 + i, 12 - i, 2, 2);
        g.setColor(new Color(color));
        g.fillRect(2, 12, 2, 2);
    }
}
