package com.morescript.api.noise.ffi;

public class NativeNoise {

    public static native double perlinNoise(double x, double y, double z, long seed);
    public static native double simplexNoise(double x, double y, double z, long seed);
    public static native double whiteNoise(double x, double y, double z, long seed);

    public static native double worleyNoise(double x, double y, double z, long seed,
        double freq, double w1, double w2, double w3, double jitter);
    public static native double voronoiEdgeNoise(double x, double y, double z, long seed,
        double jitter);

    public static native double gaborNoise(double x, double y, double z, long seed,
        double freq, double aniso, double dir, double kernelWidth);
    public static native double waveletNoise(double x, double y, double z, long seed,
        int octaves, double persistence, double lacunarity);
    public static native double blueNoise(double x, double y, double z, long seed,
        double radius);
    public static native double latticeConvolutionNoise(double x, double y, double z, long seed,
        double cellSize, double kRadius, int kCount);
    public static native double phasorNoise(double x, double y, double z, long seed,
        int count, double freq, double aniso, double spiral);
    public static native double pinkNoise(double x, double y, double z, long seed,
        double beta);

    public static native double fbmNoise(double x, double y, double z, long seed,
        int noiseType, int octaves, double persistence, double lacunarity, int style);

    public static native double domainWarpNoise(double x, double y, double z, long seed,
        int noiseType, double freq, double strength);

    public static native void curlNoise(double x, double y, double z, long seed,
        int noiseType, double freq, double[] out);

    static {
        NativeLibLoader.ensureLoaded();
    }
}
