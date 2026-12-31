package openworld.entity;

import openworld.core.Tiles;
import openworld.core.World;

import java.io.Serializable;

/** Arrows fired by skeletons or the player. */
public final class Projectile implements Serializable {
    private static final long serialVersionUID = 1L;
    public double x, y, vx, vy;
    public double damage;
    public boolean fromPlayer;
    public double life = 4;
    public boolean dead;

    public Projectile(double x, double y, double vx, double vy, double damage, boolean fromPlayer) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy;
        this.damage = damage; this.fromPlayer = fromPlayer;
    }

    public void update(double dt, World world) {
        if (dead) return;
        life -= dt;
        x += vx * dt;
        y += vy * dt;
        vx *= 0.996;
        vy *= 0.996;
        int tx = (int) Math.floor(x), ty = (int) Math.floor(y);
        if (life <= 0 || Tiles.isSolid(world.getTile(tx, ty))) {
            dead = true;
            world.particles(x, y, 5, 0xD8C9A0);
            return;
        }
        if (fromPlayer) {
            for (Mob m : world.mobs) {
                if (m.dead) continue;
                if (x >= m.left() && x <= m.right() && y >= m.top() && y <= m.bottom()) {
                    m.damage(damage, world, world.player);
                    m.vx += Math.signum(vx) * 3;
                    dead = true;
                    world.onArrowHit();
                    return;
                }
            }
        } else if (!world.player.dead) {
            Player p = world.player;
            if (x >= p.left() && x <= p.right() && y >= p.top() && y <= p.bottom()) {
                world.damagePlayer(damage, "Skeleton");
                dead = true;
                return;
            }
        }
    }
}
