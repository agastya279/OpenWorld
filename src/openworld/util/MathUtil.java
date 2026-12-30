package openworld.util;

public final class MathUtil {
    private MathUtil() {}

    public static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }
    public static double clamp(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }
    public static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    public static double smoothstep(double t) { return t * t * (3 - 2 * t); }

    public static long hash2(int x, int y, long seed) {
        long h = (long) x * 0x27D4EB2DL ^ (long) y * 0x165667B1L ^ seed;
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return h ^ (h >>> 33);
    }

    /** Deterministic double in [0,1) for integer coordinates. */
    public static double rand2(int x, int y, long seed) {
        return (hash2(x, y, seed) >>> 11) * (1.0 / (1L << 53));
    }
}
