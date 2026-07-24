package com.morescript.api.color;

public final class ColorUtil {

    private ColorUtil() {}

    public static int clamp(int lo, int v, int hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }

    public static int labToRgb(double L, double a, double b) {
        double fy = (L + 16) / 116;
        double fx = a / 500 + fy;
        double fz = fy - b / 200;
        double fx3 = fx * fx * fx;
        double fz3 = fz * fz * fz;
        double x = (fx3 > 0.008856) ? fx3 : (fx - 16.0 / 116) / 7.787;
        double y = (L > 8) ? Math.pow((L + 16) / 116, 3) : L / 903.3;
        double z = (fz3 > 0.008856) ? fz3 : (fz - 16.0 / 116) / 7.787;
        x *= 0.95047;
        z *= 1.08883;
        double r = 3.2406 * x - 1.5372 * y - 0.4986 * z;
        double g = -0.9689 * x + 1.8758 * y + 0.0415 * z;
        double bVal = 0.0557 * x - 0.2040 * y + 1.0570 * z;
        r = (r > 0.0031308) ? 1.055 * Math.pow(r, 1 / 2.4) - 0.055 : 12.92 * r;
        g = (g > 0.0031308) ? 1.055 * Math.pow(g, 1 / 2.4) - 0.055 : 12.92 * g;
        bVal = (bVal > 0.0031308) ? 1.055 * Math.pow(bVal, 1 / 2.4) - 0.055 : 12.92 * bVal;
        int ri = clamp(0, (int) Math.round(r * 255), 255);
        int gi = clamp(0, (int) Math.round(g * 255), 255);
        int bi = clamp(0, (int) Math.round(bVal * 255), 255);
        return (ri << 16) | (gi << 8) | bi;
    }

    public static net.minecraft.util.math.Vec3d rgbToLab(int rgb) {
        double r = ((rgb >> 16) & 0xFF) / 255.0;
        double g = ((rgb >> 8) & 0xFF) / 255.0;
        double b = (rgb & 0xFF) / 255.0;
        r = (r > 0.04045) ? Math.pow((r + 0.055) / 1.055, 2.4) : r / 12.92;
        g = (g > 0.04045) ? Math.pow((g + 0.055) / 1.055, 2.4) : g / 12.92;
        b = (b > 0.04045) ? Math.pow((b + 0.055) / 1.055, 2.4) : b / 12.92;
        double x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b;
        double y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b;
        double z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b;
        x /= 0.95047;
        z /= 1.08883;
        double fx = (x > 0.008856) ? Math.cbrt(x) : 7.787 * x + 16.0 / 116;
        double fy = (y > 0.008856) ? Math.cbrt(y) : 7.787 * y + 16.0 / 116;
        double fz = (z > 0.008856) ? Math.cbrt(z) : 7.787 * z + 16.0 / 116;
        return new net.minecraft.util.math.Vec3d(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz));
    }
}
