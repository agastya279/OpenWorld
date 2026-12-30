package openworld.entity;

import openworld.core.ItemStack;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.util.MathUtil;

import java.io.Serializable;

/** A dropped item entity that bounces, floats and magnetizes toward the player. */
public final class DroppedItem implements Serializable {
    private static final long serialVersionUID = 1L;
    public double x, y, vx, vy;
    public ItemStack stack;
    public double age = 0;
    public double bob;
    public boolean dead;

    public DroppedItem(double x, double y, ItemStack stack, double throwVx, double throwVy) {
        this.x = x; this.y = y;
        this.stack = stack;
        this.vx = throwVx;
        this.vy = throwVy;
        this.bob = MathUtil.rand2((int) (x * 10), (int) (y * 10), 77) * 6.28;
    }

    public void update(double dt, World world) {
        if (dead || stack.isEmpty()) { dead = true; return; }
        age += dt;
        bob += dt * 4;
        Player p = world.player;
        double dx = p.x - x, dy = (p.y - 0.8) - y;
        double dist = Math.hypot(dx, dy);
        if (age > 0.35 && !p.dead && dist < 3.0) {
            double pull = 16 * dt;
            vx += (dx / Math.max(0.1, dist)) * pull;
            vy += (dy / Math.max(0.1, dist)) * pull;
        } else {
            vy += 22 * dt;
            vx *= 0.90;
        }
        vx = MathUtil.clamp(vx, -12, 12);
        vy = MathUtil.clamp(vy, -15, 15);

        // Simple tile collision
        double nx = x + vx * dt;
        int tx = (int) Math.floor(nx);
        if (!Tiles.isSolid(world.getTile(tx, (int) Math.floor(y)))) x = nx;
        else vx = -vx * 0.3;

        double ny = y + vy * dt;
        int ty = (int) Math.floor(ny - 0.08);
        if (!openworld.core.Tiles.isSolid(world.getTile((int) Math.floor(x), ty))) {
            y = ny;
        } else {
            y = ty;
            vy = Math.abs(vy) > 1.5 ? -vy * 0.28 : 0;
            vx *= 0.7;
        }
        if (y > World.HEIGHT + 10) dead = true;

        if (age > 0.4 && !p.dead && dist < 0.95) {
            int left = p.inventory.addItem(stack.itemId, stack.count);
            if (left < stack.count) {
                world.onPickup(stack.itemId, stack.count - left);
                stack.count = left;
                if (left <= 0) dead = true;
            }
        }
    }
}
