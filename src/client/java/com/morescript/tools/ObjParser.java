package com.morescript.tools;

import com.github.quickhull3d.Point3d;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class ObjParser {

    public static class ObjMaterial {
        public final String name;
        public int kdColor = -1;
        public int[] texPixels;
        public int texW, texH;
        public String warning;

        ObjMaterial(String name) { this.name = name; }

        public boolean hasTexture() { return texPixels != null; }
        public boolean hasColor() { return hasTexture() || kdColor >= 0; }
    }

    public static class MeshData {
        public final Point3d[] vertices;
        public final int[][] faces;
        public final Set<Long> diagonalEdges;
        public final double[][] uvs;
        public final int[][] faceUvs;
        public final int[] faceMaterials;
        public final List<ObjMaterial> materials;
        public final List<String> warnings;

        MeshData(Point3d[] v, int[][] f, Set<Long> d,
                 double[][] uvs, int[][] faceUvs, int[] faceMaterials,
                 List<ObjMaterial> materials, List<String> warnings) {
            this.vertices = v; this.faces = f; this.diagonalEdges = d;
            this.uvs = uvs; this.faceUvs = faceUvs; this.faceMaterials = faceMaterials;
            this.materials = materials; this.warnings = warnings;
        }

        public boolean hasColorData() {
            if (materials == null) return false;
            for (ObjMaterial m : materials) {
                if (m.hasColor()) return true;
            }
            return false;
        }
    }

    private record FaceCorner(int v, int vt) {}

    public static MeshData parse(Path path) throws IOException {
        List<Point3d> verts = new ArrayList<>();
        List<double[]> uvList = new ArrayList<>();
        List<int[]> faces = new ArrayList<>();
        List<int[]> faceUvList = new ArrayList<>();
        List<Integer> faceMatList = new ArrayList<>();
        Set<Long> diagonals = new HashSet<>();
        List<ObjMaterial> materials = new ArrayList<>();
        Map<String, Integer> matIndex = new HashMap<>();
        List<String> warnings = new ArrayList<>();
        int currentMat = -1;

        for (String line : Files.readAllLines(path)) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            String[] parts = line.split("\\s+");
            if (parts.length < 2) continue;

            switch (parts[0]) {
                case "v" -> {
                    double x = Double.parseDouble(parts[1]);
                    double y = Double.parseDouble(parts[2]);
                    double z = Double.parseDouble(parts[3]);
                    verts.add(new Point3d(x, y, z));
                }
                case "vt" -> {
                    double u = Double.parseDouble(parts[1]);
                    double v = parts.length > 2 ? Double.parseDouble(parts[2]) : 0;
                    uvList.add(new double[]{u, v});
                }
                case "mtllib" -> {
                    String mtlName = line.substring(6).trim();
                    parseMtl(path.getParent().resolve(mtlName), materials, matIndex, warnings);
                }
                case "usemtl" -> {
                    String name = line.substring(6).trim();
                    currentMat = matIndex.getOrDefault(name, -1);
                }
                case "f" -> {
                    FaceCorner[] corners = new FaceCorner[parts.length - 1];
                    for (int i = 1; i < parts.length; i++) {
                        String[] comps = parts[i].split("/");
                        int vi = Integer.parseInt(comps[0]);
                        vi = (vi < 0) ? verts.size() + vi : vi - 1;
                        int ti = -1;
                        if (comps.length > 1 && !comps[1].isEmpty()) {
                            ti = Integer.parseInt(comps[1]);
                            ti = (ti < 0) ? uvList.size() + ti : ti - 1;
                        }
                        corners[i - 1] = new FaceCorner(vi, ti);
                    }
                    emitFace(corners, verts, faces, faceUvList, faceMatList, diagonals, currentMat);
                }
            }
        }

        if (verts.isEmpty() || faces.isEmpty()) {
            throw new IOException("No vertices or faces found");
        }

        double cx = 0, cy = 0, cz = 0;
        for (Point3d v : verts) { cx += v.x; cy += v.y; cz += v.z; }
        cx /= verts.size(); cy /= verts.size(); cz /= verts.size();
        Point3d[] resultVerts = new Point3d[verts.size()];
        for (int i = 0; i < verts.size(); i++) {
            Point3d v = verts.get(i);
            resultVerts[i] = new Point3d(v.x - cx, v.y - cy, v.z - cz);
        }

        int[] faceMats = new int[faceMatList.size()];
        for (int i = 0; i < faceMats.length; i++) faceMats[i] = faceMatList.get(i);

        return new MeshData(
            resultVerts, faces.toArray(new int[0][]), diagonals,
            uvList.toArray(new double[0][]), faceUvList.toArray(new int[0][]),
            faceMats, materials, warnings
        );
    }

    private static void emitFace(FaceCorner[] c, List<Point3d> verts,
                                 List<int[]> faces, List<int[]> faceUvs, List<Integer> faceMats,
                                 Set<Long> diagonals, int mat) {
        if (c.length == 3) {
            addTri(faces, faceUvs, faceMats, c[0], c[1], c[2], mat);
        } else if (c.length == 4) {
            Point3d v0 = verts.get(c[0].v), v1 = verts.get(c[1].v);
            Point3d v2 = verts.get(c[2].v), v3 = verts.get(c[3].v);
            double dx02 = v0.x - v2.x, dy02 = v0.y - v2.y, dz02 = v0.z - v2.z;
            double d02 = dx02 * dx02 + dy02 * dy02 + dz02 * dz02;
            double dx13 = v1.x - v3.x, dy13 = v1.y - v3.y, dz13 = v1.z - v3.z;
            double d13 = dx13 * dx13 + dy13 * dy13 + dz13 * dz13;
            if (d02 <= d13) {
                addTri(faces, faceUvs, faceMats, c[0], c[1], c[2], mat);
                addTri(faces, faceUvs, faceMats, c[0], c[2], c[3], mat);
                diagonals.add(edgeKey(c[0].v, c[2].v));
            } else {
                addTri(faces, faceUvs, faceMats, c[0], c[1], c[3], mat);
                addTri(faces, faceUvs, faceMats, c[1], c[2], c[3], mat);
                diagonals.add(edgeKey(c[1].v, c[3].v));
            }
        } else {
            for (int i = 1; i < c.length - 1; i++) {
                addTri(faces, faceUvs, faceMats, c[0], c[i], c[i + 1], mat);
            }
        }
    }

    private static void addTri(List<int[]> faces, List<int[]> faceUvs, List<Integer> faceMats,
                               FaceCorner a, FaceCorner b, FaceCorner c, int mat) {
        faces.add(new int[]{a.v, b.v, c.v});
        faceUvs.add(new int[]{a.vt, b.vt, c.vt});
        faceMats.add(mat);
    }

    private static long edgeKey(int a, int b) {
        return a < b ? ((long) a << 32) | (b & 0xFFFFFFFFL) : ((long) b << 32) | (a & 0xFFFFFFFFL);
    }

    private static void parseMtl(Path mtlPath, List<ObjMaterial> materials,
                                 Map<String, Integer> matIndex, List<String> warnings) {
        if (!Files.isRegularFile(mtlPath)) {
            warnings.add("MTL not found: " + mtlPath.getFileName());
            return;
        }
        ObjMaterial current = null;
        try {
            for (String line : Files.readAllLines(mtlPath)) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "newmtl" -> {
                        String name = line.substring(6).trim();
                        current = new ObjMaterial(name);
                        matIndex.put(name, materials.size());
                        materials.add(current);
                    }
                    case "Kd" -> {
                        if (current != null && parts.length >= 4) {
                            int r = clamp255(Double.parseDouble(parts[1]) * 255.0);
                            int g = clamp255(Double.parseDouble(parts[2]) * 255.0);
                            int b = clamp255(Double.parseDouble(parts[3]) * 255.0);
                            current.kdColor = (r << 16) | (g << 8) | b;
                        }
                    }
                    case "map_Kd" -> {
                        if (current != null) {
                            String texRef = parts[parts.length - 1];
                            loadTexture(mtlPath.getParent(), texRef, current, warnings);
                        }
                    }
                }
            }
        } catch (IOException e) {
            warnings.add("MTL read failed: " + e.getMessage());
        }
    }

    private static void loadTexture(Path baseDir, String texRef, ObjMaterial mat, List<String> warnings) {
        Path texPath = baseDir.resolve(texRef.replace('\\', '/'));
        if (!Files.isRegularFile(texPath)) {
            warnings.add("Texture not found: " + texRef);
            return;
        }
        try {
            BufferedImage img = ImageIO.read(texPath.toFile());
            if (img == null) {
                warnings.add("Unsupported texture format: " + texRef);
                return;
            }
            int w = img.getWidth(), h = img.getHeight();
            int[] pixels = new int[w * h];
            img.getRGB(0, 0, w, h, pixels, 0, w);
            mat.texPixels = pixels;
            mat.texW = w;
            mat.texH = h;
        } catch (IOException e) {
            warnings.add("Texture load failed: " + texRef + " (" + e.getMessage() + ")");
        }
    }

    private static int clamp255(double v) {
        if (v < 0) return 0;
        if (v > 255) return 255;
        return (int) Math.round(v);
    }

    public static List<String> listModels() {
        Path dir = Paths.get("config", "morescript", "models");
        List<String> result = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            try { Files.createDirectories(dir); } catch (IOException ignored) {}
            return result;
        }
        try (var stream = Files.list(dir)) {
            stream.filter(p -> p.getFileName().toString().endsWith(".obj"))
                  .map(p -> p.getFileName().toString())
                  .sorted()
                  .forEach(result::add);
        } catch (IOException ignored) {}
        return result;
    }
}
