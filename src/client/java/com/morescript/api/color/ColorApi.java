package com.morescript.api.color;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class ColorApi {

    private static int clampInt(double v) {
        if (v < 0) return 0;
        if (v > 255) return 255;
        return (int) Math.round(v);
    }

    private static double clamp01(double v) {
        if (v < 0) return 0;
        if (v > 1) return 1;
        return v;
    }

    private static double hueToRgb(double p, double q, double t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1.0 / 6.0) return p + (q - p) * 6 * t;
        if (t < 1.0 / 2.0) return q;
        if (t < 2.0 / 3.0) return p + (q - p) * (2.0 / 3.0 - t) * 6;
        return p;
    }

    public static void register(Globals globals) {
        globals.set("rgb", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("rgb requires 3 arguments: r, g, b");
                }
                int r = clampInt(args.arg(1).checkdouble());
                int g = clampInt(args.arg(2).checkdouble());
                int b = clampInt(args.arg(3).checkdouble());
                return LuaValue.valueOf((r << 16) | (g << 8) | b);
            }
        });

        globals.set("unpackRGB", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 1) {
                    throw new LuaError("unpackRGB requires 1 argument: triplet");
                }
                int t = args.arg(1).checkint();
                int r = (t >> 16) & 0xFF;
                int g = (t >> 8) & 0xFF;
                int b = t & 0xFF;
                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(r),
                    LuaValue.valueOf(g),
                    LuaValue.valueOf(b)
                });
            }
        });

        globals.set("rgbToHSL", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("rgbToHSL requires 3 arguments: r, g, b");
                }
                double r = clamp01(args.arg(1).checkdouble() / 255.0);
                double g = clamp01(args.arg(2).checkdouble() / 255.0);
                double b = clamp01(args.arg(3).checkdouble() / 255.0);
                double max = Math.max(Math.max(r, g), b);
                double min = Math.min(Math.min(r, g), b);
                double h = 0, s, l = (max + min) / 2.0;

                if (max == min) {
                    h = 0;
                    s = 0;
                } else {
                    double d = max - min;
                    s = l > 0.5 ? d / (2.0 - max - min) : d / (max + min);
                    if (max == r) {
                        h = ((g - b) / d) + (g < b ? 6 : 0);
                    } else if (max == g) {
                        h = ((b - r) / d) + 2;
                    } else {
                        h = ((r - g) / d) + 4;
                    }
                    h *= 60;
                }

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(Math.round(h)),
                    LuaValue.valueOf(s),
                    LuaValue.valueOf(l)
                });
            }
        });

        globals.set("hslToRGB", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("hslToRGB requires 3 arguments: h, s, l");
                }
                double h = args.arg(1).checkdouble();
                double s = clamp01(args.arg(2).checkdouble());
                double l = clamp01(args.arg(3).checkdouble());

                double r, g, b;
                if (s == 0) {
                    r = g = b = l;
                } else {
                    double q = l < 0.5 ? l * (1 + s) : l + s - l * s;
                    double p = 2 * l - q;
                    r = hueToRgb(p, q, h / 360.0 + 1.0 / 3.0);
                    g = hueToRgb(p, q, h / 360.0);
                    b = hueToRgb(p, q, h / 360.0 - 1.0 / 3.0);
                }

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(Math.round(r * 255)),
                    LuaValue.valueOf(Math.round(g * 255)),
                    LuaValue.valueOf(Math.round(b * 255))
                });
            }
        });

        globals.set("rgbToHSV", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("rgbToHSV requires 3 arguments: r, g, b");
                }
                double r = clamp01(args.arg(1).checkdouble() / 255.0);
                double g = clamp01(args.arg(2).checkdouble() / 255.0);
                double b = clamp01(args.arg(3).checkdouble() / 255.0);
                double max = Math.max(Math.max(r, g), b);
                double min = Math.min(Math.min(r, g), b);
                double d = max - min;
                double h = 0, s = (max == 0 ? 0 : d / max), v = max;

                if (d != 0) {
                    if (max == r) {
                        h = ((g - b) / d) + (g < b ? 6 : 0);
                    } else if (max == g) {
                        h = ((b - r) / d) + 2;
                    } else {
                        h = ((r - g) / d) + 4;
                    }
                    h *= 60;
                }

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(Math.round(h)),
                    LuaValue.valueOf(s),
                    LuaValue.valueOf(v)
                });
            }
        });

        globals.set("hsvToRGB", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("hsvToRGB requires 3 arguments: h, s, v");
                }
                double h = args.arg(1).checkdouble();
                double s = clamp01(args.arg(2).checkdouble());
                double v = clamp01(args.arg(3).checkdouble());

                double r, g, b;
                int hi = (int) Math.floor(h / 60.0) % 6;
                double f = h / 60.0 - Math.floor(h / 60.0);
                double p = v * (1 - s);
                double q = v * (1 - f * s);
                double t = v * (1 - (1 - f) * s);

                switch (hi) {
                    case 0: r = v; g = t; b = p; break;
                    case 1: r = q; g = v; b = p; break;
                    case 2: r = p; g = v; b = t; break;
                    case 3: r = p; g = q; b = v; break;
                    case 4: r = t; g = p; b = v; break;
                    default: r = v; g = p; b = q; break;
                }

                return LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(Math.round(r * 255)),
                    LuaValue.valueOf(Math.round(g * 255)),
                    LuaValue.valueOf(Math.round(b * 255))
                });
            }
        });
    }
}
