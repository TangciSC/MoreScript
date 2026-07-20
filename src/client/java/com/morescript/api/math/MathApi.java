package com.morescript.api.math;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class MathApi {

    public static void register(Globals globals) {
        globals.set("lerp", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("lerp requires 3 arguments: a, b, t");
                }
                double a = args.arg(1).checkdouble();
                double b = args.arg(2).checkdouble();
                double t = args.arg(3).checkdouble();
                return LuaValue.valueOf(a + (b - a) * t);
            }
        });

        globals.set("lerp3", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("lerp3 requires 7 arguments: x1, y1, z1, x2, y2, z2, t");
                }
                double x1 = args.arg(1).checkdouble();
                double y1 = args.arg(2).checkdouble();
                double z1 = args.arg(3).checkdouble();
                double x2 = args.arg(4).checkdouble();
                double y2 = args.arg(5).checkdouble();
                double z2 = args.arg(6).checkdouble();
                double t = args.arg(7).checkdouble();
                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(x1 + (x2 - x1) * t),
                    LuaValue.valueOf(y1 + (y2 - y1) * t),
                    LuaValue.valueOf(z1 + (z2 - z1) * t)
                });
            }
        });

        globals.set("map", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 5) {
                    throw new LuaError("map requires 5 arguments: value, inMin, inMax, outMin, outMax");
                }
                double value = args.arg(1).checkdouble();
                double inMin = args.arg(2).checkdouble();
                double inMax = args.arg(3).checkdouble();
                double outMin = args.arg(4).checkdouble();
                double outMax = args.arg(5).checkdouble();
                return LuaValue.valueOf(outMin + (outMax - outMin) * (value - inMin) / (inMax - inMin));
            }
        });

        globals.set("clamp", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("clamp requires 3 arguments: value, min, max");
                }
                double value = args.arg(1).checkdouble();
                double min = args.arg(2).checkdouble();
                double max = args.arg(3).checkdouble();
                if (value < min) return LuaValue.valueOf(min);
                if (value > max) return LuaValue.valueOf(max);
                return LuaValue.valueOf(value);
            }
        });

        globals.set("degToRad", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 1) {
                    throw new LuaError("degToRad requires 1 argument: deg");
                }
                return LuaValue.valueOf(args.arg(1).checkdouble() * Math.PI / 180.0);
            }
        });

        globals.set("radToDeg", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 1) {
                    throw new LuaError("radToDeg requires 1 argument: rad");
                }
                return LuaValue.valueOf(args.arg(1).checkdouble() * 180.0 / Math.PI);
            }
        });

        globals.set("sinDeg", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 1) {
                    throw new LuaError("sinDeg requires 1 argument: deg");
                }
                return LuaValue.valueOf(Math.sin(args.arg(1).checkdouble() * Math.PI / 180.0));
            }
        });

        globals.set("cosDeg", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 1) {
                    throw new LuaError("cosDeg requires 1 argument: deg");
                }
                return LuaValue.valueOf(Math.cos(args.arg(1).checkdouble() * Math.PI / 180.0));
            }
        });

        globals.set("atan2Deg", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 2) {
                    throw new LuaError("atan2Deg requires 2 arguments: y, x");
                }
                return LuaValue.valueOf(Math.atan2(args.arg(1).checkdouble(), args.arg(2).checkdouble()) * 180.0 / Math.PI);
            }
        });
    }
}
