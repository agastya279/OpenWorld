package openworld.render;

import openworld.core.ItemStack;
import openworld.core.Tile;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.entity.DroppedItem;
import openworld.entity.Mob;
import openworld.entity.MobType;
import openworld.entity.Particle;
import openworld.entity.Player;
import openworld.entity.Projectile;
import openworld.util.MathUtil;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/** Fast top-down renderer: overhead terrain, lighting, entities and interaction feedback. */
public final class Renderer {
    public static final int TILE_PX = 32;
    private static final AlphaComposite WATER = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.78f);
    private static final AlphaComposite LAVA = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.9f);
    private static final AlphaComposite SHADOW = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.28f);
    private static final Color GROUND_BG = new Color(0x141C18);

    public final TextureAtlas atlas = new TextureAtlas();

    public void render(Graphics2D g, int width, int height, World world, RenderState state) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setColor(GROUND_BG);
        g.fillRect(0, 0, width, height);

        double camX = state.camX, camY = state.camY;
        int x0 = (int) Math.floor(camX) - 1;
        int y0 = (int) Math.floor(camY) - 1;
        int x1 = x0 + (int) Math.ceil(width / (double) TILE_PX) + 2;
        int y1 = y0 + (int) Math.ceil(height / (double) TILE_PX) + 2;

        // Overhead tiles (pre-scaled 32x32 sprites, no per-tile transformations)
        for (int y = y0; y < y1; y++) {
            int sy = (int) Math.round((y - camY) * TILE_PX);
            for (int x = x0; x < x1; x++) {
                int id = world.getTile(x, y);
                if (id == Tiles.AIR) continue;
                int sx = (int) Math.round((x - camX) * TILE_PX);
                BufferedImage tex = atlas.tile32(id);
                if (id == Tiles.WATER) {
                    g.setComposite(WATER);
                    int ripple = ((x + y + world.tick / 14) & 3) == 0 ? 1 : 0;
                    g.drawImage(tex, sx, sy + ripple, null);
                    g.setComposite(AlphaComposite.SrcOver);
                } else if (id == Tiles.LAVA) {
                    g.setComposite(LAVA);
                    g.drawImage(tex, sx, sy, null);
                    g.setComposite(AlphaComposite.SrcOver);
                } else {
                    g.drawImage(tex, sx, sy, null);
                }
            }
        }

        drawLighting(g, width, height, world, x0, y0, x1, y1, camX, camY);

        // Dropped items
        for (DroppedItem d : world.drops) {
            int sx = (int) Math.round((d.x - camX) * TILE_PX);
            int sy = (int) Math.round((d.y - camY) * TILE_PX + Math.sin(d.bob) * 2);
            if (sx < -24 || sx > width + 24 || sy < -24 || sy > height + 24) continue;
            g.drawImage(atlas.icon(d.stack, 18), sx - 9, sy - 9, null);
        }

        for (Mob m : world.mobs) drawMob(g, m, camX, camY, world.tick);
        drawPlayer(g, world.player, camX, camY, world.tick);

        // Projectiles
        for (Projectile p : world.projectiles) {
            int sx = (int) Math.round((p.x - camX) * TILE_PX);
            int sy = (int) Math.round((p.y - camY) * TILE_PX);
            g.setColor(new Color(0x6B4B2A));
            g.drawLine(sx, sy, sx - (int) (p.vx * 0.9), sy - (int) (p.vy * 0.9));
            g.setColor(new Color(0xE6E6EC));
            g.fillRect(sx - 2, sy - 2, 4, 4);
        }

        // Particles
        for (Particle p : world.particles) {
            int sx = (int) Math.round((p.x - camX) * TILE_PX);
            int sy = (int) Math.round((p.y - camY) * TILE_PX);
            int a = (int) (255 * MathUtil.clamp(p.life / p.maxLife, 0, 1));
            g.setColor(new Color((p.color >> 16) & 255, (p.color >> 8) & 255, p.color & 255, a));
            int sz = Math.max(2, (int) (p.size * TILE_PX));
            g.fillRect(sx - sz / 2, sy - sz / 2, sz, sz);
        }

        // Block hover highlight and mining cracks
        if (state.hoverX != Integer.MIN_VALUE) {
            int sx = (int) Math.round((state.hoverX - camX) * TILE_PX);
            int sy = (int) Math.round((state.hoverY - camY) * TILE_PX);
            g.setStroke(new BasicStroke(2));
            g.setColor(new Color(0, 0, 0, 150));
            g.drawRect(sx - 1, sy - 1, TILE_PX + 2, TILE_PX + 2);
            g.setColor(new Color(255, 255, 255, 220));
            g.drawRect(sx + 1, sy + 1, TILE_PX - 2, TILE_PX - 2);
            g.setStroke(new BasicStroke(1));
            if (state.mineProgress > 0 && state.mineX == state.hoverX && state.mineY == state.hoverY) {
                drawCracks(g, sx, sy, state.mineProgress);
            }
        }

        if (state.hurtFlash > 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, state.hurtFlash * 0.35f));
            g.setColor(new Color(0xC81A1A));
            g.fillRect(0, 0, width, height);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    private void drawLighting(Graphics2D g, int width, int height, World world,
                              int x0, int y0, int x1, int y1, double camX, double camY) {
        double sky = world.skyBrightness();
        int alpha = (int) ((1 - sky) * 165);
        if (alpha > 4) {
            g.setColor(new Color(8, 12, 28, alpha));
            g.fillRect(0, 0, width, height);
        }
        // Warm torch / lava glow (only for light sources in the viewport)
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int t = world.getTile(x, y);
                if (t != Tiles.TORCH && t != Tiles.LAVA) continue;
                float cx = (float) ((x + 0.5 - camX) * TILE_PX);
                float cy = (float) ((y + 0.5 - camY) * TILE_PX);
                float r = TILE_PX * (t == Tiles.TORCH ? 4.8f : 3.0f);
                g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), r,
                        new float[]{0f, 1f},
                        new Color[]{new Color(255, 196, 96, 95), new Color(255, 170, 60, 0)}));
                g.fillRect((int) (cx - r), (int) (cy - r), (int) (r * 2), (int) (r * 2));
            }
        }
    }

    private void drawShadow(Graphics2D g, int sx, int sy, int w, int h) {
        g.setComposite(SHADOW);
        g.setColor(Color.BLACK);
        g.fill(new Ellipse2D.Double(sx - w / 2.0, sy - h / 2.0 + 2, w, h));
        g.setComposite(AlphaComposite.SrcOver);
    }

    private void drawPlayer(Graphics2D g, Player p, double camX, double camY, int tick) {
        int sx = (int) Math.round((p.x - camX) * TILE_PX);
        int sy = (int) Math.round((p.y - camY) * TILE_PX);
        int u = 3; // pixel unit
        boolean walk = Math.hypot(p.vx, p.vy) > 0.35;
        int bob = walk ? (int) (Math.sin(tick * 0.32) * 1.5) : 0;
        int chest = p.inventory.armor[1].isEmpty() ? 0x3C7BD1 : p.inventory.armor[1].item().colors[0];
        int helm = p.inventory.armor[0].isEmpty() ? 0x4A3423 : p.inventory.armor[0].item().colors[0];
        int legs = p.inventory.armor[2].isEmpty() ? 0x4A4E78 : p.inventory.armor[2].item().colors[0];

        drawShadow(g, sx, sy, 22, 14);
        if (p.hurtTimer > 0 && (tick / 3) % 2 == 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
        }
        // Feet (walking stride)
        int stride = walk ? (int) (Math.sin(tick * 0.32) * 2) : 0;
        g.setColor(new Color(legs));
        g.fillRect(sx - 3 * u, sy + 2 * u - bob + stride, 2 * u, 2 * u);
        g.fillRect(sx + u, sy + 2 * u - bob - stride, 2 * u, 2 * u);
        // Shoulders / tunic
        g.setColor(new Color(chest));
        g.fillRoundRect(sx - 4 * u, sy - 2 * u - bob, 8 * u, 5 * u, 3, 3);
        // Head & hair (overhead view)
        g.setColor(new Color(0xE8B98A));
        g.fillRoundRect(sx - 3 * u, sy - 4 * u - bob, 6 * u, 5 * u, 4, 4);
        g.setColor(new Color(helm));
        g.fillRoundRect(sx - 3 * u, sy - 4 * u - bob, 6 * u, 3 * u, 3, 3);
        // Eyes point in facing direction
        int ex = sx + p.facing * u;
        int ey = sy - u - bob + p.facingY * u;
        g.setColor(new Color(0x20232B));
        g.fillRect(ex - 2, ey, 2, 2);
        g.fillRect(ex + 2, ey, 2, 2);
        g.setComposite(AlphaComposite.SrcOver);
        // Held item
        ItemStack held = p.inventory.held();
        if (!held.isEmpty()) {
            int ix = sx + p.facing * 9 - 8;
            int iy = sy + p.facingY * 6 - 8 + (p.swingTimer > 0 ? -4 : 0);
            g.drawImage(atlas.icon(held, 16), ix, iy, null);
        }
    }

    private void drawMob(Graphics2D g, Mob m, double camX, double camY, int tick) {
        int sx = (int) Math.round((m.x - camX) * TILE_PX);
        int sy = (int) Math.round((m.y - camY) * TILE_PX);
        int u = 3;
        int body = m.hurtFlash > 0 ? 0xFFFFFF : m.type.bodyColor;
        int head = m.hurtFlash > 0 ? 0xFFFFFF : m.type.headColor;
        int accent = m.type.accentColor;
        int wobble = Math.hypot(m.vx, m.vy) > 0.3 ? (int) (Math.sin(tick * 0.3 + m.x) * 1.5) : 0;

        drawShadow(g, sx, sy, (int) (m.width * TILE_PX), (int) (m.height * TILE_PX * 0.7));

        if (m.type == MobType.ZOMBIE || m.type == MobType.SKELETON) {
            g.setColor(new Color(m.type == MobType.SKELETON ? head : accent));
            g.fillRoundRect(sx - 3 * u, sy - 3 * u + wobble, 6 * u, 6 * u, 4, 4);
            g.setColor(new Color(body));
            g.fillRoundRect(sx - 4 * u, sy - 2 * u, 8 * u, 5 * u, 3, 3);
            g.setColor(new Color(head));
            g.fillRoundRect(sx - 3 * u, sy - 4 * u, 6 * u, 5 * u, 4, 4);
            g.setColor(new Color(0x141414));
            g.fillRect(sx + m.facing * u - 2, sy - u + m.facingY * u, 2, 2);
            g.fillRect(sx + m.facing * u + 2, sy - u + m.facingY * u, 2, 2);
            if (m.type == MobType.SKELETON) {
                g.setColor(new Color(0x9C713F));
                g.fillRect(sx + 3 * u, sy + u, u, 5);
            }
            return;
        }
        if (m.type == MobType.SLIME || m.type == MobType.BOOMER) {
            int sz = 4 * u;
            g.setColor(argb(m.hurtFlash > 0 ? 0xFFFFFF : body, m.type == MobType.SLIME ? 205 : 255));
            g.fillOval(sx - sz, sy - sz + wobble, sz * 2, sz * 2);
            g.setColor(new Color(accent));
            g.fillOval(sx - sz + 3, sy - sz + 3 + wobble, sz * 2 - 6, sz * 2 - 6);
            g.setColor(new Color(0x142014));
            g.fillRect(sx + m.facing * u - 3, sy + m.facingY * u - 2 + wobble, 2, 2);
            g.fillRect(sx + m.facing * u + 2, sy + m.facingY * u - 2 + wobble, 2, 2);
            if (m.fuse >= 0) {
                g.setColor((tick / 4) % 2 == 0 ? Color.RED : Color.YELLOW);
                g.fillRect(sx - 2, sy - sz - 4 + wobble, 4, 4);
            }
            return;
        }
        // Quadrupeds / birds seen from above
        int bw = (m.type == MobType.COW ? 5 : 4) * u;
        int bh = 3 * u;
        g.setColor(new Color(accent));
        g.fillRect(sx - bw + 2, sy - bh + wobble, 3, 3);
        g.fillRect(sx + bw - 5, sy + bh - 5 + wobble, 3, 3);
        g.setColor(new Color(body));
        g.fillRoundRect(sx - bw, sy - bh + wobble, bw * 2, bh * 2, 7, 7);
        if (m.type == MobType.COW) {
            g.setColor(new Color(0xE8E0D5));
            g.fillRect(sx - bw + 5, sy - bh + 3 + wobble, 4, 4);
            g.fillRect(sx + 2, sy + 2 + wobble, 4, 4);
        } else if (m.type == MobType.SHEEP) {
            g.setColor(new Color(0xF7F5EE));
            g.fillRoundRect(sx - bw + 3, sy - bh + 3 + wobble, bw * 2 - 6, bh * 2 - 6, 6, 6);
        }
        int hx = sx + m.facing * (bw - u);
        int hy = sy + m.facingY * (bh - u) + wobble;
        g.setColor(new Color(head));
        g.fillRoundRect(hx - 2 * u, hy - 2 * u, 4 * u, 4 * u, 4, 4);
        g.setColor(new Color(0x1A1A1A));
        g.fillRect(hx + m.facing * 2 - 1, hy + m.facingY * 2 - 1, 2, 2);
    }

    private static Color argb(int rgb, int alpha) {
        return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha);
    }

    private void drawCracks(Graphics2D g, int sx, int sy, double progress) {
        int steps = (int) (progress * 7);
        g.setColor(new Color(20, 20, 20, 170));
        g.setStroke(new BasicStroke(2));
        for (int i = 0; i < steps; i++) {
            int x1 = sx + (int) (MathUtil.rand2(i, 1, 4242) * TILE_PX);
            int y1 = sy + (int) (MathUtil.rand2(i, 2, 4242) * TILE_PX);
            int x2 = MathUtil.clamp((int) (x1 + (MathUtil.rand2(i, 3, 4242) - 0.5) * 22), sx, sx + TILE_PX);
            int y2 = MathUtil.clamp((int) (y1 + (MathUtil.rand2(i, 4, 4242) - 0.5) * 22), sy, sy + TILE_PX);
            g.drawLine(x1, y1, x2, y2);
        }
        g.setStroke(new BasicStroke(1));
    }
}
