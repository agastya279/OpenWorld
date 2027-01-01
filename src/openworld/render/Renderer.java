package openworld.render;

import openworld.core.Chunk;
import openworld.core.ItemStack;
import openworld.core.Tiles;
import openworld.core.Waypoint;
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
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/** Fast top-down renderer: overhead terrain, lighting, weather, entities and interaction feedback. */
public final class Renderer {
    public static final int TILE_PX = 32;
    private static final AlphaComposite WATER = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.78f);
    private static final AlphaComposite LAVA = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.9f);
    private static final AlphaComposite SHADOW = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.28f);
    private static final AlphaComposite RAIN = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.78f);
    private static final Color GROUND_BG = new Color(0x141C18);
    private static final Color HOVER_DARK = new Color(0, 0, 0, 150);
    private static final Color HOVER_LIGHT = new Color(255, 255, 255, 220);
    private static final Color RAIN_COLOR = argb(0x9EC6E8, 150);
    private static final Color SNOW_COLOR = argb(0xEDF6FF, 210);
    private static final Color STORM_TINT = new Color(20, 28, 46, 58);
    private static final Stroke HOVER_STROKE = new BasicStroke(2f);
    private static final Stroke THIN_STROKE = new BasicStroke(1f);
    private static final Color[] PALETTE = new Color[0x10000];

    private final BufferedImage torchGlow = makeGlow(4.8f * TILE_PX, 95);
    private final BufferedImage lavaGlow = makeGlow(3.0f * TILE_PX, 70);

    public final TextureAtlas atlas = new TextureAtlas();

    private static BufferedImage makeGlow(float radius, int alpha) {
        int size = (int) Math.ceil(radius * 2);
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new RadialGradientPaint(new Point2D.Float(radius, radius), radius,
                new float[]{0f, 1f},
                new Color[]{new Color(255, 196, 96, alpha), new Color(255, 170, 60, 0)}));
        g.fillRect(0, 0, size, size);
        g.dispose();
        return img;
    }

    private static Color color(int rgb) {
        int key = rgb & 0xFFFF;
        Color c = PALETTE[key];
        if (c == null || c.getRGB() != rgb) {
            c = new Color(rgb);
            PALETTE[key] = c;
        }
        return c;
    }

    public void render(Graphics2D g, int width, int height, World world, RenderState state) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setColor(GROUND_BG);
        g.fillRect(0, 0, width, height);

        double camX = state.camX, camY = state.camY;
        int x0 = (int) Math.floor(camX) - 1;
        int y0 = (int) Math.floor(camY) - 1;
        int x1 = x0 + (int) Math.ceil(width / (double) TILE_PX) + 2;
        int y1 = y0 + (int) Math.ceil(height / (double) TILE_PX) + 2;
        int cx0 = Math.floorDiv(x0, Chunk.SIZE), cx1 = Math.floorDiv(x1 - 1, Chunk.SIZE);
        int cy0 = Math.floorDiv(y0, Chunk.SIZE), cy1 = Math.floorDiv(y1 - 1, Chunk.SIZE);

        // Overhead tiles: walk chunks directly so each tile costs one array read, no map lookup.
        for (int cy = cy0; cy <= cy1; cy++) {
            for (int cx = cx0; cx <= cx1; cx++) {
                Chunk c = world.chunk(cx, cy);
                if (c == null) continue;
                int lx0 = Math.max(0, x0 - cx * Chunk.SIZE);
                int lx1 = Math.min(Chunk.SIZE, x1 - cx * Chunk.SIZE);
                int ly0 = Math.max(0, y0 - cy * Chunk.SIZE);
                int ly1 = Math.min(Chunk.SIZE, y1 - cy * Chunk.SIZE);
                int[] tiles = c.tiles;
                for (int ly = ly0; ly < ly1; ly++) {
                    int sy = (int) Math.round((cy * Chunk.SIZE + ly - camY) * TILE_PX);
                    int row = ly * Chunk.SIZE;
                    for (int lx = lx0; lx < lx1; lx++) {
                        int id = tiles[row + lx];
                        if (id == Tiles.AIR) continue;
                        int sx = (int) Math.round((cx * Chunk.SIZE + lx - camX) * TILE_PX);
                        BufferedImage tex = atlas.tile32(id);
                        if (id == Tiles.WATER) {
                            g.setComposite(WATER);
                            int ripple = ((cx * Chunk.SIZE + lx + cy * Chunk.SIZE + ly + world.tick / 14) & 3) == 0 ? 1 : 0;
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
            }
        }

        drawLighting(g, width, height, world, cx0, cy0, cx1, cy1, camX, camY);
        drawWaypointBeacon(g, world, width, height, camX, camY);

        // Dropped items
        for (DroppedItem d : world.drops) {
            int sx = (int) Math.round((d.x - camX) * TILE_PX);
            int sy = (int) Math.round((d.y - camY) * TILE_PX + Math.sin(d.bob) * 2);
            if (sx < -24 || sx > width + 24 || sy < -24 || sy > height + 24) continue;
            g.drawImage(atlas.icon(d.stack, 18), sx - 9, sy - 9, null);
        }

        for (Mob m : world.mobs) drawMob(g, m, width, height, camX, camY, world.tick);
        drawPlayer(g, world.player, camX, camY, world.tick);

        // Projectiles
        for (Projectile p : world.projectiles) {
            int sx = (int) Math.round((p.x - camX) * TILE_PX);
            int sy = (int) Math.round((p.y - camY) * TILE_PX);
            g.setColor(color(0x6B4B2A));
            g.drawLine(sx, sy, sx - (int) (p.vx * 0.9), sy - (int) (p.vy * 0.9));
            g.setColor(color(0xE6E6EC));
            g.fillRect(sx - 2, sy - 2, 4, 4);
        }

        // Particles
        for (Particle p : world.particles) {
            int sx = (int) Math.round((p.x - camX) * TILE_PX);
            int sy = (int) Math.round((p.y - camY) * TILE_PX);
            int a = (int) (255 * MathUtil.clamp(p.life / p.maxLife, 0, 1));
            g.setColor(argb(p.color, a));
            int sz = Math.max(2, (int) (p.size * TILE_PX));
            g.fillRect(sx - sz / 2, sy - sz / 2, sz, sz);
        }

        drawWeather(g, width, height, world);

        // Block hover highlight and mining cracks
        if (state.hoverX != Integer.MIN_VALUE) {
            int sx = (int) Math.round((state.hoverX - camX) * TILE_PX);
            int sy = (int) Math.round((state.hoverY - camY) * TILE_PX);
            g.setStroke(HOVER_STROKE);
            g.setColor(HOVER_DARK);
            g.drawRect(sx - 1, sy - 1, TILE_PX + 2, TILE_PX + 2);
            g.setColor(HOVER_LIGHT);
            g.drawRect(sx + 1, sy + 1, TILE_PX - 2, TILE_PX - 2);
            g.setStroke(THIN_STROKE);
            if (state.mineProgress > 0 && state.mineX == state.hoverX && state.mineY == state.hoverY) {
                drawCracks(g, sx, sy, state.mineProgress);
            }
        }

        if (state.hurtFlash > 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, state.hurtFlash * 0.35f));
            g.setColor(color(0xC81A1A));
            g.fillRect(0, 0, width, height);
            g.setComposite(AlphaComposite.SrcOver);
        }
    }

    private void drawLighting(Graphics2D g, int width, int height, World world,
                              int cx0, int cy0, int cx1, int cy1, double camX, double camY) {
        double sky = world.skyBrightness();
        int alpha = (int) ((1 - sky) * 165);
        if (alpha > 4) {
            g.setColor(argb(0x080C1C, alpha));
            g.fillRect(0, 0, width, height);
        }
        // Pre-rendered glow sprites: no gradient allocation per light per frame.
        for (int cy = cy0; cy <= cy1; cy++) {
            for (int cx = cx0; cx <= cx1; cx++) {
                Chunk c = world.loadedChunk(cx, cy);
                if (c == null) continue;
                int[] tiles = c.tiles;
                for (int ly = 0; ly < Chunk.SIZE; ly++) {
                    int row = ly * Chunk.SIZE;
                    int sy = (int) Math.round((cy * Chunk.SIZE + ly + 0.5 - camY) * TILE_PX);
                    for (int lx = 0; lx < Chunk.SIZE; lx++) {
                        int t = tiles[row + lx];
                        if (t != Tiles.TORCH && t != Tiles.LAVA) continue;
                        int sx = (int) Math.round((cx * Chunk.SIZE + lx + 0.5 - camX) * TILE_PX);
                        BufferedImage glow = t == Tiles.TORCH ? torchGlow : lavaGlow;
                        g.drawImage(glow, sx - glow.getWidth() / 2, sy - glow.getHeight() / 2, null);
                    }
                }
            }
        }
    }

    private void drawWaypointBeacon(Graphics2D g, World world, int width, int height,
                                    double camX, double camY) {
        Waypoint wp = world.activeWaypoint();
        if (wp == null) return;
        int sx = (int) Math.round((wp.x - camX) * TILE_PX);
        int sy = (int) Math.round((wp.y - camY) * TILE_PX);
        if (sx < -40 || sx > width + 40 || sy < -40 || sy > height + 40) return;
        int pulse = 18 + (int) (Math.sin(world.tick * 0.08) * 3);
        g.setColor(argb(0xFFD65C, 170));
        g.setStroke(HOVER_STROKE);
        g.drawOval(sx - pulse, sy - pulse, pulse * 2, pulse * 2);
        g.setStroke(THIN_STROKE);
        g.fillRect(sx - 3, sy - 3, 6, 6);
        g.setColor(argb(0xFFF0A8, 220));
        g.fillRect(sx - 1, sy - 1, 2, 2);
    }

    private void drawWeather(Graphics2D g, int width, int height, World world) {
        World.Weather w = world.weather;
        int tick = world.tick;
        if (w == World.Weather.STORM) {
            g.setColor(STORM_TINT);
            g.fillRect(0, 0, width, height);
            if (world.lightningFlash > 0.02f) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
                        (float) Math.min(0.75, world.lightningFlash)));
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, width, height);
                g.setComposite(AlphaComposite.SrcOver);
            }
        } else if (w == World.Weather.RAIN) {
            g.setColor(argb(0x142334, 22));
            g.fillRect(0, 0, width, height);
        }
        if (w == World.Weather.CLEAR) return;
        boolean snow = world.biomeAt((int) Math.floor(world.player.x),
                (int) Math.floor(world.player.y)) == openworld.world.Biome.TUNDRA;
        int count = w == World.Weather.STORM ? 150 : 85;
        int speedY = w == World.Weather.STORM ? 18 : 12;
        g.setComposite(RAIN);
        g.setColor(snow ? SNOW_COLOR : RAIN_COLOR);
        for (int i = 0; i < count; i++) {
            double h1 = MathUtil.rand2(i, 11, 5151);
            double h2 = MathUtil.rand2(i, 29, 5151);
            int x = (int) Math.floor((h1 * width + tick * (3 + h2 * 4)) % width);
            int y = (int) Math.floor((h2 * height + tick * speedY * (0.7 + h1 * 0.6)) % height);
            if (snow) {
                g.fillRect(x, y, 3, 3);
            } else {
                g.drawLine(x, y, x - 3, y + (w == World.Weather.STORM ? 16 : 11));
            }
        }
        g.setComposite(AlphaComposite.SrcOver);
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
        g.setColor(color(legs));
        g.fillRect(sx - 3 * u, sy + 2 * u - bob + stride, 2 * u, 2 * u);
        g.fillRect(sx + u, sy + 2 * u - bob - stride, 2 * u, 2 * u);
        // Shoulders / tunic
        g.setColor(color(chest));
        g.fillRoundRect(sx - 4 * u, sy - 2 * u - bob, 8 * u, 5 * u, 3, 3);
        // Head & hair (overhead view)
        g.setColor(color(0xE8B98A));
        g.fillRoundRect(sx - 3 * u, sy - 4 * u - bob, 6 * u, 5 * u, 4, 4);
        g.setColor(color(helm));
        g.fillRoundRect(sx - 3 * u, sy - 4 * u - bob, 6 * u, 3 * u, 3, 3);
        // Eyes point in facing direction
        int ex = sx + p.facing * u;
        int ey = sy - u - bob + p.facingY * u;
        g.setColor(color(0x20232B));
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

    private void drawMob(Graphics2D g, Mob m, int width, int height,
                         double camX, double camY, int tick) {
        int sx = (int) Math.round((m.x - camX) * TILE_PX);
        int sy = (int) Math.round((m.y - camY) * TILE_PX);
        if (sx < -48 || sx > width + 48 || sy < -48 || sy > height + 48) return;
        int u = 3;
        int body = m.hurtFlash > 0 ? 0xFFFFFF : m.type.bodyColor;
        int head = m.hurtFlash > 0 ? 0xFFFFFF : m.type.headColor;
        int accent = m.type.accentColor;
        int wobble = Math.hypot(m.vx, m.vy) > 0.3 ? (int) (Math.sin(tick * 0.3 + m.x) * 1.5) : 0;

        drawShadow(g, sx, sy, (int) (m.width * TILE_PX), (int) (m.height * TILE_PX * 0.7));

        if (m.type == MobType.ZOMBIE || m.type == MobType.SKELETON) {
            g.setColor(color(m.type == MobType.SKELETON ? head : accent));
            g.fillRoundRect(sx - 3 * u, sy - 3 * u + wobble, 6 * u, 6 * u, 4, 4);
            g.setColor(color(body));
            g.fillRoundRect(sx - 4 * u, sy - 2 * u, 8 * u, 5 * u, 3, 3);
            g.setColor(color(head));
            g.fillRoundRect(sx - 3 * u, sy - 4 * u, 6 * u, 5 * u, 4, 4);
            g.setColor(color(0x141414));
            g.fillRect(sx + m.facing * u - 2, sy - u + m.facingY * u, 2, 2);
            g.fillRect(sx + m.facing * u + 2, sy - u + m.facingY * u, 2, 2);
            if (m.type == MobType.SKELETON) {
                g.setColor(color(0x9C713F));
                g.fillRect(sx + 3 * u, sy + u, u, 5);
            }
            return;
        }
        if (m.type == MobType.SLIME || m.type == MobType.BOOMER) {
            int sz = 4 * u;
            g.setColor(argb(m.hurtFlash > 0 ? 0xFFFFFF : body, m.type == MobType.SLIME ? 205 : 255));
            g.fillOval(sx - sz, sy - sz + wobble, sz * 2, sz * 2);
            g.setColor(color(accent));
            g.fillOval(sx - sz + 3, sy - sz + 3 + wobble, sz * 2 - 6, sz * 2 - 6);
            g.setColor(color(0x142014));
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
        g.setColor(color(accent));
        g.fillRect(sx - bw + 2, sy - bh + wobble, 3, 3);
        g.fillRect(sx + bw - 5, sy + bh - 5 + wobble, 3, 3);
        g.setColor(color(body));
        g.fillRoundRect(sx - bw, sy - bh + wobble, bw * 2, bh * 2, 7, 7);
        if (m.type == MobType.COW) {
            g.setColor(color(0xE8E0D5));
            g.fillRect(sx - bw + 5, sy - bh + 3 + wobble, 4, 4);
            g.fillRect(sx + 2, sy + 2 + wobble, 4, 4);
        } else if (m.type == MobType.SHEEP) {
            g.setColor(color(0xF7F5EE));
            g.fillRoundRect(sx - bw + 3, sy - bh + 3 + wobble, bw * 2 - 6, bh * 2 - 6, 6, 6);
        }
        int hx = sx + m.facing * (bw - u);
        int hy = sy + m.facingY * (bh - u) + wobble;
        g.setColor(color(head));
        g.fillRoundRect(hx - 2 * u, hy - 2 * u, 4 * u, 4 * u, 4, 4);
        g.setColor(color(0x1A1A1A));
        g.fillRect(hx + m.facing * 2 - 1, hy + m.facingY * 2 - 1, 2, 2);
    }

    private static Color argb(int rgb, int alpha) {
        return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha);
    }

    private void drawCracks(Graphics2D g, int sx, int sy, double progress) {
        int steps = (int) (progress * 7);
        g.setColor(new Color(20, 20, 20, 170));
        g.setStroke(HOVER_STROKE);
        for (int i = 0; i < steps; i++) {
            int x1 = sx + (int) (MathUtil.rand2(i, 1, 4242) * TILE_PX);
            int y1 = sy + (int) (MathUtil.rand2(i, 2, 4242) * TILE_PX);
            int x2 = MathUtil.clamp((int) (x1 + (MathUtil.rand2(i, 3, 4242) - 0.5) * 22), sx, sx + TILE_PX);
            int y2 = MathUtil.clamp((int) (y1 + (MathUtil.rand2(i, 4, 4242) - 0.5) * 22), sy, sy + TILE_PX);
            g.drawLine(x1, y1, x2, y2);
        }
        g.setStroke(THIN_STROKE);
    }
}
