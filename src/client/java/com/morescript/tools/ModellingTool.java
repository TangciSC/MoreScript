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
import com.moulberry.axiom.tools.modelling.GizmoList;

import com.github.quickhull3d.Point3d;
import com.github.quickhull3d.QuickHull3D;

import com.morescript.i18n.I18n;
import com.morescript.tools.shared.BlockPalette;
import com.morescript.tools.shared.VoxelizationHelper;

import com.morescript.tools.shared.ImGuiSafe;
import imgui.moulberry92.ImGui;

import net.minecraft.client.render.VertexFormats;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.Vec3d;

public class ModellingTool implements Tool {

    private final GizmoList gizmoList = new GizmoList();

    private int lastGizmoHash;
    private Point3d[] cachedVertices;
    private int[][] cachedFaces;

    private Point3d[] surfaceTopVerts;
    private int[][] surfaceTopFaces;

    private boolean keepOnExecute;
    private boolean surfaceMode;
    private float thickness = 1.0f;
    private boolean useSlabs = true;
    private boolean useStairs = true;
    private boolean useTrapdoors = true;
    private boolean usePistons = true;
    private boolean useWalls = true;
    private boolean usePanes = true;

    private final VoxelizationHelper.Result debug = new VoxelizationHelper.Result();
    private final BlockPalette palette = new BlockPalette();

    @Override public String name() { return I18n.get("tool.modelling.name"); }
    @Override public char iconChar() { return 0; }
    @Override public String keybindId() { return null; }
    @Override public int defaultKeybind() { return 0; }
    @Override public EnumSet<AxiomPermission> requiredPermissions() { return EnumSet.of(AxiomPermission.TOOL); }
    @Override public void writeSettings(NbtCompound tag) { palette.writeNbt(tag); }
    @Override public void loadSettings(NbtCompound tag) { palette.readNbt(tag); }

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

        Set<Long> edges = new HashSet<>();
        for (int[] face : cachedFaces) {
            for (int vi : face) {
                for (int vj : face) {
                    if (vi == vj) continue;
                    long key = vi < vj ? ((long) vi << 32) | (vj & 0xFFFFFFFFL) : ((long) vj << 32) | (vi & 0xFFFFFFFFL);
                    edges.add(key);
                }
            }
        }

        var ps = ctx.poseStack();
        var vcp = VertexConsumerProvider.shared();
        var buf = vcp.begin(net.minecraft.client.render.VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.LINES);
        ps.push();
        ps.translate(-ctx.position().x, -ctx.position().y, -ctx.position().z);
        var entry = ps.peek();

        for (long edge : edges) {
            int a = (int) (edge >>> 32);
            int b = (int) (edge & 0xFFFFFFFFL);
            Point3d p1 = cachedVertices[a];
            Point3d p2 = cachedVertices[b];
            Shapes.line(buf, entry, new Vec3d(p1.x, p1.y, p1.z), new Vec3d(p2.x, p2.y, p2.z));
        }

        ps.pop();
        var mesh = vcp.build();
        AxiomRenderer.setLineWidthLegacy(2.0f);
        AxiomRenderer.setShaderColour(0, 1, 0, 1);
        AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_WITHOUT_WRITE_DEPTH, null, mesh, false);
        AxiomRenderer.setShaderColour(0, 1, 0, 0.35f);
        AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_IGNORE_DEPTH, null, mesh, true);
        AxiomRenderer.setLineWidthLegacy(1.0f);
        AxiomRenderer.setShaderColour(1, 1, 1, 1);
    }

    private void computeMesh() {
        int hash = gizmoHash();
        if (hash == lastGizmoHash && cachedFaces != null) return;
        lastGizmoHash = hash;

        var gizmos = gizmoList.getGizmos();
        if (gizmos.size() < 3) { cachedFaces = null; cachedVertices = null; surfaceTopVerts = null; return; }

        if (surfaceMode) {
            computeSurface(gizmos);
        } else {
            computeConvex(gizmos);
        }
    }

    @SuppressWarnings("unchecked")
    private void computeConvex(List gizmos) {
        Point3d[] points = new Point3d[gizmos.size()];
        for (int i = 0; i < gizmos.size(); i++) {
            var g = (com.moulberry.axiom.gizmo.Gizmo) gizmos.get(i);
            var v = g.getInterpPosition();
            points[i] = new Point3d(v.x, v.y, v.z);
        }
        try {
            var hull = new QuickHull3D(points);
            hull.triangulate();
            cachedVertices = hull.getVertices();
            cachedFaces = hull.getFaces();
        } catch (Exception e) {
            cachedFaces = null; cachedVertices = null;
        }
    }

    @SuppressWarnings("unchecked")
    private void computeSurface(List gizmos) {
        int n = gizmos.size();
        Vec3d[] pts = new Vec3d[n];
        for (int i = 0; i < n; i++) {
            var g = (com.moulberry.axiom.gizmo.Gizmo) gizmos.get(i);
            pts[i] = g.getInterpPosition();
        }

        double _cx = 0, _cz = 0;
        for (var p : pts) { _cx += p.x; _cz += p.z; }
        final double cx = _cx / n, cz = _cz / n;

        Integer[] idx = new Integer[n];
        for (int i = 0; i < n; i++) idx[i] = i;
        Arrays.sort(idx, Comparator.comparingDouble(i -> Math.atan2(pts[i].z - cz, pts[i].x - cx)));

        Vec3d[] sorted = new Vec3d[n];
        for (int i = 0; i < n; i++) sorted[i] = pts[idx[i]];

        var tf = triangulatePolygon(sorted);
        int[][] topFaces = tf.toArray(new int[0][]);

        int vCount = n * 2;
        Point3d[] allVerts = new Point3d[vCount];
        for (int i = 0; i < n; i++) {
            allVerts[i] = new Point3d(sorted[i].x, sorted[i].y, sorted[i].z);
            allVerts[i + n] = new Point3d(sorted[i].x, sorted[i].y - thickness, sorted[i].z);
        }

        List<int[]> allFaces = new ArrayList<>();
        for (int[] f : topFaces) allFaces.add(new int[]{f[0], f[1], f[2]});
        for (int[] f : topFaces) allFaces.add(new int[]{f[2] + n, f[1] + n, f[0] + n});
        for (int i = 0; i < n; i++) {
            int ni = (i + 1) % n;
            allFaces.add(new int[]{ni, i, i + n});
            allFaces.add(new int[]{ni, i + n, ni + n});
        }

        cachedVertices = allVerts;
        cachedFaces = allFaces.toArray(new int[0][]);

        surfaceTopVerts = new Point3d[n];
        for (int i = 0; i < n; i++) surfaceTopVerts[i] = new Point3d(sorted[i].x, sorted[i].y, sorted[i].z);
        surfaceTopFaces = topFaces;
    }

    private static List<int[]> triangulatePolygon(Vec3d[] pts) {
        int n = pts.length;
        boolean[] active = new boolean[n];
        int[] prev = new int[n], next = new int[n];
        for (int i = 0; i < n; i++) { active[i] = true; prev[i] = (i - 1 + n) % n; next[i] = (i + 1) % n; }

        List<int[]> result = new ArrayList<>();
        int remaining = n, safety = n * 3;
        while (remaining > 2 && safety-- > 0) {
            boolean found = false;
            for (int i = 0; i < n; i++) {
                if (!active[i]) continue;
                int p = prev[i], nt = next[i];
                double ax = pts[p].x, az = pts[p].z;
                double bx = pts[i].x, bz = pts[i].z;
                double cx = pts[nt].x, cz = pts[nt].z;
                if ((bx - ax) * (cz - bz) - (bz - az) * (cx - bx) < 0) continue;
                boolean isEar = true;
                for (int j = 0; j < n && isEar; j++) {
                    if (!active[j] || j == p || j == i || j == nt) continue;
                    if (pointInTriangle(pts[j].x, pts[j].z, ax, az, bx, bz, cx, cz)) isEar = false;
                }
                if (isEar) {
                    result.add(new int[]{p, i, nt});
                    active[i] = false;
                    next[p] = nt; prev[nt] = p;
                    remaining--; found = true; break;
                }
            }
            if (!found) break;
        }
        return result;
    }

    private static boolean pointInTriangle(double px, double pz, double ax, double az, double bx, double bz, double cx, double cz) {
        double v0x = cx - ax, v0z = cz - az;
        double v1x = bx - ax, v1z = bz - az;
        double v2x = px - ax, v2z = pz - az;
        double d00 = v0x * v0x + v0z * v0z, d01 = v0x * v1x + v0z * v1z, d11 = v1x * v1x + v1z * v1z;
        double d20 = v2x * v0x + v2z * v0z, d21 = v2x * v1x + v2z * v1z;
        double denom = d00 * d11 - d01 * d01;
        if (denom == 0) return false;
        double v = (d11 * d20 - d01 * d21) / denom, w = (d00 * d21 - d01 * d20) / denom;
        return v >= -1e-10 && w >= -1e-10 && v + w <= 1 + 1e-10;
    }

    private int gizmoHash() {
        int h = 0;
        for (var g : gizmoList.getGizmos()) {
            var v = g.getInterpPosition();
            h = 31 * h + Float.floatToIntBits((float) v.x);
            h = 31 * h + Float.floatToIntBits((float) v.y);
            h = 31 * h + Float.floatToIntBits((float) v.z);
        }
        return h;
    }

    private void executeVoxel() {
        computeMesh();
        if (cachedFaces == null || cachedVertices == null) return;

        if (surfaceMode && surfaceTopVerts != null) {
            double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
            for (Point3d p : cachedVertices) {
                if (p.x < minX) minX = p.x; if (p.x > maxX) maxX = p.x;
                if (p.y < minY) minY = p.y; if (p.y > maxY) maxY = p.y;
                if (p.z < minZ) minZ = p.z; if (p.z > maxZ) maxZ = p.z;
            }
            VoxelizationHelper.executeVoxelSurface(
                surfaceTopVerts, surfaceTopFaces, thickness,
                minX, minY, minZ, maxX, maxY, maxZ,
                useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
                "ModellingTool", debug, palette
            );
        } else {
            VoxelizationHelper.executeVoxel(
                cachedVertices, cachedFaces,
                !surfaceMode, useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
                "ModellingTool", debug, palette
            );
        }
    }

    @Override
    public void displayImguiOptions() {
        int n = gizmoList.getGizmos().size();
        ImGui.separator();
        ImGuiSafe.text(I18n.get("tool.modelling.control_points", n));
        if (n == 0) ImGuiSafe.textDisabled(I18n.get("tool.modelling.hint_empty"));
        if (n >= 3) ImGuiSafe.textDisabled(I18n.get("tool.modelling.live_preview"));
        else if (n > 0) ImGuiSafe.textDisabled(I18n.get("tool.modelling.need_points"));
        if (n > 0) {
            if (ImGui.button(I18n.get("tool.common.clear_points"))) {
                while (!gizmoList.getGizmos().isEmpty()) gizmoList.undo();
                cachedFaces = null; cachedVertices = null;
            }
        }
        ImGui.separator();
        String modeLabel = surfaceMode ? I18n.get("tool.modelling.mode_surface") : I18n.get("tool.modelling.mode_convex");
        if (ImGui.beginCombo("##mode", modeLabel)) {
            if (ImGui.selectable(I18n.get("tool.modelling.mode_convex"), !surfaceMode)) surfaceMode = false;
            if (ImGui.selectable(I18n.get("tool.modelling.mode_surface"), surfaceMode)) surfaceMode = true;
            ImGui.endCombo();
        }
        if (surfaceMode) {
            float[] th = {thickness};
            ImGui.sliderFloat(I18n.get("tool.modelling.thickness"), th, 0.1f, 5.0f);
            if (th[0] != thickness) { thickness = th[0]; lastGizmoHash = 0; }
        }
        ImGui.separator();
        ImGuiSafe.textDisabled(I18n.get("tool.common.variant_select"));
        boolean us2 = useSlabs;
        if (ImGui.checkbox(I18n.get("tool.common.use_slabs"), us2)) useSlabs = !us2;
        boolean us1 = useStairs;
        if (ImGui.checkbox(I18n.get("tool.common.use_stairs"), us1)) useStairs = !us1;
        boolean ut = useTrapdoors;
        if (ImGui.checkbox(I18n.get("tool.common.use_trapdoors"), ut)) useTrapdoors = !ut;
        boolean up = usePistons;
        if (ImGui.checkbox(I18n.get("tool.common.use_pistons"), up)) usePistons = !up;
        boolean uw = useWalls;
        if (ImGui.checkbox(I18n.get("tool.common.use_walls"), uw)) useWalls = !uw;
        boolean up2 = usePanes;
        if (ImGui.checkbox(I18n.get("tool.common.use_panes"), up2)) usePanes = !up2;
        ImGui.separator();
        if (ImGui.collapsingHeader(I18n.get("tool.palette.header"))) {
            ImGuiSafe.textDisabled(I18n.get("tool.palette.hint"));
            palette.renderImGui("modelling");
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
                if (hit != null) { gizmoList.addGizmo(Vec3d.ofCenter(hit.getBlockPos())); lastGizmoHash = 0; }
                return UserAction.ActionResult.USED_STOP;
            }
            case UNDO -> { gizmoList.undo(); lastGizmoHash = 0; }
            case REDO -> { gizmoList.redo(); lastGizmoHash = 0; }
            case DELETE -> { gizmoList.delete(); lastGizmoHash = 0; }
            case ENTER -> {
                executeVoxel();
                if (!keepOnExecute) {
                    while (!gizmoList.getGizmos().isEmpty()) gizmoList.undo();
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
        cachedFaces = null; cachedVertices = null; lastGizmoHash = 0;
        surfaceTopVerts = null; surfaceTopFaces = null;
    }
}
