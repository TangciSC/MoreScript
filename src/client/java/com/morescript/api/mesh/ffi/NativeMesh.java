package com.morescript.api.mesh.ffi;

import com.morescript.api.noise.ffi.NativeLibLoader;

public class NativeMesh {

    public static native int[] voxelize(
        double[] vertices,
        int[] faces,
        int minX, int minY, int minZ,
        int maxX, int maxY, int maxZ,
        boolean convex,
        boolean useSlabs,
        boolean useStairs,
        boolean useTrapdoors,
        boolean usePistons,
        boolean useWalls,
        boolean usePanes,
        boolean useDaylightDetectors,
        float voxelEps
    );

    public static native int[] voxelizeExtrusion(
        double[] polyXZ,
        double bottomY,
        double topY,
        int minX, int minY, int minZ,
        int maxX, int maxY, int maxZ,
        boolean useSlabs,
        boolean useStairs,
        boolean useTrapdoors,
        boolean usePistons,
        boolean useWalls,
        boolean usePanes,
        boolean useDaylightDetectors,
        float voxelEps
    );

    public static native int[] voxelizeSurface(
        double[] topVerts,
        int[] topFaces,
        double thickness,
        int minX, int minY, int minZ,
        int maxX, int maxY, int maxZ,
        boolean useSlabs,
        boolean useStairs,
        boolean useTrapdoors,
        boolean usePistons,
        boolean useWalls,
        boolean usePanes,
        boolean useDaylightDetectors,
        float voxelEps
    );

    static {
        NativeLibLoader.ensureVoxelLoaded();
    }
}
