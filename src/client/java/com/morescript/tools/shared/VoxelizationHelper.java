package com.morescript.tools.shared;

import com.github.quickhull3d.Point3d;
import com.morescript.api.mesh.ffi.NativeMesh;
import com.morescript.i18n.I18n;
import com.morescript.ide.MoreScriptConfig;
import com.morescript.ide.MoreScriptIDE;
import com.moulberry.axiom.render.regions.ChunkedBlockRegion;
import com.moulberry.axiom.utils.RegionHelper;
import com.moulberry.axiom.world_modification.CompressedBlockEntity;
import com.moulberry.axiom.world_modification.undo.AdditionalUndoOperation;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import java.io.ByteArrayOutputStream;

public final class VoxelizationHelper {

    public static final int[] EMPTY = {0, -1, 0, 0, 0, 0, 0, 0, 0};

    /** Native result body stride: [x, y, z, type, fillPct] per block. */
    public static final int BLOCK_STRIDE = 5;

    public static class Result {
        public int debugThreadCount;
        public int debugCoreCount;
        public int debugPreclassMs;
        public int debugMatchMs;
        public int debugCandidate;
        public int debugInterior;
        public int debugEdge;
        public int debugAir;
        public int debugHit;
        public long debugJavaMs;
    }

    /**
     * Maps one native output record to the BlockState actually placed.
     * fillPct: 0-100 full-cube fill percentage for edge blocks, -1 for interior blocks.
     */
    @FunctionalInterface
    public interface BlockResolver {
        BlockState resolve(int x, int y, int z, int ty, int fillPct);
    }

    public static int[] executeVoxel(
        Point3d[] cachedVertices, int[][] cachedFaces,
        boolean convex,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out
    ) {
        return executeVoxel(cachedVertices, cachedFaces, convex,
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            toolName, out, (BlockResolver) null);
    }

    public static int[] executeVoxel(
        Point3d[] cachedVertices, int[][] cachedFaces,
        boolean convex,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out, BlockPalette palette
    ) {
        BlockResolver resolver = palette == null ? null
            : (x, y, z, ty, fill) -> palette.resolve(ty);
        return executeVoxel(cachedVertices, cachedFaces, convex,
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            toolName, out, resolver, palette, null);
    }

    public static int[] executeVoxel(
        Point3d[] cachedVertices, int[][] cachedFaces,
        boolean convex,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out, BlockResolver resolver
    ) {
        return executeVoxel(cachedVertices, cachedFaces, convex,
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors, toolName, out, resolver, null, null);
    }

    public static int[] executeVoxel(
        Point3d[] cachedVertices, int[][] cachedFaces,
        boolean convex,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out, BlockResolver resolver,
        BlockPalette palette,
        AdditionalUndoOperation additionalUndoOp
    ) {
        double[] verts = new double[cachedVertices.length * 3];
        for (int i = 0; i < cachedVertices.length; i++) {
            verts[i * 3] = cachedVertices[i].x;
            verts[i * 3 + 1] = cachedVertices[i].y;
            verts[i * 3 + 2] = cachedVertices[i].z;
        }

        int[] faceIndices = new int[cachedFaces.length * 3];
        for (int i = 0; i < cachedFaces.length; i++) {
            faceIndices[i * 3] = cachedFaces[i][0];
            faceIndices[i * 3 + 1] = cachedFaces[i][1];
            faceIndices[i * 3 + 2] = cachedFaces[i][2];
        }

        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        for (Point3d p : cachedVertices) {
            if (p.x < minX) minX = p.x; if (p.x > maxX) maxX = p.x;
            if (p.y < minY) minY = p.y; if (p.y > maxY) maxY = p.y;
            if (p.z < minZ) minZ = p.z; if (p.z > maxZ) maxZ = p.z;
        }

        long t0 = System.nanoTime();
        int[] result = NativeMesh.voxelize(
            verts, faceIndices,
            (int) Math.floor(minX), (int) Math.floor(minY), (int) Math.floor(minZ),
            (int) Math.ceil(maxX), (int) Math.ceil(maxY), (int) Math.ceil(maxZ),
            convex, useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            MoreScriptConfig.getVoxelEps()
        );
        if (out != null) out.debugJavaMs = (System.nanoTime() - t0) / 1_000_000;

        if (result == null || result.length < 9) {
            if (out != null) {
                out.debugThreadCount = 0; out.debugCoreCount = -1;
                out.debugPreclassMs = 0; out.debugMatchMs = 0;
                out.debugCandidate = 0; out.debugInterior = 0;
                out.debugEdge = 0; out.debugAir = 0; out.debugHit = 0;
            }
            return null;
        }

        if (out != null) {
            out.debugThreadCount = result[0];
            out.debugCoreCount = result[1];
            out.debugPreclassMs = result[2];
            out.debugMatchMs = result[3];
            out.debugCandidate = result[4];
            out.debugInterior = result[5];
            out.debugEdge = result[6];
            out.debugAir = result[7];
            out.debugHit = result[8];
        }
        if (result.length == 9) return null;

        ChunkedBlockRegion region = new ChunkedBlockRegion();
        Long2ObjectMap<CompressedBlockEntity> nbtMap = null;
        ByteArrayOutputStream nbtBaos = null;
        for (int i = 9; i < result.length; i += BLOCK_STRIDE) {
            int x = result[i], y = result[i + 1], z = result[i + 2];
            int ty = result[i + 3];
            int fill = result[i + 4];
            BlockState st = resolver != null
                ? resolver.resolve(x, y, z, ty, fill)
                : VoxelBlockStates.lookup(ty);
            if (st != null) region.addBlock(x, y, z, st);
            if (palette != null) {
                CompoundTag tag = palette.getNbtForSlot(BlockPalette.slotForType(ty));
                if (tag != null) {
                    if (nbtMap == null) nbtMap = new Long2ObjectOpenHashMap<>();
                    if (nbtBaos == null) nbtBaos = new ByteArrayOutputStream();
                    nbtBaos.reset();
                    nbtMap.put(BlockPos.asLong(x, y, z), CompressedBlockEntity.compress(tag, nbtBaos));
                }
            }
        }

        if (result[8] > 0) {
            if (additionalUndoOp != null) {
                RegionHelper.pushBlockRegionChange(region, nbtMap, null, result[8], additionalUndoOp);
            } else {
                RegionHelper.pushBlockRegionChange(region, nbtMap, I18n.get("history.placed_blocks", result[8]), result[8]);
            }
            MoreScriptIDE.addOutput(I18n.get("tool.common.filled", result[8]));
        }
        return result;
    }

    private VoxelizationHelper() {}

    public static int[] executeVoxelExtrusion(
        double[] polyXZ, double bottomY, double topY,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out
    ) {
        return executeVoxelExtrusion(polyXZ, bottomY, topY,
            minX, minY, minZ, maxX, maxY, maxZ,
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            toolName, out, (BlockResolver) null);
    }

    public static int[] executeVoxelExtrusion(
        double[] polyXZ, double bottomY, double topY,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out, BlockPalette palette
    ) {
        BlockResolver resolver = palette == null ? null
            : (x, y, z, ty, fill) -> palette.resolve(ty);
        return executeVoxelExtrusion(polyXZ, bottomY, topY,
            minX, minY, minZ, maxX, maxY, maxZ,
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            toolName, out, resolver);
    }

    public static int[] executeVoxelExtrusion(
        double[] polyXZ, double bottomY, double topY,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out, BlockResolver resolver
    ) {
        long t0 = System.nanoTime();
        int[] result = NativeMesh.voxelizeExtrusion(
            polyXZ, bottomY, topY,
            (int) Math.floor(minX), (int) Math.floor(minY), (int) Math.floor(minZ),
            (int) Math.ceil(maxX), (int) Math.ceil(maxY), (int) Math.ceil(maxZ),
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            MoreScriptConfig.getVoxelEps()
        );
        if (out != null) out.debugJavaMs = (System.nanoTime() - t0) / 1_000_000;

        if (result == null || result.length < 9) {
            if (out != null) {
                out.debugThreadCount = 0; out.debugCoreCount = -1;
                out.debugPreclassMs = 0; out.debugMatchMs = 0;
                out.debugCandidate = 0; out.debugInterior = 0;
                out.debugEdge = 0; out.debugAir = 0; out.debugHit = 0;
            }
            return null;
        }

        if (out != null) {
            out.debugThreadCount = result[0];
            out.debugCoreCount = result[1];
            out.debugPreclassMs = result[2];
            out.debugMatchMs = result[3];
            out.debugCandidate = result[4];
            out.debugInterior = result[5];
            out.debugEdge = result[6];
            out.debugAir = result[7];
            out.debugHit = result[8];
        }
        if (result.length == 9) return null;

        ChunkedBlockRegion region = new ChunkedBlockRegion();
        for (int i = 9; i < result.length; i += BLOCK_STRIDE) {
            int x = result[i], y = result[i + 1], z = result[i + 2];
            int ty = result[i + 3];
            int fill = result[i + 4];
            BlockState st = resolver != null
                ? resolver.resolve(x, y, z, ty, fill)
                : VoxelBlockStates.lookup(ty);
            if (st != null) region.addBlock(x, y, z, st);
        }

        if (result[8] > 0) {
            RegionHelper.pushBlockRegionChange(region, toolName);
            MoreScriptIDE.addOutput(I18n.get("tool.common.filled", result[8]));
        }
        return result;
    }

    public static int[] executeVoxelSurface(
        Point3d[] topVerts, int[][] topFaces, double thickness,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out
    ) {
        return executeVoxelSurface(topVerts, topFaces, thickness,
            minX, minY, minZ, maxX, maxY, maxZ,
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            toolName, out, (BlockResolver) null);
    }

    public static int[] executeVoxelSurface(
        Point3d[] topVerts, int[][] topFaces, double thickness,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out, BlockPalette palette
    ) {
        BlockResolver resolver = palette == null ? null
            : (x, y, z, ty, fill) -> palette.resolve(ty);
        return executeVoxelSurface(topVerts, topFaces, thickness,
            minX, minY, minZ, maxX, maxY, maxZ,
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            toolName, out, resolver);
    }

    public static int[] executeVoxelSurface(
        Point3d[] topVerts, int[][] topFaces, double thickness,
        double minX, double minY, double minZ,
        double maxX, double maxY, double maxZ,
        boolean useSlabs, boolean useStairs, boolean useTrapdoors,
        boolean usePistons, boolean useWalls, boolean usePanes,
        boolean useDaylightDetectors,
        String toolName, Result out, BlockResolver resolver
    ) {
        double[] verts = new double[topVerts.length * 3];
        for (int i = 0; i < topVerts.length; i++) {
            verts[i * 3] = topVerts[i].x;
            verts[i * 3 + 1] = topVerts[i].y;
            verts[i * 3 + 2] = topVerts[i].z;
        }

        int[] faceIndices = new int[topFaces.length * 3];
        for (int i = 0; i < topFaces.length; i++) {
            faceIndices[i * 3] = topFaces[i][0];
            faceIndices[i * 3 + 1] = topFaces[i][1];
            faceIndices[i * 3 + 2] = topFaces[i][2];
        }

        long t0 = System.nanoTime();
        int[] result = NativeMesh.voxelizeSurface(
            verts, faceIndices, thickness,
            (int) Math.floor(minX), (int) Math.floor(minY), (int) Math.floor(minZ),
            (int) Math.ceil(maxX), (int) Math.ceil(maxY), (int) Math.ceil(maxZ),
            useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            MoreScriptConfig.getVoxelEps()
        );
        if (out != null) out.debugJavaMs = (System.nanoTime() - t0) / 1_000_000;

        if (result == null || result.length < 9) {
            if (out != null) {
                out.debugThreadCount = 0; out.debugCoreCount = -1;
                out.debugPreclassMs = 0; out.debugMatchMs = 0;
                out.debugCandidate = 0; out.debugInterior = 0;
                out.debugEdge = 0; out.debugAir = 0; out.debugHit = 0;
            }
            return null;
        }

        if (out != null) {
            out.debugThreadCount = result[0];
            out.debugCoreCount = result[1];
            out.debugPreclassMs = result[2];
            out.debugMatchMs = result[3];
            out.debugCandidate = result[4];
            out.debugInterior = result[5];
            out.debugEdge = result[6];
            out.debugAir = result[7];
            out.debugHit = result[8];
        }
        if (result.length == 9) return null;

        ChunkedBlockRegion region = new ChunkedBlockRegion();
        for (int i = 9; i < result.length; i += BLOCK_STRIDE) {
            int x = result[i], y = result[i + 1], z = result[i + 2];
            int ty = result[i + 3];
            int fill = result[i + 4];
            BlockState st = resolver != null
                ? resolver.resolve(x, y, z, ty, fill)
                : VoxelBlockStates.lookup(ty);
            if (st != null) region.addBlock(x, y, z, st);
        }

        if (result[8] > 0) {
            RegionHelper.pushBlockRegionChange(region, toolName);
            MoreScriptIDE.addOutput(I18n.get("tool.common.filled", result[8]));
        }
        return result;
    }
}
