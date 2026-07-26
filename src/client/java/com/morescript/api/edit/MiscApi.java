package com.morescript.api.edit;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;

import com.morescript.exec.ScriptStagingRegion;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class MiscApi {

    private static final BlockPos[] FACE_DIRS = {
        new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0),
        new BlockPos(0, 1, 0), new BlockPos(0, -1, 0),
        new BlockPos(0, 0, 1), new BlockPos(0, 0, -1)
    };

    private static int lookupBlock(int x, int y, int z) {
        var world = Minecraft.getInstance().level;
        if (world == null) return 0;
        var staging = ScriptStagingRegion.getCurrent();
        if (staging != null) {
            var staged = staging.getStaged(new BlockPos(x, y, z));
            if (staged != null) return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(staged.getBlock());
        }
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(world.getBlockState(new BlockPos(x, y, z)).getBlock());
    }

    public static void register(Globals globals) {
        globals.set("closeGaps", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("closeGaps requires 7 arguments: x1, y1, z1, x2, y2, z2, iterations");
                }
                int x1 = args.arg(1).checkint();
                int y1 = args.arg(2).checkint();
                int z1 = args.arg(3).checkint();
                int x2 = args.arg(4).checkint();
                int y2 = args.arg(5).checkint();
                int z2 = args.arg(6).checkint();
                int iterations = args.arg(7).checkint();

                int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
                int minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
                int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);

                var staging = ScriptStagingRegion.getCurrent();
                int totalFilled = 0;

                for (int iter = 0; iter < iterations; iter++) {
                    var grid = new HashMap<BlockPos, Integer>();
                    for (int y = minY; y <= maxY; y++) {
                        for (int x = minX; x <= maxX; x++) {
                            for (int z = minZ; z <= maxZ; z++) {
                                var pos = new BlockPos(x, y, z);
                                grid.put(pos, lookupBlock(x, y, z));
                            }
                        }
                    }

                    var fills = new HashMap<BlockPos, Integer>();
                    var isAir = new HashMap<BlockPos, Boolean>();

                    for (var entry : grid.entrySet()) {
                        var pos = entry.getKey();
                        int blockId = entry.getValue();
                        isAir.put(pos, blockId == 0);

                        if (blockId != 0) continue;

                        var typeCounts = new HashMap<Integer, Integer>();
                        int nonAirCount = 0;

                        for (var dir : FACE_DIRS) {
                            var nb = new BlockPos(pos.getX() + dir.getX(),
                                                    pos.getY() + dir.getY(),
                                                    pos.getZ() + dir.getZ());
                            var nbId = grid.get(nb);
                            if (nbId != null && nbId != 0) {
                                nonAirCount++;
                                typeCounts.merge(nbId, 1, Integer::sum);
                            }
                        }

                        if (nonAirCount == 0) continue;

                        int bestType = 0, bestCount = 0;
                        for (var te : typeCounts.entrySet()) {
                            if (te.getValue() > bestCount) {
                                bestCount = te.getValue();
                                bestType = te.getKey();
                            }
                        }
                        fills.put(pos, bestType);
                    }

                    var erosionRemoves = new HashSet<BlockPos>();
                    for (var fillEntry : fills.entrySet()) {
                        var pos = fillEntry.getKey();
                        boolean exposedToAir = false;

                        for (var dir : FACE_DIRS) {
                            var nb = new BlockPos(pos.getX() + dir.getX(),
                                                    pos.getY() + dir.getY(),
                                                    pos.getZ() + dir.getZ());
                            if (Boolean.TRUE.equals(isAir.get(nb)) && !fills.containsKey(nb)) {
                                exposedToAir = true;
                                break;
                            }
                        }

                        if (exposedToAir) erosionRemoves.add(pos);
                    }
                    for (var pos : erosionRemoves) fills.remove(pos);

                    int iterFilled = 0;
                    for (var fillEntry : fills.entrySet()) {
                        var pos = fillEntry.getKey();
                        staging.stageBlock(pos.getX(), pos.getY(), pos.getZ(), fillEntry.getValue());
                        iterFilled++;
                    }

                    totalFilled += iterFilled;
                    if (iterFilled == 0) break;
                }

                return LuaValue.valueOf(totalFilled);
            }
        });

        globals.set("openGaps", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 7) {
                    throw new LuaError("openGaps requires 7 arguments: x1, y1, z1, x2, y2, z2, iterations");
                }
                int x1 = args.arg(1).checkint();
                int y1 = args.arg(2).checkint();
                int z1 = args.arg(3).checkint();
                int x2 = args.arg(4).checkint();
                int y2 = args.arg(5).checkint();
                int z2 = args.arg(6).checkint();
                int iterations = args.arg(7).checkint();

                int minX = Math.min(x1, x2), maxX = Math.max(x1, x2);
                int minY = Math.min(y1, y2), maxY = Math.max(y1, y2);
                int minZ = Math.min(z1, z2), maxZ = Math.max(z1, z2);

                var staging = ScriptStagingRegion.getCurrent();
                int totalRemoved = 0;

                for (int iter = 0; iter < iterations; iter++) {
                    var grid = new HashMap<BlockPos, Integer>();
                    for (int y = minY; y <= maxY; y++) {
                        for (int x = minX; x <= maxX; x++) {
                            for (int z = minZ; z <= maxZ; z++) {
                                var pos = new BlockPos(x, y, z);
                                grid.put(pos, lookupBlock(x, y, z));
                            }
                        }
                    }

                    var eroded = new HashSet<BlockPos>();

                    for (var entry : grid.entrySet()) {
                        var pos = entry.getKey();
                        if (entry.getValue() == 0) continue;

                        for (var dir : FACE_DIRS) {
                            var nb = new BlockPos(pos.getX() + dir.getX(),
                                                    pos.getY() + dir.getY(),
                                                    pos.getZ() + dir.getZ());
                            var nbId = grid.get(nb);
                            if (nbId == null || nbId == 0) {
                                eroded.add(pos);
                                break;
                            }
                        }
                    }

                    var restored = new HashSet<BlockPos>();
                    if (!eroded.isEmpty()) {
                        for (var pos : eroded) {
                            for (var dir : FACE_DIRS) {
                                var nb = new BlockPos(pos.getX() + dir.getX(),
                                                        pos.getY() + dir.getY(),
                                                        pos.getZ() + dir.getZ());
                                var nbId = grid.get(nb);
                                if (nbId != null && nbId != 0 && !eroded.contains(nb)) {
                                    restored.add(pos);
                                    break;
                                }
                            }
                        }
                    }

                    int iterRemoved = 0;
                    for (var pos : eroded) {
                        if (restored.contains(pos)) continue;
                        staging.stageBlock(pos.getX(), pos.getY(), pos.getZ(), 0);
                        iterRemoved++;
                    }

                    totalRemoved += iterRemoved;
                    if (iterRemoved == 0) break;
                }

                return LuaValue.valueOf(totalRemoved);
            }
        });

        globals.set("floodFill", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 4) {
                    throw new LuaError("floodFill requires 4 arguments: x, y, z, block");
                }
                int sx = args.arg(1).checkint();
                int sy = args.arg(2).checkint();
                int sz = args.arg(3).checkint();
                int targetBlock = args.arg(4).checkint();

                int sourceBlock = lookupBlock(sx, sy, sz);
                if (sourceBlock == targetBlock) return LuaValue.valueOf(0);

                var staging = ScriptStagingRegion.getCurrent();
                var visited = new HashSet<BlockPos>();
                var queue = new ArrayDeque<BlockPos>();
                var start = new BlockPos(sx, sy, sz);
                visited.add(start);
                queue.add(start);

                int count = 0;

                while (!queue.isEmpty()) {
                    var p = queue.poll();
                    staging.stageBlock(p.getX(), p.getY(), p.getZ(), targetBlock);
                    count++;

                    for (var dir : FACE_DIRS) {
                        int nx = p.getX() + dir.getX();
                        int ny = p.getY() + dir.getY();
                        int nz = p.getZ() + dir.getZ();
                        if (ny < -64 || ny > 319) continue;

                        var nb = new BlockPos(nx, ny, nz);
                        if (visited.contains(nb)) continue;

                        if (lookupBlock(nx, ny, nz) == sourceBlock) {
                            visited.add(nb);
                            queue.add(nb);
                        }
                    }
                }

                return LuaValue.valueOf(count);
            }
        });
    }
}
