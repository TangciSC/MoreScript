package com.morescript.api.block;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashSet;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.core.BlockPos;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class BlockApi {

    private static final BlockPos[] FACE_DIRS = {
        new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0),
        new BlockPos(0, 1, 0), new BlockPos(0, -1, 0),
        new BlockPos(0, 0, 1), new BlockPos(0, 0, -1)
    };

    private static LuaValue getGlobalFn(Globals globals, String name) {
        var fn = globals.get(name);
        if (fn == null || fn.isnil() || !fn.isfunction()) {
            throw new LuaError(name + " is not available");
        }
        return fn;
    }

    private static int setBlockProps(LuaValue wpFn, int blockId, String... props) {
        int result = blockId;
        for (String prop : props) {
            result = wpFn.call(LuaValue.valueOf(result), LuaValue.valueOf(prop)).checkint();
        }
        return result;
    }

    public static void register(Globals globals) {

        globals.set("getNeighbors", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() < 3) {
                    throw new LuaError("getNeighbors requires at least 3 arguments: x, y, z [, includeVertical]");
                }
                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();
                boolean includeVertical = args.narg() >= 4 && args.arg(4).toboolean();

                var getBlockFn = getGlobalFn(globals, "getBlock");

                var t = new LuaTable();
                t.set(LuaValue.valueOf("n"),  getBlockFn.call(LuaValue.valueOf(x),     LuaValue.valueOf(y), LuaValue.valueOf(z - 1)).arg1());
                t.set(LuaValue.valueOf("s"),  getBlockFn.call(LuaValue.valueOf(x),     LuaValue.valueOf(y), LuaValue.valueOf(z + 1)).arg1());
                t.set(LuaValue.valueOf("e"),  getBlockFn.call(LuaValue.valueOf(x + 1), LuaValue.valueOf(y), LuaValue.valueOf(z)).arg1());
                t.set(LuaValue.valueOf("w"),  getBlockFn.call(LuaValue.valueOf(x - 1), LuaValue.valueOf(y), LuaValue.valueOf(z)).arg1());
                t.set(LuaValue.valueOf("ne"), getBlockFn.call(LuaValue.valueOf(x + 1), LuaValue.valueOf(y), LuaValue.valueOf(z - 1)).arg1());
                t.set(LuaValue.valueOf("nw"), getBlockFn.call(LuaValue.valueOf(x - 1), LuaValue.valueOf(y), LuaValue.valueOf(z - 1)).arg1());
                t.set(LuaValue.valueOf("se"), getBlockFn.call(LuaValue.valueOf(x + 1), LuaValue.valueOf(y), LuaValue.valueOf(z + 1)).arg1());
                t.set(LuaValue.valueOf("sw"), getBlockFn.call(LuaValue.valueOf(x - 1), LuaValue.valueOf(y), LuaValue.valueOf(z + 1)).arg1());

                if (includeVertical) {
                    t.set(LuaValue.valueOf("u"), getBlockFn.call(LuaValue.valueOf(x), LuaValue.valueOf(y + 1), LuaValue.valueOf(z)).arg1());
                    t.set(LuaValue.valueOf("d"), getBlockFn.call(LuaValue.valueOf(x), LuaValue.valueOf(y - 1), LuaValue.valueOf(z)).arg1());
                }

                return t;
            }
        });

        globals.set("inferStairState", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 4) {
                    throw new LuaError("inferStairState requires 4 arguments: x, y, z, blockId");
                }
                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();
                int blockId = args.arg(4).checkint();

                var world = Minecraft.getInstance().level;
                if (world == null) {
                    throw new LuaError("inferStairState: world is not available");
                }

                Block targetBlock = Block.stateById(blockId).getBlock();

                var posN  = new BlockPos(x,     y, z - 1);
                var posS  = new BlockPos(x,     y, z + 1);
                var posE  = new BlockPos(x + 1, y, z);
                var posW  = new BlockPos(x - 1, y, z);
                var posNE = new BlockPos(x + 1, y, z - 1);
                var posNW = new BlockPos(x - 1, y, z - 1);
                var posSE = new BlockPos(x + 1, y, z + 1);
                var posSW = new BlockPos(x - 1, y, z + 1);

                boolean n  = world.getBlockState(posN).getBlock() == targetBlock;
                boolean s  = world.getBlockState(posS).getBlock() == targetBlock;
                boolean e  = world.getBlockState(posE).getBlock() == targetBlock;
                boolean w  = world.getBlockState(posW).getBlock() == targetBlock;
                boolean ne = world.getBlockState(posNE).getBlock() == targetBlock;
                boolean nw = world.getBlockState(posNW).getBlock() == targetBlock;
                boolean se = world.getBlockState(posSE).getBlock() == targetBlock;
                boolean sw = world.getBlockState(posSW).getBlock() == targetBlock;

                var wpFn = getGlobalFn(globals, "withBlockProperty");

                if (n && w) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=outer_left", "facing=north"));
                if (n && e) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=outer_left", "facing=east"));
                if (s && w) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=outer_left", "facing=west"));
                if (s && e) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=outer_left", "facing=south"));

                if (n && sw) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=west"));
                if (n && se) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=east"));
                if (s && nw) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=west"));
                if (s && ne) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=east"));
                if (w && ne) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=north"));
                if (w && se) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=south"));
                if (e && nw) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=north"));
                if (e && sw) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=south"));

                if (ne && sw) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=inner_left", "facing=south"));
                if (nw && se) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=inner_left", "facing=east"));

                if (n || s) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=west"));
                if (e || w) return LuaValue.valueOf(setBlockProps(wpFn, blockId, "shape=straight", "facing=north"));

                return LuaValue.valueOf(blockId);
            }
        });

        globals.set("listBlockProperties", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 1) {
                    throw new LuaError("listBlockProperties requires 1 argument: blockId");
                }
                int blockId = args.arg(1).checkint();
                var t = new LuaTable();

                try {
                    BlockState state = Block.stateById(blockId);
                    if (state == null || state.isAir()) {
                        return t;
                    }
                    Collection<net.minecraft.world.level.block.state.properties.Property<?>> properties = state.getProperties();
                    for (net.minecraft.world.level.block.state.properties.Property<?> prop : properties) {
                        var values = new LuaTable();
                        int i = 1;
                        for (Object val : prop.getPossibleValues()) {
                            values.set(LuaValue.valueOf(i++), LuaValue.valueOf(val.toString().toLowerCase()));
                        }
                        t.set(LuaValue.valueOf(prop.getName()), values);
                    }
                } catch (Exception ignored) {
                }

                return t;
            }
        });

        globals.set("withBlockProperties", new VarArgFunction() {
            @Override
            @SuppressWarnings({"unchecked", "rawtypes"})
            public Varargs invoke(Varargs args) {
                if (args.narg() != 2) {
                    throw new LuaError("withBlockProperties requires 2 arguments: blockId, props");
                }
                int id = args.arg(1).checkint();
                BlockState st = Block.stateById(id);
                if (st == null) return LuaValue.valueOf(id);
                var propsTable = args.arg(2).checktable();

                LuaValue k = LuaValue.NIL;
                while (true) {
                    Varargs n = propsTable.next(k);
                    k = n.arg1();
                    if (k.isnil()) break;
                    String raw = n.arg(2).tojstring();
                    for (Property p : st.getProperties()) {
                        if (p.getName().equals(k.tojstring())) {
                            Comparable v = (Comparable) p.getValue(raw).orElse(null);
                            if (v != null) st = (BlockState) st.setValue(p, v);
                            break;
                        }
                    }
                }

                return LuaValue.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(st.getBlock()));
            }
        });

        globals.set("getConnectedBlocks", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() < 3) {
                    throw new LuaError("getConnectedBlocks requires at least 3 arguments: x, y, z [, blockId]");
                }
                int sx = args.arg(1).checkint();
                int sy = args.arg(2).checkint();
                int sz = args.arg(3).checkint();

                var getBlockFn = getGlobalFn(globals, "getBlock");

                int blockId;
                if (args.narg() >= 4) {
                    blockId = args.arg(4).checkint();
                } else {
                    blockId = getBlockFn.call(
                            LuaValue.valueOf(sx), LuaValue.valueOf(sy), LuaValue.valueOf(sz)).checkint();
                }

                var visited = new HashSet<BlockPos>();
                var queue = new ArrayDeque<BlockPos>();
                var start = new BlockPos(sx, sy, sz);
                visited.add(start);
                queue.add(start);

                var result = new LuaTable();
                int index = 1;

                while (!queue.isEmpty()) {
                    var p = queue.poll();

                    var posT = new LuaTable();
                    posT.set(LuaValue.valueOf(1), LuaValue.valueOf(p.getX()));
                    posT.set(LuaValue.valueOf(2), LuaValue.valueOf(p.getY()));
                    posT.set(LuaValue.valueOf(3), LuaValue.valueOf(p.getZ()));
                    result.set(LuaValue.valueOf(index++), posT);

                    for (var dir : FACE_DIRS) {
                        int nx = p.getX() + dir.getX();
                        int ny = p.getY() + dir.getY();
                        int nz = p.getZ() + dir.getZ();

                        if (ny < -64 || ny > 319) continue;

                        var nb = new BlockPos(nx, ny, nz);
                        if (visited.contains(nb)) continue;

                        int nbBlock = getBlockFn.call(
                                LuaValue.valueOf(nx), LuaValue.valueOf(ny), LuaValue.valueOf(nz)).checkint();

                        if (nbBlock == blockId) {
                            visited.add(nb);
                            queue.add(nb);
                        }
                    }
                }

                return result;
            }
        });

        globals.set("getBlockProperties", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("getBlockProperties requires 3 arguments: x, y, z");
                }
                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();

                var world = Minecraft.getInstance().level;
                if (world == null) {
                    throw new LuaError("getBlockProperties: world is not available");
                }

                BlockState state = world.getBlockState(new BlockPos(x, y, z));
                var t = new LuaTable();

                for (var prop : state.getProperties()) {
                    String name = prop.getName();
                    Object val = state.getValue(prop);
                    if (val != null) {
                        t.set(LuaValue.valueOf(name), LuaValue.valueOf(val.toString().toLowerCase()));
                    }
                }

                return t;
            }
        });
    }
}
