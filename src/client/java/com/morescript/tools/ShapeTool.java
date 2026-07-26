package com.morescript.tools;

import java.util.*;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.UserAction;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.core_rendering.AxiomRenderPipelines;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.core_rendering.AxiomRenderer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.render.AxiomWorldRenderContext;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.render.Shapes;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.render.VertexConsumerProvider;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.restrictions.AxiomPermission;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.tools.Tool;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.tools.ToolManager;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.tools.modelling.GizmoList;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.world_modification.undo.AdditionalUndoOperation;

import com.github.quickhull3d.Point3d;

import com.morescript.tools.shared.BlockPalette;
import com.morescript.tools.shared.VoxelBlockStates;
import com.morescript.tools.shared.VoxelizationHelper;
import com.morescript.i18n.I18n;
import com.morescript.ide.MoreScriptConfig;

import com.morescript.tools.shared.ImGuiSafe;
import imgui.moulberry92.ImGui;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

public class ShapeTool implements Tool {
    private static final com.mojang.blaze3d.vertex.VertexFormat LINES_FORMAT = com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH;

    public static final String[] SHAPE_NAMES = {
        "tool.shape.type_sphere","tool.shape.type_box","tool.shape.type_octahedron",
        "tool.shape.type_cylinder","tool.shape.type_supersphere","tool.shape.type_supercylinder",
        "tool.shape.type_capsule","tool.shape.type_tube","tool.shape.type_pyramid",
        "tool.shape.type_icosahedron",
        "tool.shape.type_ring","tool.shape.type_cone",
    };

    public static class ShapeData {
        int shapeMode;
        float radius = 4.0f, height = 6.0f, exponent = 2.0f;
        float innerRadius = 1.0f, capHeight = 1.0f, baseSize = 4.0f;
        int sides = 4, segments = 24;
        float ringMajorR = 4.0f, ringMinorR = 1.0f;
        int ringSegs = 32, ringTubeSegs = 16;
        float coneTopR = 0.5f, coneBottomR = 4.0f;
        float pitch, yaw, roll;
        float stretchX = 1.0f, stretchY = 1.0f, stretchZ = 1.0f;
        boolean splitAxes = false, hollow = false;
        int hollowThickness = 1;

        ShapeData(int mode) { this.shapeMode = mode; }

        int hashParams() {
            int h = shapeMode;
            h = 31*h+Float.floatToIntBits(radius); h = 31*h+Float.floatToIntBits(height);
            h = 31*h+Float.floatToIntBits(exponent); h = 31*h+Float.floatToIntBits(innerRadius);
            h = 31*h+Float.floatToIntBits(capHeight); h = 31*h+Float.floatToIntBits(baseSize);
            h = 31*h+sides; h = 31*h+segments;
            h = 31*h+Float.floatToIntBits(ringMajorR); h = 31*h+Float.floatToIntBits(ringMinorR);
            h = 31*h+ringSegs; h = 31*h+ringTubeSegs;
            h = 31*h+Float.floatToIntBits(coneTopR); h = 31*h+Float.floatToIntBits(coneBottomR);
            h = 31*h+Float.floatToIntBits(pitch); h = 31*h+Float.floatToIntBits(yaw);
            h = 31*h+Float.floatToIntBits(roll);
            h = 31*h+Float.floatToIntBits(stretchX); h = 31*h+Float.floatToIntBits(stretchY);
            h = 31*h+Float.floatToIntBits(stretchZ);
            h = 31*h+(splitAxes?1:0); h = 31*h+(hollow?1:0); h = 31*h+hollowThickness;
            return h;
        }
    }

    private static class MeshResult { final Point3d[] vertices; final int[][] faces; MeshResult(Point3d[] v, int[][] f) { vertices = v; faces = f; } }

    private final GizmoList gizmoList = new GizmoList();
    private final List<ShapeData> shapes = new ArrayList<>();
    private final char iconChar;

    public ShapeTool(char iconChar) { this.iconChar = iconChar; }
    private int[] shapeVertexCounts;
    private Point3d[] cachedHollowVertices; private int[][] cachedHollowFaces;

    private int selectedIndex = -1;
    private int lastGizmoHash;
    private Point3d[] cachedVertices; private int[][] cachedFaces;

    private boolean keepOnExecute;
    private boolean useSlabs=true,useStairs=true,useTrapdoors=true,usePistons=true,useWalls=true,usePanes=true,useDaylightDetectors=true;
    private final VoxelizationHelper.Result debug = new VoxelizationHelper.Result();
    private final BlockPalette palette = new BlockPalette();

    @Override public String name() { return I18n.get("tool.shape.name"); }
    @Override public char iconChar() { return this.iconChar; }
    @Override public String keybindId() { return null; }
    @Override public int defaultKeybind() { return 0; }
    @Override public EnumSet<AxiomPermission> requiredPermissions() { return EnumSet.of(AxiomPermission.TOOL); }
    @Override public void writeSettings(CompoundTag tag) { palette.writeNbt(tag); }
    @Override public void loadSettings(CompoundTag tag) { palette.readNbt(tag); }
    private void syncGizmoList() { if (selectedIndex >= shapes.size()) selectedIndex = shapes.size() - 1; }
    private boolean needsStretch(ShapeData sd) { return sd.stretchX != 1.0f || sd.stretchY != 1.0f || sd.stretchZ != 1.0f; }

    @Override
    public void render(AxiomWorldRenderContext ctx) {
        gizmoList.updateGizmos(ctx); gizmoList.renderGizmos(ctx); drawWireframe(ctx);
        var hit = Tool.raycastBlock(); if (hit != null) Tool.renderRaycastOverlay(ctx, hit);
    }

    private static Set<Long> extractAllEdges(int[][] faces) {
        Set<Long> edges = new HashSet<>();
        for (int[] f : faces) {
            for (int i = 0; i < f.length; i++)
                for (int j = i + 1; j < f.length; j++)
                    edges.add(edgeKey(f[i], f[j]));
        }
        return edges;
    }

    private static Set<Long> extractPerimeterEdges(int[][] faces) {
        Set<Long> edges = new HashSet<>();
        for (int[] f : faces) {
            for (int i = 0; i < f.length; i++) {
                int a = f[i], b = f[(i + 1) % f.length];
                edges.add(edgeKey(a, b));
            }
        }
        return edges;
    }

    private static long edgeKey(int a, int b) {
        return a < b ? ((long)a << 32) | (b & 0xFFFFFFFFL) : ((long)b << 32) | (a & 0xFFFFFFFFL);
    }

    private void renderEdges(AxiomWorldRenderContext ctx, Point3d[] vertices, int[][] faces, float r, float g, float b, boolean simplify) {
        if (vertices == null || faces == null) return;
        Set<Long> edges = simplify ? extractPerimeterEdges(faces) : extractAllEdges(faces);
        var ps = ctx.poseStack(); var vcp = VertexConsumerProvider.shared();
        var buf = vcp.begin(com.mojang.blaze3d.PrimitiveTopology.LINES, LINES_FORMAT);
        ps.pushPose(); ps.translate(-ctx.position().x, -ctx.position().y, -ctx.position().z); var entry = ps.last();
        for (long edge : edges) {
            int ea = (int)(edge >>> 32), eb = (int)(edge & 0xFFFFFFFFL);
            if (ea < vertices.length && eb < vertices.length) {
                Point3d p1 = vertices[ea], p2 = vertices[eb];
                Shapes.line(buf, entry, new Vec3(p1.x,p1.y,p1.z), new Vec3(p2.x,p2.y,p2.z));
            }
        }
        ps.popPose();
        var mesh = vcp.build();
        var drawBuf = new com.moulberry.axiom.core_rendering.AxiomDrawBuffer(com.moulberry.axiom.core_rendering.AxiomBufferUsage.STATIC_READ);
        drawBuf.upload(mesh);
        AxiomRenderer.setLineWidthLegacy(2.0f); AxiomRenderer.setShaderColour(r,g,b,1);
        AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_WITHOUT_WRITE_DEPTH, null, drawBuf);
        AxiomRenderer.setShaderColour(r,g,b,0.35f);
        AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_IGNORE_DEPTH, null, drawBuf);
        AxiomRenderer.setLineWidthLegacy(1.0f); AxiomRenderer.setShaderColour(1,1,1,1);
    }

    private void drawWireframe(AxiomWorldRenderContext ctx) {
        computeMesh();
        if (cachedVertices == null || cachedFaces == null) return;
        if (shapes.isEmpty() || shapeVertexCounts == null) return;

        Map<Integer, Integer> vertToShape = new HashMap<>();
        int vidx = 0;
        for (int i = 0; i < shapes.size(); i++) {
            int count = shapeVertexCounts[i];
            for (int v = 0; v < count; v++) vertToShape.put(vidx + v, i);
            vidx += count;
        }

        boolean simplify = MoreScriptConfig.isSimplifyWireframe();
        Set<Long> edges = simplify ? extractPerimeterEdges(cachedFaces) : extractAllEdges(cachedFaces);
        var ps = ctx.poseStack(); var vcp = VertexConsumerProvider.shared();

        for (int pass = 0; pass < 2; pass++) {
            boolean selectedPass = (pass == 0);
            var buf = vcp.begin(com.mojang.blaze3d.PrimitiveTopology.LINES, LINES_FORMAT);
            ps.pushPose(); ps.translate(-ctx.position().x, -ctx.position().y, -ctx.position().z); var entry = ps.last();
            for (long edge : edges) {
                int a = (int)(edge >>> 32), b = (int)(edge & 0xFFFFFFFFL);
                int sa = vertToShape.getOrDefault(a, -1), sb = vertToShape.getOrDefault(b, -1);
                boolean hasSelected = (sa == selectedIndex || sb == selectedIndex);
                boolean bothSelected = (sa == selectedIndex && sb == selectedIndex);
                if (selectedPass && !hasSelected) continue;
                if (!selectedPass && (bothSelected || hasSelected)) continue;
                Point3d p1 = cachedVertices[a], p2 = cachedVertices[b];
                Shapes.line(buf, entry, new Vec3(p1.x,p1.y,p1.z), new Vec3(p2.x,p2.y,p2.z));
            }
            ps.popPose();
        var mesh = vcp.build();
        var drawBuf = new com.moulberry.axiom.core_rendering.AxiomDrawBuffer(com.moulberry.axiom.core_rendering.AxiomBufferUsage.STATIC_READ);
        drawBuf.upload(mesh);
            AxiomRenderer.setLineWidthLegacy(2.0f);
            if (selectedPass) { AxiomRenderer.setShaderColour(0,1,0,1); }
            else { AxiomRenderer.setShaderColour(0,0.5f,0,1); }
            AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_WITHOUT_WRITE_DEPTH, null, drawBuf);
            if (selectedPass) AxiomRenderer.setShaderColour(0,1,0,0.35f);
            else AxiomRenderer.setShaderColour(0,0.5f,0,0.35f);
            AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_IGNORE_DEPTH, null, drawBuf);
        }
        AxiomRenderer.setLineWidthLegacy(1.0f); AxiomRenderer.setShaderColour(1,1,1,1);

        for (int si = 0; si < shapes.size(); si++) {
            var sd = shapes.get(si);
            if (sd.hollow && cachedHollowVertices != null && cachedHollowFaces != null)
                renderEdges(ctx, cachedHollowVertices, cachedHollowFaces, 0.6f, 0.6f, 0.6f, simplify);
        }
    }

    private Vec3 getGizmoCenter(int idx) {
        var gizmos = gizmoList.getGizmos();
        if (idx >= gizmos.size()) return Vec3.ZERO;
        return ((com.moulberry.axiom.gizmo.Gizmo) gizmos.get(idx)).getInterpPosition();
    }

    private MeshResult computeSingleShape(ShapeData sd, Vec3 center) {
        double cx = center.x, cy = center.y, cz = center.z;
        MeshResult mr = switch (sd.shapeMode) {
            case 0 -> computeSphere(sd, cx, cy, cz);
            case 1 -> computeBox(sd, cx, cy, cz);
            case 2 -> computeOctahedron(sd, cx, cy, cz);
            case 3 -> computeCylinder(sd, cx, cy, cz);
            case 4 -> computeSupersphere(sd, cx, cy, cz);
            case 5 -> computeSupercylinder(sd, cx, cy, cz);
            case 6 -> computeCapsule(sd, cx, cy, cz);
            case 7 -> computeTube(sd, cx, cy, cz);
            case 8 -> computePyramid(sd, cx, cy, cz);
            case 9 -> computeIcosahedron(sd, cx, cy, cz);
            case 10 -> computeRing(sd, cx, cy, cz);
            case 11 -> computeCone(sd, cx, cy, cz);
            default -> null;
        };
        if (mr != null && needsStretch(sd)) {
            for (var v : mr.vertices) {
                v.x = cx + (v.x - cx) * sd.stretchX;
                v.y = cy + (v.y - cy) * sd.stretchY;
                v.z = cz + (v.z - cz) * sd.stretchZ;
            }
        }
        return mr;
    }

    private void computeMesh() {
        syncGizmoList();
        int hash = gizmoHash();
        if (hash == lastGizmoHash && cachedFaces != null) return;
        lastGizmoHash = hash;
        cachedHollowVertices = null; cachedHollowFaces = null;
        if (shapes.isEmpty()) { cachedFaces=null; cachedVertices=null; shapeVertexCounts=null; return; }

        List<Point3d> allVerts = new ArrayList<>();
        List<int[]> allFaces = new ArrayList<>();
        List<Point3d> hollowVerts = new ArrayList<>();
        List<int[]> hollowFaces = new ArrayList<>();
        shapeVertexCounts = new int[shapes.size()];

        for (int i = 0; i < shapes.size(); i++) {
            int baseIdx = allVerts.size();
            var sd = shapes.get(i);
            var center = getGizmoCenter(i);
            var mr = computeSingleShape(sd, center);
            if (mr != null) {
                for (var v : mr.vertices) allVerts.add(v);
                shapeVertexCounts[i] = mr.vertices.length;
                for (var f : mr.faces) {
                    int[] of = new int[f.length];
                    for (int j = 0; j < f.length; j++) of[j] = f[j] + baseIdx;
                    allFaces.add(of);
                }

                if (sd.hollow) {
                    int hBase = hollowVerts.size();
                    MeshResult inner = computeHollowInner(mr, (float)center.x, (float)center.y, (float)center.z, sd.hollowThickness);
                    if (inner != null) {
                        for (var v : inner.vertices) hollowVerts.add(v);
                        for (var f : inner.faces) {
                            int[] of = new int[f.length];
                            for (int j = 0; j < f.length; j++) of[j] = f[j] + hBase;
                            hollowFaces.add(of);
                        }
                        int mBase = allVerts.size();
                        for (var v : inner.vertices) allVerts.add(v);
                        for (var f : inner.faces) {
                            int[] of = new int[f.length];
                            for (int j = f.length - 1; j >= 0; j--) of[f.length-1-j] = f[j] + mBase;
                            allFaces.add(of);
                        }
                    }
                }
            } else { shapeVertexCounts[i] = 0; }
        }
        cachedVertices = allVerts.toArray(new Point3d[0]);
        cachedFaces = allFaces.toArray(new int[0][]);
        if (!hollowVerts.isEmpty()) { cachedHollowVertices = hollowVerts.toArray(new Point3d[0]); cachedHollowFaces = hollowFaces.toArray(new int[0][]); }
    }

    private MeshResult computeHollowInner(MeshResult outer, float cx, float cy, float cz, int thickness) {
        Point3d[] oV = outer.vertices; int[][] oF = outer.faces;
        Vec3 centroid = new Vec3(cx, cy, cz);
        Map<String, Integer> weldMap = new HashMap<>();
        List<Point3d> iVerts = new ArrayList<>();
        List<int[]> iFaces = new ArrayList<>();
        for (int[] f : oF) {
            int[] innerFace = new int[f.length];
            for (int k = 0; k < f.length; k++) {
                int vi = f[k]; Point3d p = oV[vi];
                Vec3 dir = new Vec3(centroid.x - p.x, centroid.y - p.y, centroid.z - p.z);
                double len = dir.length();
                if (len > 1e-10) dir = dir.scale(1.0 / len);
                Point3d ip = new Point3d(p.x + dir.x * thickness, p.y + dir.y * thickness, p.z + dir.z * thickness);
                String key = String.format("%.4f,%.4f,%.4f", ip.x, ip.y, ip.z);
                Integer existing = weldMap.get(key);
                if (existing != null) { innerFace[k] = existing; }
                else { int idx = iVerts.size(); iVerts.add(ip); weldMap.put(key, idx); innerFace[k] = idx; }
            }
            iFaces.add(innerFace);
        }
        if (iVerts.isEmpty()) return null;
        return new MeshResult(iVerts.toArray(new Point3d[0]), iFaces.toArray(new int[0][]));
    }

    private void rotatePoint(ShapeData sd, Point3d p) {
        if (sd.yaw == 0f && sd.pitch == 0f && sd.roll == 0f) return;
        double cosY=Math.cos(Math.toRadians(sd.yaw)), sinY=Math.sin(Math.toRadians(sd.yaw));
        double x1=p.x*cosY-p.z*sinY, y1=p.y, z1=p.x*sinY+p.z*cosY;
        double cosP=Math.cos(Math.toRadians(sd.pitch)), sinP=Math.sin(Math.toRadians(sd.pitch));
        double x2=x1, y2=y1*cosP-z1*sinP, z2=y1*sinP+z1*cosP;
        double cosR=Math.cos(Math.toRadians(sd.roll)), sinR=Math.sin(Math.toRadians(sd.roll));
        p.x=x2*cosR-y2*sinR; p.y=x2*sinR+y2*cosR; p.z=z2;
    }

    private MeshResult computeSphere(ShapeData sd, double cx, double cy, double cz) {
        int segs = Math.max(sd.segments, 4);
        int stacks = segs, slices = segs;
        double r = Math.max(sd.radius, 0.5);
        int nv = 2 + (stacks+1)*slices;
        Point3d[] vs = new Point3d[nv];
        Point3d tp = new Point3d(0, r, 0); rotatePoint(sd, tp); vs[0] = new Point3d(cx+tp.x, cy+tp.y, cz+tp.z);
        Point3d bp = new Point3d(0, -r, 0); rotatePoint(sd, bp); vs[1] = new Point3d(cx+bp.x, cy+bp.y, cz+bp.z);
        int vi = 2;
        for (int si = 0; si <= stacks; si++) {
            double phi = Math.PI * (si+1)/(stacks+1);
            double sy = Math.cos(phi)*r, sr = Math.sin(phi)*r;
            for (int ti = 0; ti < slices; ti++) {
                double th = ti*Math.PI*2/slices;
                Point3d pt = new Point3d(Math.cos(th)*sr, sy, Math.sin(th)*sr);
                rotatePoint(sd, pt); vs[vi++] = new Point3d(cx+pt.x, cy+pt.y, cz+pt.z);
            }
        }
        List<int[]> fs = new ArrayList<>();
        for (int ti = 0; ti < slices; ti++) { int nt = (ti+1)%slices; fs.add(new int[]{0,2+ti,2+nt}); }
        for (int ti = 0; ti < slices; ti++) { int nt = (ti+1)%slices; fs.add(new int[]{1,2+stacks*slices+nt,2+stacks*slices+ti}); }
        for (int si = 0; si < stacks; si++) {
            for (int ti = 0; ti < slices; ti++) {
                int nt = (ti+1)%slices;
                int a=2+si*slices+ti, b=2+si*slices+nt, c=2+(si+1)*slices+ti, d=2+(si+1)*slices+nt;
                fs.add(new int[]{a,b,d,c});
            }
        }
        return new MeshResult(vs, fs.toArray(new int[0][]));
    }

    private MeshResult computeBox(ShapeData sd, double cx, double cy, double cz) {
        Point3d[] vs = new Point3d[8];
        int[] ix={0,1,1,0,0,1,1,0}, iy={0,0,1,1,0,0,1,1}, iz={0,0,0,0,1,1,1,1};
        for (int i=0;i<8;i++) {
            Point3d pt = new Point3d((ix[i]-0.5)*2, (iy[i]-0.5)*2, (iz[i]-0.5)*2);
            rotatePoint(sd,pt);
            vs[i]=new Point3d(cx+pt.x, cy+pt.y, cz+pt.z);
        }
        int[][] qs = {{0,1,2,3},{4,7,6,5},{0,4,5,1},{3,2,6,7},{0,3,7,4},{1,5,6,2}};
        return new MeshResult(vs, qs);
    }

    private MeshResult computeOctahedron(ShapeData sd, double cx, double cy, double cz) {
        Point3d[] base = { new Point3d(0,1,0),new Point3d(0,-1,0), new Point3d(1,0,0),new Point3d(-1,0,0), new Point3d(0,0,1),new Point3d(0,0,-1) };
        Point3d[] vs = new Point3d[6];
        for (int i=0;i<6;i++) { Point3d pt = base[i]; rotatePoint(sd,pt); vs[i]=new Point3d(cx+pt.x, cy+pt.y, cz+pt.z); }
        int[][] tri = {{0,2,4},{0,4,3},{0,3,5},{0,5,2},{1,4,2},{1,3,4},{1,5,3},{1,2,5}};
        return new MeshResult(vs, tri);
    }

    private MeshResult computeCylinder(ShapeData sd, double cx, double cy, double cz) {
        int segs=Math.max(sd.segments,4); double r=Math.max(sd.radius,0.5), h=sd.height, hh=h/2;
        Point3d[] vs = new Point3d[segs*2+2];
        Point3d tc = new Point3d(0,hh,0); rotatePoint(sd,tc); vs[0]=new Point3d(cx+tc.x, cy+tc.y, cz+tc.z);
        Point3d bc = new Point3d(0,-hh,0); rotatePoint(sd,bc); vs[1]=new Point3d(cx+bc.x, cy+bc.y, cz+bc.z);
        for (int i=0;i<segs;i++) { double a=i*Math.PI*2/segs;
            Point3d t=new Point3d(Math.cos(a)*r,hh,Math.sin(a)*r); rotatePoint(sd,t); vs[2+i]=new Point3d(cx+t.x,cy+t.y,cz+t.z);
            Point3d b=new Point3d(Math.cos(a)*r,-hh,Math.sin(a)*r); rotatePoint(sd,b); vs[2+segs+i]=new Point3d(cx+b.x,cy+b.y,cz+b.z);
        }
        List<int[]> fs = new ArrayList<>();
        for (int i=0;i<segs;i++) { int n=(i+1)%segs; fs.add(new int[]{0,2+n,2+i}); fs.add(new int[]{1,2+segs+i,2+segs+n}); fs.add(new int[]{2+i,2+n,2+segs+n,2+segs+i}); }
        return new MeshResult(vs, fs.toArray(new int[0][]));
    }

    private static double sphPow(double v, double e) { return Math.pow(Math.abs(v), e); }

    private MeshResult computeSupersphere(ShapeData sd, double cx, double cy, double cz) {
        int segs=Math.max(sd.segments,4); double r=Math.max(sd.radius,0.5), e=Math.max(sd.exponent,0.1f);
        int stacks=segs,slices=segs;
        Point3d[] vs = new Point3d[2+(stacks+1)*slices];
        Point3d tp=new Point3d(0,r,0); rotatePoint(sd,tp); vs[0]=new Point3d(cx+tp.x,cy+tp.y,cz+tp.z);
        Point3d bp=new Point3d(0,-r,0); rotatePoint(sd,bp); vs[1]=new Point3d(cx+bp.x,cy+bp.y,cz+bp.z);
        int vi=2;
        for(int si=0;si<=stacks;si++){double phi=Math.PI*(si+1)/(stacks+1);double sy=sphPow(Math.cos(phi),e)*r*Math.signum(Math.cos(phi)),sr=sphPow(Math.sin(phi),e)*r;
        for(int ti=0;ti<slices;ti++){double th=ti*Math.PI*2/slices;double sx=sphPow(Math.cos(th),e)*sr,sz=sphPow(Math.sin(th),e)*sr;
        Point3d pt=new Point3d(sx*Math.signum(Math.cos(th)),sy,sz*Math.signum(Math.sin(th)));rotatePoint(sd,pt);vs[vi++]=new Point3d(cx+pt.x,cy+pt.y,cz+pt.z);}}
        List<int[]> fs=new ArrayList<>();
        for(int ti=0;ti<slices;ti++){int nt=(ti+1)%slices;fs.add(new int[]{0,2+ti,2+nt});}
        for(int ti=0;ti<slices;ti++){int nt=(ti+1)%slices;fs.add(new int[]{1,2+stacks*slices+nt,2+stacks*slices+ti});}
        for(int si=0;si<stacks;si++)for(int ti=0;ti<slices;ti++){int nt=(ti+1)%slices;int a=2+si*slices+ti,b=2+si*slices+nt,c=2+(si+1)*slices+ti,d=2+(si+1)*slices+nt;fs.add(new int[]{a,b,d,c});}
        return new MeshResult(vs,fs.toArray(new int[0][]));
    }

    private MeshResult computeSupercylinder(ShapeData sd, double cx, double cy, double cz) {
        int segs=Math.max(sd.segments,4); double r=Math.max(sd.radius,0.5),h=sd.height,e=Math.max(sd.exponent,0.1f),hh=h/2;
        Point3d[] vs=new Point3d[segs*2+2];
        Point3d tc=new Point3d(0,hh,0); rotatePoint(sd,tc); vs[0]=new Point3d(cx+tc.x,cy+tc.y,cz+tc.z);
        Point3d bc=new Point3d(0,-hh,0); rotatePoint(sd,bc); vs[1]=new Point3d(cx+bc.x,cy+bc.y,cz+bc.z);
        for(int i=0;i<segs;i++){double th=i*Math.PI*2/segs;double sx=sphPow(Math.cos(th),e)*r*Math.signum(Math.cos(th)),sz=sphPow(Math.sin(th),e)*r*Math.signum(Math.sin(th));
        Point3d tp=new Point3d(sx,hh,sz); rotatePoint(sd,tp); vs[2+i]=new Point3d(cx+tp.x,cy+tp.y,cz+tp.z);
        Point3d bp=new Point3d(sx,-hh,sz); rotatePoint(sd,bp); vs[2+segs+i]=new Point3d(cx+bp.x,cy+bp.y,cz+bp.z);}
        List<int[]> fs=new ArrayList<>();
        for(int i=0;i<segs;i++){int n=(i+1)%segs;fs.add(new int[]{0,2+n,2+i});fs.add(new int[]{1,2+segs+i,2+segs+n});fs.add(new int[]{2+i,2+n,2+segs+n,2+segs+i});}
        return new MeshResult(vs,fs.toArray(new int[0][]));
    }

    private MeshResult computeCapsule(ShapeData sd, double cx, double cy, double cz) {
        int segs=Math.max(sd.segments,4); double r=Math.max(sd.radius,0.5),h=Math.max(sd.height,0.1f),hh=h/2;
        int hemiSegs=Math.max(segs/2,2);
        List<Point3d> vl=new ArrayList<>(); List<int[]> fs=new ArrayList<>();

        Point3d ta=new Point3d(0,hh+r,0); rotatePoint(sd,ta); int topApex=vl.size(); vl.add(new Point3d(cx+ta.x,cy+ta.y,cz+ta.z));
        for(int si=1;si<=hemiSegs;si++){double phi=si*Math.PI/2/hemiSegs;double ry=Math.sin(phi)*r,yOff=Math.cos(phi)*r;for(int ti=0;ti<segs;ti++){double th=ti*Math.PI*2/segs;Point3d p=new Point3d(Math.cos(th)*ry,hh+yOff,Math.sin(th)*ry);rotatePoint(sd,p);vl.add(new Point3d(cx+p.x,cy+p.y,cz+p.z));}}
        for(int si=hemiSegs;si>=1;si--){double phi=si*Math.PI/2/hemiSegs;double ry=Math.sin(phi)*r,yOff=Math.cos(phi)*r;for(int ti=0;ti<segs;ti++){double th=ti*Math.PI*2/segs;Point3d p=new Point3d(Math.cos(th)*ry,-hh-yOff,Math.sin(th)*ry);rotatePoint(sd,p);vl.add(new Point3d(cx+p.x,cy+p.y,cz+p.z));}}
        Point3d ba=new Point3d(0,-hh-r,0); rotatePoint(sd,ba); int botApex=vl.size(); vl.add(new Point3d(cx+ba.x,cy+ba.y,cz+ba.z));

        int topRing0=topApex+1; for(int ti=0;ti<segs;ti++){int nt=(ti+1)%segs;fs.add(new int[]{topApex,topRing0+ti,topRing0+nt});}
        int ringCount=hemiSegs*2; for(int ri=0;ri<ringCount-1;ri++){int ra=topRing0+ri*segs,rb=ra+segs;for(int ti=0;ti<segs;ti++){int nt=(ti+1)%segs;fs.add(new int[]{ra+ti,ra+nt,rb+nt,rb+ti});}}
        int botRing0=topRing0+(ringCount-1)*segs; for(int ti=0;ti<segs;ti++){int nt=(ti+1)%segs;fs.add(new int[]{botApex,botRing0+nt,botRing0+ti});}
        return new MeshResult(vl.toArray(new Point3d[0]),fs.toArray(new int[0][]));
    }

    private MeshResult computeTube(ShapeData sd, double cx, double cy, double cz) {
        int segs=Math.max(sd.segments,4); double or=Math.max(sd.radius,0.5),ir=Math.max(sd.innerRadius,0.1);
        if(ir>=or)ir=or*0.3;double h=sd.height,hh=h/2;
        Point3d[] vs=new Point3d[segs*4];
        for(int i=0;i<segs;i++){double th=i*Math.PI*2/segs;double cox=Math.cos(th)*or,coz=Math.sin(th)*or;double cix=Math.cos(th)*ir,ciz=Math.sin(th)*ir;
            Point3d ot=new Point3d(cox,hh,coz);rotatePoint(sd,ot);vs[i*4]=new Point3d(cx+ot.x,cy+ot.y,cz+ot.z);
            Point3d ob=new Point3d(cox,-hh,coz);rotatePoint(sd,ob);vs[i*4+1]=new Point3d(cx+ob.x,cy+ob.y,cz+ob.z);
            Point3d it=new Point3d(cix,hh,ciz);rotatePoint(sd,it);vs[i*4+2]=new Point3d(cx+it.x,cy+it.y,cz+it.z);
            Point3d ib=new Point3d(cix,-hh,ciz);rotatePoint(sd,ib);vs[i*4+3]=new Point3d(cx+ib.x,cy+ib.y,cz+ib.z);}
        List<int[]> fs=new ArrayList<>();
        for(int i=0;i<segs;i++){int n=(i+1)%segs;
            fs.add(new int[]{i*4,n*4,n*4+1,i*4+1});
            fs.add(new int[]{i*4+2,i*4+3,n*4+3,n*4+2});
            fs.add(new int[]{i*4,i*4+2,n*4+2,n*4});
            fs.add(new int[]{i*4+1,n*4+1,n*4+3,i*4+3});}
        return new MeshResult(vs,fs.toArray(new int[0][]));
    }

    private MeshResult computePyramid(ShapeData sd, double cx, double cy, double cz) {
        int sides=Math.max(Math.min(sd.sides,16),3);double base=Math.max(sd.baseSize,0.5),h=sd.height,hh=h/2;
        Point3d[] vs=new Point3d[sides+2];
        Point3d tc=new Point3d(0,hh,0); rotatePoint(sd,tc); vs[0]=new Point3d(cx+tc.x,cy+tc.y,cz+tc.z);
        Point3d bc=new Point3d(0,-hh,0); rotatePoint(sd,bc); vs[1]=new Point3d(cx+bc.x,cy+bc.y,cz+bc.z);
        for(int i=0;i<sides;i++){double a=i*Math.PI*2/sides;Point3d bp=new Point3d(Math.cos(a)*base/2,-hh,Math.sin(a)*base/2);rotatePoint(sd,bp);vs[2+i]=new Point3d(cx+bp.x,cy+bp.y,cz+bp.z);}
        List<int[]> fs=new ArrayList<>();
        for(int i=0;i<sides;i++){int n=(i+1)%sides;fs.add(new int[]{0,2+i,2+n});fs.add(new int[]{1,2+n,2+i});}
        return new MeshResult(vs,fs.toArray(new int[0][]));
    }

    private MeshResult computeIcosahedron(ShapeData sd, double cx, double cy, double cz) {
        double phi=(1+Math.sqrt(5))/2;
        Point3d[] lc={new Point3d(-1,phi,0),new Point3d(1,phi,0),new Point3d(-1,-phi,0),new Point3d(1,-phi,0),new Point3d(0,-1,phi),new Point3d(0,1,phi),new Point3d(0,-1,-phi),new Point3d(0,1,-phi),new Point3d(phi,0,-1),new Point3d(phi,0,1),new Point3d(-phi,0,-1),new Point3d(-phi,0,1)};
        Point3d[] vs=new Point3d[12];
        for(int i=0;i<12;i++){double len=Math.sqrt(lc[i].x*lc[i].x+lc[i].y*lc[i].y+lc[i].z*lc[i].z);Point3d pt=new Point3d(lc[i].x/len,lc[i].y/len,lc[i].z/len);rotatePoint(sd,pt);vs[i]=new Point3d(cx+pt.x,cy+pt.y,cz+pt.z);}
        int[][] tri={{0,11,5},{0,5,1},{0,1,7},{0,7,10},{0,10,11},{1,5,9},{5,11,4},{11,10,2},{10,7,6},{7,1,8},{3,9,4},{3,4,2},{3,2,6},{3,6,8},{3,8,9},{4,9,5},{2,4,11},{6,2,10},{8,6,7},{9,8,1}};
        return new MeshResult(vs,tri);
    }

    private MeshResult computeRing(ShapeData sd, double cx, double cy, double cz) {
        int segs=Math.max(sd.ringSegs,8),tSegs=Math.max(sd.ringTubeSegs,4);double R=Math.max(sd.ringMajorR,1.0),r=Math.max(sd.ringMinorR,0.2);
        Point3d[] vs=new Point3d[segs*tSegs];List<int[]> fs=new ArrayList<>();
        for(int si=0;si<segs;si++){double th=si*Math.PI*2/segs;double rx=Math.cos(th)*R,rz=Math.sin(th)*R,nx=Math.cos(th),nz=Math.sin(th);
        for(int ti=0;ti<tSegs;ti++){double phi=ti*Math.PI*2/tSegs;double vy=Math.sin(phi)*r,vr=Math.cos(phi)*r;Point3d pt=new Point3d(rx+nx*vr,vy,rz+nz*vr);rotatePoint(sd,pt);vs[si*tSegs+ti]=new Point3d(cx+pt.x,cy+pt.y,cz+pt.z);}}
        for(int si=0;si<segs;si++){int ns=(si+1)%segs;for(int ti=0;ti<tSegs;ti++){int nt=(ti+1)%tSegs;int a=si*tSegs+ti,b=ns*tSegs+ti,c=si*tSegs+nt,d=ns*tSegs+nt;fs.add(new int[]{a,b,d,c});}}
        return new MeshResult(vs,fs.toArray(new int[0][]));
    }

    private MeshResult computeCone(ShapeData sd, double cx, double cy, double cz) {
        int segs=Math.max(sd.segments,8);double topR=Math.max(sd.coneTopR,0.0),botR=Math.max(sd.coneBottomR,0.5),h=Math.max(sd.height,1.0),hh=h/2;
        List<Point3d> vl=new ArrayList<>();List<int[]> fs=new ArrayList<>();
        Point3d tc=new Point3d(0,hh,0);rotatePoint(sd,tc);vl.add(new Point3d(cx+tc.x,cy+tc.y,cz+tc.z));
        Point3d bc=new Point3d(0,-hh,0);rotatePoint(sd,bc);vl.add(new Point3d(cx+bc.x,cy+bc.y,cz+bc.z));
        int topS=vl.size(); if(topR>0.001){for(int i=0;i<segs;i++){double a=i*Math.PI*2/segs;Point3d v=new Point3d(Math.cos(a)*topR,hh,Math.sin(a)*topR);rotatePoint(sd,v);vl.add(new Point3d(cx+v.x,cy+v.y,cz+v.z));}}else topS=0;
        int botS=vl.size(); for(int i=0;i<segs;i++){double a=i*Math.PI*2/segs;Point3d v=new Point3d(Math.cos(a)*botR,-hh,Math.sin(a)*botR);rotatePoint(sd,v);vl.add(new Point3d(cx+v.x,cy+v.y,cz+v.z));}
        if(topR>0.001){for(int i=0;i<segs;i++){int n=(i+1)%segs;fs.add(new int[]{0,topS+i,topS+n});}}else{for(int i=0;i<segs;i++){int n=(i+1)%segs;fs.add(new int[]{0,botS+i,botS+n});}}
        for(int i=0;i<segs;i++){int n=(i+1)%segs;fs.add(new int[]{1,botS+n,botS+i});}
        if(topR>0.001){for(int i=0;i<segs;i++){int n=(i+1)%segs;int t1=topS+i,t2=topS+n,b1=botS+i,b2=botS+n;fs.add(new int[]{t1,t2,b2,b1});}}
        return new MeshResult(vl.toArray(new Point3d[0]),fs.toArray(new int[0][]));
    }

    private int gizmoHash() {
        int h=0;for(var g:gizmoList.getGizmos()){var v=g.getInterpPosition();h=31*h+Float.floatToIntBits((float)v.x);h=31*h+Float.floatToIntBits((float)v.y);h=31*h+Float.floatToIntBits((float)v.z);}
        for(var sd:shapes)h=31*h+sd.hashParams();
        return h;
    }

    private void executeVoxel() { executeVoxel(null); }

    private void executeVoxel(AdditionalUndoOperation undoOp) {
        computeMesh();if(cachedFaces==null||cachedVertices==null)return;if(shapes.isEmpty())return;
        VoxelizationHelper.BlockResolver r=(x,y,z,ty,fill)->palette.resolve(ty);
        int[][] triFaces = triangulate(cachedFaces);
        VoxelizationHelper.executeVoxel(cachedVertices,triFaces,false,useSlabs,useStairs,useTrapdoors,usePistons,useWalls,usePanes,useDaylightDetectors,"ShapeTool",debug,r,null,undoOp);
    }

    private static int[][] triangulate(int[][] faces) {
        List<int[]> out = new ArrayList<>();
        for (int[] f : faces) {
            for (int i = 1; i < f.length - 1; i++)
                out.add(new int[]{f[0], f[i], f[i+1]});
        }
        return out.toArray(new int[0][]);
    }

    @Override
    public void displayImguiOptions() {
        int n=shapes.size();ImGui.separator();ImGuiSafe.text(I18n.get("tool.shape.placed_count",n));
        if(n==0){ImGuiSafe.textDisabled(I18n.get("tool.shape.hint_add"));ImGui.separator();return;}
        if(n>1){String prev=selectedIndex>=0?"#"+ (selectedIndex+1)+" - "+I18n.get(SHAPE_NAMES[shapes.get(selectedIndex).shapeMode]):I18n.get("tool.shape.select_shape");
        if(ImGui.beginCombo("##shapeSelect",prev)){for(int i=0;i<n;i++){var s=shapes.get(i);if(ImGui.selectable("#"+(i+1)+" - "+I18n.get(SHAPE_NAMES[s.shapeMode]),i==selectedIndex)){selectedIndex=i;lastGizmoHash=0;}}ImGui.endCombo();}}
        ImGui.separator();if(selectedIndex<0||selectedIndex>=shapes.size())return;var sd=shapes.get(selectedIndex);
        if(ImGui.beginCombo("##shape",I18n.get(SHAPE_NAMES[sd.shapeMode]))){        for(int i=0;i<12;i++){if(ImGui.selectable(I18n.get(SHAPE_NAMES[i]),sd.shapeMode==i)){sd.shapeMode=i;lastGizmoHash=0;}}ImGui.endCombo();}
        switch(sd.shapeMode){
            case 0->{float[] rr={sd.radius};ImGui.sliderFloat(I18n.get("tool.shape.slider_radius"),rr,0.5f,16f);if(rr[0]!=sd.radius){sd.radius=rr[0];lastGizmoHash=0;}int[]ss={sd.segments};ImGui.sliderInt(I18n.get("tool.shape.slider_segments"),ss,4,128);if(ss[0]!=sd.segments){sd.segments=ss[0];lastGizmoHash=0;}}
            case 3->{float[]rr={sd.radius};ImGui.sliderFloat(I18n.get("tool.shape.slider_radius"),rr,0.5f,16f);if(rr[0]!=sd.radius){sd.radius=rr[0];lastGizmoHash=0;}float[]hh={sd.height};ImGui.sliderFloat(I18n.get("tool.shape.slider_height"),hh,0.5f,32f);if(hh[0]!=sd.height){sd.height=hh[0];lastGizmoHash=0;}int[]ss={sd.segments};ImGui.sliderInt(I18n.get("tool.shape.slider_segments"),ss,4,128);if(ss[0]!=sd.segments){sd.segments=ss[0];lastGizmoHash=0;}}
            case 4->{float[]rr={sd.radius};ImGui.sliderFloat(I18n.get("tool.shape.slider_radius"),rr,0.5f,16f);if(rr[0]!=sd.radius){sd.radius=rr[0];lastGizmoHash=0;}float[]ee={sd.exponent};ImGui.sliderFloat(I18n.get("tool.shape.slider_exponent"),ee,0.1f,10f);if(ee[0]!=sd.exponent){sd.exponent=ee[0];lastGizmoHash=0;}int[]ss={sd.segments};ImGui.sliderInt(I18n.get("tool.shape.slider_segments"),ss,4,128);if(ss[0]!=sd.segments){sd.segments=ss[0];lastGizmoHash=0;}}
            case 5->{float[]rr={sd.radius};ImGui.sliderFloat(I18n.get("tool.shape.slider_radius"),rr,0.5f,16f);if(rr[0]!=sd.radius){sd.radius=rr[0];lastGizmoHash=0;}float[]hh={sd.height};ImGui.sliderFloat(I18n.get("tool.shape.slider_height"),hh,0.5f,32f);if(hh[0]!=sd.height){sd.height=hh[0];lastGizmoHash=0;}float[]ee={sd.exponent};ImGui.sliderFloat(I18n.get("tool.shape.slider_exponent"),ee,0.1f,10f);if(ee[0]!=sd.exponent){sd.exponent=ee[0];lastGizmoHash=0;}int[]ss={sd.segments};ImGui.sliderInt(I18n.get("tool.shape.slider_segments"),ss,4,128);if(ss[0]!=sd.segments){sd.segments=ss[0];lastGizmoHash=0;}}
            case 6->{float[]rr={sd.radius};ImGui.sliderFloat(I18n.get("tool.shape.slider_radius"),rr,0.5f,16f);if(rr[0]!=sd.radius){sd.radius=rr[0];lastGizmoHash=0;}float[]hh={sd.height};ImGui.sliderFloat(I18n.get("tool.shape.slider_height"),hh,0.5f,32f);if(hh[0]!=sd.height){sd.height=hh[0];lastGizmoHash=0;}int[]ss={sd.segments};ImGui.sliderInt(I18n.get("tool.shape.slider_segments"),ss,4,64);if(ss[0]!=sd.segments){sd.segments=ss[0];lastGizmoHash=0;}}
            case 7->{float[]rr={sd.radius};ImGui.sliderFloat(I18n.get("tool.shape.slider_radius"),rr,0.5f,16f);if(rr[0]!=sd.radius){sd.radius=rr[0];lastGizmoHash=0;}float[]ir={sd.innerRadius};ImGui.sliderFloat(I18n.get("tool.shape.slider_inner_radius"),ir,0.1f,15f);if(ir[0]!=sd.innerRadius){sd.innerRadius=ir[0];lastGizmoHash=0;}float[]hh={sd.height};ImGui.sliderFloat(I18n.get("tool.shape.slider_height"),hh,0.5f,32f);if(hh[0]!=sd.height){sd.height=hh[0];lastGizmoHash=0;}int[]ss={sd.segments};ImGui.sliderInt(I18n.get("tool.shape.slider_segments"),ss,4,128);if(ss[0]!=sd.segments){sd.segments=ss[0];lastGizmoHash=0;}}
            case 8->{float[]bs={sd.baseSize};ImGui.sliderFloat(I18n.get("tool.shape.slider_base_size"),bs,0.5f,16f);if(bs[0]!=sd.baseSize){sd.baseSize=bs[0];lastGizmoHash=0;}float[]hh={sd.height};ImGui.sliderFloat(I18n.get("tool.shape.slider_height"),hh,0.5f,32f);if(hh[0]!=sd.height){sd.height=hh[0];lastGizmoHash=0;}int[]si={sd.sides};ImGui.sliderInt(I18n.get("tool.shape.slider_sides"),si,3,16);if(si[0]!=sd.sides){sd.sides=si[0];lastGizmoHash=0;}}
            case 11->{float[]R={sd.ringMajorR};ImGui.sliderFloat(I18n.get("tool.shape.slider_major_radius"),R,1f,16f);if(R[0]!=sd.ringMajorR){sd.ringMajorR=R[0];lastGizmoHash=0;}float[]r2={sd.ringMinorR};ImGui.sliderFloat(I18n.get("tool.shape.slider_minor_radius"),r2,0.2f,8f);if(r2[0]!=sd.ringMinorR){sd.ringMinorR=r2[0];lastGizmoHash=0;}int[]rs={sd.ringSegs};ImGui.sliderInt(I18n.get("tool.shape.slider_ring_segments"),rs,16,64);if(rs[0]!=sd.ringSegs){sd.ringSegs=rs[0];lastGizmoHash=0;}int[]ts={sd.ringTubeSegs};ImGui.sliderInt(I18n.get("tool.shape.slider_tube_segments"),ts,8,32);if(ts[0]!=sd.ringTubeSegs){sd.ringTubeSegs=ts[0];lastGizmoHash=0;}}
            case 12->{float[]tr={sd.coneTopR};ImGui.sliderFloat(I18n.get("tool.shape.slider_top_radius"),tr,0f,8f);if(tr[0]!=sd.coneTopR){sd.coneTopR=tr[0];lastGizmoHash=0;}float[]br={sd.coneBottomR};ImGui.sliderFloat(I18n.get("tool.shape.slider_bottom_radius"),br,1f,16f);if(br[0]!=sd.coneBottomR){sd.coneBottomR=br[0];lastGizmoHash=0;}float[]h={sd.height};ImGui.sliderFloat(I18n.get("tool.shape.slider_height"),h,1f,16f);if(h[0]!=sd.height){sd.height=h[0];lastGizmoHash=0;}int[]cs={sd.segments};ImGui.sliderInt(I18n.get("tool.shape.slider_segments"),cs,8,64);if(cs[0]!=sd.segments){sd.segments=cs[0];lastGizmoHash=0;}}
        }
        ImGui.separator();
        if(ImGui.collapsingHeader(I18n.get("tool.shape.rotation"))){float[]pt2={sd.pitch};ImGui.sliderFloat(I18n.get("tool.shape.slider_pitch"),pt2,-180f,180f);if(pt2[0]!=sd.pitch){sd.pitch=pt2[0];lastGizmoHash=0;}float[]yw2={sd.yaw};ImGui.sliderFloat(I18n.get("tool.shape.slider_yaw"),yw2,-180f,180f);if(yw2[0]!=sd.yaw){sd.yaw=yw2[0];lastGizmoHash=0;}float[]rl={sd.roll};ImGui.sliderFloat(I18n.get("tool.shape.slider_roll"),rl,-180f,180f);if(rl[0]!=sd.roll){sd.roll=rl[0];lastGizmoHash=0;}}
        ImGui.separator();
        if(sd.splitAxes){if(ImGui.collapsingHeader(I18n.get("tool.shape.per_axis"))){float[]sx={sd.stretchX};ImGui.sliderFloat(I18n.get("tool.shape.stretch_x"),sx,0.1f,5f);if(sx[0]!=sd.stretchX){sd.stretchX=sx[0];lastGizmoHash=0;}float[]sy={sd.stretchY};ImGui.sliderFloat(I18n.get("tool.shape.stretch_y"),sy,0.1f,5f);if(sy[0]!=sd.stretchY){sd.stretchY=sy[0];lastGizmoHash=0;}float[]sz={sd.stretchZ};ImGui.sliderFloat(I18n.get("tool.shape.stretch_z"),sz,0.1f,5f);if(sz[0]!=sd.stretchZ){sd.stretchZ=sz[0];lastGizmoHash=0;}}}else{float[]sc={sd.stretchX};ImGui.sliderFloat(I18n.get("tool.shape.scale"),sc,0.1f,5f);if(sc[0]!=sd.stretchX){sd.stretchX=sd.stretchY=sd.stretchZ=sc[0];lastGizmoHash=0;}}
        boolean spl=sd.splitAxes;if(ImGui.checkbox(I18n.get("tool.shape.split_axes"),spl))sd.splitAxes=!spl;
        ImGui.separator();
        if (sd.shapeMode != 7) {
            boolean hl=sd.hollow;if(ImGui.checkbox(I18n.get("tool.shape.hollow"),hl))sd.hollow=!hl;
            if(sd.hollow){int[]ht={sd.hollowThickness};ImGui.sliderInt(I18n.get("tool.shape.hollow_thickness"),ht,1,8);if(ht[0]!=sd.hollowThickness){sd.hollowThickness=ht[0];lastGizmoHash=0;}}
        }
        ImGui.separator();boolean v=keepOnExecute;if(ImGui.checkbox(I18n.get("tool.common.keep_execute"),v))keepOnExecute=!v;if(ImGui.isItemHovered())ImGuiSafe.setTooltip(I18n.get("tool.common.keep_tooltip"));
        ImGui.separator();if(ImGui.collapsingHeader(I18n.get("tool.common.variant_select"))){boolean[]toggles={useSlabs,useStairs,useTrapdoors,usePistons,useWalls,usePanes,useDaylightDetectors};palette.renderImGui("shape",toggles);useSlabs=toggles[0];useStairs=toggles[1];useTrapdoors=toggles[2];usePistons=toggles[3];useWalls=toggles[4];usePanes=toggles[5];useDaylightDetectors=toggles[6];}
        ImGui.separator();if(ImGui.collapsingHeader(I18n.get("tool.common.debug"))){ImGuiSafe.text(I18n.get("tool.common.candidates",debug.debugCandidate));ImGuiSafe.text(I18n.get("tool.common.interior")+": "+String.format("%,d",debug.debugInterior)+"  "+I18n.get("tool.common.edge")+": "+String.format("%,d",debug.debugEdge)+"  "+I18n.get("tool.common.air")+": "+String.format("%,d",debug.debugAir));ImGuiSafe.text(I18n.get("tool.common.hit",debug.debugHit));if(debug.debugCandidate>0){ImGui.sameLine();ImGuiSafe.textDisabled(String.format(I18n.get("tool.common.percent_fmt"),100.0*debug.debugHit/debug.debugCandidate,100.0*debug.debugEdge/debug.debugCandidate,100.0*debug.debugInterior/debug.debugCandidate));}ImGui.separator();ImGuiSafe.text(I18n.get("tool.common.classify_ms",debug.debugPreclassMs));ImGuiSafe.text(I18n.get("tool.common.match_ms",debug.debugMatchMs));ImGuiSafe.text(I18n.get("tool.common.total_ms",debug.debugPreclassMs+debug.debugMatchMs,debug.debugJavaMs));ImGuiSafe.text(I18n.get("tool.common.parallel",debug.debugThreadCount,debug.debugCoreCount));if(debug.debugEdge>0){float pe=(float)debug.debugMatchMs/debug.debugEdge;ImGuiSafe.textDisabled(String.format(I18n.get("tool.common.per_edge_ms"),pe));}}
    }

    @Override
    public UserAction.ActionResult callAction(UserAction action, Object data) {
        switch(action){case LEFT_MOUSE->{if(gizmoList.leftClick())return UserAction.ActionResult.USED_STOP;}
        case RIGHT_MOUSE->{var hit=Tool.raycastBlock();if(hit!=null){gizmoList.addGizmo(Vec3.atCenterOf(hit.getBlockPos()));var sd=new ShapeData(selectedIndex>=0&&selectedIndex<shapes.size()?shapes.get(selectedIndex).shapeMode:0);shapes.add(sd);selectedIndex=shapes.size()-1;lastGizmoHash=0;}return UserAction.ActionResult.USED_STOP;}
        case UNDO->{int b=gizmoList.getGizmos().size();gizmoList.undo();int a=gizmoList.getGizmos().size();if(a<b){if(shapes.size()>a){shapes.remove(a);lastGizmoHash=0;}syncGizmoList();return UserAction.ActionResult.USED_STOP;}}
        case REDO->{int b=gizmoList.getGizmos().size();gizmoList.redo();int a=gizmoList.getGizmos().size();if(a>b){if(shapes.size()<a){shapes.add(new ShapeData(0));lastGizmoHash=0;}syncGizmoList();return UserAction.ActionResult.USED_STOP;}}
        case DELETE->{if(selectedIndex>=0&&selectedIndex<shapes.size()){int gs=gizmoList.getGizmos().size();while(gizmoList.getGizmos().size()==gs)gizmoList.undo();shapes.remove(selectedIndex);lastGizmoHash=0;syncGizmoList();return UserAction.ActionResult.USED_STOP;}}
        case ENTER->{var undoOp=new ShapeToolUndoOp(this);executeVoxel(undoOp);if(!keepOnExecute){while(!gizmoList.getGizmos().isEmpty())gizmoList.undo();shapes.clear();selectedIndex=-1;cachedFaces=null;cachedVertices=null;lastGizmoHash=0;}return UserAction.ActionResult.USED_STOP;}
        default->{return UserAction.ActionResult.NOT_HANDLED;}}
        return UserAction.ActionResult.NOT_HANDLED;
    }

    @Override public void reset() { cachedFaces=null;cachedVertices=null;lastGizmoHash=0; }

    private static class ShapeToolUndoOp implements AdditionalUndoOperation {
        private final List<Vec3> gizmoSnap; private final List<ShapeData> shapesSnap; private final int selectedIdx;
        ShapeToolUndoOp(ShapeTool tool) {
            this.gizmoSnap=new ArrayList<>(); for(var g:tool.gizmoList.getGizmos())this.gizmoSnap.add(g.getInterpPosition());
            this.shapesSnap=new ArrayList<>();
            for(var s:tool.shapes){ShapeData copy=new ShapeData(s.shapeMode);copy.radius=s.radius;copy.height=s.height;copy.exponent=s.exponent;copy.innerRadius=s.innerRadius;copy.capHeight=s.capHeight;copy.baseSize=s.baseSize;copy.sides=s.sides;copy.segments=s.segments;copy.ringMajorR=s.ringMajorR;copy.ringMinorR=s.ringMinorR;copy.ringSegs=s.ringSegs;copy.ringTubeSegs=s.ringTubeSegs;copy.coneTopR=s.coneTopR;copy.coneBottomR=s.coneBottomR;copy.pitch=s.pitch;copy.yaw=s.yaw;copy.roll=s.roll;copy.stretchX=s.stretchX;copy.stretchY=s.stretchY;copy.stretchZ=s.stretchZ;copy.splitAxes=s.splitAxes;copy.hollow=s.hollow;copy.hollowThickness=s.hollowThickness;this.shapesSnap.add(copy);}
            this.selectedIdx=tool.selectedIndex;
        }
        public void perform(){var t=ToolManager.getCurrentTool();if(t instanceof ShapeTool st){while(!st.gizmoList.getGizmos().isEmpty())st.gizmoList.undo();for(Vec3 p:gizmoSnap)st.gizmoList.addGizmo(p);st.shapes.clear();st.shapes.addAll(shapesSnap);st.selectedIndex=selectedIdx;st.lastGizmoHash=0;st.cachedFaces=null;st.cachedVertices=null;}}
    }
}
