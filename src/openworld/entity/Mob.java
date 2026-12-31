package openworld.entity;

import openworld.core.Items;
import openworld.core.World;
import openworld.util.MathUtil;

import java.io.Serializable;

/** Autonomous passive and hostile mobs with top-down chase/wander/flee AI. */
public final class Mob extends Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    public final MobType type;
    public double health;
    public double wanderTimer = 0;
    public double wanderDir = 1;
    public double wanderDirY = 0;
    public double attackCooldown = 0;
    public double hurtFlash = 0;
    public double fuse = -1;
    public double burnTimer = 0;
    public double fleeTimer = 0;

    public Mob(MobType type, double x, double y) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.width = type.width;
        this.height = Math.min(type.width, type.height);
        this.health = type.maxHealth;
        this.facing = MathUtil.rand2((int) x, (int) y, 991) < 0.5 ? -1 : 1;
    }

    public void update(double dt, World world) {
        if (dead) return;
        attackCooldown = Math.max(0, attackCooldown - dt);
        hurtFlash = Math.max(0, hurtFlash - dt);
        fleeTimer = Math.max(0, fleeTimer - dt);

        Player p = world.player;
        double dx = p.x - x;
        double dy = p.y - y;
        double dist = Math.max(0.001, Math.hypot(dx, dy));
        boolean sees = !p.dead && dist < type.detectRange;
        double ux = dx / dist, uy = dy / dist;

        double mx = 0, my = 0;
        if (type.hostile && sees) {
            facing = dx >= 0 ? 1 : -1;
            facingY = dy >= 0 ? 1 : -1;
            if (type == MobType.BOOMER && dist < 2.8) {
                if (fuse < 0) fuse = 1.1;
            } else {
                fuse = -1;
                if (type == MobType.SKELETON) {
                    if (dist > 5.0) { mx = ux; my = uy; }
                    else if (dist < 3.0) { mx = -ux; my = -uy; }
                    if (dist < 11 && attackCooldown <= 0) {
                        attackCooldown = 2.0;
                        world.spawnArrow(x, y, ux * 14, uy * 14, type.damage, false);
                    }
                } else {
                    if (dist > 1.1) { mx = ux; my = uy; }
                    if (dist < 1.45 && attackCooldown <= 0) {
                        attackCooldown = 1.1;
                        world.damagePlayer(type.damage, type.name);
                        p.vx += ux * 4.5;
                        p.vy += uy * 4.5;
                        world.onMobAttack(this);
                    }
                }
            }
        } else if (fleeTimer > 0) {
            mx = -ux;
            my = -uy;
            facing = mx >= 0 ? 1 : -1;
            facingY = my >= 0 ? 1 : -1;
        } else {
            wanderTimer -= dt;
            if (wanderTimer <= 0) {
                wanderTimer = 1.4 + MathUtil.rand2((int) x, world.tick, 17) * 2.8;
                double a = MathUtil.rand2((int) x, (int) y, world.tick + 19) * Math.PI * 2;
                wanderDir = Math.cos(a);
                wanderDirY = Math.sin(a);
                if (Math.abs(wanderDir) > 0.2) facing = wanderDir > 0 ? 1 : -1;
                if (Math.abs(wanderDirY) > 0.2) facingY = wanderDirY > 0 ? 1 : -1;
            }
            if (wanderTimer > 0.4) { mx = wanderDir; my = wanderDirY; }
        }

        if (type == MobType.SLIME && MathUtil.rand2((int) x, world.tick, 41) < 0.015) {
            vx += ux * 4;
            vy += uy * 4;
        }

        double speed = (type.hostile && sees ? type.speed : type.speed * 0.55);
        if (inWater) speed *= 0.55;
        vx += MathUtil.clamp(mx * speed - vx, -20 * dt, 20 * dt);
        vy += MathUtil.clamp(my * speed - vy, -20 * dt, 20 * dt);

        // Hostile mobs burn in direct overhead daylight (unless under tree cover)
        if (type.hostile && type != MobType.SLIME && world.isDaylight() && world.skyExposed((int) x, (int) y)) {
            burnTimer += dt;
            if (burnTimer >= 1.0) {
                burnTimer = 0;
                damage(2, world, null);
            }
        } else burnTimer = 0;

        if (fuse >= 0) {
            fuse -= dt;
            if (fuse <= 0) {
                world.explode(x, y, 2.6, 8);
                dead = true;
                return;
            }
        }

        physics(dt, world);

        if (Math.hypot(x - p.x, y - p.y) > 110) dead = true;
    }

    public double damage(double amount, World world, Object attacker) {
        health -= amount;
        hurtFlash = 0.25;
        fleeTimer = 1.6;
        if (health <= 0 && !dead) {
            dead = true;
            dropLoot(world);
            if (attacker == world.player) {
                world.player.mobsKilled++;
                world.player.addXP(type.xp);
                world.onMobKilled(this);
            }
        }
        return amount;
    }

    private void dropLoot(World world) {
        for (int id : type.drops) {
            int count = 1;
            if (id == Items.ARROW) count = 2;
            if (id == Items.WOOL || id == Items.FEATHER) count = 1 + (int) (MathUtil.rand2((int) x, (int) y, 555) * 2);
            world.spawnDropAt(x, y, new openworld.core.ItemStack(id, count));
        }
    }
}
