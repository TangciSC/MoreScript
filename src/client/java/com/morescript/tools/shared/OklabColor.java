package com.morescript.tools.shared;

/** sRGB -> Oklab conversion and perceptual distance. */
public final class OklabColor {

    public final float l, a, b;

    public OklabColor(float l, float a, float b) {
        this.l = l; this.a = a; this.b = b;
    }

    public static OklabColor fromRgb(int rgb) {
        double r = srgbToLinear(((rgb >> 16) & 0xFF) / 255.0);
        double g = srgbToLinear(((rgb >> 8) & 0xFF) / 255.0);
        double bl = srgbToLinear((rgb & 0xFF) / 255.0);

        double lm = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * bl;
        double m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * bl;
        double s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * bl;

        double lc = Math.cbrt(lm);
        double mc = Math.cbrt(m);
        double sc = Math.cbrt(s);

        return new OklabColor(
            (float) (0.2104542553 * lc + 0.7936177850 * mc - 0.0040720468 * sc),
            (float) (1.9779984951 * lc - 2.4285922050 * mc + 0.4505937099 * sc),
            (float) (0.0259040371 * lc + 0.7827717662 * mc - 0.8086757660 * sc)
        );
    }

    private static double srgbToLinear(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public double distSq(OklabColor other) {
        double dl = l - other.l, da = a - other.a, db = b - other.b;
        return dl * dl + da * da + db * db;
    }

    private OklabColor() { this(0, 0, 0); }
}
