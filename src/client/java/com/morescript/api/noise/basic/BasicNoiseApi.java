package com.morescript.api.noise.basic;

import com.morescript.api.noise.NoiseUtil;
import com.morescript.api.noise.ffi.NativeLibLoader;
import com.morescript.api.noise.ffi.NativeNoise;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class BasicNoiseApi {

    private static final double DEFAULT_FREQ = 0.1;
    private static final boolean NATIVE_AVAILABLE;

    static {
        boolean loaded = false;
        try { loaded = NativeLibLoader.isLoaded(); } catch (Throwable ignored) {}
        NATIVE_AVAILABLE = loaded;
    }

    private static double perlinNoise(double px, double py, double pz, long seed) {
        px *= DEFAULT_FREQ;
        py *= DEFAULT_FREQ;
        pz *= DEFAULT_FREQ;
        int xi = NoiseUtil.floorToInt(px);
        int yi = NoiseUtil.floorToInt(py);
        int zi = NoiseUtil.floorToInt(pz);

        double xf = px - xi;
        double yf = py - yi;
        double zf = pz - zi;

        double u = NoiseUtil.smootherstep(xf);
        double v = NoiseUtil.smootherstep(yf);
        double w = NoiseUtil.smootherstep(zf);

        double hx, hy, hz, len;

        hx = NoiseUtil.hash(xi + 0.1, yi, zi, seed) * 2.0 - 1.0;
        hy = NoiseUtil.hash(xi, yi + 0.1, zi, seed) * 2.0 - 1.0;
        hz = NoiseUtil.hash(xi, yi, zi + 0.1, seed) * 2.0 - 1.0;
        len = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.001) len = 1.0;
        double g000x = hx / len, g000y = hy / len, g000z = hz / len;

        hx = NoiseUtil.hash(xi + 1.1, yi, zi, seed) * 2.0 - 1.0;
        hy = NoiseUtil.hash(xi + 1, yi + 0.1, zi, seed) * 2.0 - 1.0;
        hz = NoiseUtil.hash(xi + 1, yi, zi + 0.1, seed) * 2.0 - 1.0;
        len = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.001) len = 1.0;
        double g100x = hx / len, g100y = hy / len, g100z = hz / len;

        hx = NoiseUtil.hash(xi + 0.1, yi + 1, zi, seed) * 2.0 - 1.0;
        hy = NoiseUtil.hash(xi, yi + 1.1, zi, seed) * 2.0 - 1.0;
        hz = NoiseUtil.hash(xi, yi + 1, zi + 0.1, seed) * 2.0 - 1.0;
        len = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.001) len = 1.0;
        double g010x = hx / len, g010y = hy / len, g010z = hz / len;

        hx = NoiseUtil.hash(xi + 1.1, yi + 1, zi, seed) * 2.0 - 1.0;
        hy = NoiseUtil.hash(xi + 1, yi + 1.1, zi, seed) * 2.0 - 1.0;
        hz = NoiseUtil.hash(xi + 1, yi + 1, zi + 0.1, seed) * 2.0 - 1.0;
        len = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.001) len = 1.0;
        double g110x = hx / len, g110y = hy / len, g110z = hz / len;

        hx = NoiseUtil.hash(xi + 0.1, yi, zi + 1, seed) * 2.0 - 1.0;
        hy = NoiseUtil.hash(xi, yi + 0.1, zi + 1, seed) * 2.0 - 1.0;
        hz = NoiseUtil.hash(xi, yi, zi + 1.1, seed) * 2.0 - 1.0;
        len = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.001) len = 1.0;
        double g001x = hx / len, g001y = hy / len, g001z = hz / len;

        hx = NoiseUtil.hash(xi + 1.1, yi, zi + 1, seed) * 2.0 - 1.0;
        hy = NoiseUtil.hash(xi + 1, yi + 0.1, zi + 1, seed) * 2.0 - 1.0;
        hz = NoiseUtil.hash(xi + 1, yi, zi + 1.1, seed) * 2.0 - 1.0;
        len = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.001) len = 1.0;
        double g101x = hx / len, g101y = hy / len, g101z = hz / len;

        hx = NoiseUtil.hash(xi + 0.1, yi + 1, zi + 1, seed) * 2.0 - 1.0;
        hy = NoiseUtil.hash(xi, yi + 1.1, zi + 1, seed) * 2.0 - 1.0;
        hz = NoiseUtil.hash(xi, yi + 1, zi + 1.1, seed) * 2.0 - 1.0;
        len = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.001) len = 1.0;
        double g011x = hx / len, g011y = hy / len, g011z = hz / len;

        hx = NoiseUtil.hash(xi + 1.1, yi + 1, zi + 1, seed) * 2.0 - 1.0;
        hy = NoiseUtil.hash(xi + 1, yi + 1.1, zi + 1, seed) * 2.0 - 1.0;
        hz = NoiseUtil.hash(xi + 1, yi + 1, zi + 1.1, seed) * 2.0 - 1.0;
        len = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (len < 0.001) len = 1.0;
        double g111x = hx / len, g111y = hy / len, g111z = hz / len;

        double n000 = g000x * xf + g000y * yf + g000z * zf;
        double n100 = g100x * (xf - 1) + g100y * yf + g100z * zf;
        double n010 = g010x * xf + g010y * (yf - 1) + g010z * zf;
        double n110 = g110x * (xf - 1) + g110y * (yf - 1) + g110z * zf;
        double n001 = g001x * xf + g001y * yf + g001z * (zf - 1);
        double n101 = g101x * (xf - 1) + g101y * yf + g101z * (zf - 1);
        double n011 = g011x * xf + g011y * (yf - 1) + g011z * (zf - 1);
        double n111 = g111x * (xf - 1) + g111y * (yf - 1) + g111z * (zf - 1);

        return NoiseUtil.mix(
            NoiseUtil.mix(NoiseUtil.mix(n000, n100, u), NoiseUtil.mix(n010, n110, u), v),
            NoiseUtil.mix(NoiseUtil.mix(n001, n101, u), NoiseUtil.mix(n011, n111, u), v),
            w
        );
    }

    public static void register(Globals globals) {
        globals.set("getPerlinNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 4) {
                    throw new LuaError("getPerlinNoise requires 4 arguments: x, y, z, seed");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                double result;
                if (NATIVE_AVAILABLE) {
                    try {
                        result = NativeNoise.perlinNoise(x, y, z, seed);
                    } catch (Throwable t) {
                        result = perlinNoise(x, y, z, seed);
                    }
                } else {
                    result = perlinNoise(x, y, z, seed);
                }
                return LuaValue.valueOf((result + 1.0) * 0.5);
            }
        });

        globals.set("getWhiteNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 4) {
                    throw new LuaError("getWhiteNoise requires 4 arguments: x, y, z, seed");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.whiteNoise(x, y, z, seed));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(NoiseUtil.hash(x, y, z, seed));
            }
        });

        globals.set("getFBMNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 8) {
                    throw new LuaError("getFBMNoise requires 8 arguments: x, y, z, seed, noiseType, octaves, persistence, lacunarity");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                int noiseType = args.arg(5).checkint();
                int octaves = args.arg(6).checkint();
                double persistence = args.arg(7).checkdouble();
                double lacunarity = args.arg(8).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.fbmNoise(x, y, z, seed, noiseType, octaves, persistence, lacunarity, 0));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getTurbulenceNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 8) {
                    throw new LuaError("getTurbulenceNoise requires 8 arguments: x, y, z, seed, noiseType, octaves, persistence, lacunarity");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                int noiseType = args.arg(5).checkint();
                int octaves = args.arg(6).checkint();
                double persistence = args.arg(7).checkdouble();
                double lacunarity = args.arg(8).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.fbmNoise(x, y, z, seed, noiseType, octaves, persistence, lacunarity, 1));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getRidgeNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 8) {
                    throw new LuaError("getRidgeNoise requires 8 arguments: x, y, z, seed, noiseType, octaves, persistence, lacunarity");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                int noiseType = args.arg(5).checkint();
                int octaves = args.arg(6).checkint();
                double persistence = args.arg(7).checkdouble();
                double lacunarity = args.arg(8).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.fbmNoise(x, y, z, seed, noiseType, octaves, persistence, lacunarity, 2));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getDomainWarpNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("getDomainWarpNoise requires 7 arguments: x, y, z, seed, noiseType, freq, strength");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                int noiseType = args.arg(5).checkint();
                double freq = args.arg(6).checkdouble();
                double strength = args.arg(7).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.domainWarpNoise(x, y, z, seed, noiseType, freq, strength));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getCurlNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 6) {
                    throw new LuaError("getCurlNoise requires 6 arguments: x, y, z, seed, noiseType, freq");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                int noiseType = args.arg(5).checkint();
                double freq = args.arg(6).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        double[] out = new double[3];
                        NativeNoise.curlNoise(x, y, z, seed, noiseType, freq, out);
                        return LuaValue.varargsOf(new LuaValue[]{
                            LuaValue.valueOf(out[0]),
                            LuaValue.valueOf(out[1]),
                            LuaValue.valueOf(out[2])
                        });
                    } catch (Throwable t) {}
                }
                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(0.0), LuaValue.valueOf(0.0), LuaValue.valueOf(0.0)
                });
            }
        });
    }

    public static float simplexNoise(double x, double y, double z, int seed) {
        if (NATIVE_AVAILABLE) {
            try {
                return (float) NativeNoise.simplexNoise(x, y, z, seed);
            } catch (Throwable ignored) {}
        }
        return 0.5f;
    }
}
