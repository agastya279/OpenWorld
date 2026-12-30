package openworld.entity;

import openworld.core.Tiles;
import openworld.core.World;
import openworld.util.MathUtil;

import java.io.Serializable;

/** Base entity with AABB tile collision and gravity. Coordinates: x = center, y = feet. */
public abstract class Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    public double x, y, vx, vy;
    public double width = 0.8, height = 1.8;
    public boolean onGround, inWater, inLava, dead;
    public int facing = 1;
    public double fallStartY;
    public boolean wasInAir;

    public double left() { return x - width / 2; }
    public double right() { return x + width / 2; }
    public double top() { return y - height; }
    public double bottom() { return y; }

    public boolean overlaps(Entity other) {
        return left() < other.right() && right() > other.left()
                && top() < other.bottom() && bottom() > other.top();
    }

    /** Applies gravity, buoyancy and axis-separated tile collision. */
    public void physics(double dt, World world) {
        int feetTile = (int) Math.floor(y - 0.05);
        int midTile = (int) Math.floor(y - height * 0.45);
        inWater = Tiles.isLiquid(world.getTile((int) Math.floor(x), feetTile))
                || Tiles.isLiquid(world.getTile((int) Math.floor(x), midTile));
        inLava = world.getTile((int) Math.floor(x), feetTile) == Tiles.LAVA
                || world.getTile((int) Math.floor(x), midTile) == Tiles.LAVA;

        double gravity = inWater ? 7.0 : 26.0;
        vy += gravity * dt;
        if (inWater) {
            vy = MathUtil.clamp(vy, -5.0, 3.2);
            vy *= 0.92;
            vx *= 0.93;
        }
        vy = MathUtil.clamp(vy, -40, 40);

        boolean groundedBefore = onGround;
        onGround = false;
        moveX(vx * dt, world);
        moveY(vy * dt, world);

        if (!onGround) {
            if (!wasInAir) fallStartY = y;
            wasInAir = true;
        } else {
            if (!groundedBefore && wasInAir && !inWater) onLanded(y - fallStartY, world);
            wasInAir = false;
        }
        if (inLava) onLava(world);
    }

    private void moveX(double dx, World world) {
        if (dx == 0) return;
        int steps = Math.max(1, (int) Math.ceil(Math.abs(dx) / 0.35));
        double step = dx / steps;
        for (int i = 0; i < steps; i++) {
            double nextX = x + step;
            double nl = nextX - width / 2, nr = nextX + width / 2;
            int minY = (int) Math.floor(top() + 0.02);
            int maxY = (int) Math.floor(bottom() - 0.02);
            boolean blocked = false;
            int hitX = 0;
            for (int ty = minY; ty <= maxY && !blocked; ty++) {
                hitX = step > 0 ? (int) Math.floor(nr - 0.001) : (int) Math.floor(nl);
                if (Tiles.isSolid(world.getTile(hitX, ty))) blocked = true;
            }
            if (blocked) {
                x = step > 0 ? hitX - width / 2 - 0.0005 : hitX + 1 + width / 2 + 0.0005;
                vx = 0;
                return;
            }
            x = nextX;
        }
    }

    private void moveY(double dy, World world) {
        if (dy == 0) return;
        int steps = Math.max(1, (int) Math.ceil(Math.abs(dy) / 0.35));
        double step = dy / steps;
        for (int i = 0; i < steps; i++) {
            double nextY = y + step;
            double nt = nextY - height, nb = nextY;
            int minX = (int) Math.floor(left() + 0.02);
            int maxX = (int) Math.floor(right() - 0.02);
            boolean blocked = false;
            int hitY = 0;
            for (int tx = minX; tx <= maxX && !blocked; tx++) {
                if (step > 0) {
                    hitY = (int) Math.floor(nb - 0.001);
                } else {
                    hitY = (int) Math.floor(nt);
                }
                if (Tiles.isSolid(world.getTile(tx, hitY))) blocked = true;
            }
            if (blocked) {
                if (step > 0) { y = hitY; onGround = true; }
                else { y = hitY + 1.0 + height; }
                vy = 0;
                return;
            }
            y = nextY;
        }
    }

    protected void onLanded(double fallDistance, World world) {}
    protected void onLava(World world) {}
}
