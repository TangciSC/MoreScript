package com.morescript.tools;

import java.util.*;

import com.moulberry.axiom.UserAction;
import com.moulberry.axiom.core_rendering.AxiomRenderPipelines;
import com.moulberry.axiom.core_rendering.AxiomRenderer;
import com.moulberry.axiom.render.AxiomWorldRenderContext;
import com.moulberry.axiom.render.Shapes;
import com.moulberry.axiom.render.VertexConsumerProvider;
import com.moulberry.axiom.restrictions.AxiomPermission;
import com.moulberry.axiom.tools.Tool;
import com.moulberry.axiom.tools.ToolManager;
import com.moulberry.axiom.tools.modelling.GizmoList;
import com.moulberry.axiom.world_modification.undo.AdditionalUndoOperation;

import com.github.quickhull3d.Point3d;

import com.morescript.tools.shared.BlockPalette;
import com.morescript.tools.shared.VoxelBlockStates;
import com.morescript.tools.shared.VoxelizationHelper;
import com.morescript.tools.shared.WireframeUtils;
import com.morescript.i18n.I18n;

import com.morescript.tools.shared.ImGuiSafe;
import imgui.moulberry92.ImGui;

import net.minecraft.client.render.VertexFormats;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3d;

public class ShapeTool implements Tool {

    public static class ShapeData {
        int shapeMode;
        float sphereRadius = 4.0f;
        float ringMajorR = 4.0f;
        float ringMinorR = 1.0f;
        int ringSegs = 32;
        int ringTubeSegs = 16;
        float coneTopR = 0.5f;
        float coneBottomR = 4.0f;
        float coneHeight = 6.0f;
        int coneSegs = 32;
        float pitch, yaw, roll;
        float stretchX = 1.0f;
        float stretchY = 1.0f;
        float stretchZ = 1.0f;

        ShapeData(int mode) { this.shapeMode = mode; }

        int hashParams() {
            int h = shapeMode;
            h = 31 * h + Float.floatToIntBits(sphereRadius);
            h = 31 * h + Float.floatToIntBits(ringMajorR);
            h = 31 * h + Float.floatToIntBits(ringMinorR);
            h = 31 * h + ringSegs;
            h = 31 * h + ringTubeSegs;
            h = 31 * h + Float.floatToIntBits(coneTopR);
            h = 31 * h + Float.floatToIntBits(coneBottomR);
            h = 31 * h + Float.floatToIntBits(coneHeight);
            h = 31 * h + coneSegs;
            h = 31 * h + Float.floatToIntBits(pitch);
            h = 31 * h + Float.floatToIntBits(yaw);
            h = 31 * h + Float.floatToIntBits(roll);
            h = 31 * h + Float.floatToIntBits(stretchX);
            h = 31 * h + Float.floatToIntBits(stretchY);
            h = 31 * h + Float.floatToIntBits(stretchZ);
            return h;
        }
    }

    private static class MeshResult {
        final Point3d[] vertices;
        final int[][] faces;
        MeshResult(Point3d[] v, int[][] f) { vertices = v; faces = f; }
    }

    private final GizmoList gizmoList = new GizmoList();
    private final List<ShapeData> shapes = new ArrayList<>();
    private int[] shapeVertexCounts;

    private int selectedIndex = -1;
    private int lastGizmoHash;
    private Point3d[] cachedVertices;
    private int[][] cachedFaces;

    private boolean keepOnExecute;
    private boolean useSlabs = true;
    private boolean useStairs = true;
    private boolean useTrapdoors = true;
    private boolean usePistons = true;
    private boolean useWalls = true;
    private boolean usePanes = true;
    private boolean useDaylightDetectors = true;

    private final VoxelizationHelper.Result debug = new VoxelizationHelper.Result();
    private final BlockPalette palette = new BlockPalette();

    @Override public String name() { return I18n.get("tool.shape.name"); }
    @Override public char iconChar() { return 0; }
    @Override public String keybindId() { return null; }
    @Override public int defaultKeybind() { return 0; }
    @Override public EnumSet<AxiomPermission> requiredPermissions() { return EnumSet.of(AxiomPermission.TOOL); }
    @Override public void writeSettings(NbtCompound tag) { palette.writeNbt(tag); }
    @Override public void loadSettings(NbtCompound tag) { palette.readNbt(tag); }

    private void syncGizmoList() {
        if (selectedIndex >= shapes.size()) selectedIndex = shapes.size() - 1;
    }

    @Override
    public void render(AxiomWorldRenderContext ctx) {
        gizmoList.updateGizmos(ctx);
        gizmoList.renderGizmos(ctx);
        drawWireframe(ctx);
        var hit = Tool.raycastBlock();
        if (hit != null) Tool.renderRaycastOverlay(ctx, hit);
    }

    private void drawWireframe(AxiomWorldRenderContext ctx) {
        computeMesh();
        if (cachedFaces == null || cachedVertices == null) return;
        if (shapes.isEmpty() || shapeVertexCounts == null) return;

        Map<Integer, Integer> vertToShape = new HashMap<>();
        int vidx = 0;
        for (int i = 0; i < shapes.size(); i++) {
            int count = shapeVertexCounts[i];
            for (int v = 0; v < count; v++) {
                vertToShape.put(vidx + v, i);
            }
            vidx += count;
        }

        Set<Long> edges = WireframeUtils.extractEdges(cachedFaces, null);

        var ps = ctx.poseStack();
        var vcp = VertexConsumerProvider.shared();

        for (int pass = 0; pass < 2; pass++) {
            boolean selectedPass = (pass == 0);
            var buf = vcp.begin(net.minecraft.client.render.VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.LINES);
            ps.push();
            ps.translate(-ctx.position().x, -ctx.position().y, -ctx.position().z);
            var entry = ps.peek();

            for (long edge : edges) {
                int a = (int) (edge >>> 32);
                int b = (int) (edge & 0xFFFFFFFFL);
                int sa = vertToShape.getOrDefault(a, -1);
                int sb = vertToShape.getOrDefault(b, -1);
                boolean hasSelected = (sa == selectedIndex || sb == selectedIndex);
                boolean bothSelected = (sa == selectedIndex && sb == selectedIndex);
                if (selectedPass && !hasSelected) continue;
                if (!selectedPass && (bothSelected || hasSelected)) continue;

                Point3d p1 = cachedVertices[a];
                Point3d p2 = cachedVertices[b];
                Shapes.line(buf, entry, new Vec3d(p1.x, p1.y, p1.z), new Vec3d(p2.x, p2.y, p2.z));
            }

            ps.pop();
            var mesh = vcp.build();
            AxiomRenderer.setLineWidthLegacy(2.0f);
            if (selectedPass) {
                AxiomRenderer.setShaderColour(0, 1, 0, 1);
            } else {
                AxiomRenderer.setShaderColour(0.0f, 0.5f, 0.0f, 1);
            }
            AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_WITHOUT_WRITE_DEPTH, null, mesh, false);
            if (selectedPass) {
                AxiomRenderer.setShaderColour(0, 1, 0, 0.35f);
            } else {
                AxiomRenderer.setShaderColour(0.0f, 0.5f, 0.0f, 0.35f);
            }
            AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_IGNORE_DEPTH, null, mesh, true);
        }
        AxiomRenderer.setLineWidthLegacy(1.0f);
        AxiomRenderer.setShaderColour(1, 1, 1, 1);
    }

    private Vec3d getGizmoCenter(int idx) {
        var gizmos = gizmoList.getGizmos();
        if (idx >= gizmos.size()) return Vec3d.ZERO;
        var g = (com.moulberry.axiom.gizmo.Gizmo) gizmos.get(idx);
        return g.getInterpPosition();
    }

    private MeshResult computeSingleShape(ShapeData sd, Vec3d center) {
        double cx = center.x, cy = center.y, cz = center.z;
        MeshResult mr = switch (sd.shapeMode) {
            case 0 -> computeSphere(sd, cx, cy, cz);
            case 1 -> computeRing(sd, cx, cy, cz);
            case 2 -> computeCone(sd, cx, cy, cz);
            default -> null;
        };
        if (mr != null && (sd.stretchX != 1.0f || sd.stretchY != 1.0f || sd.stretchZ != 1.0f)) {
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

        if (shapes.isEmpty()) {
            cachedFaces = null; cachedVertices = null; shapeVertexCounts = null; return;
        }

        List<Point3d> allVerts = new ArrayList<>();
        List<int[]> allFaces = new ArrayList<>();
        shapeVertexCounts = new int[shapes.size()];
        int[] shapeVertexOffsets = new int[shapes.size()];

        for (int i = 0; i < shapes.size(); i++) {
            shapeVertexOffsets[i] = allVerts.size();
            var sd = shapes.get(i);
            var center = getGizmoCenter(i);
            var mr = computeSingleShape(sd, center);
            if (mr != null) {
                for (var v : mr.vertices) allVerts.add(v);
                shapeVertexCounts[i] = mr.vertices.length;
                for (var f : mr.faces) {
                    int[] offsetFace = new int[f.length];
                    for (int j = 0; j < f.length; j++) {
                        offsetFace[j] = f[j] + shapeVertexOffsets[i];
                    }
                    allFaces.add(offsetFace);
                }
            } else {
                shapeVertexCounts[i] = 0;
            }
        }

        cachedVertices = allVerts.toArray(new Point3d[0]);
        cachedFaces = allFaces.toArray(new int[0][]);
    }

    private void rotatePoint(ShapeData sd, Point3d p) {
        if (sd.yaw == 0f && sd.pitch == 0f && sd.roll == 0f) return;
        double cosYaw = Math.cos(Math.toRadians(sd.yaw));
        double sinYaw = Math.sin(Math.toRadians(sd.yaw));
        double x1 = p.x * cosYaw - p.z * sinYaw;
        double y1 = p.y;
        double z1 = p.x * sinYaw + p.z * cosYaw;
        double cosPitch = Math.cos(Math.toRadians(sd.pitch));
        double sinPitch = Math.sin(Math.toRadians(sd.pitch));
        double x2 = x1;
        double y2 = y1 * cosPitch - z1 * sinPitch;
        double z2 = y1 * sinPitch + z1 * cosPitch;
        double cosRoll = Math.cos(Math.toRadians(sd.roll));
        double sinRoll = Math.sin(Math.toRadians(sd.roll));
        p.x = x2 * cosRoll - y2 * sinRoll;
        p.y = x2 * sinRoll + y2 * cosRoll;
        p.z = z2;
    }

    private MeshResult computeSphere(ShapeData sd, double cx, double cy, double cz) {
        int stacks = 24, slices = 24;
        double r = Math.max(sd.sphereRadius, 0.5);
        Point3d[] vs = new Point3d[(stacks + 1) * slices + 2];
        int top = 0, bottom = 1;
        Point3d tp = new Point3d(0, r, 0); rotatePoint(sd, tp);
        vs[top] = new Point3d(cx + tp.x, cy + tp.y, cz + tp.z);
        Point3d bp = new Point3d(0, -r, 0); rotatePoint(sd, bp);
        vs[bottom] = new Point3d(cx + bp.x, cy + bp.y, cz + bp.z);
        int vi = 2;
        for (int si = 0; si <= stacks; si++) {
            double phi = Math.PI * (si + 1) / (stacks + 1);
            double sy = Math.cos(phi) * r;
            double sr = Math.sin(phi) * r;
            for (int ti = 0; ti < slices; ti++) {
                double theta = ti * Math.PI * 2 / slices;
                Point3d pt = new Point3d(Math.cos(theta) * sr, sy, Math.sin(theta) * sr);
                rotatePoint(sd, pt);
                vs[vi++] = new Point3d(cx + pt.x, cy + pt.y, cz + pt.z);
            }
        }
        List<int[]> fs = new ArrayList<>();
        for (int ti = 0; ti < slices; ti++) {
            int nt = (ti + 1) % slices;
            fs.add(new int[]{top, 2 + ti, 2 + nt});
            fs.add(new int[]{bottom, 2 + stacks * slices + nt, 2 + stacks * slices + ti});
        }
        for (int si = 0; si < stacks; si++) {
            for (int ti = 0; ti < slices; ti++) {
                int nt = (ti + 1) % slices;
                int a = 2 + si * slices + ti, b = 2 + si * slices + nt;
                int c = 2 + (si + 1) * slices + ti, d = 2 + (si + 1) * slices + nt;
                fs.add(new int[]{a, b, d}); fs.add(new int[]{a, d, c});
            }
        }
        return new MeshResult(vs, fs.toArray(new int[0][]));
    }

    private MeshResult computeRing(ShapeData sd, double cx, double cy, double cz) {
        int segs = Math.max(sd.ringSegs, 8);
        int tubeSegs = Math.max(sd.ringTubeSegs, 4);
        double R = Math.max(sd.ringMajorR, 1.0);
        double r = Math.max(sd.ringMinorR, 0.2);
        Point3d[] vs = new Point3d[segs * tubeSegs];
        List<int[]> fs = new ArrayList<>();
        for (int si = 0; si < segs; si++) {
            double theta = si * Math.PI * 2 / segs;
            double rx = Math.cos(theta) * R, rz = Math.sin(theta) * R;
            double nx = Math.cos(theta), nz = Math.sin(theta);
            for (int ti = 0; ti < tubeSegs; ti++) {
                double phi = ti * Math.PI * 2 / tubeSegs;
                double vy = Math.sin(phi) * r;
                double vr = Math.cos(phi) * r;
                Point3d pt = new Point3d(rx + nx * vr, vy, rz + nz * vr);
                rotatePoint(sd, pt);
                vs[si * tubeSegs + ti] = new Point3d(cx + pt.x, cy + pt.y, cz + pt.z);
            }
        }
        for (int si = 0; si < segs; si++) {
            int ns = (si + 1) % segs;
            for (int ti = 0; ti < tubeSegs; ti++) {
                int nt = (ti + 1) % tubeSegs;
                int a = si * tubeSegs + ti, b = ns * tubeSegs + ti;
                int c = si * tubeSegs + nt, d = ns * tubeSegs + nt;
                fs.add(new int[]{a, b, d}); fs.add(new int[]{a, d, c});
            }
        }
        return new MeshResult(vs, fs.toArray(new int[0][]));
    }

    private MeshResult computeCone(ShapeData sd, double cx, double cy, double cz) {
        int segs = Math.max(sd.coneSegs, 8);
        double topR = Math.max(sd.coneTopR, 0.0);
        double botR = Math.max(sd.coneBottomR, 0.5);
        double h = Math.max(sd.coneHeight, 1.0);
        double halfH = h / 2.0;
        List<Point3d> vsList = new ArrayList<>();
        List<int[]> fs = new ArrayList<>();
        int topCenter = 0;
        Point3d tc = new Point3d(0, halfH, 0); rotatePoint(sd, tc);
        vsList.add(new Point3d(cx + tc.x, cy + tc.y, cz + tc.z));
        int bottomCenter = 1;
        Point3d bc = new Point3d(0, -halfH, 0); rotatePoint(sd, bc);
        vsList.add(new Point3d(cx + bc.x, cy + bc.y, cz + bc.z));
        int topStart = vsList.size();
        if (topR > 0.001) {
            for (int si = 0; si < segs; si++) {
                double angle = si * Math.PI * 2 / segs;
                Point3d tv = new Point3d(Math.cos(angle) * topR, halfH, Math.sin(angle) * topR);
                rotatePoint(sd, tv);
                vsList.add(new Point3d(cx + tv.x, cy + tv.y, cz + tv.z));
            }
        } else { topStart = topCenter; }
        int botStart = vsList.size();
        for (int si = 0; si < segs; si++) {
            double angle = si * Math.PI * 2 / segs;
            Point3d bv = new Point3d(Math.cos(angle) * botR, -halfH, Math.sin(angle) * botR);
            rotatePoint(sd, bv);
            vsList.add(new Point3d(cx + bv.x, cy + bv.y, cz + bv.z));
        }
        if (topR > 0.001) {
            for (int si = 0; si < segs; si++) {
                int ns = (si + 1) % segs;
                fs.add(new int[]{topCenter, topStart + si, topStart + ns});
            }
        } else {
            for (int si = 0; si < segs; si++) {
                int ns = (si + 1) % segs;
                fs.add(new int[]{topCenter, botStart + si, botStart + ns});
            }
        }
        for (int si = 0; si < segs; si++) {
            int ns = (si + 1) % segs;
            fs.add(new int[]{bottomCenter, botStart + ns, botStart + si});
        }
        if (topR > 0.001) {
            for (int si = 0; si < segs; si++) {
                int ns = (si + 1) % segs;
                int t1 = topStart + si, t2 = topStart + ns;
                int b1 = botStart + si, b2 = botStart + ns;
                fs.add(new int[]{t1, b1, b2}); fs.add(new int[]{t1, b2, t2});
            }
        }
        return new MeshResult(vsList.toArray(new Point3d[0]), fs.toArray(new int[0][]));
    }

    private int gizmoHash() {
        int h = 0;
        var gizmos = gizmoList.getGizmos();
        for (var g : gizmos) {
            var v = g.getInterpPosition();
            h = 31 * h + Float.floatToIntBits((float) v.x);
            h = 31 * h + Float.floatToIntBits((float) v.y);
            h = 31 * h + Float.floatToIntBits((float) v.z);
        }
        for (var sd : shapes) h = 31 * h + sd.hashParams();
        return h;
    }

    private void executeVoxel() {
        executeVoxel(null);
    }

    private void executeVoxel(AdditionalUndoOperation undoOp) {
        computeMesh();
        if (cachedFaces == null || cachedVertices == null) return;
        if (shapes.isEmpty()) return;

        VoxelizationHelper.BlockResolver resolver = (x, y, z, ty, fill) -> palette.resolve(ty);
        VoxelizationHelper.executeVoxel(
            cachedVertices, cachedFaces,
            false, useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            "ShapeTool", debug, resolver, undoOp
        );
    }

    @Override
    public void displayImguiOptions() {
        int n = shapes.size();
        ImGui.separator();
        ImGuiSafe.text(I18n.get("tool.shape.placed_count", n));
        if (n == 0) {
            ImGuiSafe.textDisabled(I18n.get("tool.shape.hint_add"));
            ImGui.separator();
            return;
        }

        if (n > 1) {
            String[] lbls = {I18n.get("tool.shape.type_sphere"), I18n.get("tool.shape.type_ring"), I18n.get("tool.shape.type_cone")};
            String prev = selectedIndex >= 0 ? "#" + (selectedIndex + 1) + " - " + lbls[shapes.get(selectedIndex).shapeMode] : I18n.get("tool.shape.select_shape");
            if (ImGui.beginCombo("##shapeSelect", prev)) {
                for (int i = 0; i < n; i++) {
                    var s = shapes.get(i);
                    String lbl = "#" + (i + 1) + " - " + lbls[s.shapeMode];
                    if (ImGui.selectable(lbl, i == selectedIndex)) {
                        selectedIndex = i;
                        lastGizmoHash = 0;
                    }
                }
                ImGui.endCombo();
            }
        }

        ImGui.separator();

        if (selectedIndex < 0 || selectedIndex >= shapes.size()) return;
        var sd = shapes.get(selectedIndex);

        String[] shapeNames = {I18n.get("tool.shape.type_sphere"), I18n.get("tool.shape.type_ring"), I18n.get("tool.shape.type_cone")};
        if (ImGui.beginCombo("##shape", shapeNames[sd.shapeMode])) {
            for (int i = 0; i < 3; i++) {
                if (ImGui.selectable(shapeNames[i], sd.shapeMode == i)) {
                    sd.shapeMode = i;
                    lastGizmoHash = 0;
                }
            }
            ImGui.endCombo();
        }

        switch (sd.shapeMode) {
            case 0 -> {
                float[] r = {sd.sphereRadius};
                ImGui.sliderFloat(I18n.get("tool.shape.slider_radius"), r, 0.5f, 16.0f);
                if (r[0] != sd.sphereRadius) { sd.sphereRadius = r[0]; lastGizmoHash = 0; }
            }
            case 1 -> {
                float[] R = {sd.ringMajorR};
                ImGui.sliderFloat(I18n.get("tool.shape.slider_major_radius"), R, 1.0f, 16.0f);
                if (R[0] != sd.ringMajorR) { sd.ringMajorR = R[0]; lastGizmoHash = 0; }
                float[] r2 = {sd.ringMinorR};
                ImGui.sliderFloat(I18n.get("tool.shape.slider_minor_radius"), r2, 0.2f, 8.0f);
                if (r2[0] != sd.ringMinorR) { sd.ringMinorR = r2[0]; lastGizmoHash = 0; }
                int[] rs = {sd.ringSegs};
                ImGui.sliderInt(I18n.get("tool.shape.slider_ring_segments"), rs, 16, 64);
                if (rs[0] != sd.ringSegs) { sd.ringSegs = rs[0]; lastGizmoHash = 0; }
                int[] ts = {sd.ringTubeSegs};
                ImGui.sliderInt(I18n.get("tool.shape.slider_tube_segments"), ts, 8, 32);
                if (ts[0] != sd.ringTubeSegs) { sd.ringTubeSegs = ts[0]; lastGizmoHash = 0; }
            }
            case 2 -> {
                float[] tr = {sd.coneTopR};
                ImGui.sliderFloat(I18n.get("tool.shape.slider_top_radius"), tr, 0.0f, 8.0f);
                if (tr[0] != sd.coneTopR) { sd.coneTopR = tr[0]; lastGizmoHash = 0; }
                float[] br = {sd.coneBottomR};
                ImGui.sliderFloat(I18n.get("tool.shape.slider_bottom_radius"), br, 1.0f, 16.0f);
                if (br[0] != sd.coneBottomR) { sd.coneBottomR = br[0]; lastGizmoHash = 0; }
                float[] h = {sd.coneHeight};
                ImGui.sliderFloat(I18n.get("tool.shape.slider_height"), h, 1.0f, 16.0f);
                if (h[0] != sd.coneHeight) { sd.coneHeight = h[0]; lastGizmoHash = 0; }
                int[] cs = {sd.coneSegs};
                ImGui.sliderInt(I18n.get("tool.shape.slider_segments"), cs, 8, 64);
                if (cs[0] != sd.coneSegs) { sd.coneSegs = cs[0]; lastGizmoHash = 0; }
            }
        }
        ImGui.separator();
        float[] pt2 = {sd.pitch};
        ImGui.sliderFloat(I18n.get("tool.shape.slider_pitch"), pt2, -180f, 180f);
        if (pt2[0] != sd.pitch) { sd.pitch = pt2[0]; lastGizmoHash = 0; }
        float[] yw2 = {sd.yaw};
        ImGui.sliderFloat(I18n.get("tool.shape.slider_yaw"), yw2, -180f, 180f);
        if (yw2[0] != sd.yaw) { sd.yaw = yw2[0]; lastGizmoHash = 0; }
        float[] rl = {sd.roll};
        ImGui.sliderFloat(I18n.get("tool.shape.slider_roll"), rl, -180f, 180f);
        if (rl[0] != sd.roll) { sd.roll = rl[0]; lastGizmoHash = 0; }
        ImGui.separator();
        float[] sx = {sd.stretchX};
        ImGui.sliderFloat(I18n.get("tool.shape.stretch_x"), sx, 0.1f, 5.0f);
        if (sx[0] != sd.stretchX) { sd.stretchX = sx[0]; lastGizmoHash = 0; }
        float[] sy = {sd.stretchY};
        ImGui.sliderFloat(I18n.get("tool.shape.stretch_y"), sy, 0.1f, 5.0f);
        if (sy[0] != sd.stretchY) { sd.stretchY = sy[0]; lastGizmoHash = 0; }
        float[] sz = {sd.stretchZ};
        ImGui.sliderFloat(I18n.get("tool.shape.stretch_z"), sz, 0.1f, 5.0f);
        if (sz[0] != sd.stretchZ) { sd.stretchZ = sz[0]; lastGizmoHash = 0; }
        ImGui.separator();
        if (ImGui.collapsingHeader(I18n.get("tool.common.variant_select"))) {
            boolean[] toggles = {useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes, useDaylightDetectors};
            palette.renderImGui("shape", toggles);
            useSlabs = toggles[0];
            useStairs = toggles[1];
            useTrapdoors = toggles[2];
            usePistons = toggles[3];
            useWalls = toggles[4];
            usePanes = toggles[5];
            useDaylightDetectors = toggles[6];
        }
        ImGui.separator();
        boolean v = keepOnExecute;
        if (ImGui.checkbox(I18n.get("tool.common.keep_execute"), v)) keepOnExecute = !v;
        if (ImGui.isItemHovered()) ImGuiSafe.setTooltip(I18n.get("tool.common.keep_tooltip"));
        ImGui.separator();
        if (ImGui.collapsingHeader(I18n.get("tool.common.debug"))) {
            ImGuiSafe.text(I18n.get("tool.common.candidates", debug.debugCandidate));
            ImGuiSafe.text(I18n.get("tool.common.interior") + ": " + String.format("%,d", debug.debugInterior) + "  " + I18n.get("tool.common.edge") + ": " + String.format("%,d", debug.debugEdge) + "  " + I18n.get("tool.common.air") + ": " + String.format("%,d", debug.debugAir));
            ImGuiSafe.text(I18n.get("tool.common.hit", debug.debugHit));
            if (debug.debugCandidate > 0) {
                ImGui.sameLine();
                ImGuiSafe.textDisabled(String.format(I18n.get("tool.common.percent_fmt"),
                    100.0 * debug.debugHit / debug.debugCandidate,
                    100.0 * debug.debugEdge / debug.debugCandidate,
                    100.0 * debug.debugInterior / debug.debugCandidate));
            }
            ImGui.separator();
            ImGuiSafe.text(I18n.get("tool.common.classify_ms", debug.debugPreclassMs));
            ImGuiSafe.text(I18n.get("tool.common.match_ms", debug.debugMatchMs));
            ImGuiSafe.text(I18n.get("tool.common.total_ms", debug.debugPreclassMs + debug.debugMatchMs, debug.debugJavaMs));
            ImGuiSafe.text(I18n.get("tool.common.parallel", debug.debugThreadCount, debug.debugCoreCount));
            if (debug.debugEdge > 0) {
                float perEdge = (float) debug.debugMatchMs / debug.debugEdge;
                ImGuiSafe.textDisabled(String.format(I18n.get("tool.common.per_edge_ms"), perEdge));
            }
        }
    }

    @Override
    public UserAction.ActionResult callAction(UserAction action, Object data) {
        switch (action) {
            case LEFT_MOUSE -> { if (gizmoList.leftClick()) return UserAction.ActionResult.USED_STOP; }
            case RIGHT_MOUSE -> {
                var hit = Tool.raycastBlock();
                if (hit != null) {
                    gizmoList.addGizmo(Vec3d.ofCenter(hit.getBlockPos()));
                    var sd = new ShapeData(selectedIndex >= 0 && selectedIndex < shapes.size()
                        ? shapes.get(selectedIndex).shapeMode : 0);
                    shapes.add(sd);
                    selectedIndex = shapes.size() - 1;
                    lastGizmoHash = 0;
                }
                return UserAction.ActionResult.USED_STOP;
            }
            case UNDO -> {
                int before = gizmoList.getGizmos().size();
                gizmoList.undo();
                int after = gizmoList.getGizmos().size();
                if (after < before) {
                    if (shapes.size() > after) {
                        shapes.remove(after);
                        lastGizmoHash = 0;
                    }
                    syncGizmoList();
                    return UserAction.ActionResult.USED_STOP;
                }
            }
            case REDO -> {
                int before = gizmoList.getGizmos().size();
                gizmoList.redo();
                int after = gizmoList.getGizmos().size();
                if (after > before) {
                    if (shapes.size() < after) {
                        shapes.add(new ShapeData(0));
                        lastGizmoHash = 0;
                    }
                    syncGizmoList();
                    return UserAction.ActionResult.USED_STOP;
                }
            }
            case DELETE -> {
                if (selectedIndex >= 0 && selectedIndex < shapes.size()) {
                    int gsize = gizmoList.getGizmos().size();
                    while (gizmoList.getGizmos().size() == gsize) gizmoList.undo();
                    shapes.remove(selectedIndex);
                    lastGizmoHash = 0;
                    syncGizmoList();
                    return UserAction.ActionResult.USED_STOP;
                }
            }
            case ENTER -> {
                var undoOp = new ShapeToolUndoOp(this);
                executeVoxel(undoOp);
                if (!keepOnExecute) {
                    while (!gizmoList.getGizmos().isEmpty()) gizmoList.undo();
                    shapes.clear();
                    selectedIndex = -1;
                    cachedFaces = null; cachedVertices = null; lastGizmoHash = 0;
                }
                return UserAction.ActionResult.USED_STOP;
            }
            default -> { return UserAction.ActionResult.NOT_HANDLED; }
        }
        return UserAction.ActionResult.NOT_HANDLED;
    }

    @Override
    public void reset() {
        shapes.clear();
        selectedIndex = -1;
        cachedFaces = null; cachedVertices = null; lastGizmoHash = 0;
    }

    private static class ShapeToolUndoOp implements AdditionalUndoOperation {
        private final List<Vec3d> gizmoSnap;
        private final List<ShapeData> shapesSnap;
        private final int selectedIdx;

        ShapeToolUndoOp(ShapeTool tool) {
            this.gizmoSnap = new ArrayList<>();
            for (var g : tool.gizmoList.getGizmos()) {
                this.gizmoSnap.add(g.getInterpPosition());
            }
            this.shapesSnap = new ArrayList<>();
            for (var s : tool.shapes) {
                ShapeData copy = new ShapeData(s.shapeMode);
                copy.sphereRadius = s.sphereRadius;
                copy.ringMajorR = s.ringMajorR;
                copy.ringMinorR = s.ringMinorR;
                copy.ringSegs = s.ringSegs;
                copy.ringTubeSegs = s.ringTubeSegs;
                copy.coneTopR = s.coneTopR;
                copy.coneBottomR = s.coneBottomR;
                copy.coneHeight = s.coneHeight;
                copy.coneSegs = s.coneSegs;
                copy.pitch = s.pitch;
                copy.yaw = s.yaw;
                copy.roll = s.roll;
                copy.stretchX = s.stretchX;
                copy.stretchY = s.stretchY;
                copy.stretchZ = s.stretchZ;
                this.shapesSnap.add(copy);
            }
            this.selectedIdx = tool.selectedIndex;
        }

        public void perform() {
            var t = ToolManager.getCurrentTool();
            if (t instanceof ShapeTool st) {
                while (!st.gizmoList.getGizmos().isEmpty()) st.gizmoList.undo();
                for (Vec3d p : gizmoSnap) st.gizmoList.addGizmo(p);
                st.shapes.clear();
                st.shapes.addAll(shapesSnap);
                st.selectedIndex = selectedIdx;
                st.lastGizmoHash = 0;
                st.cachedFaces = null;
                st.cachedVertices = null;
            }
        }
    }
}
