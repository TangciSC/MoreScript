package com.morescript.api.noise.cellular;

import com.morescript.api.noise.ffi.NativeLibLoader;
import com.morescript.api.noise.ffi.NativeNoise;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class CellularNoiseApi {

    private static final boolean NATIVE_AVAILABLE;
    static {
        boolean loaded = false;
        try { loaded = NativeLibLoader.isLoaded(); } catch (Throwable ignored) {}
        NATIVE_AVAILABLE = loaded;
    }

    public static void register(Globals globals) {
        globals.set("getWorleyNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 9) {
                    throw new LuaError("getWorleyNoise requires 9 arguments: x, y, z, seed, frequency, w1, w2, w3, jitter");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                double freq = args.arg(5).checkdouble();
                double w1 = args.arg(6).checkdouble();
                double w2 = args.arg(7).checkdouble();
                double w3 = args.arg(8).checkdouble();
                double jitter = args.arg(9).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.worleyNoise(x, y, z, seed, freq, w1, w2, w3, jitter));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });

        globals.set("getVoronoiEdgeJitter", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 5) {
                    throw new LuaError("getVoronoiEdgeJitter requires 5 arguments: x, y, z, seed, jitter");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                double jitter = args.arg(5).checkdouble();
                if (NATIVE_AVAILABLE) {
                    try {
                        return LuaValue.valueOf(NativeNoise.voronoiEdgeNoise(x, y, z, seed, jitter));
                    } catch (Throwable t) {}
                }
                return LuaValue.valueOf(0.5);
            }
        });
    }
}
