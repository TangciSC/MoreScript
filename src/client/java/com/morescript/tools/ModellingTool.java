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
    private static final com.mojang.blaze3d.vertex.VertexFormat LINES_FORMAT = com.mojang.blaze3d.vertex.VertexFormat.builder().add("Position", com.mojang.blaze3d.vertex.VertexFormatElement.POSITION).add("Color", com.mojang.blaze3d.vertex.VertexFormatElement.COLOR).add("Normal", com.mojang.blaze3d.vertex.VertexFormatElement.NORMAL).add("LineWidth", com.mojang.blaze3d.vertex.VertexFormatElement.LINE_WIDTH).build();

    enum Mode { FLAT, CATMULL_ROM, BEZIER, CONVEX, SURFACE, TRI_STRIP, TRI_FAN }

    private final GizmoList gizmoList = new GizmoList();
    private final char iconChar;

    public ModellingTool(char iconChar) {
        this.iconChar = iconChar;
    }

    private int lastGizmoHash;
    private Point3d[] cachedVertices;
    private int[][] cachedFaces;

    private Point3d[] surfaceTopVerts;
    private int[][] surfaceTopFaces;

    private boolean keepOnExecute;
    private Mode mode = Mode.CONVEX;
    private float thickness = 1.0f;
    private boolean thickenAlongNormal = true;
    private int bezierSubdivLevel = 3;
    private int flatSubdivLevel = 4;
    private int catmullRomSubdivLevel = 3;
    private boolean useSlabs = true;
    private boolean useStairs = true;
    private boolean useTrapdoors = true;
    private boolean usePistons = true;
    private boolean useWalls = true;
    private boolean usePanes = true;
    private boolean useDaylightDetectors = true;

    private final VoxelizationHelper.Result debug = new VoxelizationHelper.Result();
    private final BlockPalette palette = new BlockPalette();

    private List<GizmoList> gridColumns = new ArrayList<>();
    private int activeColumnIdx = -1;

    @Override public String name() { return I18n.get("tool.modelling.name"); }
    @Override public char iconChar() { return this.iconChar; }
    @Override public String keybindId() { return null; }
    @Override public int defaultKeybind() { return 0; }
    @Override public EnumSet<AxiomPermission> requiredPermissions() { return EnumSet.of(AxiomPermission.TOOL); }
    @Override public void writeSettings(NbtCompound tag) { palette.writeNbt(tag); }
    @Override public void loadSettings(NbtCompound tag) { palette.readNbt(tag); }

    @Override
    public void render(AxiomWorldRenderContext ctx) {
        if (mode == Mode.BEZIER || mode == Mode.FLAT || mode == Mode.CATMULL_ROM) {
            for (var col : gridColumns) {
                col.updateGizmos(ctx);
                col.renderGizmos(ctx);
            }
        } else {
            gizmoList.updateGizmos(ctx);
            gizmoList.renderGizmos(ctx);
        }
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
        var buf = vcp.begin(com.mojang.blaze3d.vertex.VertexFormat.DrawMode.LINES, LINES_FORMAT);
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
        int hash = bezierHash();
        if (hash == lastGizmoHash && cachedFaces != null) return;
        lastGizmoHash = hash;

        if (mode == Mode.TRI_STRIP) { computeStrip(); return; }
        if (mode == Mode.TRI_FAN)   { computeFan(); return; }

        if (mode == Mode.BEZIER || mode == Mode.FLAT || mode == Mode.CATMULL_ROM) {
            if (mode == Mode.BEZIER) computeBezier();
            else if (mode == Mode.FLAT) computeFlat();
            else computeCatmullRom();
            return;
        }

        var gizmos = gizmoList.getGizmos();
        if (gizmos.size() < 3) { cachedFaces = null; cachedVertices = null; surfaceTopVerts = null; return; }

        if (mode == Mode.SURFACE) {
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

        List<Point3d> tvList = new ArrayList<>(n);
        for (int i = 0; i < n; i++) tvList.add(new Point3d(sorted[i].x, sorted[i].y, sorted[i].z));
        List<int[]> tfl = Arrays.asList(topFaces);
        Vec3d[] nml = null;
        if (thickenAlongNormal) nml = computeVertexNormals(tvList, tfl);

        for (int i = 0; i < n; i++) {
            allVerts[i] = new Point3d(sorted[i].x, sorted[i].y, sorted[i].z);
            if (nml != null) {
                Vec3d nm = nml[i];
                allVerts[i + n] = new Point3d(
                    sorted[i].x - nm.x * thickness,
                    sorted[i].y - nm.y * thickness,
                    sorted[i].z - nm.z * thickness);
            } else {
                allVerts[i + n] = new Point3d(sorted[i].x, sorted[i].y - thickness, sorted[i].z);
            }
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

    private int bezierHash() {
        int h = 0;
        if (mode == Mode.BEZIER || mode == Mode.FLAT || mode == Mode.CATMULL_ROM) {
            for (var col : gridColumns) {
                for (var g : col.getGizmos()) {
                    var v = g.getInterpPosition();
                    h = 31 * h + Float.floatToIntBits((float) v.x);
                    h = 31 * h + Float.floatToIntBits((float) v.y);
                    h = 31 * h + Float.floatToIntBits((float) v.z);
                }
            }
        } else {
            for (var g : gizmoList.getGizmos()) {
                var v = g.getInterpPosition();
                h = 31 * h + Float.floatToIntBits((float) v.x);
                h = 31 * h + Float.floatToIntBits((float) v.y);
                h = 31 * h + Float.floatToIntBits((float) v.z);
            }
        }
        h = 31 * h + mode.ordinal();
        h = 31 * h + Float.floatToIntBits(thickness);
        h = 31 * h + bezierSubdivLevel;
        h = 31 * h + flatSubdivLevel;
        h = 31 * h + catmullRomSubdivLevel;
        return h;
    }

    private void executeVoxel() {
        executeVoxel(null);
    }

    private void executeVoxel(AdditionalUndoOperation undoOp) {
        computeMesh();
        if (cachedFaces == null || cachedVertices == null) return;

        boolean convex = (mode == Mode.CONVEX);
        VoxelizationHelper.BlockResolver resolver = (x, y, z, ty, fill) -> palette.resolve(ty);
        VoxelizationHelper.executeVoxel(
            cachedVertices, cachedFaces,
            convex, useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            "ModellingTool", debug, resolver, undoOp
        );
    }

    @Override
    public void displayImguiOptions() {
        String modeLabel = switch (mode) {
            case FLAT -> I18n.get("tool.modelling.mode_flat");
            case CATMULL_ROM -> I18n.get("tool.modelling.mode_catmull_rom");
            case BEZIER -> I18n.get("tool.modelling.mode_bezier");
            case CONVEX -> I18n.get("tool.modelling.mode_convex");
            case SURFACE -> I18n.get("tool.modelling.mode_surface");
            case TRI_STRIP -> I18n.get("tool.modelling.mode_tri_strip");
            case TRI_FAN -> I18n.get("tool.modelling.mode_tri_fan");
        };
        if (ImGui.beginCombo("##mode", modeLabel)) {
            if (ImGui.selectable(I18n.get("tool.modelling.mode_flat"), mode == Mode.FLAT)) {
                mode = Mode.FLAT; lastGizmoHash = 0;
            }
            if (ImGui.selectable(I18n.get("tool.modelling.mode_catmull_rom"), mode == Mode.CATMULL_ROM)) {
                mode = Mode.CATMULL_ROM; lastGizmoHash = 0;
            }
            if (ImGui.selectable(I18n.get("tool.modelling.mode_bezier"), mode == Mode.BEZIER)) {
                mode = Mode.BEZIER; lastGizmoHash = 0;
            }
            if (ImGui.selectable(I18n.get("tool.modelling.mode_convex"), mode == Mode.CONVEX)) {
                mode = Mode.CONVEX; lastGizmoHash = 0;
            }
            if (ImGui.selectable(I18n.get("tool.modelling.mode_surface"), mode == Mode.SURFACE)) {
                mode = Mode.SURFACE; lastGizmoHash = 0;
            }
            if (ImGui.selectable(I18n.get("tool.modelling.mode_tri_strip"), mode == Mode.TRI_STRIP)) {
                mode = Mode.TRI_STRIP; lastGizmoHash = 0;
            }
            if (ImGui.selectable(I18n.get("tool.modelling.mode_tri_fan"), mode == Mode.TRI_FAN)) {
                mode = Mode.TRI_FAN; lastGizmoHash = 0;
            }
            ImGui.endCombo();
        }

        ImGui.separator();

        if (mode == Mode.BEZIER || mode == Mode.FLAT || mode == Mode.CATMULL_ROM) {
            int total = 0;
            for (var col : gridColumns) total += col.getGizmos().size();
            if (total > 0) {
                if (ImGui.button(I18n.get("tool.common.clear_points"))) {
                    for (var col : gridColumns) while (!col.getGizmos().isEmpty()) col.undo();
                    gridColumns.clear();
                    activeColumnIdx = -1;
                    cachedFaces = null; cachedVertices = null;
                }
                ImGui.sameLine();
            }
            ImGuiSafe.text(I18n.get("tool.modelling.control_points", total));
            if (total == 0) ImGuiSafe.textDisabled(I18n.get("tool.modelling.hint_empty"));
            ImGui.separator();

            if (ImGui.button(I18n.get("tool.modelling.add_row"))) {
                gridColumns.add(new GizmoList());
                activeColumnIdx = gridColumns.size() - 1;
                lastGizmoHash = 0;
            }

            if (!gridColumns.isEmpty()) {
                ImGui.sameLine();
                ImGuiSafe.text(" ");
                ImGui.sameLine();
                ImGui.setNextItemWidth(ImGui.calcTextSize(I18n.get("tool.modelling.active_column") + " 99999").x + 30);
                if (ImGui.beginCombo("##activeCol",
                        I18n.get("tool.modelling.active_column") + " " + (activeColumnIdx + 1))) {
                    for (int i = 0; i < gridColumns.size(); i++) {
                        int sz = gridColumns.get(i).getGizmos().size();
                        if (ImGui.selectable(I18n.get("tool.modelling.active_column") + " " + (i + 1)
                                + " (" + sz + ")", i == activeColumnIdx)) {
                            activeColumnIdx = i;
                        }
                    }
                    ImGui.endCombo();
                }

                ImGui.sameLine();
                if (ImGui.button(I18n.get("tool.modelling.delete_column"))) {
                    if (activeColumnIdx >= 0 && activeColumnIdx < gridColumns.size()) {
                        gridColumns.remove(activeColumnIdx);
                        if (activeColumnIdx >= gridColumns.size()) activeColumnIdx = gridColumns.size() - 1;
                        lastGizmoHash = 0;
                    }
                }
            }

            if (activeColumnIdx >= 0 && activeColumnIdx < gridColumns.size()) {
                ImGui.sameLine();
                ImGuiSafe.textDisabled("(" + gridColumns.get(activeColumnIdx).getGizmos().size() + " pts)");
            }
        } else {
            int n = gizmoList.getGizmos().size();
            if (n > 0) {
                if (ImGui.button(I18n.get("tool.common.clear_points"))) {
                    while (!gizmoList.getGizmos().isEmpty()) gizmoList.undo();
                    cachedFaces = null; cachedVertices = null;
                }
                ImGui.sameLine();
            }
            ImGuiSafe.text(I18n.get("tool.modelling.control_points", n));
            if (n == 0) ImGuiSafe.textDisabled(I18n.get("tool.modelling.hint_empty"));
            if (n >= 3) ImGuiSafe.textDisabled(I18n.get("tool.modelling.live_preview"));
            else if (n > 0) ImGuiSafe.textDisabled(I18n.get("tool.modelling.need_points"));
        }

        if (mode == Mode.SURFACE || mode == Mode.TRI_STRIP || mode == Mode.TRI_FAN || mode == Mode.FLAT || mode == Mode.CATMULL_ROM || mode == Mode.BEZIER) {
            float[] th = {thickness};
            ImGui.sliderFloat(I18n.get("tool.modelling.thickness"), th, 0.1f, 5.0f);
            if (th[0] != thickness) { thickness = th[0]; lastGizmoHash = 0; }
            if (ImGui.radioButton(I18n.get("tool.modelling.thickness_normal"), thickenAlongNormal)) {
                thickenAlongNormal = true; lastGizmoHash = 0;
            }
            ImGui.sameLine();
            if (ImGui.radioButton(I18n.get("tool.modelling.thickness_y"), !thickenAlongNormal)) {
                thickenAlongNormal = false; lastGizmoHash = 0;
            }
        }
        if (mode == Mode.BEZIER) {
            int[] subdiv = {bezierSubdivLevel};
            ImGui.sliderInt(I18n.get("tool.modelling.subdiv"), subdiv, 1, 5);
            if (subdiv[0] != bezierSubdivLevel) { bezierSubdivLevel = subdiv[0]; lastGizmoHash = 0; }
        }
        if (mode == Mode.FLAT) {
            int[] subdiv = {flatSubdivLevel};
            ImGui.sliderInt(I18n.get("tool.modelling.subdiv"), subdiv, 1, 5);
            if (subdiv[0] != flatSubdivLevel) { flatSubdivLevel = subdiv[0]; lastGizmoHash = 0; }
        }
        if (mode == Mode.CATMULL_ROM) {
            int[] subdiv = {catmullRomSubdivLevel};
            ImGui.sliderInt(I18n.get("tool.modelling.subdiv"), subdiv, 1, 5);
            if (subdiv[0] != catmullRomSubdivLevel) { catmullRomSubdivLevel = subdiv[0]; lastGizmoHash = 0; }
        }

        ImGui.separator();
        boolean v = keepOnExecute;
        if (ImGui.checkbox(I18n.get("tool.common.keep_execute"), v)) keepOnExecute = !v;
        if (ImGui.isItemHovered()) ImGuiSafe.setTooltip(I18n.get("tool.common.keep_tooltip"));
        ImGui.separator();
        if (ImGui.collapsingHeader(I18n.get("tool.common.variant_select"))) {
            boolean[] toggles = {useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes, useDaylightDetectors};
            palette.renderImGui("modelling", toggles);
            useSlabs = toggles[0];
            useStairs = toggles[1];
            useTrapdoors = toggles[2];
            usePistons = toggles[3];
            useWalls = toggles[4];
            usePanes = toggles[5];
            useDaylightDetectors = toggles[6];
        }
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
        if (mode == Mode.BEZIER || mode == Mode.FLAT || mode == Mode.CATMULL_ROM) {
            return callActionBezier(action, data);
        }
        return callActionDefault(action, data);
    }

    private UserAction.ActionResult callActionDefault(UserAction action, Object data) {
        switch (action) {
            case LEFT_MOUSE -> { if (gizmoList.leftClick()) return UserAction.ActionResult.USED_STOP; }
            case RIGHT_MOUSE -> {
                var hit = Tool.raycastBlock();
                if (hit != null) { gizmoList.addGizmo(Vec3d.ofCenter(hit.getBlockPos())); lastGizmoHash = 0; }
                return UserAction.ActionResult.USED_STOP;
            }
            case UNDO -> {
                if (!gizmoList.getGizmos().isEmpty()) {
                    gizmoList.undo(); lastGizmoHash = 0;
                    return UserAction.ActionResult.USED_STOP;
                }
            }
            case REDO -> {
                if (gizmoList.redo()) { lastGizmoHash = 0;
                    return UserAction.ActionResult.USED_STOP;
                }
            }
            case DELETE -> {
                if (!gizmoList.getGizmos().isEmpty()) {
                    gizmoList.delete(); lastGizmoHash = 0;
                    return UserAction.ActionResult.USED_STOP;
                }
            }
            case ENTER -> {
                var undoOp = new ModellingUndoOp(this);
                executeVoxel(undoOp);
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

    private UserAction.ActionResult callActionBezier(UserAction action, Object data) {
        switch (action) {
            case LEFT_MOUSE -> {
                int hitCol = -1;
                for (int ci = 0; ci < gridColumns.size(); ci++) {
                    if (gridColumns.get(ci).leftClick()) hitCol = ci;
                }
                if (hitCol >= 0) {
                    activeColumnIdx = hitCol;
                    lastGizmoHash = 0;
                    return UserAction.ActionResult.USED_STOP;
                }
            }
            case RIGHT_MOUSE -> {
                for (var col : gridColumns) col.leftClick();
                if (activeColumnIdx < 0 || activeColumnIdx >= gridColumns.size()) {
                    if (gridColumns.isEmpty()) {
                        gridColumns.add(new GizmoList());
                        activeColumnIdx = 0;
                    } else {
                        activeColumnIdx = gridColumns.size() - 1;
                    }
                }
                var hit = Tool.raycastBlock();
                if (hit != null) {
                    gridColumns.get(activeColumnIdx).addGizmo(Vec3d.ofCenter(hit.getBlockPos()));
                    lastGizmoHash = 0;
                }
                return UserAction.ActionResult.USED_STOP;
            }
            case UNDO -> {
                if (activeColumnIdx >= 0 && activeColumnIdx < gridColumns.size()
                    && !gridColumns.get(activeColumnIdx).getGizmos().isEmpty()) {
                    gridColumns.get(activeColumnIdx).undo();
                    lastGizmoHash = 0;
                    return UserAction.ActionResult.USED_STOP;
                }
            }
            case DELETE -> {
                if (activeColumnIdx >= 0 && activeColumnIdx < gridColumns.size()
                    && !gridColumns.get(activeColumnIdx).getGizmos().isEmpty()) {
                    int before = gridColumns.get(activeColumnIdx).getGizmos().size();
                    gridColumns.get(activeColumnIdx).delete();
                    if (gridColumns.get(activeColumnIdx).getGizmos().size() == before - 1) {
                        lastGizmoHash = 0;
                        return UserAction.ActionResult.USED_STOP;
                    } else {
                        gridColumns.get(activeColumnIdx).undo();
                    }
                }
            }
            case ENTER -> {
                int total = 0;
                for (var col : gridColumns) total += col.getGizmos().size();
                if (total >= 2 && gridColumns.size() >= 2) {
                    var undoOp = new ModellingUndoOp(this);
                    executeVoxel(undoOp);
                    if (!keepOnExecute) {
                        for (var col : gridColumns) while (!col.getGizmos().isEmpty()) col.undo();
                        gridColumns.clear();
                        activeColumnIdx = -1;
                        cachedFaces = null;
                        cachedVertices = null;
                        lastGizmoHash = 0;
                    }
                }
                return UserAction.ActionResult.USED_STOP;
            }
            default -> { return UserAction.ActionResult.NOT_HANDLED; }
        }
        return UserAction.ActionResult.NOT_HANDLED;
    }

    private void deleteColumn(int idx) {
        gridColumns.remove(idx);
        if (activeColumnIdx >= gridColumns.size()) activeColumnIdx = gridColumns.size() - 1;
    }

    private static double C(int n, int k) {
        if (k < 0 || k > n) return 0;
        if (k == 0 || k == n) return 1;
        k = Math.min(k, n - k);
        double r = 1;
        for (int i = 1; i <= k; i++) {
            r = r * (n - k + i) / i;
        }
        return r;
    }

    private static Vec3d evalBezierCurve(List<Vec3d> cps, double t) {
        int n = cps.size() - 1;
        Vec3d result = new Vec3d(0, 0, 0);
        for (int i = 0; i <= n; i++) {
            double b = C(n, i) * Math.pow(t, i) * Math.pow(1 - t, n - i);
            Vec3d p = cps.get(i);
            result = result.add(p.x * b, p.y * b, p.z * b);
        }
        return result;
    }

    private Vec3d evalBezierSurface(List<List<Vec3d>> ctrl, double u, double v) {
        int cols = ctrl.size();
        int rows = ctrl.get(0).size();
        List<Vec3d> intermediate = new ArrayList<>();
        for (int ci = 0; ci < cols; ci++) {
            Vec3d pt = evalBezierCurve(ctrl.get(ci), v);
            intermediate.add(pt);
        }
        return evalBezierCurve(intermediate, u);
    }

    private static double maxCurvature(List<List<Vec3d>> ctrl) {
        double maxDist = 0;
        int cols = ctrl.size();
        int rows = ctrl.get(0).size();
        Vec3d mid = evalBezierSurfaceStatic(ctrl, 0.5, 0.5);
        Vec3d cornerAvg = evalBezierSurfaceStatic(ctrl, 0.0, 0.0)
            .add(evalBezierSurfaceStatic(ctrl, 1.0, 0.0))
            .add(evalBezierSurfaceStatic(ctrl, 0.0, 1.0))
            .add(evalBezierSurfaceStatic(ctrl, 1.0, 1.0))
            .multiply(0.25);
        double dx = mid.x - cornerAvg.x;
        double dy = mid.y - cornerAvg.y;
        double dz = mid.z - cornerAvg.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static Vec3d evalBezierSurfaceStatic(List<List<Vec3d>> ctrl, double u, double v) {
        int cols = ctrl.size();
        int rows = ctrl.get(0).size();
        List<Vec3d> intermediate = new ArrayList<>();
        for (int ci = 0; ci < cols; ci++) {
            Vec3d pt = evalBezierCurveStatic(ctrl.get(ci), v);
            intermediate.add(pt);
        }
        return evalBezierCurveStatic(intermediate, u);
    }

    private static Vec3d evalBezierCurveStatic(List<Vec3d> cps, double t) {
        int n = cps.size() - 1;
        Vec3d result = new Vec3d(0, 0, 0);
        for (int i = 0; i <= n; i++) {
            double b = C(n, i) * Math.pow(t, i) * Math.pow(1 - t, n - i);
            Vec3d p = cps.get(i);
            result = result.add(p.x * b, p.y * b, p.z * b);
        }
        return result;
    }

    private static class SubdivResult {
        List<List<Vec3d>> p00, p10, p01, p11;
    }
    private static SubdivResult subdivideSurface(List<List<Vec3d>> ctrl) {
        int cols = ctrl.size();
        int rows = ctrl.get(0).size();

        List<List<Vec3d>> left = new ArrayList<>();
        List<List<Vec3d>> right = new ArrayList<>();
        for (int ci = 0; ci < cols; ci++) {
            left.add(new ArrayList<>(rows));
            right.add(new ArrayList<>(rows));
        }

        for (int ri = 0; ri < rows; ri++) {
            List<Vec3d> colCurve = new ArrayList<>(cols);
            for (int ci = 0; ci < cols; ci++) colCurve.add(ctrl.get(ci).get(ri));
            List<Vec3d> l = new ArrayList<>();
            List<Vec3d> r = new ArrayList<>();
            deCasteljauSplit(colCurve, 0.5, l, r);
            for (int ci = 0; ci < cols; ci++) {
                left.get(ci).add(l.get(ci));
                right.get(ci).add(r.get(ci));
            }
        }

        List<List<Vec3d>> p00 = new ArrayList<>();
        List<List<Vec3d>> p01 = new ArrayList<>();
        List<List<Vec3d>> p10 = new ArrayList<>();
        List<List<Vec3d>> p11 = new ArrayList<>();
        for (int ci = 0; ci < cols; ci++) {
            List<Vec3d> bL = new ArrayList<>(), tL = new ArrayList<>();
            deCasteljauSplit(left.get(ci), 0.5, bL, tL);
            p00.add(bL);
            p01.add(tL);
            List<Vec3d> bR = new ArrayList<>(), tR = new ArrayList<>();
            deCasteljauSplit(right.get(ci), 0.5, bR, tR);
            p10.add(bR);
            p11.add(tR);
        }

        SubdivResult result = new SubdivResult();
        result.p00 = p00;
        result.p10 = p10;
        result.p01 = p01;
        result.p11 = p11;
        return result;
    }

    private static void deCasteljauSplit(List<Vec3d> pts, double t, List<Vec3d> left, List<Vec3d> right) {
        int n = pts.size();
        Vec3d[][] d = new Vec3d[n][n];
        for (int i = 0; i < n; i++) d[0][i] = pts.get(i);
        for (int k = 1; k < n; k++) {
            for (int i = 0; i < n - k; i++) {
                d[k][i] = d[k - 1][i].multiply(1 - t).add(d[k - 1][i + 1].multiply(t));
            }
        }
        for (int i = 0; i < n; i++) left.add(d[i][0]);
        for (int i = 0; i < n; i++) right.add(d[n - 1 - i][i]);
    }

    private static Vec3d[] computeVertexNormals(List<Point3d> verts, List<int[]> faces) {
        Vec3d[] result = new Vec3d[verts.size()];
        for (int i = 0; i < result.length; i++) result[i] = new Vec3d(0, 0, 0);
        for (int[] f : faces) {
            Point3d v0 = verts.get(f[0]), v1 = verts.get(f[1]), v2 = verts.get(f[2]);
            Vec3d e1 = new Vec3d(v1.x - v0.x, v1.y - v0.y, v1.z - v0.z);
            Vec3d e2 = new Vec3d(v2.x - v0.x, v2.y - v0.y, v2.z - v0.z);
            Vec3d fn = e1.crossProduct(e2).normalize();
            result[f[0]] = result[f[0]].add(fn);
            result[f[1]] = result[f[1]].add(fn);
            result[f[2]] = result[f[2]].add(fn);
        }
        for (int i = 0; i < result.length; i++) {
            double len = result[i].length();
            if (len > 1e-10) result[i] = result[i].multiply(1.0 / len);
        }
        return result;
    }

    private void adaptiveTessellate(List<List<Vec3d>> ctrl, int depth,
                                     List<Point3d> vertices, List<int[]> faces,
                                     int maxDepth, double tolerance) {
        if (depth >= maxDepth || maxCurvature(ctrl) < tolerance) {
            int base = vertices.size();
            int cols = ctrl.size();
            int rows = ctrl.get(0).size();

            for (int ci = 0; ci < cols; ci++) {
                double u = (double) ci / (cols - 1);
                for (int ri = 0; ri < rows; ri++) {
                    double v = (double) ri / (rows - 1);
                    Vec3d pt = evalBezierSurface(ctrl, u, v);
                    vertices.add(new Point3d(pt.x, pt.y, pt.z));
                }
            }
            for (int ci = 0; ci < cols - 1; ci++) {
                for (int ri = 0; ri < rows - 1; ri++) {
                    int a = base + ci * rows + ri;
                    int b = base + (ci + 1) * rows + ri;
                    int c = base + (ci + 1) * rows + ri + 1;
                    int d = base + ci * rows + ri + 1;
                    faces.add(new int[]{a, b, c});
                    faces.add(new int[]{a, c, d});
                }
            }
            return;
        }

        SubdivResult sub = subdivideSurface(ctrl);
        adaptiveTessellate(sub.p00, depth + 1, vertices, faces, maxDepth, tolerance);
        adaptiveTessellate(sub.p10, depth + 1, vertices, faces, maxDepth, tolerance);
        adaptiveTessellate(sub.p01, depth + 1, vertices, faces, maxDepth, tolerance);
        adaptiveTessellate(sub.p11, depth + 1, vertices, faces, maxDepth, tolerance);
    }

    private void computeBezier() {
        int total = 0;
        for (var col : gridColumns) total += col.getGizmos().size();
        if (gridColumns.isEmpty() || total < 2) { cachedVertices = null; cachedFaces = null; return; }

        List<List<Vec3d>> columns = new ArrayList<>();
        for (var col : gridColumns) {
            List<Vec3d> pts = new ArrayList<>();
            for (var g : col.getGizmos()) pts.add(g.getInterpPosition());
            if (pts.size() >= 2) columns.add(pts);
        }
        if (columns.size() < 2) { cachedVertices = null; cachedFaces = null; return; }

        int maxLen = 0;
        for (var col : columns) maxLen = Math.max(maxLen, col.size());
        if (maxLen < 2) { cachedVertices = null; cachedFaces = null; return; }

        List<List<Vec3d>> padded = new ArrayList<>();
        for (var col : columns) {
            List<Vec3d> pc = new ArrayList<>(col);
            Vec3d last = col.get(col.size() - 1);
            while (pc.size() < maxLen) pc.add(last);
            padded.add(pc);
        }

        List<List<Vec3d>> ctrl = new ArrayList<>();
        for (int ci = 0; ci < padded.size(); ci++) ctrl.add(padded.get(ci));

        List<Point3d> topVerts = new ArrayList<>();
        List<int[]> topFaces = new ArrayList<>();
        int maxDepth = bezierSubdivLevel > 4 ? 4 : bezierSubdivLevel;
        double tol = 1.5 / Math.pow(2, bezierSubdivLevel);
        adaptiveTessellate(ctrl, 0, topVerts, topFaces, maxDepth, tol);

        int n = topVerts.size();
        Point3d[] allVerts = new Point3d[n * 2];

        Vec3d[] normals = null;
        int[] probeGroups = null;
        if (thickenAlongNormal) {
            normals = computeVertexNormals(topVerts, topFaces);
            Point3d[] probeVerts = new Point3d[n];
            for (int i = 0; i < n; i++) {
                Point3d p = topVerts.get(i);
                Vec3d nm = normals[i];
                probeVerts[i] = new Point3d(p.x - nm.x * 0.1, p.y - nm.y * 0.1, p.z - nm.z * 0.1);
            }
            probeGroups = findVertexGroups(probeVerts, 0.05);
        }

        for (int i = 0; i < n; i++) {
            Point3d p = topVerts.get(i);
            allVerts[i] = new Point3d(p.x, p.y, p.z);
            if (thickenAlongNormal && normals != null) {
                Vec3d nm = normals[i];
                allVerts[i + n] = new Point3d(
                    p.x - nm.x * thickness,
                    p.y - nm.y * thickness,
                    p.z - nm.z * thickness
                );
            } else {
                allVerts[i + n] = new Point3d(p.x, p.y - thickness, p.z);
            }
        }

        List<int[]> allFaces = new ArrayList<>();
        for (int[] f : topFaces) allFaces.add(new int[]{f[0], f[1], f[2]});
        for (int[] f : topFaces) allFaces.add(new int[]{f[2] + n, f[1] + n, f[0] + n});

        Map<Long, int[]> edgeMap = new LinkedHashMap<>();
        for (int[] f : topFaces) {
            for (int k = 0; k < 3; k++) {
                int a = f[k], b = f[(k + 1) % 3];
                long key = a < b ? ((long) a << 32) | (b & 0xFFFFFFFFL) : ((long) b << 32) | (a & 0xFFFFFFFFL);
                if (!edgeMap.containsKey(key)) {
                    edgeMap.put(key, new int[]{a, b});
                } else {
                    edgeMap.remove(key);
                }
            }
        }
        for (int[] edge : edgeMap.values()) {
            int a = edge[0], b = edge[1];
            allFaces.add(new int[]{a, b, a + n});
            allFaces.add(new int[]{b, b + n, a + n});
        }

        if (probeGroups != null && normals != null) {
            int gCount = 0;
            Point3d[] sum = new Point3d[n];
            int[] cnt = new int[n];
            for (int i = 0; i < n; i++) {
                int g = probeGroups[i];
                if (sum[g] == null) { sum[g] = new Point3d(0, 0, 0); gCount++; }
                Point3d bp = allVerts[n + i];
                sum[g] = new Point3d(sum[g].x + bp.x, sum[g].y + bp.y, sum[g].z + bp.z);
                cnt[g]++;
            }

            int[] remap = new int[n];
            Point3d[] weldedBot = new Point3d[gCount];
            int wi = 0;
            for (int g = 0; g < n; g++) {
                if (cnt[g] == 0) continue;
                weldedBot[wi] = new Point3d(sum[g].x / cnt[g], sum[g].y / cnt[g], sum[g].z / cnt[g]);
                remap[g] = wi++;
            }

            int[] vertRemap = new int[n];
            for (int i = 0; i < n; i++) vertRemap[i] = remap[probeGroups[i]];

            Point3d[] newAllVerts = new Point3d[n + gCount];
            System.arraycopy(allVerts, 0, newAllVerts, 0, n);
            System.arraycopy(weldedBot, 0, newAllVerts, n, gCount);

            for (int[] f : allFaces) {
                for (int k = 0; k < f.length; k++) {
                    if (f[k] >= n) f[k] = n + vertRemap[f[k] - n];
                }
            }
            cachedVertices = newAllVerts;
        } else {
            cachedVertices = allVerts;
        }
        cachedFaces = allFaces.toArray(new int[0][]);
    }

    private void computeFlat() {
        int total = 0;
        for (var col : gridColumns) total += col.getGizmos().size();
        if (gridColumns.isEmpty() || total < 2) { cachedVertices = null; cachedFaces = null; return; }

        List<List<Vec3d>> columns = new ArrayList<>();
        for (var col : gridColumns) {
            List<Vec3d> pts = new ArrayList<>();
            for (var g : col.getGizmos()) pts.add(g.getInterpPosition());
            if (pts.size() >= 2) columns.add(pts);
        }
        if (columns.size() < 2) { cachedVertices = null; cachedFaces = null; return; }

        int maxLen = 0;
        for (var col : columns) maxLen = Math.max(maxLen, col.size());
        if (maxLen < 2) { cachedVertices = null; cachedFaces = null; return; }

        List<List<Vec3d>> padded = new ArrayList<>();
        for (var col : columns) {
            List<Vec3d> pc = new ArrayList<>(col);
            Vec3d last = col.get(col.size() - 1);
            while (pc.size() < maxLen) pc.add(last);
            padded.add(pc);
        }

        int cols = padded.size(), rows = padded.get(0).size();
        int res = 1 << flatSubdivLevel;
        int n = (res + 1) * (res + 1);

        List<Point3d> topVerts = new ArrayList<>(n);
        List<int[]> topFaces = new ArrayList<>(res * res * 2);

        for (int ui = 0; ui <= res; ui++) {
            double u = (double) ui / res;
            for (int vi = 0; vi <= res; vi++) {
                double v = (double) vi / res;
                Vec3d pt = bilinearSample(padded, u, v);
                topVerts.add(new Point3d(pt.x, pt.y, pt.z));
            }
        }
        for (int ui = 0; ui < res; ui++) {
            for (int vi = 0; vi < res; vi++) {
                int a = ui * (res + 1) + vi;
                int b = (ui + 1) * (res + 1) + vi;
                int c = (ui + 1) * (res + 1) + vi + 1;
                int d = ui * (res + 1) + vi + 1;
                topFaces.add(new int[]{a, b, c});
                topFaces.add(new int[]{a, c, d});
            }
        }

        Vec3d[] nml = null;
        if (thickenAlongNormal) nml = computeVertexNormals(topVerts, topFaces);

        int vCount = topVerts.size();
        Point3d[] allVerts = new Point3d[vCount * 2];
        for (int i = 0; i < vCount; i++) {
            Point3d p = topVerts.get(i);
            allVerts[i] = new Point3d(p.x, p.y, p.z);
            if (nml != null) {
                Vec3d nm = nml[i];
                allVerts[i + vCount] = new Point3d(
                    p.x - nm.x * thickness, p.y - nm.y * thickness, p.z - nm.z * thickness);
            } else {
                allVerts[i + vCount] = new Point3d(p.x, p.y - thickness, p.z);
            }
        }

        List<int[]> allFaces = new ArrayList<>();
        for (int[] f : topFaces) allFaces.add(new int[]{f[0], f[1], f[2]});
        for (int[] f : topFaces) allFaces.add(new int[]{f[2] + vCount, f[1] + vCount, f[0] + vCount});

        Map<Long, int[]> edgeMap = new LinkedHashMap<>();
        for (int[] f : topFaces) {
            for (int k = 0; k < 3; k++) {
                int a = f[k], b = f[(k + 1) % 3];
                long key = a < b ? ((long) a << 32) | (b & 0xFFFFFFFFL) : ((long) b << 32) | (a & 0xFFFFFFFFL);
                if (!edgeMap.containsKey(key)) edgeMap.put(key, new int[]{a, b});
                else edgeMap.remove(key);
            }
        }
        for (int[] edge : edgeMap.values()) {
            int a = edge[0], b = edge[1];
            allFaces.add(new int[]{a, b, a + vCount});
            allFaces.add(new int[]{b, b + vCount, a + vCount});
        }

        cachedVertices = allVerts;
        cachedFaces = allFaces.toArray(new int[0][]);
    }

    private static Vec3d bilinearSample(List<List<Vec3d>> padded, double u, double v) {
        int cols = padded.size(), rows = padded.get(0).size();
        double uu = u * (cols - 1);
        double vv = v * (rows - 1);
        int i0 = (int) uu, i1 = Math.min(i0 + 1, cols - 1);
        int j0 = (int) vv, j1 = Math.min(j0 + 1, rows - 1);
        double su = uu - i0, sv = vv - j0;

        Vec3d a = lerp(padded.get(i0).get(j0), padded.get(i1).get(j0), su);
        Vec3d b = lerp(padded.get(i0).get(j1), padded.get(i1).get(j1), su);
        return lerp(a, b, sv);
    }

    private static Vec3d lerp(Vec3d a, Vec3d b, double t) {
        return new Vec3d(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
    }

    private void computeCatmullRom() {
        int total = 0;
        for (var col : gridColumns) total += col.getGizmos().size();
        if (gridColumns.isEmpty() || total < 2) { cachedVertices = null; cachedFaces = null; return; }

        List<List<Vec3d>> columns = new ArrayList<>();
        for (var col : gridColumns) {
            List<Vec3d> pts = new ArrayList<>();
            for (var g : col.getGizmos()) pts.add(g.getInterpPosition());
            if (pts.size() >= 2) columns.add(pts);
        }
        if (columns.size() < 2) { cachedVertices = null; cachedFaces = null; return; }

        int maxLen = 0;
        for (var col : columns) maxLen = Math.max(maxLen, col.size());
        if (maxLen < 2) { cachedVertices = null; cachedFaces = null; return; }

        List<List<Vec3d>> padded = new ArrayList<>();
        for (var col : columns) {
            List<Vec3d> pc = new ArrayList<>(col);
            Vec3d last = col.get(col.size() - 1);
            while (pc.size() < maxLen) pc.add(last);
            padded.add(pc);
        }

        int res = 1 << catmullRomSubdivLevel;
        int n = (res + 1) * (res + 1);

        List<Point3d> topVerts = new ArrayList<>(n);
        List<int[]> topFaces = new ArrayList<>(res * res * 2);

        for (int ui = 0; ui <= res; ui++) {
            double u = (double) ui / res;
            for (int vi = 0; vi <= res; vi++) {
                double v = (double) vi / res;
                Vec3d pt = catmullRom2D(u, v, padded);
                topVerts.add(new Point3d(pt.x, pt.y, pt.z));
            }
        }
        for (int ui = 0; ui < res; ui++) {
            for (int vi = 0; vi < res; vi++) {
                int a = ui * (res + 1) + vi;
                int b = (ui + 1) * (res + 1) + vi;
                int c = (ui + 1) * (res + 1) + vi + 1;
                int d = ui * (res + 1) + vi + 1;
                topFaces.add(new int[]{a, b, c});
                topFaces.add(new int[]{a, c, d});
            }
        }

        Vec3d[] nml = null;
        if (thickenAlongNormal) nml = computeVertexNormals(topVerts, topFaces);

        int vCount = topVerts.size();
        Point3d[] allVerts = new Point3d[vCount * 2];
        for (int i = 0; i < vCount; i++) {
            Point3d p = topVerts.get(i);
            allVerts[i] = new Point3d(p.x, p.y, p.z);
            if (nml != null) {
                Vec3d nm = nml[i];
                allVerts[i + vCount] = new Point3d(
                    p.x - nm.x * thickness, p.y - nm.y * thickness, p.z - nm.z * thickness);
            } else {
                allVerts[i + vCount] = new Point3d(p.x, p.y - thickness, p.z);
            }
        }

        List<int[]> allFaces = new ArrayList<>();
        for (int[] f : topFaces) allFaces.add(new int[]{f[0], f[1], f[2]});
        for (int[] f : topFaces) allFaces.add(new int[]{f[2] + vCount, f[1] + vCount, f[0] + vCount});

        Map<Long, int[]> edgeMap = new LinkedHashMap<>();
        for (int[] f : topFaces) {
            for (int k = 0; k < 3; k++) {
                int a = f[k], b = f[(k + 1) % 3];
                long key = a < b ? ((long) a << 32) | (b & 0xFFFFFFFFL) : ((long) b << 32) | (a & 0xFFFFFFFFL);
                if (!edgeMap.containsKey(key)) edgeMap.put(key, new int[]{a, b});
                else edgeMap.remove(key);
            }
        }
        for (int[] edge : edgeMap.values()) {
            int a = edge[0], b = edge[1];
            allFaces.add(new int[]{a, b, a + vCount});
            allFaces.add(new int[]{b, b + vCount, a + vCount});
        }

        cachedVertices = allVerts;
        cachedFaces = allFaces.toArray(new int[0][]);
    }

    private static Vec3d catmullRom2D(double u, double v, List<List<Vec3d>> grid) {
        int rows = grid.size();
        double f = u * (rows - 1);
        int i = (int) f;
        double frac = f - i;
        int p0 = Math.max(0, i - 1), p1 = i, p2 = Math.min(rows - 1, i + 1), p3 = Math.min(rows - 1, i + 2);
        Vec3d a = catmullRom1D(v, grid.get(p0));
        Vec3d b = catmullRom1D(v, grid.get(p1));
        Vec3d c = catmullRom1D(v, grid.get(p2));
        Vec3d d = catmullRom1D(v, grid.get(p3));
        return catmullRomPosition(a, b, c, d, frac);
    }

    private static Vec3d catmullRom1D(double t, List<Vec3d> pts) {
        int n = pts.size();
        double f = t * (n - 1);
        int i = (int) f;
        double frac = f - i;
        int p0 = Math.max(0, i - 1), p1 = i, p2 = Math.min(n - 1, i + 1), p3 = Math.min(n - 1, i + 2);
        return catmullRomPosition(pts.get(p0), pts.get(p1), pts.get(p2), pts.get(p3), frac);
    }

    private static Vec3d catmullRomPosition(Vec3d p0, Vec3d p1, Vec3d p2, Vec3d p3, double t) {
        double t0 = 0;
        double t1 = t0 + Math.sqrt(p1.squaredDistanceTo(p0));
        double t2 = t1 + Math.sqrt(p2.squaredDistanceTo(p1));
        double t3 = t2 + Math.sqrt(p3.squaredDistanceTo(p2));
        double target = t1 + t * (t2 - t1);

        Vec3d A = (t1 != t0) ? lerp(p0, p1, (target - t0) / (t1 - t0)) : lerp(p0, p1, 0.5);
        Vec3d B = (t2 != t1) ? lerp(p1, p2, (target - t1) / (t2 - t1)) : lerp(p1, p2, 0.5);
        Vec3d C = (t3 != t2) ? lerp(p2, p3, (target - t2) / (t3 - t2)) : lerp(p2, p3, 0.5);

        Vec3d D = (t2 != t0) ? lerp(A, B, (target - t0) / (t2 - t0)) : lerp(A, B, 0.5);
        Vec3d E = (t3 != t1) ? lerp(B, C, (target - t1) / (t3 - t1)) : lerp(B, C, 0.5);

        return (t2 != t1) ? lerp(D, E, (target - t1) / (t2 - t1)) : lerp(D, E, 0.5);
    }

    private void computeStrip() {
        var gizmos = gizmoList.getGizmos();
        if (gizmos.size() < 3) { cachedVertices = null; cachedFaces = null; return; }
        int n = gizmos.size();
        List<Point3d> topVerts = new ArrayList<>(n);
        for (var g : gizmos) {
            var v = g.getInterpPosition();
            topVerts.add(new Point3d(v.x, v.y, v.z));
        }
        List<int[]> topFaces = new ArrayList<>(n - 2);
        for (int i = 0; i < n - 2; i++) topFaces.add(new int[]{i, i + 1, i + 2});
        buildThicknessMesh(topVerts, topFaces);
    }

    private void computeFan() {
        var gizmos = gizmoList.getGizmos();
        if (gizmos.size() < 3) { cachedVertices = null; cachedFaces = null; return; }
        int n = gizmos.size();
        List<Point3d> topVerts = new ArrayList<>(n);
        for (var g : gizmos) {
            var v = g.getInterpPosition();
            topVerts.add(new Point3d(v.x, v.y, v.z));
        }
        List<int[]> topFaces = new ArrayList<>(n - 2);
        for (int i = 1; i < n - 1; i++) topFaces.add(new int[]{0, i, i + 1});
        buildThicknessMesh(topVerts, topFaces);
    }

    private void buildThicknessMesh(List<Point3d> topVerts, List<int[]> topFaces) {
        int n = topVerts.size();

        Vec3d[] nml = null;
        if (thickenAlongNormal) nml = computeVertexNormals(topVerts, topFaces);

        Point3d[] allVerts = new Point3d[n * 2];
        for (int i = 0; i < n; i++) {
            Point3d p = topVerts.get(i);
            allVerts[i] = new Point3d(p.x, p.y, p.z);
            if (nml != null) {
                Vec3d nm = nml[i];
                allVerts[i + n] = new Point3d(p.x - nm.x * thickness, p.y - nm.y * thickness, p.z - nm.z * thickness);
            } else {
                allVerts[i + n] = new Point3d(p.x, p.y - thickness, p.z);
            }
        }

        List<int[]> allFaces = new ArrayList<>();
        for (int[] f : topFaces) allFaces.add(new int[]{f[0], f[1], f[2]});
        for (int[] f : topFaces) allFaces.add(new int[]{f[2] + n, f[1] + n, f[0] + n});

        Map<Long, int[]> edgeMap = new LinkedHashMap<>();
        for (int[] f : topFaces) {
            for (int k = 0; k < 3; k++) {
                int a = f[k], b = f[(k + 1) % 3];
                long key = a < b ? ((long) a << 32) | (b & 0xFFFFFFFFL) : ((long) b << 32) | (a & 0xFFFFFFFFL);
                if (!edgeMap.containsKey(key)) edgeMap.put(key, new int[]{a, b});
                else edgeMap.remove(key);
            }
        }
        for (int[] edge : edgeMap.values()) {
            int a = edge[0], b = edge[1];
            allFaces.add(new int[]{a, b, a + n});
            allFaces.add(new int[]{b, b + n, a + n});
        }

        cachedVertices = allVerts;
        cachedFaces = allFaces.toArray(new int[0][]);
    }

    private static int[] findVertexGroups(Point3d[] verts, double eps) {
        int n = verts.length;
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = i;

        double eps2 = eps * eps;
        for (int i = 0; i < n; i++) {
            Point3d pi = verts[i];
            for (int j = i + 1; j < n; j++) {
                Point3d pj = verts[j];
                double dx = pi.x - pj.x, dy = pi.y - pj.y, dz = pi.z - pj.z;
                if (dx * dx + dy * dy + dz * dz < eps2) {
                    int ri = find(parent, i), rj = find(parent, j);
                    if (ri != rj) parent[ri] = rj;
                }
            }
        }

        Map<Integer, Integer> compress = new LinkedHashMap<>();
        int[] groups = new int[n];
        for (int i = 0; i < n; i++) {
            int root = find(parent, i);
            groups[i] = compress.computeIfAbsent(root, k -> compress.size());
        }
        return groups;
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private static class ModellingUndoOp implements AdditionalUndoOperation {
        private final List<List<Vec3d>> snapCols;
        private final List<Vec3d> gizmoSnap;
        private final Mode mode;
        private final float thickness;
        private final boolean alongNormal;

        ModellingUndoOp(ModellingTool tool) {
            this.snapCols = new ArrayList<>();
            for (var col : tool.gridColumns) {
                List<Vec3d> pts = new ArrayList<>();
                for (var g : col.getGizmos()) pts.add(g.getInterpPosition());
                this.snapCols.add(pts);
            }
            this.gizmoSnap = new ArrayList<>();
            for (var g : tool.gizmoList.getGizmos()) {
                this.gizmoSnap.add(g.getInterpPosition());
            }
            this.mode = tool.mode;
            this.thickness = tool.thickness;
            this.alongNormal = tool.thickenAlongNormal;
        }

        public void perform() {
            var t = ToolManager.getCurrentTool();
            if (t instanceof ModellingTool mt) {
                if (mode == Mode.BEZIER || mode == Mode.FLAT || mode == Mode.CATMULL_ROM) {
                    for (var col : mt.gridColumns) while (!col.getGizmos().isEmpty()) col.undo();
                    mt.gridColumns.clear();
                    for (var pts : snapCols) {
                        var col = new GizmoList();
                        for (Vec3d p : pts) col.addGizmo(p);
                        mt.gridColumns.add(col);
                    }
                    mt.activeColumnIdx = snapCols.isEmpty() ? -1 : 0;
                } else {
                    while (!mt.gizmoList.getGizmos().isEmpty()) mt.gizmoList.undo();
                    for (Vec3d p : gizmoSnap) mt.gizmoList.addGizmo(p);
                }
                mt.mode = mode;
                mt.thickness = thickness;
                mt.thickenAlongNormal = alongNormal;
                mt.lastGizmoHash = 0;
                mt.cachedFaces = null;
                mt.cachedVertices = null;
            }
        }
    }

    public void reset() {
        cachedFaces = null; cachedVertices = null; lastGizmoHash = 0;
        surfaceTopVerts = null; surfaceTopFaces = null;
    }
}
