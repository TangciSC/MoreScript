package com.morescript.api.noise.spectral;

import com.morescript.api.noise.ffi.NativeLibLoader;
import com.morescript.api.noise.ffi.NativeNoise;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class SpectralNoiseApi {

    private static final boolean NATIVE_AVAILABLE;
    static {
        boolean loaded = false;
        try { loaded = NativeLibLoader.isLoaded(); } catch (Throwable ignored) {}
        NATIVE_AVAILABLE = loaded;
    }

    public static void register(Globals globals) {
        globals.set("getGaborNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 8) {
                    throw new LuaError("getGaborNoise requires 8 arguments: x, y, z, seed, frequency, anisotropy, direction, kernelWidth");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                double freq = args.arg(5).checkdouble();
                double aniso = args.arg(6).checkdouble();
                double dir = args.arg(7).checkdouble();
                double kw = args.arg(8).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.gaborNoise(x, y, z, seed, freq, aniso, dir, kw));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getWaveletNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("getWaveletNoise requires 7 arguments: x, y, z, seed, octaves, persistence, lacunarity");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                int oct = args.arg(5).checkint();
                double pers = args.arg(6).checkdouble();
                double lac = args.arg(7).checkdouble();
                if (oct < 1) oct = 1;
                if (oct > 12) oct = 12;
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.waveletNoise(x, y, z, seed, oct, pers, lac));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getBlueNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 5) {
                    throw new LuaError("getBlueNoise requires 5 arguments: x, y, z, seed, radius");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                double radius = args.arg(5).checkdouble();
                if (radius <= 0) radius = 1.0;
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.blueNoise(x, y, z, seed, radius));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getLatticeConvolutionNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("getLatticeConvolutionNoise requires 7 arguments: x, y, z, seed, cellSize, kernelRadius, kernelCount");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                double cs = args.arg(5).checkdouble();
                double kr = args.arg(6).checkdouble();
                int kc = args.arg(7).checkint();
                if (cs <= 0) cs = 4.0;
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.latticeConvolutionNoise(x, y, z, seed, cs, kr, kc));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getPhasorNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 8) {
                    throw new LuaError("getPhasorNoise requires 8 arguments: x, y, z, seed, count, frequency, anisotropy, spiral");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                int count = args.arg(5).checkint();
                double freq = args.arg(6).checkdouble();
                double aniso = args.arg(7).checkdouble();
                double spiral = args.arg(8).checkdouble();
                if (count < 1) count = 1;
                if (count > 20) count = 20;
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.phasorNoise(x, y, z, seed, count, freq, aniso, spiral));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getPinkNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 5) {
                    throw new LuaError("getPinkNoise requires 5 arguments: x, y, z, seed, beta");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                double beta = args.arg(5).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.pinkNoise(x, y, z, seed, beta));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });
    }
}
