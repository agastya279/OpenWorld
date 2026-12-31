package openworld.entity;

import openworld.core.Tiles;
import openworld.core.World;

import java.io.Serializable;

/** Base entity with AABB tile collision in a top-down world. Coordinates: x, y = center. */
public abstract class Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    public double x, y, vx, vy;
    public double width = 0.68, height = 0.68;
    public boolean onGround, inWater, inLava, dead;
    public int facing = 1, facingY = 0;
    public double fallStartY;
    public boolean wasInAir;

    public double left() { return x - width / 2; }
    public double right() { return x + width / 2; }
    public double top() { return y - height / 2; }
    public double bottom() { return y + height / 2; }

    public boolean overlaps(Entity other) {
        return left() < other.right() && right() > other.left()
                && top() < other.bottom() && bottom() > other.top();
    }

    /** Axis-separated AABB collision; no gravity in overhead view. */
    public void physics(double dt, World world) {
        int tx = (int) Math.floor(x), ty = (int) Math.floor(y);
        int t = world.getTile(tx, ty);
        int tl = world.getTile((int) Math.floor(left()), (int) Math.floor(top()));
        int tr = world.getTile((int) Math.floor(right()), (int) Math.floor(top()));
        int bl = world.getTile((int) Math.floor(left()), (int) Math.floor(bottom()));
        int br = world.getTile((int) Math.floor(right()), (int) Math.floor(bottom()));
        inWater = Tiles.isLiquid(t) || Tiles.isLiquid(tl) || Tiles.isLiquid(tr)
                || Tiles.isLiquid(bl) || Tiles.isLiquid(br);
        inLava = t == Tiles.LAVA || tl == Tiles.LAVA || tr == Tiles.LAVA
                || bl == Tiles.LAVA || br == Tiles.LAVA;

        if (inWater) {
            double damp = Math.pow(0.90, dt * 60);
            vx *= damp;
            vy *= damp;
        }
        onGround = false;
        moveX(vx * dt, world);
        moveY(vy * dt, world);
        if (inLava) onLava(world);
    }

    private void moveX(double dx, World world) {
        if (dx == 0) return;
        int steps = Math.max(1, (int) Math.ceil(Math.abs(dx) / 0.30));
        double step = dx / steps;
        for (int i = 0; i < steps; i++) {
            double nx = x + step;
            int minY = (int) Math.floor(top() + 0.02);
            int maxY = (int) Math.floor(bottom() - 0.02);
            int hitX = step > 0 ? (int) Math.floor(nx + width / 2 - 0.001)
                    : (int) Math.floor(nx - width / 2);
            boolean blocked = false;
            for (int ty = minY; ty <= maxY && !blocked; ty++) {
                if (Tiles.isSolid(world.getTile(hitX, ty))) blocked = true;
            }
            if (blocked) {
                x = step > 0 ? hitX - width / 2 - 0.0005 : hitX + 1 + width / 2 + 0.0005;
                vx = 0;
                return;
            }
            x = nx;
        }
    }

    private void moveY(double dy, World world) {
        if (dy == 0) return;
        int steps = Math.max(1, (int) Math.ceil(Math.abs(dy) / 0.30));
        double step = dy / steps;
        for (int i = 0; i < steps; i++) {
            double ny = y + step;
            int minX = (int) Math.floor(left() + 0.02);
            int maxX = (int) Math.floor(right() - 0.02);
            int hitY = step > 0 ? (int) Math.floor(ny + height / 2 - 0.001)
                    : (int) Math.floor(ny - height / 2);
            boolean blocked = false;
            for (int tx = minX; tx <= maxX && !blocked; tx++) {
                if (Tiles.isSolid(world.getTile(tx, hitY))) blocked = true;
            }
            if (blocked) {
                y = step > 0 ? hitY - height / 2 - 0.0005 : hitY + 1 + height / 2 + 0.0005;
                vy = 0;
                return;
            }
            y = ny;
        }
    }

    protected void onLava(World world) {}
}
