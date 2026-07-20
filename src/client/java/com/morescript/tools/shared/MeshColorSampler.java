package com.morescript.tools.shared;

import com.github.quickhull3d.Point3d;
import com.morescript.tools.ObjParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Samples a target RGB color for a voxel by projecting the block center onto
 * the nearest mesh triangle, interpolating UV via barycentric coordinates and
 * reading the material's texture (or Kd fallback color).
 *
 * Triangles are bucketed into a uniform 1-block grid for nearest-triangle
 * lookup with expanding-ring search.
 */
public final class MeshColorSampler {

    private final Point3d[] verts;
    private final int[][] faces;
    private final ObjParser.MeshData raw;
    private final Map<Long, List<Integer>> grid = new HashMap<>();

    public MeshColorSampler(Point3d[] transformedVerts, int[][] faces, ObjParser.MeshData raw) {
        this.verts = transformedVerts;
        this.faces = faces;
        this.raw = raw;

        for (int f = 0; f < faces.length; f++) {
            Point3d a = verts[faces[f][0]], b = verts[faces[f][1]], c = verts[faces[f][2]];
            int minX = (int) Math.floor(Math.min(a.x, Math.min(b.x, c.x)));
            int maxX = (int) Math.floor(Math.max(a.x, Math.max(b.x, c.x)));
            int minY = (int) Math.floor(Math.min(a.y, Math.min(b.y, c.y)));
            int maxY = (int) Math.floor(Math.max(a.y, Math.max(b.y, c.y)));
            int minZ = (int) Math.floor(Math.min(a.z, Math.min(b.z, c.z)));
            int maxZ = (int) Math.floor(Math.max(a.z, Math.max(b.z, c.z)));
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        grid.computeIfAbsent(cellKey(x, y, z), k -> new ArrayList<>()).add(f);
                    }
                }
            }
        }
    }

    private static long cellKey(int x, int y, int z) {
        return ((long) (x & 0x1FFFFF) << 42) | ((long) (y & 0x1FFFFF) << 21) | (z & 0x1FFFFF);
    }

    /** Returns 0xRRGGBB, or -1 if no color data is available for the nearest surface. */
    public int sample(int bx, int by, int bz) {
        double px = bx + 0.5, py = by + 0.5, pz = bz + 0.5;

        int bestFace = -1;
        double bestDist = Double.MAX_VALUE;
        double bestU = 0, bestV = 0, bestW = 0;

        for (int radius = 0; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != radius) continue;
                        List<Integer> cell = grid.get(cellKey(bx + dx, by + dy, bz + dz));
                        if (cell == null) continue;
                        for (int f : cell) {
                            double[] r = closestPointBary(f, px, py, pz);
                            if (r[0] < bestDist) {
                                bestDist = r[0];
                                bestFace = f;
                                bestU = r[1]; bestV = r[2]; bestW = r[3];
                            }
                        }
                    }
                }
            }
            if (bestFace >= 0 && bestDist <= (double) radius * radius) break;
        }

        if (bestFace < 0) return -1;
        return colorAt(bestFace, bestU, bestV, bestW);
    }

    /** Returns {distSq, u, v, w} barycentric weights of closest point on triangle f. */
    private double[] closestPointBary(int f, double px, double py, double pz) {
        Point3d a = verts[faces[f][0]], b = verts[faces[f][1]], c = verts[faces[f][2]];

        double abx = b.x - a.x, aby = b.y - a.y, abz = b.z - a.z;
        double acx = c.x - a.x, acy = c.y - a.y, acz = c.z - a.z;
        double apx = px - a.x, apy = py - a.y, apz = pz - a.z;

        double d1 = abx * apx + aby * apy + abz * apz;
        double d2 = acx * apx + acy * apy + acz * apz;
        if (d1 <= 0 && d2 <= 0) return distResult(px, py, pz, a.x, a.y, a.z, 1, 0, 0);

        double bpx = px - b.x, bpy = py - b.y, bpz = pz - b.z;
        double d3 = abx * bpx + aby * bpy + abz * bpz;
        double d4 = acx * bpx + acy * bpy + acz * bpz;
        if (d3 >= 0 && d4 <= d3) return distResult(px, py, pz, b.x, b.y, b.z, 0, 1, 0);

        double vc = d1 * d4 - d3 * d2;
        if (vc <= 0 && d1 >= 0 && d3 <= 0) {
            double t = d1 / (d1 - d3);
            return distResult(px, py, pz, a.x + abx * t, a.y + aby * t, a.z + abz * t, 1 - t, t, 0);
        }

        double cpx = px - c.x, cpy = py - c.y, cpz = pz - c.z;
        double d5 = abx * cpx + aby * cpy + abz * cpz;
        double d6 = acx * cpx + acy * cpy + acz * cpz;
        if (d6 >= 0 && d5 <= d6) return distResult(px, py, pz, c.x, c.y, c.z, 0, 0, 1);

        double vb = d5 * d2 - d1 * d6;
        if (vb <= 0 && d2 >= 0 && d6 <= 0) {
            double t = d2 / (d2 - d6);
            return distResult(px, py, pz, a.x + acx * t, a.y + acy * t, a.z + acz * t, 1 - t, 0, t);
        }

        double va = d3 * d6 - d5 * d4;
        if (va <= 0 && (d4 - d3) >= 0 && (d5 - d6) >= 0) {
            double t = (d4 - d3) / ((d4 - d3) + (d5 - d6));
            return distResult(px, py, pz,
                b.x + (c.x - b.x) * t, b.y + (c.y - b.y) * t, b.z + (c.z - b.z) * t,
                0, 1 - t, t);
        }

        double denom = 1.0 / (va + vb + vc);
        double v = vb * denom;
        double w = vc * denom;
        double qx = a.x + abx * v + acx * w;
        double qy = a.y + aby * v + acy * w;
        double qz = a.z + abz * v + acz * w;
        return distResult(px, py, pz, qx, qy, qz, 1 - v - w, v, w);
    }

    private static double[] distResult(double px, double py, double pz,
                                       double qx, double qy, double qz,
                                       double u, double v, double w) {
        double dx = px - qx, dy = py - qy, dz = pz - qz;
        return new double[]{dx * dx + dy * dy + dz * dz, u, v, w};
    }

    private int colorAt(int f, double u, double v, double w) {
        int matIdx = (raw.faceMaterials != null && f < raw.faceMaterials.length) ? raw.faceMaterials[f] : -1;
        if (matIdx < 0 || matIdx >= raw.materials.size()) return -1;
        ObjParser.ObjMaterial mat = raw.materials.get(matIdx);

        if (mat.hasTexture() && raw.faceUvs != null && f < raw.faceUvs.length) {
            int[] uvIdx = raw.faceUvs[f];
            if (uvIdx[0] >= 0 && uvIdx[1] >= 0 && uvIdx[2] >= 0) {
                double[] uvA = raw.uvs[uvIdx[0]], uvB = raw.uvs[uvIdx[1]], uvC = raw.uvs[uvIdx[2]];
                double texU = uvA[0] * u + uvB[0] * v + uvC[0] * w;
                double texV = uvA[1] * u + uvB[1] * v + uvC[1] * w;
                texU = texU - Math.floor(texU);
                texV = texV - Math.floor(texV);
                int tx = (int) (texU * mat.texW);
                int ty = (int) ((1.0 - texV) * mat.texH);
                if (tx >= mat.texW) tx = mat.texW - 1;
                if (ty >= mat.texH) ty = mat.texH - 1;
                if (tx < 0) tx = 0;
                if (ty < 0) ty = 0;
                return mat.texPixels[ty * mat.texW + tx] & 0xFFFFFF;
            }
        }
        if (mat.kdColor >= 0) return mat.kdColor;
        return -1;
    }
}
