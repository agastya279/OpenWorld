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
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/** Draws sky, chunks, lighting, entities and block interaction effects. */
public final class Renderer {
    public static final int TILE_PX = 32;
    public final TextureAtlas atlas = new TextureAtlas();

    public void render(Graphics2D g, int width, int height, World world, RenderState state) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        drawSky(g, width, height, world);

        double camX = state.camX, camY = state.camY;
        int x0 = (int) Math.floor(camX) - 1;
        int y0 = Math.max(0, (int) Math.floor(camY) - 1);
        int x1 = x0 + (int) Math.ceil(width / (double) TILE_PX) + 2;
        int y1 = Math.min(World.HEIGHT, y0 + (int) Math.ceil(height / (double) TILE_PX) + 3);

        // Tiles
        for (int y = y0; y < y1; y++) {
            int sy = (int) Math.round((y - camY) * TILE_PX);
            for (int x = x0; x < x1; x++) {
                int id = world.getTile(x, y);
                if (id == Tiles.AIR) continue;
                int sx = (int) Math.round((x - camX) * TILE_PX);
                BufferedImage tex = atlas.tile(id);
                if (id == Tiles.WATER) {
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.72f));
                    g.drawImage(tex, sx, sy + (int) (Math.sin(world.time * 90 + x) * 2), TILE_PX, TILE_PX, null);
                    g.setComposite(AlphaComposite.SrcOver);
                } else if (id == Tiles.LAVA) {
                    g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.88f));
                    g.drawImage(tex, sx, sy, TILE_PX, TILE_PX, null);
                    g.setComposite(AlphaComposite.SrcOver);
                } else if (id == Tiles.FLOWER || id == Tiles.TALL_GRASS || id == Tiles.TORCH) {
                    g.drawImage(tex, sx, sy, TILE_PX, TILE_PX, null);
                } else {
                    g.drawImage(tex, sx, sy, TILE_PX, TILE_PX, null);
                }
            }
        }

        // Lighting overlay
        drawLighting(g, world, x0, y0, x1, y1, camX, camY);

        // Dropped items
        for (DroppedItem d : world.drops) {
            int sx = (int) Math.round((d.x - camX) * TILE_PX);
            int sy = (int) Math.round((d.y - 0.45 + Math.sin(d.bob) * 0.09 - camY) * TILE_PX);
            if (sx < -32 || sx > width + 32 || sy < -32 || sy > height + 32) continue;
            g.drawImage(atlas.icon(d.stack, 20), sx - 10, sy - 10, null);
        }

        // Mobs
        for (Mob m : world.mobs) drawMob(g, m, camX, camY, world.tick);

        // Player
        drawPlayer(g, world.player, camX, camY, world.tick);

        // Projectiles
        for (Projectile p : world.projectiles) {
            int sx = (int) Math.round((p.x - camX) * TILE_PX);
            int sy = (int) Math.round((p.y - camY) * TILE_PX);
            g.setColor(new Color(0x8B633A));
            g.drawLine(sx, sy, sx - (int) (p.vx * 1.2), sy - (int) (p.vy * 1.2));
            g.setColor(new Color(0xD8D8DC));
            g.fillRect(sx - 3, sy - 3, 5, 5);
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

        // Hurt vignette
        if (state.hurtFlash > 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, state.hurtFlash * 0.35f));
            g.setColor(new Color(0xC81A1A));
            g.fillRect(0, 0, width, height);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    private void drawSky(Graphics2D g, int w, int h, World world) {
        double sun = Math.sin(world.time * Math.PI * 2);
        double day = MathUtil.clamp((sun + 0.2) / 0.7, 0, 1);
        double dusk = Math.max(0, 1 - Math.abs(sun) * 3.2);
        int top = blend(0x0B1530, 0x5CA6EE, day);
        int bot = blend(0x1A2547, 0xB9DEFA, day);
        if (dusk > 0) {
            top = blend(top, 0x8A4E7A, dusk * 0.45);
            bot = blend(bot, 0xF29C5E, dusk * 0.7);
        }
        g.setPaint(new GradientPaint(0, 0, new Color(top), 0, h, new Color(bot)));
        g.fillRect(0, 0, w, h);

        if (day < 0.75) {
            g.setColor(new Color(255, 255, 255, (int) ((0.75 - day) * 280)));
            for (int i = 0; i < 60; i++) {
                int sx = (int) (MathUtil.rand2(i, 1, 9091) * w);
                int sy = (int) (MathUtil.rand2(i, 2, 9091) * h * 0.55);
                g.fillRect(sx, sy, 2, 2);
            }
        }
        // Sun (time 0..0.5) and moon (0.5..1)
        double p = world.time < 0.5 ? world.time / 0.5 : (world.time - 0.5) / 0.5;
        double cx = w * (0.08 + p * 0.84);
        double cy = h * 0.46 - Math.sin(p * Math.PI) * h * 0.36;
        if (world.time < 0.5) {
            g.setColor(argb(0xFFF2A6, (int) (210 * day + 45)));
            g.fillOval((int) cx - 30, (int) cy - 30, 60, 60);
            g.setColor(argb(0xFFE37A, (int) (120 * day + 30)));
            g.fillOval((int) cx - 42, (int) cy - 42, 84, 84);
        } else {
            g.setColor(argb(0xE9EEFF, 220));
            g.fillOval((int) cx - 22, (int) cy - 22, 44, 44);
            g.setColor(new Color(top));
            g.fillOval((int) cx - 12, (int) cy - 18, 24, 24);
        }
        // Parallax clouds
        float cloudAlpha = (float) (0.22 + 0.35 * day);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, cloudAlpha));
        g.setColor(Color.WHITE);
        for (int i = 0; i < 7; i++) {
            double drift = ((i * 213 + world.time * 60) % (w + 300)) - 150;
            int cy2 = 30 + (i % 4) * 46;
            int cw = 110 + (i % 3) * 45;
            g.fillRoundRect((int) drift, cy2, cw, 24, 14, 14);
            g.fillRoundRect((int) drift + 18, cy2 - 12, cw - 40, 24, 14, 14);
        }
        g.setComposite(AlphaComposite.SrcOver);
    }

    private int blend(int a, int b, double t) {
        t = MathUtil.clamp(t, 0, 1);
        int r = (int) MathUtil.lerp((a >> 16) & 255, (b >> 16) & 255, t);
        int gg = (int) MathUtil.lerp((a >> 8) & 255, (b >> 8) & 255, t);
        int bl = (int) MathUtil.lerp(a & 255, b & 255, t);
        return (r << 16) | (gg << 8) | bl;
    }

    private void drawLighting(Graphics2D g, World world, int x0, int y0, int x1, int y1,
                              double camX, double camY) {
        int w = x1 - x0, h = y1 - y0;
        float[] light = new float[w * h];
        double sky = world.skyBrightness();
        int[] surface = new int[w];
        for (int i = 0; i < w; i++) {
            int x = x0 + i;
            int firstOpaque = y1;
            for (int y = Math.max(0, y0 - 2); y < y1; y++) {
                if (Tiles.isOpaque(world.getTile(x, y))) { firstOpaque = y; break; }
            }
            surface[i] = firstOpaque;
        }
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int depth = (y0 + j) - surface[i];
                float skyL = (float) (depth <= 0 ? sky : sky * Math.pow(0.76, depth));
                light[j * w + i] = skyL;
            }
        }
        // Torch / lava point lights
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int t = world.getTile(x, y);
                if (t != Tiles.TORCH && t != Tiles.LAVA) continue;
                int i0 = x - x0, j0 = y - y0;
                for (int dy = -7; dy <= 7; dy++) {
                    for (int dx = -7; dx <= 7; dx++) {
                        double d = Math.hypot(dx, dy);
                        if (d > 7.5) continue;
                        int i = i0 + dx, j = j0 + dy;
                        if (i < 0 || i >= w || j < 0 || j >= h) continue;
                        float v = (float) (0.95 * (1 - d / 8.0));
                        if (v > light[j * w + i]) light[j * w + i] = v;
                    }
                }
            }
        }
        for (int j = 0; j < h; j++) {
            int sy = (int) Math.round((y0 + j - camY) * TILE_PX);
            for (int i = 0; i < w; i++) {
                float v = (float) MathUtil.clamp(light[j * w + i], 0.06, 1.0);
                int alpha = (int) ((1 - v) * 215);
                if (alpha < 4) continue;
                int sx = (int) Math.round((x0 + i - camX) * TILE_PX);
                g.setColor(new Color(5, 9, 22, alpha));
                g.fillRect(sx, sy, TILE_PX, TILE_PX);
            }
        }
        // Warm torch glow
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                if (world.getTile(x, y) != Tiles.TORCH) continue;
                float cx = (float) ((x + 0.5 - camX) * TILE_PX);
                float cy = (float) ((y + 0.4 - camY) * TILE_PX);
                float r = TILE_PX * 5.5f;
                g.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), r,
                        new float[]{0f, 1f},
                        new Color[]{new Color(255, 190, 90, 75), new Color(255, 170, 60, 0)}));
                g.fillRect((int) (cx - r), (int) (cy - r), (int) (r * 2), (int) (r * 2));
            }
        }
    }

    private void drawPlayer(Graphics2D g, Player p, double camX, double camY, int tick) {
        int sx = (int) Math.round((p.x - camX) * TILE_PX);
        int sy = (int) Math.round((p.y - camY) * TILE_PX);
        int u = TILE_PX / 8; // 4px sub-unit
        boolean walk = Math.abs(p.vx) > 0.4 && p.onGround;
        int swing = walk ? (int) (Math.sin(tick * 0.28) * 3) : 0;
        ItemStack chest = p.inventory.armor[1];
        ItemStack helm = p.inventory.armor[0];
        ItemStack legs = p.inventory.armor[2];
        int shirt = !chest.isEmpty() ? chest.item().colors[0] : 0x3C7BD1;
        int pants = !legs.isEmpty() ? legs.item().colors[0] : 0x4A4E78;
        int skin = 0xE8B98A;
        int hair = !helm.isEmpty() ? helm.item().colors[0] : 0x4A3423;

        if (p.hurtTimer > 0 && (tick / 3) % 2 == 0) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
        // Legs
        g.setColor(new Color(pants));
        g.fillRect(sx - 2 * u, sy - 4 * u + Math.max(0, swing), 2 * u, 4 * u - Math.max(0, swing));
        g.fillRect(sx, sy - 4 * u + Math.max(0, -swing), 2 * u, 4 * u - Math.max(0, -swing));
        // Body
        g.setColor(new Color(shirt));
        g.fillRect(sx - 3 * u, sy - 9 * u, 6 * u, 5 * u);
        // Arms
        int armOff = p.swingTimer > 0 ? (int) (Math.sin(p.swingTimer * 18) * 5) : -swing;
        g.setColor(new Color(shirt));
        g.fillRect(sx - 4 * u, sy - 9 * u + armOff, u, 5 * u);
        g.fillRect(sx + 3 * u, sy - 9 * u - armOff, u, 5 * u);
        // Head
        g.setColor(new Color(skin));
        g.fillRect(sx - 3 * u, sy - 14 * u, 6 * u, 5 * u);
        g.setColor(new Color(hair));
        g.fillRect(sx - 3 * u, sy - 14 * u, 6 * u, u + (helm.isEmpty() ? 0 : 2 * u));
        g.setColor(new Color(0x20232B));
        int eyeX = p.facing > 0 ? sx + u : sx - 2 * u;
        g.fillRect(eyeX, sy - 12 * u, u, u);
        g.setComposite(AlphaComposite.SrcOver);
        // Held item
        ItemStack held = p.inventory.held();
        if (!held.isEmpty()) {
            int ix = sx + (p.facing > 0 ? 3 * u : -5 * u);
            int iy = sy - 8 * u + (p.swingTimer > 0 ? -6 : 0);
            g.drawImage(atlas.icon(held, 20), ix, iy, null);
        }
    }

    private void drawMob(Graphics2D g, Mob m, double camX, double camY, int tick) {
        int sx = (int) Math.round((m.x - camX) * TILE_PX);
        int sy = (int) Math.round((m.y - camY) * TILE_PX);
        int u = TILE_PX / 8;
        int body = m.hurtFlash > 0 ? 0xFFFFFF : m.type.bodyColor;
        int head = m.hurtFlash > 0 ? 0xFFFFFF : m.type.headColor;
        int accent = m.type.accentColor;
        int step = (int) (Math.abs(m.vx) > 0.3 ? Math.sin(tick * 0.3 + m.x) * 2 : 0);

        if (m.type == MobType.SLIME || m.type == MobType.BOOMER) {
            int sz = m.type == MobType.SLIME ? 5 * u : 5 * u;
            int bounce = m.onGround ? 0 : 2;
            g.setColor(argb(m.hurtFlash > 0 ? 0xFFFFFF : body, m.type == MobType.SLIME ? 200 : 255));
            g.fillRect(sx - sz, sy - sz - bounce, sz * 2, sz);
            g.setColor(new Color(accent));
            g.fillRect(sx - sz, sy - u - bounce, sz * 2, u);
            g.setColor(new Color(0x1A241A));
            g.fillRect(sx - 2 * u + m.facing * u, sy - 3 * u - bounce, u, u);
            g.fillRect(sx + u + m.facing * u, sy - 3 * u - bounce, u, u);
            if (m.fuse >= 0) {
                g.setColor((tick / 4) % 2 == 0 ? Color.RED : Color.YELLOW);
                g.fillRect(sx - u, sy - sz - u - bounce, 2 * u, 2 * u);
            }
            return;
        }
        if (m.type == MobType.ZOMBIE || m.type == MobType.SKELETON) {
            g.setColor(new Color(m.type == MobType.SKELETON ? head : accent));
            g.fillRect(sx - 2 * u, sy - 4 * u + Math.max(0, step), 2 * u, 4 * u);
            g.fillRect(sx, sy - 4 * u + Math.max(0, -step), 2 * u, 4 * u);
            g.setColor(new Color(body));
            g.fillRect(sx - 3 * u, sy - 9 * u, 6 * u, 5 * u);
            g.fillRect(sx - 4 * u, sy - 9 * u + step, u, 5 * u);
            g.fillRect(sx + 3 * u, sy - 9 * u - step, u, 5 * u);
            g.setColor(new Color(head));
            g.fillRect(sx - 3 * u, sy - 14 * u, 6 * u, 5 * u);
            g.setColor(new Color(0x111111));
            g.fillRect(sx + (m.facing > 0 ? u : -2 * u), sy - 12 * u, u, u);
            if (m.type == MobType.SKELETON) {
                g.setColor(new Color(0x9C713F));
                g.fillRect(sx + 4 * u, sy - 10 * u, u, 8 * u);
            }
            return;
        }
        // Quadrupeds
        int bw = m.type == MobType.COW ? 8 * u : 6 * u;
        int bh = m.type == MobType.CHICKEN ? 3 * u : 4 * u;
        int top = sy - bh - 2 * u;
        g.setColor(new Color(accent));
        g.fillRect(sx - bw + u, top + bh + step, u, 2 * u);
        g.fillRect(sx - u, top + bh - step, u, 2 * u);
        g.setColor(new Color(body));
        g.fillRect(sx - bw, top, bw, bh);
        g.setColor(new Color(head));
        int hx = m.facing > 0 ? sx + bw - 2 * u : sx - bw - 2 * u;
        g.fillRect(hx, top - u, 4 * u, 4 * u);
        g.setColor(new Color(0x1A1A1A));
        g.fillRect(hx + (m.facing > 0 ? 2 * u : u), top + u, u, u);
        if (m.type == MobType.COW) {
            g.setColor(new Color(0xE8E0D5));
            g.fillRect(sx - bw + u, top + u, 2 * u, 2 * u);
            g.fillRect(sx - 3 * u, top + 2 * u, 2 * u, 2 * u);
        }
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
