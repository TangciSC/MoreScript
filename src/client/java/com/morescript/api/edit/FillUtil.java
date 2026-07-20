package com.morescript.api.edit;

public class FillUtil {

    private static final int MIN_Y = -64;
    private static final int MAX_Y = 319;

    public static int clampY(int y) {
        if (y < MIN_Y) return MIN_Y;
        if (y > MAX_Y) return MAX_Y;
        return y;
    }

    public static boolean isHollowDegenerate(int thickness, int geoSize) {
        return thickness * 2 >= geoSize;
    }

    public static boolean isOnBoxSurface(int x, int y, int z,
                                         int minX, int minY, int minZ,
                                         int maxX, int maxY, int maxZ,
                                         int thickness) {
        return (x - minX < thickness) || (maxX - x < thickness)
            || (y - minY < thickness) || (maxY - y < thickness)
            || (z - minZ < thickness) || (maxZ - z < thickness);
    }
}
