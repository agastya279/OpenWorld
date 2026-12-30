package openworld.entity;

import openworld.core.Items;
import openworld.core.World;
import openworld.util.MathUtil;

import java.io.Serializable;

/** Autonomous passive and hostile mobs with simple chase/wander/flee AI. */
public final class Mob extends Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    public final MobType type;
    public double health;
    public double wanderTimer = 0;
    public double wanderDir = 1;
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
        this.height = type.height;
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
        double dist = Math.hypot(dx, dy);
        boolean sees = !p.dead && dist < type.detectRange;

        double moveDir = 0;
        boolean jump = false;

        if (type.hostile && sees) {
            facing = dx >= 0 ? 1 : -1;
            if (type == MobType.BOOMER && dist < 3.0) {
                moveDir = 0;
                if (fuse < 0) fuse = 1.1;
            } else {
                fuse = -1;
                if (Math.abs(dx) > (type == MobType.SKELETON ? 4.0 : 0.9)) {
                    moveDir = Math.signum(dx);
                }
                if (type == MobType.SKELETON && dist < 11 && attackCooldown <= 0) {
                    attackCooldown = 2.0;
                    world.spawnArrow(x, y - height * 0.7,
                            dx / Math.max(0.1, dist) * 14, -2.5, type.damage, false);
                } else if (type != MobType.SKELETON && dist < 1.65 && Math.abs(dy) < 1.6
                        && attackCooldown <= 0) {
                    attackCooldown = 1.1;
                    world.damagePlayer(type.damage, type.name);
                    p.vx += Math.signum(dx) * 4;
                    p.vy -= 3;
                    world.onMobAttack(this);
                }
                if (dx * facing > 0 && onGround && MathUtil.rand2((int) x, world.tick, 31) < 0.05) jump = true;
            }
        } else if (fleeTimer > 0) {
            moveDir = -facing;
            if (onGround) jump = true;
        } else {
            wanderTimer -= dt;
            if (wanderTimer <= 0) {
                wanderTimer = 1.5 + MathUtil.rand2((int) x, world.tick, 17) * 3;
                wanderDir = MathUtil.rand2((int) x, world.tick, 19) < 0.5 ? -1 : 1;
                if (wanderDir != 0) facing = wanderDir > 0 ? 1 : -1;
            }
            if (wanderTimer > 0.4) moveDir = wanderDir;
        }

        if (type == MobType.SLIME && onGround && MathUtil.rand2((int) x, world.tick, 41) < 0.03) {
            vy = -8;
            onGround = false;
        }

        double speed = (type.hostile && sees ? type.speed : type.speed * 0.55);
        if (inWater) speed *= 0.55;
        vx += MathUtil.clamp(moveDir * speed - vx, -20 * dt, 20 * dt);
        if (jump && onGround) {
            vy = -8.5;
            onGround = false;
        }

        // Hostile mobs burn in direct daylight
        if (type.hostile && type != MobType.SLIME && world.isDaylight() && world.skyExposed((int) x, (int) (y - 1))) {
            burnTimer += dt;
            if (burnTimer >= 1.0) {
                burnTimer = 0;
                damage(2, world, null);
            }
        } else burnTimer = 0;

        if (fuse >= 0) {
            fuse -= dt;
            if (fuse <= 0) {
                world.explode(x, y - 0.8, 2.6, 8);
                dead = true;
                return;
            }
        }

        physics(dt, world);

        if (Math.abs(x - p.x) > 110 || y > World.HEIGHT + 20) dead = true;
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
            world.spawnDropAt(x, y - 0.5, new openworld.core.ItemStack(id, count));
        }
    }
}
