package openworld.render;

import openworld.core.GameMode;
import openworld.core.Inventory;
import openworld.core.ItemStack;
import openworld.core.Quest;
import openworld.core.Settings;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.entity.Mob;
import openworld.util.MathUtil;
import openworld.world.Biome;
import openworld.world.WorldGenerator;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** In-game HUD: vitals, hotbar, XP, quest tracker, minimap and notifications. */
public final class Hud {
    private static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    private static final Font BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    private final Renderer renderer;
    private BufferedImage minimap;
    private double miniTimer = 0;
    private int miniPx = -1, miniPy = -1;

    public Hud(Renderer renderer) { this.renderer = renderer; }

    public void render(Graphics2D g, int w, int h, World world, RenderState state, double dt) {
        g.setFont(SMALL);
        int slot = 44;
        int barW = slot * 9;
        int barX = (w - barW) / 2;
        int barY = h - slot - 12;

        // Vitals sit above the hotbar
        int vitY = barY - 30;
        drawHearts(g, barX, vitY, world.player.health, world.player.maxHealth());
        drawArmor(g, barX, vitY - 17, world.player.inventory.totalDefense());
        drawHunger(g, barX + barW - 100, vitY, world.player.hunger);

        // Hotbar
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.78f));
        g.setColor(new Color(0x1A1B22));
        g.fillRoundRect(barX - 5, barY - 5, barW + 10, slot + 10, 6, 6);
        g.setComposite(AlphaComposite.SrcOver);
        for (int i = 0; i < 9; i++) {
            int x = barX + i * slot;
            g.setColor(new Color(0x42444E));
            g.fillRect(x, barY, slot - 2, slot - 2);
            g.setColor(new Color(0x2C2E36));
            g.fillRect(x + 2, barY + 2, slot - 6, slot - 6);
            ItemStack stack = world.player.inventory.slots[i];
            if (!stack.isEmpty()) {
                g.drawImage(renderer.atlas.icon(stack, 32), x + 5, barY + 5, null);
                if (stack.count > 1) {
                    g.setColor(Color.WHITE);
                    g.setFont(BOLD);
                    g.drawString(String.valueOf(stack.count), x + slot - 18, barY + slot - 7);
                    g.setFont(SMALL);
                }
                if (stack.durability >= 0 && stack.item().durability > 0) {
                    double pct = (double) stack.durability / stack.item().durability;
                    int dw = (int) ((slot - 10) * pct);
                    g.setColor(new Color(0x222222));
                    g.fillRect(x + 5, barY + slot - 10, slot - 10, 4);
                    g.setColor(pct > 0.4 ? new Color(0x5BD15B) : new Color(0xE3543A));
                    g.fillRect(x + 5, barY + slot - 10, dw, 4);
                }
            }
            if (i == world.player.inventory.selected) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(3));
                g.drawRect(x - 1, barY - 1, slot, slot);
                g.setStroke(new BasicStroke(1));
            }
        }

        // XP bar
        int xpY = barY + slot + 7;
        g.setColor(new Color(0x1C241A));
        g.fillRect(barX, xpY, barW, 8);
        double xpFrac = (double) world.player.xp / world.player.xpToNext();
        g.setColor(new Color(0x6BE04B));
        g.fillRect(barX, xpY, (int) (barW * xpFrac), 8);
        g.setColor(Color.WHITE);
        g.setFont(BOLD);
        g.drawString("Lv " + world.player.level, barX, xpY - 3);
        g.setFont(SMALL);

        // Crosshair follows the mouse cursor
        int cx = state.mouseX, cy = state.mouseY;
        g.setColor(new Color(0, 0, 0, 140));
        g.drawRect(cx - 7, cy - 7, 14, 14);
        g.setColor(new Color(255, 255, 255, 210));
        g.fillRect(cx - 6, cy, 12, 2);
        g.fillRect(cx, cy - 6, 2, 12);

        // Info panel
        drawInfo(g, world, state, 12, 14);

        // Quest tracker
        Quest q = world.quests.next();
        if (q != null) {
            String label = q.claimed ? "" : (q.isComplete()
                    ? "Quest ready: " + q.title + " (press C)"
                    : q.title + ": " + q.progress + "/" + q.target + " - " + q.description);
            if (!label.isEmpty()) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.72f));
                g.setColor(new Color(0x15171E));
                g.fillRoundRect(12, 104, Math.min(330, g.getFontMetrics().stringWidth(label) + 20), 24, 5, 5);
                g.setComposite(AlphaComposite.SrcOver);
                g.setColor(q.isComplete() ? new Color(0xFFE066) : new Color(0xD9E6D0));
                g.drawString(label, 20, 120);
            }
        }

        // Held item name
        ItemStack held = world.player.inventory.held();
        if (!held.isEmpty()) {
            String s = held.item().name + (held.durability >= 0 ? "  (" + held.durability + ")" : "");
            g.setColor(new Color(0, 0, 0, 160));
            int sw = g.getFontMetrics().stringWidth(s);
            g.drawString(s, barX + (barW - sw) / 2 + 1, vitY - 21);
            g.setColor(new Color(0xF2F2E8));
            g.drawString(s, barX + (barW - sw) / 2, vitY - 22);
        }

        if (Settings.minimap) drawMinimap(g, world, w - 154, 12, dt);

        // Toasts
        int ty = barY - 76;
        for (int i = state.toasts.size() - 1; i >= 0; i--) {
            RenderState.Toast t = state.toasts.get(i);
            int alpha = (int) (255 * MathUtil.clamp(t.life / 0.8, 0, 1));
            String msg = t.text;
            int tw = g.getFontMetrics().stringWidth(msg) + 20;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha / 255f * 0.8f));
            g.setColor(new Color(0x15171E));
            g.fillRoundRect((w - tw) / 2, ty, tw, 24, 5, 5);
            g.setComposite(AlphaComposite.SrcOver);
            g.setColor(argb(t.color, alpha));
            g.drawString(msg, (w - tw) / 2 + 10, ty + 16);
            ty -= 28;
        }

        if (state.commandOpen) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
            g.setColor(new Color(0x101218));
            g.fillRect(0, h - 34, w, 30);
            g.setComposite(AlphaComposite.SrcOver);
            g.setColor(new Color(0x7CF08C));
            g.drawString("> " + state.commandText + "_", 14, h - 15);
        }
    }

    private void drawHearts(Graphics2D g, int x, int y, double health, double maxHealth) {
        int hearts = (int) Math.ceil(maxHealth / 2);
        for (int i = 0; i < hearts; i++) {
            double hp = health - i * 2;
            drawHeart(g, x + i * 11, y, hp >= 2 ? 1 : (hp > 0 ? 0.5 : 0));
        }
    }

    private void drawHeart(Graphics2D g, int x, int y, double fill) {
        g.setColor(new Color(0x2A1418));
        g.fillRect(x + 1, y + 1, 8, 7);
        g.fillRect(x + 3, y, 4, 1);
        if (fill > 0) {
            g.setColor(fill >= 1 ? new Color(0xE83B4A) : new Color(0xF28A92));
            int fw = fill >= 1 ? 8 : 4;
            g.fillRect(x + 1, y + 2, fw, 5);
            g.fillRect(x + 3, y + 1, Math.max(2, fw - 2), 1);
        }
    }

    private void drawHunger(Graphics2D g, int x, int y, double hunger) {
        for (int i = 0; i < 10; i++) {
            double v = hunger - i * 2;
            g.setColor(new Color(0x332418));
            g.fillRect(x + i * 10, y + 1, 8, 8);
            if (v > 0) {
                g.setColor(v >= 2 ? new Color(0xD9924B) : new Color(0xE8B87A));
                g.fillRect(x + i * 10 + 1, y + 2, v >= 2 ? 6 : 3, 6);
                g.setColor(new Color(0xF0E2C0));
                g.fillRect(x + i * 10 + 6, y + 1, 2, 2);
            }
        }
    }

    private void drawArmor(Graphics2D g, int x, int y, int defense) {
        for (int i = 0; i < defense; i++) {
            g.setColor(new Color(0x1D2430));
            g.fillRect(x + i * 9, y + 1, 7, 7);
            g.setColor(new Color(0xC8D2DE));
            g.fillRect(x + i * 9 + 1, y + 2, 5, 5);
        }
    }

    private void drawInfo(Graphics2D g, World world, RenderState state, int x, int y) {
        GameMode mode = world.mode;
        int px = (int) Math.floor(world.player.x), py = (int) Math.floor(world.player.y);
        Biome biome = biomeAt(world, px);
        String[] lines = {
            "OpenWorld!  -  " + world.name,
            mode.label + "  |  Day " + world.day + "  " + world.timeString()
                    + (world.isDaylight() ? "  ☀" : "  ☾"),
            "XYZ: " + px + ", " + py + "   Biome: " + biome.name,
            "HP " + (int) Math.ceil(world.player.health) + "/" + world.player.maxHealth()
                    + "   Defense " + world.player.inventory.totalDefense()
                    + "   Hunger " + (int) Math.ceil(world.player.hunger)
        };
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.68f));
        g.setColor(new Color(0x12141B));
        g.fillRoundRect(x - 4, y - 4, 300, 18 * lines.length + 6, 6, 6);
        g.setComposite(AlphaComposite.SrcOver);
        for (int i = 0; i < lines.length; i++) {
            g.setColor(i == 0 ? new Color(mode.color) : new Color(0xE8ECEF));
            g.setFont(i == 0 ? BOLD : SMALL);
            g.drawString(lines[i], x + 2, y + 12 + i * 18);
        }
        g.setFont(SMALL);
        Biome b = biome;
        g.setColor(new Color(0xB8C4C8));
        g.drawString("[E] Inventory  [C] Quests  [T] Command  [Esc] Menu", x + 2, y + 18 * lines.length + 12);
        if (Settings.showFps) {
            g.drawString(String.format("%.0f FPS", state.fps), x + 2, y + 18 * lines.length + 28);
        }
    }

    private Biome biomeAt(World world, int x) {
        int surface = world.surfaceY(x);
        int tile = world.getTile(x, surface);
        if (tile == Tiles.WATER) return Biome.OCEAN;
        if (tile == Tiles.SNOW || tile == Tiles.SNOW_BLOCK) return Biome.TUNDRA;
        if (tile == Tiles.SAND || tile == Tiles.SANDSTONE) return Biome.DESERT;
        if (tile == Tiles.CLAY) return Biome.SWAMP;
        if (tile == Tiles.STONE) return Biome.MOUNTAINS;
        if (tile == Tiles.GRASS) return Biome.FOREST;
        return Biome.PLAINS;
    }

    private void drawMinimap(Graphics2D g, World world, int x, int y, double dt) {
        int px = (int) Math.floor(world.player.x), py = (int) Math.floor(world.player.y);
        miniTimer += dt;
        if (minimap == null || miniTimer > 0.6 || Math.abs(px - miniPx) > 2 || Math.abs(py - miniPy) > 4) {
            miniTimer = 0;
            miniPx = px; miniPy = py;
            regenerateMinimap(world, px, py);
        }
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.8f));
        g.setColor(new Color(0x10131A));
        g.fillRoundRect(x - 4, y - 4, 146, 146, 6, 6);
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(minimap, x, y, null);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRect(x, y, 138, 138);
        g.setStroke(new BasicStroke(1));
    }

    private void regenerateMinimap(World world, int px, int py) {
        int size = 46;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        int ox = px - size / 2, oy = py - size / 2;
        for (int j = 0; j < size; j++) {
            for (int i = 0; i < size; i++) {
                int x = ox + i, y = oy + j;
                int col = 0x1A2438;
                for (int sy = Math.max(0, y - 8); sy <= Math.min(World.HEIGHT - 1, y + 24); sy++) {
                    int t = world.getTile(x, sy);
                    if (t == Tiles.AIR || t == Tiles.TALL_GRASS || t == Tiles.FLOWER) continue;
                    if (t == Tiles.WATER) { col = 0x3A78C2; break; }
                    int depth = Math.min(4, sy - Math.max(0, y - 8));
                    col = shade(tileColor(t), 1.0 - depth * 0.12);
                    break;
                }
                img.setRGB(i, j, col);
            }
        }
        for (Mob m : world.mobs) {
            int mx = (int) m.x - ox, my = (int) m.y - oy;
            if (mx >= 0 && mx < size && my >= 0 && my < size) {
                img.setRGB(mx, my, m.type.hostile ? 0xFF3B3B : 0xE8E8E8);
            }
        }
        img.setRGB(size / 2, size / 2, 0xFFFFFF);
        img.setRGB(size / 2 - 1, size / 2, 0xFFFFFF);
        img.setRGB(size / 2 + 1, size / 2, 0xFFFFFF);
        img.setRGB(size / 2, size / 2 - 1, 0xFFFFFF);
        img.setRGB(size / 2, size / 2 + 1, 0xFFFFFF);
        g.dispose();
        minimap = img;
    }

    private int tileColor(int t) {
        openworld.core.Tile def = Tiles.get(t);
        return def.colors.length > 0 ? def.colors[0] : 0x888888;
    }

    private static Color argb(int rgb, int alpha) {
        return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha);
    }

    private int shade(int rgb, double f) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * f));
        int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * f));
        int b = Math.min(255, (int) ((rgb & 0xFF) * f));
        return (r << 16) | (g << 8) | b;
    }
}
