package com.morescript.api.noise;

public final class NoiseUtil {

    private static final long HASH_MAGIC1 = -7780070369190649579L;
    private static final long HASH_MAGIC2 = -4122717479864870507L;
    private static final long HASH_MAGIC3 = 6364136223846793005L;
    private static final long HASH_MAGIC4 = 1442695040888963407L;
    private static final long HASH_MAGIC5 = 7820043171685935427L;
    private static final long HASH_MASK = 0x7FFFFFFFFFFFFFFFL;
    private static final double HASH_NORM = 1.0 / (double) HASH_MASK;

    private static long mix64(long x) {
        x = (x ^ (x >>> 30)) * 0xBF58476D1CE4E5B9L;
        x = (x ^ (x >>> 27)) * 0x94D049BB133111EBL;
        x = x ^ (x >>> 31);
        return x;
    }

    public static double hash(double x, double y, double z, long seed) {
        double v = x * 127.1 + y * 311.7 + z * 74.7;
        long xi = Double.doubleToRawLongBits(v);
        xi ^= seed * HASH_MAGIC1;
        xi = mix64(xi);
        if (xi == 0) xi = HASH_MAGIC3;
        return (double) (xi & HASH_MASK) * HASH_NORM;
    }

    public static int floorToInt(double v) {
        int i = (int) v;
        return v < (double) i ? i - 1 : i;
    }

    public static double smootherstep(double t) {
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    public static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
