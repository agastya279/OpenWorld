package openworld.entity;

import openworld.core.ItemStack;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.util.MathUtil;

import java.io.Serializable;

/** A dropped item that drifts, collides with obstacles and magnetizes toward the player. */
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
        if (age > 120) { dead = true; return; }
        bob += dt * 4;
        Player p = world.player;
        double dx = p.x - x, dy = p.y - y;
        double dist = Math.hypot(dx, dy);
        if (age > 0.30 && !p.dead && dist < 3.0) {
            double pull = 18 * dt;
            vx += (dx / Math.max(0.1, dist)) * pull;
            vy += (dy / Math.max(0.1, dist)) * pull;
        } else {
            double damp = Math.pow(0.86, dt * 60);
            vx *= damp;
            vy *= damp;
        }
        vx = MathUtil.clamp(vx, -12, 12);
        vy = MathUtil.clamp(vy, -12, 12);

        double nx = x + vx * dt;
        int ty = (int) Math.floor(y);
        int hitX = (int) Math.floor(nx + Math.signum(vx) * 0.16);
        if (!Tiles.isSolid(world.getTile(hitX, ty))) x = nx;
        else vx = -vx * 0.3;

        double ny = y + vy * dt;
        int tx = (int) Math.floor(x);
        int hitY = (int) Math.floor(ny + Math.signum(vy) * 0.16);
        if (!Tiles.isSolid(world.getTile(tx, hitY))) y = ny;
        else vy = -vy * 0.3;

        if (age > 0.35 && !p.dead && dist < 0.95) {
            int left = p.inventory.addItem(stack.itemId, stack.count);
            if (left < stack.count) {
                world.onPickup(stack.itemId, stack.count - left);
                stack.count = left;
                if (left <= 0) dead = true;
            }
        }
    }
}
