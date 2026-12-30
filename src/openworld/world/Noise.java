package openworld.world;

import openworld.util.MathUtil;

/** Seeded 2D value noise with fractal Brownian motion. */
public final class Noise {
    private final long seed;

    public Noise(long seed) { this.seed = seed; }

    public double value(double x, double y) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        double xf = x - xi, yf = y - yi;
        double u = MathUtil.smoothstep(xf);
        double v = MathUtil.smoothstep(yf);
        double a = MathUtil.rand2(xi, yi, seed);
        double b = MathUtil.rand2(xi + 1, yi, seed);
        double c = MathUtil.rand2(xi, yi + 1, seed);
        double d = MathUtil.rand2(xi + 1, yi + 1, seed);
        return MathUtil.lerp(MathUtil.lerp(a, b, u), MathUtil.lerp(c, d, u), v);
    }

    public double fbm(double x, double y, int octaves) {
        return fbm(x, y, octaves, 2.0, 0.5);
    }

    public double fbm(double x, double y, int octaves, double lacunarity, double gain) {
        double sum = 0, amp = 1, norm = 0, freq = 1;
        for (int i = 0; i < octaves; i++) {
            sum += value(x * freq, y * freq) * amp;
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
        }
        return sum / norm;
    }

    public double ridged(double x, double y, int octaves) {
        double sum = 0, amp = 1, norm = 0, freq = 1;
        for (int i = 0; i < octaves; i++) {
            double n = 1.0 - Math.abs(value(x * freq, y * freq) * 2 - 1);
            sum += n * n * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.0;
        }
        return sum / norm;
    }
}
