package openworld.entity;

import java.io.Serializable;

/** Short-lived visual particle for block breaking, hits and explosions. */
public final class Particle implements Serializable {
    private static final long serialVersionUID = 1L;
    public double x, y, vx, vy;
    public double life, maxLife;
    public int color;
    public double size;
    public boolean gravity = false;

    public Particle(double x, double y, double vx, double vy, double life, int color, double size) {
        this.x = x; this.y = y; this.vx = vx; this.vy = vy;
        this.life = life; this.maxLife = life;
        this.color = color; this.size = size;
    }

    public void update(double dt) {
        life -= dt;
        if (gravity) vy += 18 * dt;
        x += vx * dt;
        y += vy * dt;
        double damp = Math.pow(0.94, dt * 60);
        vx *= damp;
        vy *= damp;
    }
}
