package com.morescript.api.math;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class DistanceApi {

    public static void register(Globals globals) {
        globals.set("distance", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 6) {
                    throw new LuaError("distance requires 6 arguments: x1, y1, z1, x2, y2, z2");
                }
                double x1 = args.arg(1).checkdouble();
                double y1 = args.arg(2).checkdouble();
                double z1 = args.arg(3).checkdouble();
                double x2 = args.arg(4).checkdouble();
                double y2 = args.arg(5).checkdouble();
                double z2 = args.arg(6).checkdouble();

                double dx = x2 - x1;
                double dy = y2 - y1;
                double dz = z2 - z1;

                return LuaValue.valueOf(Math.sqrt(dx * dx + dy * dy + dz * dz));
            }
        });

        globals.set("distanceSquared", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 6) {
                    throw new LuaError("distanceSquared requires 6 arguments: x1, y1, z1, x2, y2, z2");
                }
                double x1 = args.arg(1).checkdouble();
                double y1 = args.arg(2).checkdouble();
                double z1 = args.arg(3).checkdouble();
                double x2 = args.arg(4).checkdouble();
                double y2 = args.arg(5).checkdouble();
                double z2 = args.arg(6).checkdouble();

                double dx = x2 - x1;
                double dy = y2 - y1;
                double dz = z2 - z1;

                return LuaValue.valueOf(dx * dx + dy * dy + dz * dz);
            }
        });

        globals.set("manhattanDistance", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 6) {
                    throw new LuaError("manhattanDistance requires 6 arguments: x1, y1, z1, x2, y2, z2");
                }
                double x1 = args.arg(1).checkdouble();
                double y1 = args.arg(2).checkdouble();
                double z1 = args.arg(3).checkdouble();
                double x2 = args.arg(4).checkdouble();
                double y2 = args.arg(5).checkdouble();
                double z2 = args.arg(6).checkdouble();

                return LuaValue.valueOf(
                    Math.abs(x2 - x1) + Math.abs(y2 - y1) + Math.abs(z2 - z1)
                );
            }
        });

        globals.set("chebyshevDistance", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 6) {
                    throw new LuaError("chebyshevDistance requires 6 arguments: x1, y1, z1, x2, y2, z2");
                }
                double x1 = args.arg(1).checkdouble();
                double y1 = args.arg(2).checkdouble();
                double z1 = args.arg(3).checkdouble();
                double x2 = args.arg(4).checkdouble();
                double y2 = args.arg(5).checkdouble();
                double z2 = args.arg(6).checkdouble();

                double dx = Math.abs(x2 - x1);
                double dy = Math.abs(y2 - y1);
                double dz = Math.abs(z2 - z1);

                return LuaValue.valueOf(Math.max(Math.max(dx, dy), dz));
            }
        });

        globals.set("horizontalDistance", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 6) {
                    throw new LuaError("horizontalDistance requires 6 arguments: x1, y1, z1, x2, y2, z2");
                }
                double x1 = args.arg(1).checkdouble();
                double z1 = args.arg(3).checkdouble();
                double x2 = args.arg(4).checkdouble();
                double z2 = args.arg(6).checkdouble();

                double dx = x2 - x1;
                double dz = z2 - z1;

                return LuaValue.valueOf(Math.sqrt(dx * dx + dz * dz));
            }
        });

        globals.set("horizontalDistanceSquared", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 6) {
                    throw new LuaError("horizontalDistanceSquared requires 6 arguments: x1, y1, z1, x2, y2, z2");
                }
                double x1 = args.arg(1).checkdouble();
                double z1 = args.arg(3).checkdouble();
                double x2 = args.arg(4).checkdouble();
                double z2 = args.arg(6).checkdouble();

                double dx = x2 - x1;
                double dz = z2 - z1;

                return LuaValue.valueOf(dx * dx + dz * dz);
            }
        });
    }
}
