package com.morescript.tools;

import java.util.*;

import com.moulberry.axiom.UserAction;
import com.moulberry.axiom.render.AxiomWorldRenderContext;
import com.moulberry.axiom.render.regions.ChunkedBlockRegion;
import com.moulberry.axiom.restrictions.AxiomPermission;
import com.moulberry.axiom.tools.Tool;
import com.moulberry.axiom.tools.ToolManager;
import com.moulberry.axiom.tools.modelling.GizmoList;
import com.moulberry.axiom.world_modification.undo.AdditionalUndoOperation;
import com.moulberry.axiom.utils.RegionHelper;

import com.github.quickhull3d.Point3d;

import com.morescript.tools.shared.BlockColorPalette;
import com.morescript.tools.shared.MeshColorSampler;
import com.morescript.tools.shared.TextureColorResolver;
import com.morescript.tools.shared.VoxelBlockStates;
import com.morescript.tools.shared.VoxelizationHelper;
import com.morescript.tools.shared.WireframeUtils;
import com.morescript.i18n.I18n;
import com.morescript.ide.MoreScriptConfig;
import com.morescript.ide.MoreScriptIDE;

import com.morescript.tools.shared.ImGuiSafe;
import imgui.moulberry92.ImGui;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

public class ImportTool implements Tool {

    private final GizmoList gizmoList = new GizmoList();
    private final char iconChar;

    public ImportTool(char iconChar) {
        this.iconChar = iconChar;
    }

    private int lastGizmoHash;
    private Point3d[] cachedVertices;
    private int[][] cachedFaces;

    private String selectedFile = "";
    private ObjParser.MeshData rawMesh;
    private List<String> fileList = new ArrayList<>();

    private boolean keepOnExecute;
    private float stretchX = 1.0f;
    private float stretchY = 1.0f;
    private float stretchZ = 1.0f;
    private float yaw = 0f;
    private float pitch = 0f;
    private float roll = 0f;
    private boolean useSlabs = true;
    private boolean useStairs = true;
    private boolean useTrapdoors = true;
    private boolean usePistons = true;
    private boolean useWalls = true;
    private boolean usePanes = true;
    private boolean useDaylightDetectors = true;
    private boolean useTextureColoring = false;

    private final VoxelizationHelper.Result debug = new VoxelizationHelper.Result();

    @Override public String name() { return I18n.get("tool.import.name"); }
    @Override public char iconChar() { return this.iconChar; }
    @Override public String keybindId() { return null; }
    @Override public int defaultKeybind() { return 0; }
    @Override public EnumSet<AxiomPermission> requiredPermissions() { return EnumSet.of(AxiomPermission.TOOL); }
    @Override public void writeSettings(CompoundTag tag) {}
    @Override public void loadSettings(CompoundTag tag) {}

    private void rotatePoint(Point3d p) {
        if (yaw == 0f && pitch == 0f && roll == 0f) return;
        double cosYaw = Math.cos(Math.toRadians(yaw));
        double sinYaw = Math.sin(Math.toRadians(yaw));
        double x1 = p.x * cosYaw - p.z * sinYaw;
        double y1 = p.y;
        double z1 = p.x * sinYaw + p.z * cosYaw;
        double cosPitch = Math.cos(Math.toRadians(pitch));
        double sinPitch = Math.sin(Math.toRadians(pitch));
        double x2 = x1;
        double y2 = y1 * cosPitch - z1 * sinPitch;
        double z2 = y1 * sinPitch + z1 * cosPitch;
        double cosRoll = Math.cos(Math.toRadians(roll));
        double sinRoll = Math.sin(Math.toRadians(roll));
        p.x = x2 * cosRoll - y2 * sinRoll;
        p.y = x2 * sinRoll + y2 * cosRoll;
        p.z = z2;
    }

    @Override
    public void render(AxiomWorldRenderContext ctx) {
        gizmoList.updateGizmos(ctx);
        gizmoList.renderGizmos(ctx);
        if (rawMesh != null) drawWireframe(ctx);
        var hit = Tool.raycastBlock();
        if (hit != null) Tool.renderRaycastOverlay(ctx, hit);
    }

    private void drawWireframe(AxiomWorldRenderContext ctx) {
        computeMesh();
        if (cachedFaces == null || cachedVertices == null) return;

        Set<Long> diagonals = rawMesh != null ? rawMesh.diagonalEdges : Collections.emptySet();
        Set<Long> edges = WireframeUtils.extractEdges(cachedFaces, diagonals);
        WireframeUtils.renderEdges(ctx, cachedVertices, edges, 0, 1, 0);
    }

    private void computeMesh() {
        if (rawMesh == null) { cachedFaces = null; cachedVertices = null; return; }
        int hash = gizmoHash() ^ Float.floatToIntBits(stretchX) ^ Float.floatToIntBits(stretchY) ^ Float.floatToIntBits(stretchZ);
        if (hash == lastGizmoHash && cachedFaces != null) return;
        lastGizmoHash = hash;

        var gizmos = gizmoList.getGizmos();
        double cx = 0, cy = 0, cz = 0;
        if (!gizmos.isEmpty()) {
            var v = ((com.moulberry.axiom.gizmo.Gizmo) gizmos.get(0)).getInterpPosition();
            cx = v.x; cy = v.y; cz = v.z;
        }

        Point3d[] rawVerts = rawMesh.vertices;
        Point3d[] vs = new Point3d[rawVerts.length];
        for (int i = 0; i < rawVerts.length; i++) {
            Point3d p = new Point3d(rawVerts[i].x * stretchX, rawVerts[i].y * stretchY, rawVerts[i].z * stretchZ);
            rotatePoint(p);
            vs[i] = new Point3d(cx + p.x, cy + p.y, cz + p.z);
        }

        cachedVertices = vs;
        cachedFaces = rawMesh.faces;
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
        executeVoxel(null);
    }

    private void executeVoxel(AdditionalUndoOperation undoOp) {
        computeMesh();
        if (cachedFaces == null || cachedVertices == null) return;

        VoxelizationHelper.BlockResolver resolver = null;
        if (useTextureColoring && rawMesh != null && rawMesh.hasColorData()) {
            try {
                MeshColorSampler sampler = new MeshColorSampler(cachedVertices, cachedFaces, rawMesh);
                BlockColorPalette palette = BlockColorPalette.get(
                    MoreScriptConfig.isPaletteExcludeFluid(),
                    MoreScriptConfig.isPaletteExcludeGlass(),
                    MoreScriptConfig.isPaletteExcludeLuminous());
                resolver = new TextureColorResolver(sampler, palette, MoreScriptConfig.getShapeWeight());
            } catch (Exception e) {
                MoreScriptIDE.addOutput(I18n.get("tool.import.coloring_failed", String.valueOf(e.getMessage())));
            }
        }

        VoxelizationHelper.executeVoxel(
            cachedVertices, cachedFaces,
            false, useSlabs, useStairs, useTrapdoors, usePistons, useWalls, usePanes,
            useDaylightDetectors,
            "ImportTool", debug, resolver, null, undoOp
        );
    }

    @Override
    public void displayImguiOptions() {
        int n = gizmoList.getGizmos().size();
        ImGui.separator();
        ImGuiSafe.text(I18n.get("tool.import.center_point", n));
        if (n == 0) ImGuiSafe.textDisabled(I18n.get("tool.import.hint_place_center"));
        if (n > 0) {
            if (ImGui.button(I18n.get("tool.common.clear_points"))) {
                while (!gizmoList.getGizmos().isEmpty()) gizmoList.undo();
                cachedFaces = null; cachedVertices = null;
            }
        }
        ImGui.separator();

        List<String> files = ObjParser.listModels();
        if (!files.equals(fileList)) {
            fileList = files;
        }

        if (fileList.isEmpty()) {
            ImGuiSafe.textDisabled(I18n.get("tool.import.hint_obj_path"));
        } else {
            ImGuiSafe.text(I18n.get("tool.import.model_file"));
            if (ImGui.beginCombo("##objfile", selectedFile.isEmpty() ? I18n.get("tool.shape.select_shape") : selectedFile)) {
                for (String f : fileList) {
                    boolean sel = f.equals(selectedFile);
                    if (ImGui.selectable(f, sel)) {
                        if (!f.equals(selectedFile)) {
                            selectedFile = f;
                            try {
                                rawMesh = ObjParser.parse(java.nio.file.Paths.get("config", "morescript", "models", f));
                            } catch (Exception e) {
                                rawMesh = null;
                                MoreScriptIDE.addOutput(I18n.get("tool.import.load_failed", e.getMessage()));
                            }
                            lastGizmoHash = 0;
                        }
                    }
                    if (sel) ImGui.setItemDefaultFocus();
                }
                ImGui.endCombo();
            }
        }

        if (rawMesh != null) {
            ImGuiSafe.textDisabled(I18n.get("tool.import.mesh_info", rawMesh.vertices.length, rawMesh.faces.length));
        }

        float[] sx = {stretchX};
        ImGui.sliderFloat(I18n.get("tool.shape.stretch_x"), sx, 0.1f, 5.0f);
        if (sx[0] != stretchX) { stretchX = sx[0]; lastGizmoHash = 0; }
        float[] sy = {stretchY};
        ImGui.sliderFloat(I18n.get("tool.shape.stretch_y"), sy, 0.1f, 5.0f);
        if (sy[0] != stretchY) { stretchY = sy[0]; lastGizmoHash = 0; }
        float[] sz = {stretchZ};
        ImGui.sliderFloat(I18n.get("tool.shape.stretch_z"), sz, 0.1f, 5.0f);
        if (sz[0] != stretchZ) { stretchZ = sz[0]; lastGizmoHash = 0; }

        float[] pt2 = {pitch};
        ImGui.sliderFloat(I18n.get("tool.shape.slider_pitch"), pt2, -180f, 180f);
        if (pt2[0] != pitch) { pitch = pt2[0]; lastGizmoHash = 0; }
        float[] yw2 = {yaw};
        ImGui.sliderFloat(I18n.get("tool.shape.slider_yaw"), yw2, -180f, 180f);
        if (yw2[0] != yaw) { yaw = yw2[0]; lastGizmoHash = 0; }
        float[] rl = {roll};
        ImGui.sliderFloat(I18n.get("tool.shape.slider_roll"), rl, -180f, 180f);
        if (rl[0] != roll) { roll = rl[0]; lastGizmoHash = 0; }

        ImGui.separator();
        boolean keepV = keepOnExecute;
        if (ImGui.checkbox(I18n.get("tool.common.keep_execute"), keepV)) keepOnExecute = !keepV;
        if (ImGui.isItemHovered()) ImGuiSafe.setTooltip(I18n.get("tool.common.keep_tooltip"));
        ImGui.separator();
        ImGuiSafe.textDisabled(I18n.get("tool.common.variant_select"));
        boolean us2 = useSlabs;
        if (ImGui.checkbox(I18n.get("tool.common.use_slabs"), us2)) useSlabs = !us2;
        us2 = useStairs;
        if (ImGui.checkbox(I18n.get("tool.common.use_stairs"), us2)) useStairs = !us2;
        us2 = useTrapdoors;
        if (ImGui.checkbox(I18n.get("tool.common.use_trapdoors"), us2)) useTrapdoors = !us2;
        us2 = usePistons;
        if (ImGui.checkbox(I18n.get("tool.common.use_pistons"), us2)) usePistons = !us2;
        us2 = useWalls;
        if (ImGui.checkbox(I18n.get("tool.common.use_walls"), us2)) useWalls = !us2;
        us2 = usePanes;
        if (ImGui.checkbox(I18n.get("tool.common.use_panes"), us2)) usePanes = !us2;
        boolean udd = useDaylightDetectors;
        if (ImGui.checkbox(I18n.get("tool.common.use_daylight_detectors"), udd)) useDaylightDetectors = !udd;
        ImGui.separator();
        boolean colorAvailable = rawMesh != null && rawMesh.hasColorData();
        if (colorAvailable) {
            us2 = useTextureColoring;
            if (ImGui.checkbox(I18n.get("tool.import.texture_coloring"), us2)) useTextureColoring = !us2;
            if (ImGui.isItemHovered()) ImGuiSafe.setTooltip(I18n.get("tool.import.texture_coloring_tooltip"));
        } else if (rawMesh != null) {
            ImGuiSafe.textDisabled(I18n.get("tool.import.no_color_data"));
        }
        if (rawMesh != null && rawMesh.warnings != null) {
            for (String w : rawMesh.warnings) {
                ImGuiSafe.textDisabled("⚠ " + w);
            }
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
        switch (action) {
            case LEFT_MOUSE -> { if (gizmoList.leftClick()) return UserAction.ActionResult.USED_STOP; }
            case RIGHT_MOUSE -> {
                while (!gizmoList.getGizmos().isEmpty()) gizmoList.undo();
                var hit = Tool.raycastBlock();
                if (hit != null) { gizmoList.addGizmo(Vec3.atCenterOf(hit.getBlockPos())); lastGizmoHash = 0; }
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
                var undoOp = new ImportToolUndoOp(this);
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

    @Override
    public void reset() {
        cachedFaces = null; cachedVertices = null; lastGizmoHash = 0;
    }

    private static class ImportToolUndoOp implements AdditionalUndoOperation {
        private final Vec3 gizmoPos;

        ImportToolUndoOp(ImportTool tool) {
            if (!tool.gizmoList.getGizmos().isEmpty()) {
                var g = tool.gizmoList.getGizmos().get(0);
                this.gizmoPos = g.getInterpPosition();
            } else {
                this.gizmoPos = null;
            }
        }

        public void perform() {
            var t = ToolManager.getCurrentTool();
            if (t instanceof ImportTool it && gizmoPos != null) {
                while (!it.gizmoList.getGizmos().isEmpty()) it.gizmoList.undo();
                it.gizmoList.addGizmo(gizmoPos);
                it.lastGizmoHash = 0;
                it.cachedFaces = null;
                it.cachedVertices = null;
            }
        }
    }
}
