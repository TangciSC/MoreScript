package com.morescript.exec;

import com.morescript.api.color.ColorUtil;
import com.morescript.api.noise.basic.BasicNoiseApi;
import com.moulberry.axiom.block_maps.BlockColourMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public final class ScriptBuiltins {

    private static final LuaTable BLOCKS_TABLE = buildBlocksTable();

    private ScriptBuiltins() {}

    private static LuaTable buildBlocksTable() {
        var table = new LuaTable();
        for (Block block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            Identifier id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
            if (id == null) continue;
            int rawId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(block);
            table.set(LuaValue.valueOf(id.getPath()), LuaValue.valueOf(rawId));
        }
        return table;
    }

    public static void registerBlocksTable(Globals globals) {
        globals.set("blocks", BLOCKS_TABLE);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState applyProperty(BlockState st, Property prop, String value) {
        Comparable v = (Comparable) prop.getValue(value).orElse(null);
        if (v != null) return st.setValue(prop, v);
        return st;
    }

    public static void registerBuiltins(Globals globals, ScriptStagingRegion staging) {
        globals.set("getBlock", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();
                var pos = new BlockPos(x, y, z);
                var staged = staging.getStaged(pos);
                if (staged != null) {
                    return LuaValue.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(staged.getBlock()));
                }
                var world = Minecraft.getInstance().level;
                if (world == null) return LuaValue.valueOf(0);
                var state = world.getBlockState(pos);
                return LuaValue.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(state.getBlock()));
            }
        });

        globals.set("getBlockState", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();
                var pos = new BlockPos(x, y, z);
                var staged = staging.getStaged(pos);
                if (staged != null) {
                    return LuaValue.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(staged.getBlock()));
                }
                var world = Minecraft.getInstance().level;
                if (world == null) return LuaValue.valueOf(0);
                return LuaValue.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(world.getBlockState(pos).getBlock()));
            }
        });

        globals.set("setBlock", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                staging.stageBlock(args.arg(1).checkint(), args.arg(2).checkint(),
                          args.arg(3).checkint(), args.arg(4).checkint());
                return LuaValue.NIL;
            }
        });

        globals.set("withBlockProperty", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int id = args.arg(1).checkint();
                String raw = args.arg(2).checkjstring();
                BlockState st = Block.stateById(id);
                if (st == null) return LuaValue.valueOf(id);
                String[] parts = raw.split("=", 2);
                if (parts.length != 2) return LuaValue.valueOf(id);
                for (Property<?> p : st.getProperties()) {
                    if (p.getName().equals(parts[0])) {
                        BlockState next = applyProperty(st, p, parts[1]);
                        return LuaValue.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(next.getBlock()));
                    }
                }
                return LuaValue.valueOf(id);
            }
        });

        globals.set("getHighestBlockYAt", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int x = args.arg(1).checkint();
                int z = args.arg(2).checkint();
                var world = Minecraft.getInstance().level;
                if (world == null) return LuaValue.valueOf(-64);
                return LuaValue.valueOf(world.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
            }
        });

        globals.set("isSolid", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                BlockState st = Block.stateById(args.arg(1).checkint());
                return LuaValue.valueOf(st != null && st.isSolid());
            }
        });

        globals.set("isBlockTagged", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int id = args.arg(1).checkint();
                String tag = args.arg(2).checkjstring();
                BlockState st = Block.stateById(id);
                if (st == null) return LuaValue.valueOf(false);
                TagKey<Block> key = TagKey.create(Registries.BLOCK, Identifier.tryParse(tag));
                if (key == null) return LuaValue.valueOf(false);
                return LuaValue.valueOf(st.is(key));
            }
        });

        globals.set("getBlockRGB", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                BlockState st = Block.stateById(args.arg(1).checkint());
                if (st == null || st.isAir()) return LuaValue.NIL;
                var lab = BlockColourMap.getLab(st.getBlock());
                if (lab == null) return LuaValue.NIL;
                int triplet = ColorUtil.labToRgb(lab.x, lab.y, lab.z);
                return LuaValue.valueOf(triplet);
            }
        });

        globals.set("findClosestBlockToRGB", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int rgb = args.arg(1).checkint();
                int flags = args.narg() >= 2 ? args.arg(2).checkint() : 0;
                int index = args.narg() >= 3 ? Math.max(1, args.arg(3).checkint()) : 1;
                var lab = ColorUtil.rgbToLab(rgb);
                var results = BlockColourMap.getNearestLabN(lab.x, lab.y, lab.z, index, flags);
                if (results.isEmpty()) return LuaValue.valueOf(0);
                return LuaValue.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(results.get(results.size() - 1).getBlock()));
            }
        });

        globals.set("getBlockProperty", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                int id = args.arg(1).checkint();
                String propName = args.arg(2).checkjstring();
                BlockState st = Block.stateById(id);
                if (st == null) return LuaValue.NIL;
                for (Property<?> p : st.getProperties()) {
                    if (p.getName().equals(propName)) {
                        return LuaValue.valueOf(st.getValue(p).toString());
                    }
                }
                return LuaValue.NIL;
            }
        });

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

        globals.set("isSelected", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                return LuaValue.TRUE;
            }
        });
    }

    public static void registerPlayerVars(Globals globals) {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            var pos = player.getPosition(1.0f);
            globals.set("player_x", LuaValue.valueOf(pos.x));
            globals.set("player_y", LuaValue.valueOf(pos.y));
            globals.set("player_z", LuaValue.valueOf(pos.z));
            globals.set("player_yaw", LuaValue.valueOf(player.getXRot()));
            globals.set("player_pitch", LuaValue.valueOf(player.getYRot()));
        } else {
            globals.set("player_x", LuaValue.valueOf(0));
            globals.set("player_y", LuaValue.valueOf(0));
            globals.set("player_z", LuaValue.valueOf(0));
            globals.set("player_yaw", LuaValue.valueOf(0));
            globals.set("player_pitch", LuaValue.valueOf(0));
        }
        try {
            globals.set("activeBlockState", LuaValue.valueOf(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(com.moulberry.axiom.tools.Tool.getActiveBlock().getBlock())));
        } catch (Throwable t) {
            globals.set("activeBlockState", LuaValue.valueOf(0));
        }
    }
}
