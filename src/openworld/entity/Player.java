package openworld.entity;

import openworld.core.GameMode;
import openworld.core.InputState;
import openworld.core.Inventory;
import openworld.core.Item;
import openworld.core.ItemStack;
import openworld.core.Items;
import openworld.core.World;
import openworld.util.MathUtil;

/** The player: movement, health, hunger, XP, combat timers and mode-dependent rules. */
public final class Player extends Entity {
    private static final long serialVersionUID = 1L;

    public final Inventory inventory = new Inventory();
    public double health = 20;
    public double hunger = 20;
    public int xp = 0;
    public int level = 1;
    public boolean flying = false;
    public boolean sprinting = false;
    public double attackCooldown = 0;
    public double hurtTimer = 0;
    public double swingTimer = 0;
    public double starvationTimer = 0;
    public double regenTimer = 0;
    public double lavaTimer = 0;
    public int blocksPlaced = 0;
    public int blocksMined = 0;
    public int mobsKilled = 0;
    public int spawnX, spawnY;
    public String name = "Adventurer";

    public Player() {
        width = 0.72;
        height = 1.8;
    }

    public int maxHealth() { return Math.min(40, 20 + 2 * (level - 1)); }
    public int xpToNext() { return 20 + (level - 1) * 12; }

    public void spawnAt(int x, int y) {
        this.x = x + 0.5;
        this.y = y;
        this.spawnX = x;
        this.spawnY = y;
        vx = vy = 0;
    }

    public void update(double dt, World world, InputState in) {
        GameMode mode = world.mode;
        attackCooldown = Math.max(0, attackCooldown - dt);
        hurtTimer = Math.max(0, hurtTimer - dt);
        swingTimer = Math.max(0, swingTimer - dt);
        if (dead) return;

        double targetVx = 0;
        if (in.left) targetVx -= 1;
        if (in.right) targetVx += 1;
        if (targetVx != 0) facing = targetVx > 0 ? 1 : -1;

        sprinting = in.sprint && targetVx != 0 && !in.down && (hunger > 6 || !mode.hungerDrain);
        double speed = flying ? 9.0 : (sprinting ? 7.0 : 4.7);
        if (inWater) speed *= 0.62;
        double accel = onGround || flying ? 28 : 12;
        vx += MathUtil.clamp(targetVx * speed - vx, -accel * dt, accel * dt);

        if (flying) {
            double targetVy = 0;
            if (in.jump || in.up) targetVy -= 8.0;
            if (in.down || in.flyDown) targetVy += 8.0;
            vy += MathUtil.clamp(targetVy - vy, -30 * dt, 30 * dt);
            onGround = false;
        } else if (in.jump && (onGround || inWater)) {
            vy = inWater ? -6.2 : -9.4;
            onGround = false;
            wasInAir = true;
            fallStartY = y;
        }

        physics(dt, world);

        // Survival upkeep
        if (mode.hungerDrain) {
            double drain = (sprinting ? 0.055 : 0.012) * dt + (in.jump && onGround ? 0.02 : 0);
            hunger = Math.max(0, hunger - drain);
            if (hunger <= 0) {
                starvationTimer += dt;
                if (starvationTimer >= 4.0) {
                    starvationTimer = 0;
                    damage(1.0, world, "starvation");
                }
            } else {
                starvationTimer = 0;
            }
        }
        if (mode.regenerative || hunger >= 17) {
            regenTimer += dt;
            double interval = mode.regenerative ? 0.8 : 1.6;
            if (regenTimer >= interval) {
                regenTimer = 0;
                heal(1);
            }
        } else {
            regenTimer = 0;
        }
        if (inLava) {
            lavaTimer += dt;
            if (lavaTimer >= 0.5) {
                lavaTimer = 0;
                damage(3, world, "lava");
            }
        } else lavaTimer = 0;
    }

    @Override
    protected void onLanded(double fallDistance, World world) {
        if (fallDistance > 4.0) {
            double dmg = (fallDistance - 3.0) * 1.6;
            damage(dmg, world, "fall");
            world.onPlayerHurt("fall");
        }
    }

    @Override
    protected void onLava(World world) {
        lavaTimer += 0.05;
    }

    public double damage(double raw, World world, String source) {
        if (dead || world.mode.invulnerable) return 0;
        double reduction = Math.min(0.75, inventory.totalDefense() * 0.035);
        double amount = "fall".equals(source) || "starvation".equals(source)
                ? raw : Math.max(0.5, raw * (1 - reduction));
        health -= amount;
        hurtTimer = 0.4;
        if (health <= 0) {
            health = 0;
            dead = true;
            world.onPlayerDeath(source);
        }
        return amount;
    }

    public void heal(double amount) {
        if (!dead) health = Math.min(maxHealth(), health + amount);
    }

    public void addXP(int amount) {
        if (amount <= 0) return;
        xp += amount;
        while (xp >= xpToNext()) {
            xp -= xpToNext();
            level++;
            heal(4);
        }
    }

    public boolean eat() {
        ItemStack held = inventory.held();
        if (held.isEmpty()) return false;
        Item item = held.item();
        if (!item.isFood() || (hunger >= 20 && item.id != Items.GOLDEN_APPLE)) return false;
        hunger = Math.min(20, hunger + item.food);
        if (item.id == Items.GOLDEN_APPLE) heal(4);
        inventory.consumeHeld(1);
        return true;
    }

    public boolean canAttack() { return attackCooldown <= 0; }
    public void startAttack() { attackCooldown = 0.42; swingTimer = 0.28; }
}
