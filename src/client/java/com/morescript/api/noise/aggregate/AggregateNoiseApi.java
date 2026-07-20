package com.morescript.api.noise.aggregate;

import com.moulberry.axiom.noise.MetaballNoise;
import com.moulberry.axiom.noise.SplatterNoise;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AggregateNoiseApi {

    private static final Map<String, MetaballNoise> METABALL_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, SplatterNoise> SPLATTER_CACHE = new ConcurrentHashMap<>();

    public static void register(Globals globals) {
        globals.set("getMetaballNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 6) {
                    throw new LuaError("getMetaballNoise requires 6 arguments: x, y, z, seed, range, jitter");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();
                float range = (float) args.arg(5).checkdouble();
                float jitter = (float) args.arg(6).checkdouble();

                String key = seed + ":" + range + ":" + jitter;
                MetaballNoise noise = METABALL_CACHE.get(key);
                if (noise == null) {
                    noise = new MetaballNoise(seed, range, jitter);
                    METABALL_CACHE.put(key, noise);
                }
                return LuaValue.valueOf(noise.evaluate(x, y, z));
            }
        });

        globals.set("getSplatterNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 4) {
                    throw new LuaError("getSplatterNoise requires 4 arguments: x, y, z, seed");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                long seed = (long) args.arg(4).checkdouble();

                String key = String.valueOf(seed);
                SplatterNoise noise = SPLATTER_CACHE.get(key);
                if (noise == null) {
                    noise = new SplatterNoise(seed, 0.4f, 0.8f, 0.5f);
                    SPLATTER_CACHE.put(key, noise);
                }
                return LuaValue.valueOf(noise.evaluate(x, y, z));
            }
        });
    }
}