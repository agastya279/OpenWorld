package openworld.entity;

import openworld.core.GameMode;
import openworld.core.InputState;
import openworld.core.Inventory;
import openworld.core.Item;
import openworld.core.ItemStack;
import openworld.core.Items;
import openworld.core.World;
import openworld.util.MathUtil;

/** The player: 4-directional overhead movement, health, hunger, XP and combat timers. */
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
        width = 0.62;
        height = 0.62;
    }

    public int maxHealth() { return Math.min(40, 20 + 2 * (level - 1)); }
    public int xpToNext() { return 20 + (level - 1) * 12; }

    public void spawnAt(int x, int y) {
        this.x = x + 0.5;
        this.y = y + 0.5;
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

        double dx = (in.right ? 1 : 0) - (in.left ? 1 : 0);
        double dy = (in.down ? 1 : 0) - (in.up ? 1 : 0);
        double mag = Math.hypot(dx, dy);
        if (mag > 0) { dx /= mag; dy /= mag; }
        if (dx != 0) facing = dx > 0 ? 1 : -1;
        if (dy != 0) facingY = dy > 0 ? 1 : -1;
        if (dx != 0 && dy == 0) facingY = 0;

        sprinting = in.sprint && mag > 0 && (hunger > 6 || !mode.hungerDrain);
        double speed = flying ? 8.5 : (sprinting ? 6.8 : 4.7);
        if (inWater) speed *= 0.62;
        double accel = 32;
        vx += MathUtil.clamp(dx * speed - vx, -accel * dt, accel * dt);
        vy += MathUtil.clamp(dy * speed - vy, -accel * dt, accel * dt);

        physics(dt, world);

        if (mode.hungerDrain) {
            double drain = (sprinting ? 0.055 : 0.012) * dt;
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
    protected void onLava(World world) {
        lavaTimer += 0.05;
    }

    public double damage(double raw, World world, String source) {
        if (dead || world.mode.invulnerable) return 0;
        double reduction = Math.min(0.75, inventory.totalDefense() * 0.035);
        double amount = "starvation".equals(source) ? raw : Math.max(0.5, raw * (1 - reduction));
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
