package com.morescript.api.math;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class RotationApi {

    public static void register(Globals globals) {
        globals.set("rotateX", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("rotateX requires 7 arguments: x, y, z, cx, cy, cz, angle");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                double cx = args.arg(4).checkdouble();
                double cy = args.arg(5).checkdouble();
                double cz = args.arg(6).checkdouble();
                double angle = args.arg(7).checkdouble();

                double rad = angle * Math.PI / 180.0;
                double cosA = Math.cos(rad);
                double sinA = Math.sin(rad);

                double dy = y - cy;
                double dz = z - cz;

                double ry = dy * cosA - dz * sinA + cy;
                double rz = dy * sinA + dz * cosA + cz;

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(x),
                    LuaValue.valueOf(ry),
                    LuaValue.valueOf(rz)
                });
            }
        });

        globals.set("rotateY", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("rotateY requires 7 arguments: x, y, z, cx, cy, cz, angle");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                double cx = args.arg(4).checkdouble();
                double cy = args.arg(5).checkdouble();
                double cz = args.arg(6).checkdouble();
                double angle = args.arg(7).checkdouble();

                double rad = angle * Math.PI / 180.0;
                double cosA = Math.cos(rad);
                double sinA = Math.sin(rad);

                double dx = x - cx;
                double dz = z - cz;

                double rx = dx * cosA - dz * sinA + cx;
                double rz = dx * sinA + dz * cosA + cz;

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(rx),
                    LuaValue.valueOf(y),
                    LuaValue.valueOf(rz)
                });
            }
        });

        globals.set("rotateZ", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("rotateZ requires 7 arguments: x, y, z, cx, cy, cz, angle");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                double cx = args.arg(4).checkdouble();
                double cy = args.arg(5).checkdouble();
                double cz = args.arg(6).checkdouble();
                double angle = args.arg(7).checkdouble();

                double rad = angle * Math.PI / 180.0;
                double cosA = Math.cos(rad);
                double sinA = Math.sin(rad);

                double dx = x - cx;
                double dy = y - cy;

                double rx = dx * cosA - dy * sinA + cx;
                double ry = dx * sinA + dy * cosA + cy;

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(rx),
                    LuaValue.valueOf(ry),
                    LuaValue.valueOf(z)
                });
            }
        });

        globals.set("rotate", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 8) {
                    throw new LuaError("rotate requires 8 arguments: x, y, z, cx, cy, cz, yaw, pitch");
                }
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                double cx = args.arg(4).checkdouble();
                double cy = args.arg(5).checkdouble();
                double cz = args.arg(6).checkdouble();
                double yaw = args.arg(7).checkdouble();
                double pitch = args.arg(8).checkdouble();

                // Step 1: yaw rotation around Y axis
                double radY = yaw * Math.PI / 180.0;
                double cosY = Math.cos(radY);
                double sinY = Math.sin(radY);

                double dx1 = x - cx;
                double dz1 = z - cz;

                double rx = dx1 * cosY - dz1 * sinY + cx;
                double ry = y;
                double rz = dx1 * sinY + dz1 * cosY + cz;

                // Step 2: pitch rotation around X axis
                double radP = pitch * Math.PI / 180.0;
                double cosP = Math.cos(radP);
                double sinP = Math.sin(radP);

                double dy2 = ry - cy;
                double dz2 = rz - cz;

                double ry2 = dy2 * cosP - dz2 * sinP + cy;
                double rz2 = dy2 * sinP + dz2 * cosP + cz;

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(rx),
                    LuaValue.valueOf(ry2),
                    LuaValue.valueOf(rz2)
                });
            }
        });

        globals.set("lookVector", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 2) {
                    throw new LuaError("lookVector requires 2 arguments: yaw, pitch");
                }
                double yaw = args.arg(1).checkdouble();
                double pitch = args.arg(2).checkdouble();

                double radY = yaw * Math.PI / 180.0;
                double radP = pitch * Math.PI / 180.0;

                double dx = -Math.sin(radY) * Math.cos(radP);
                double dy = -Math.sin(radP);
                double dz = Math.cos(radY) * Math.cos(radP);

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(dx),
                    LuaValue.valueOf(dy),
                    LuaValue.valueOf(dz)
                });
            }
        });
    }
}
