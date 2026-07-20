package com.morescript.exec;

import java.util.List;

import com.moulberry.axiom.render.regions.ChunkedBlockRegion;
import com.moulberry.axiom.utils.RegionHelper;
import com.moulberry.axiom.block_maps.BlockColourMap;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;
import org.luaj.vm2.lib.jse.JsePlatform;

import com.morescript.api.block.BlockApi;
import com.morescript.api.color.ColorApi;
import com.morescript.api.math.DistanceApi;
import com.morescript.api.block.LightLevelApi;
import com.morescript.bootstrap.LuaBootstrapper;
import com.morescript.ide.LuaOutputSink;
import com.morescript.api.math.MathApi;
import com.morescript.api.math.RotationApi;

import com.morescript.api.edit.MiscApi;
import com.morescript.api.noise.aggregate.AggregateNoiseApi;
import com.morescript.api.noise.basic.BasicNoiseApi;
import com.morescript.api.noise.cellular.CellularNoiseApi;
import com.morescript.api.noise.spectral.SpectralNoiseApi;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

public class ScriptEngine {

    private static final ThreadLocal<ScriptEngine> CURRENT = new ThreadLocal<>();
    private static final LuaTable BLOCKS_TABLE = buildBlocksTable();

    private final Globals globals;
    private ChunkedBlockRegion region = new ChunkedBlockRegion();

    public ChunkedBlockRegion getRegion() { return region; }

    public ScriptEngine(LuaOutputSink outputSink) {
        CURRENT.set(this);
        globals = JsePlatform.standardGlobals();

        LuaBootstrapper.setOutputSink(outputSink);
        LuaBootstrapper.registerAll(globals);

        registerBlocksTable();
        registerBuiltins();
        registerPlayerVars();
        registerApis();
    }

    public static ScriptEngine getCurrent() {
        return CURRENT.get();
    }

    public void stageBlock(int x, int y, int z, int blockId) {
        BlockState st = Block.getStateFromRawId(blockId);
        if (st != null) region.addBlock(x, y, z, st);
    }

    public BlockState getStaged(BlockPos pos) {
        return region.getBlockStateOrNull(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockState resolveStaged(BlockPos pos) {
        var engine = CURRENT.get();
        if (engine != null) {
            return engine.region.getBlockStateOrNull(pos.getX(), pos.getY(), pos.getZ());
        }
        return null;
    }

    // -- blocks table --

    private static LuaTable buildBlocksTable() {
        var table = new LuaTable();
        for (Block block : net.minecraft.registry.Registries.BLOCK) {
            Identifier id = net.minecraft.registry.Registries.BLOCK.getId(block);
            if (id == null) continue;
            int rawId = Block.getRawIdFromState(block.getDefaultState());
            table.set(LuaValue.valueOf(id.getPath()), LuaValue.valueOf(rawId));
        }
        return table;
    }

    private void registerBlocksTable() {
        globals.set("blocks", BLOCKS_TABLE);
    }

    // -- Lab ↔ RGB helpers for Axiom BlockColourMap --

    private static int labToRgb(double L, double a, double b) {
        double fy = (L + 16) / 116;
        double fx = a / 500 + fy;
        double fz = fy - b / 200;
        double fx3 = fx * fx * fx;
        double fz3 = fz * fz * fz;
        double x = (fx3 > 0.008856) ? fx3 : (fx - 16.0 / 116) / 7.787;
        double y = (L > 8) ? Math.pow((L + 16) / 116, 3) : L / 903.3;
        double z = (fz3 > 0.008856) ? fz3 : (fz - 16.0 / 116) / 7.787;
        x *= 0.95047;
        z *= 1.08883;
        double r = 3.2406 * x - 1.5372 * y - 0.4986 * z;
        double g = -0.9689 * x + 1.8758 * y + 0.0415 * z;
        double bVal = 0.0557 * x - 0.2040 * y + 1.0570 * z;
        r = (r > 0.0031308) ? 1.055 * Math.pow(r, 1 / 2.4) - 0.055 : 12.92 * r;
        g = (g > 0.0031308) ? 1.055 * Math.pow(g, 1 / 2.4) - 0.055 : 12.92 * g;
        bVal = (bVal > 0.0031308) ? 1.055 * Math.pow(bVal, 1 / 2.4) - 0.055 : 12.92 * bVal;
        int ri = clamp(0, (int) Math.round(r * 255), 255);
        int gi = clamp(0, (int) Math.round(g * 255), 255);
        int bi = clamp(0, (int) Math.round(bVal * 255), 255);
        return (ri << 16) | (gi << 8) | bi;
    }

    private static net.minecraft.util.math.Vec3d rgbToLab(int rgb) {
        double r = ((rgb >> 16) & 0xFF) / 255.0;
        double g = ((rgb >> 8) & 0xFF) / 255.0;
        double b = (rgb & 0xFF) / 255.0;
        r = (r > 0.04045) ? Math.pow((r + 0.055) / 1.055, 2.4) : r / 12.92;
        g = (g > 0.04045) ? Math.pow((g + 0.055) / 1.055, 2.4) : g / 12.92;
        b = (b > 0.04045) ? Math.pow((b + 0.055) / 1.055, 2.4) : b / 12.92;
        double x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b;
        double y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b;
        double z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b;
        x /= 0.95047;
        z /= 1.08883;
        double fx = (x > 0.008856) ? Math.cbrt(x) : 7.787 * x + 16.0 / 116;
        double fy = (y > 0.008856) ? Math.cbrt(y) : 7.787 * y + 16.0 / 116;
        double fz = (z > 0.008856) ? Math.cbrt(z) : 7.787 * z + 16.0 / 116;
        return new net.minecraft.util.math.Vec3d(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz));
    }

    private static int clamp(int lo, int v, int hi) { return v < lo ? lo : v > hi ? hi : v; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState applyProperty(BlockState st, Property prop, String value) {
        Comparable v = (Comparable) prop.parse(value).orElse(null);
        if (v != null) return st.with(prop, v);
        return st;
    }

    private void registerBuiltins() {
        // getBlock —returns base block ID (default state, no properties)
        globals.set("getBlock", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();
                var pos = new BlockPos(x, y, z);
                var staged = resolveStaged(pos);
                if (staged != null) {
                    return LuaValue.valueOf(Block.getRawIdFromState(staged.getBlock().getDefaultState()));
                }
                var world = MinecraftClient.getInstance().world;
                if (world == null) return LuaValue.valueOf(0);
                var state = world.getBlockState(pos);
                return LuaValue.valueOf(Block.getRawIdFromState(state.getBlock().getDefaultState()));
            }
        });

        // getBlockState —returns full BlockState ID with properties
        globals.set("getBlockState", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();
                var pos = new BlockPos(x, y, z);
                var staged = resolveStaged(pos);
                if (staged != null) {
                    return LuaValue.valueOf(Block.getRawIdFromState(staged));
                }
                var world = MinecraftClient.getInstance().world;
                if (world == null) return LuaValue.valueOf(0);
                return LuaValue.valueOf(Block.getRawIdFromState(world.getBlockState(pos)));
            }
        });

        // setBlock —stages a block
        globals.set("setBlock", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                stageBlock(args.arg(1).checkint(), args.arg(2).checkint(),
                          args.arg(3).checkint(), args.arg(4).checkint());
                return LuaValue.NIL;
            }
        });

        // withBlockProperty
        globals.set("withBlockProperty", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int id = args.arg(1).checkint();
                String raw = args.arg(2).checkjstring();
                BlockState st = Block.getStateFromRawId(id);
                if (st == null) return LuaValue.valueOf(id);
                String[] parts = raw.split("=", 2);
                if (parts.length != 2) return LuaValue.valueOf(id);
                for (Property<?> p : st.getProperties()) {
                    if (p.getName().equals(parts[0])) {
                        BlockState next = applyProperty(st, p, parts[1]);
                        return LuaValue.valueOf(Block.getRawIdFromState(next));
                    }
                }
                return LuaValue.valueOf(id);
            }
        });

        // getHighestBlockYAt
        globals.set("getHighestBlockYAt", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int x = args.arg(1).checkint();
                int z = args.arg(2).checkint();
                var world = MinecraftClient.getInstance().world;
                if (world == null) return LuaValue.valueOf(-64);
                return LuaValue.valueOf(world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z));
            }
        });

        // isSolid
        globals.set("isSolid", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                BlockState st = Block.getStateFromRawId(args.arg(1).checkint());
                return LuaValue.valueOf(st != null && st.isSolid());
            }
        });

        // isBlockTagged
        globals.set("isBlockTagged", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int id = args.arg(1).checkint();
                String tag = args.arg(2).checkjstring();
                BlockState st = Block.getStateFromRawId(id);
                if (st == null) return LuaValue.valueOf(false);
                TagKey<Block> key = TagKey.of(RegistryKeys.BLOCK, Identifier.tryParse(tag));
                if (key == null) return LuaValue.valueOf(false);
                return LuaValue.valueOf(st.isIn(key));
            }
        });

        // getBlockRGB — uses Axiom's texture-based Lab color system
        globals.set("getBlockRGB", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                BlockState st = Block.getStateFromRawId(args.arg(1).checkint());
                if (st == null || st.isAir()) return LuaValue.NIL;
                var lab = BlockColourMap.getLab(st.getBlock());
                if (lab == null) return LuaValue.NIL;
                int triplet = labToRgb(lab.x, lab.y, lab.z);
                return LuaValue.valueOf(triplet);
            }
        });

        // findClosestBlockToRGB — uses Axiom's BlockColourMap
        globals.set("findClosestBlockToRGB", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int rgb = args.arg(1).checkint();
                int flags = args.narg() >= 2 ? args.arg(2).checkint() : 0;
                int index = args.narg() >= 3 ? Math.max(1, args.arg(3).checkint()) : 1;
                var lab = rgbToLab(rgb);
                var results = BlockColourMap.getNearestLabN(lab.x, lab.y, lab.z, index, flags);
                if (results.isEmpty()) return LuaValue.valueOf(0);
                return LuaValue.valueOf(Block.getRawIdFromState(results.get(results.size() - 1)));
            }
        });

        // getBlockProperty
        globals.set("getBlockProperty", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int id = args.arg(1).checkint();
                String propName = args.arg(2).checkjstring();
                BlockState st = Block.getStateFromRawId(id);
                if (st == null) return LuaValue.NIL;
                for (Property<?> p : st.getProperties()) {
                    if (p.getName().equals(propName)) {
                        return LuaValue.valueOf(st.get(p).toString());
                    }
                }
                return LuaValue.NIL;
            }
        });

        // getSimplexNoise — Axiom compatibility, uses Rust native Simplex
        globals.set("getSimplexNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 4) throw new LuaError("getSimplexNoise requires 4 arguments: x, y, z, seed");
                double x = args.arg(1).checkdouble();
                double y = args.arg(2).checkdouble();
                double z = args.arg(3).checkdouble();
                int seed = args.arg(4).checkint();
                return LuaValue.valueOf(BasicNoiseApi.simplexNoise(x, y, z, seed));
            }
        });

        // getVoronoiEdgeNoise — Axiom compatibility alias
        globals.set("getVoronoiEdgeNoise", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 5) throw new LuaError("getVoronoiEdgeNoise requires 5 arguments: x, y, z, seed, jitter");
                var fn = globals.get("getVoronoiEdgeJitter");
                if (fn == null || fn.isnil()) throw new LuaError("getVoronoiEdgeJitter is not available");
                return fn.invoke(LuaValue.varargsOf(new LuaValue[]{
                    LuaValue.valueOf(args.arg(1).checkdouble()),
                    LuaValue.valueOf(args.arg(2).checkdouble()),
                    LuaValue.valueOf(args.arg(3).checkdouble()),
                    LuaValue.valueOf(args.arg(4).checkdouble()),
                    LuaValue.valueOf(args.arg(5).checkdouble())
                }));
            }
        });

        // isSelected — true when no selection
        globals.set("isSelected", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                return LuaValue.TRUE;
            }
        });
    }

    private void registerPlayerVars() {
        var player = MinecraftClient.getInstance().player;
        if (player != null) {
            var pos = player.getPos();
            globals.set("player_x", LuaValue.valueOf(pos.x));
            globals.set("player_y", LuaValue.valueOf(pos.y));
            globals.set("player_z", LuaValue.valueOf(pos.z));
            globals.set("player_yaw", LuaValue.valueOf(player.getYaw()));
            globals.set("player_pitch", LuaValue.valueOf(player.getPitch()));
        } else {
            globals.set("player_x", LuaValue.valueOf(0));
            globals.set("player_y", LuaValue.valueOf(0));
            globals.set("player_z", LuaValue.valueOf(0));
            globals.set("player_yaw", LuaValue.valueOf(0));
            globals.set("player_pitch", LuaValue.valueOf(0));
        }
        // activeBlockState — Axiom's current active block
        try {
            globals.set("activeBlockState", LuaValue.valueOf(
                Block.getRawIdFromState(com.moulberry.axiom.tools.Tool.getActiveBlock())));
        } catch (Throwable t) {
            globals.set("activeBlockState", LuaValue.valueOf(0));
        }
    }

    private void registerApis() {
        LightLevelApi.register(globals);
        DistanceApi.register(globals);
        ColorApi.register(globals);
        MathApi.register(globals);

        RotationApi.register(globals);
        MiscApi.register(globals);
        BlockApi.register(globals);
        BasicNoiseApi.register(globals);
        CellularNoiseApi.register(globals);
        AggregateNoiseApi.register(globals);
        SpectralNoiseApi.register(globals);
    }

    public void setPos(int x, int y, int z) {
        globals.set("x", LuaValue.valueOf(x));
        globals.set("y", LuaValue.valueOf(y));
        globals.set("z", LuaValue.valueOf(z));
    }

    public void setIndex(int i) {
        globals.set("index", LuaValue.valueOf(i));
    }

    public void clearStaged() {
        region = new ChunkedBlockRegion();
    }

    public void setGizmoPositions(List<net.minecraft.util.math.Vec3d> positions) {
        var t = new LuaTable();
        for (int i = 0; i < positions.size(); i++) {
            var v = positions.get(i);
            var pt = new LuaTable();
            pt.set(1, LuaValue.valueOf(v.x));
            pt.set(2, LuaValue.valueOf(v.y));
            pt.set(3, LuaValue.valueOf(v.z));
            t.set(i + 1, pt);
        }
        globals.set("gizmo_points", t);
        globals.set("gizmo_count", LuaValue.valueOf(positions.size()));
    }

    public LuaValue run(String code) {
        try {
            return globals.load(code).call();
        } catch (Exception e) {
            throw new RuntimeException("Script error: " + e.getMessage(), e);
        }
    }

    public LuaValue compile(String code) {
        return globals.load(code);
    }

    public LuaValue runCompiled(LuaValue fn) {
        try {
            return fn.call();
        } catch (Exception e) {
            throw new RuntimeException("Script error: " + e.getMessage(), e);
        }
    }

    public String[] splitOnce(String script) {
        String[] lines = script.split("\r?\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().equals("$once$")) {
                String before = String.join("\n", java.util.Arrays.copyOfRange(lines, 0, i));
                String after = String.join("\n", java.util.Arrays.copyOfRange(lines, i + 1, lines.length));
                return new String[]{before, after};
            }
        }
        return new String[]{script, null};
    }

    public void apply() {
        if (region.count() == 0) return;
        RegionHelper.pushBlockRegionChange(region, "RunTool");
    }
}
