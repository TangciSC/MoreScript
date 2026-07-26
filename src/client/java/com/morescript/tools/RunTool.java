package com.morescript.tools;

import java.util.*;
import java.util.regex.*;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.UserAction;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.brush_shapes.BrushShape;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.core_rendering.AxiomRenderPipelines;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.core_rendering.AxiomRenderer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.custom_blocks.CustomBlockState;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.editor.EditorUI;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.editor.ImGuiHelper;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.editor.widgets.BrushWidget;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.editor.widgets.SelectBlockWidget;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.mask.MaskContext;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.mask.MaskElement;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.mask.MaskManager;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.pather.async.AsyncToolPatherUnique;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.pather.async.AsyncToolPathProvider;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiomclientapi.funcinterfaces.TriIntConsumer;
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

import com.moulberry.axiom.tools.modelling.GizmoList;
import org.luaj.vm2.LuaValue;
import com.morescript.exec.ScriptEngine;
import com.morescript.ide.LuaOutputSink;
import com.morescript.i18n.I18n;
import com.morescript.ide.MoreScriptIDE;

import com.morescript.tools.shared.ImGuiSafe;
import imgui.moulberry92.ImGui;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public class RunTool implements Tool {
    private static final com.mojang.blaze3d.vertex.VertexFormat LINES_FORMAT = com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH;

    public enum Mode {
        BRUSH("tool.run.mode_brush", "tool.run.mode_brush_hint"),
        SINGLE("tool.run.mode_single", "tool.run.mode_single_hint"),
        MULTI("tool.run.mode_multi", "tool.run.mode_multi_hint");
        public final String label, hint;
        Mode(String l, String h) { label = l; hint = h; }
    }

    enum ArgType { INT, FLOAT, BOOL, BLOCKSTATE }

    static class Arg {
        final ArgType type; final String name; String rawPattern;
        int intVal, intMin, intMax; float floatVal, floatMin, floatMax;
        boolean boolVal; String blockName;
        CustomBlockState blockState; SelectBlockWidget blockPicker;
        Arg(ArgType t, String n) { type = t; name = n; }
    }

    private final BrushWidget brushWidget = new BrushWidget();
    private final GizmoList gizmoList = new GizmoList();
    private final char iconChar;
    private Mode mode = Mode.BRUSH;

    public RunTool(char iconChar) {
        this.iconChar = iconChar;
    }
    private boolean painting;
    private AsyncToolPathProvider pathProvider;
    private ScriptEngine currentRunner;
    private boolean multiPreview;
    private int lastGizmoState;
    private ScriptEngine previewRunner;
    private String previewCachedScript;
    private LuaValue previewCompiledBody;
    private boolean ignoreMask;

    private List<Arg> args = List.of();
    private String lastRaw = "";
    private static final Pattern RE_ARG = Pattern.compile("\\$(\\w+)(?:\\(([^)]*)\\))?\\$");

    @Override public String name() { return "RunTool"; }
    @Override public char iconChar() { return this.iconChar; }
    @Override public String keybindId() { return null; }
    @Override public int defaultKeybind() { return 0; }
    @Override public EnumSet<AxiomPermission> requiredPermissions() { return EnumSet.of(AxiomPermission.TOOL); }
    @Override public void writeSettings(CompoundTag tag) { brushWidget.writeSettings(tag); }
    @Override public void loadSettings(CompoundTag tag) { brushWidget.loadSettings(tag); }

    private void parseArgs(String raw) {
        if (raw == null || raw.equals(lastRaw)) return;
        lastRaw = raw;
        ignoreMask = raw.contains("$ignoreMask$");
        var newArgs = new ArrayList<Arg>();
        for (String line : raw.split("\r?\n")) {
            var m = RE_ARG.matcher(line);
            var matches = new ArrayList<MatchResult>();
            while (m.find()) {
                String n = m.group(1);
                if (n.equals("brush") || n.equals("once") || n.equals("multi") || n.equals("ignoreMask")) continue;
                matches.add(m.toMatchResult());
            }
            for (var mr : matches) {
                String key = mr.group(1), body = mr.group(2) != null ? mr.group(2).trim() : "";
                try {
                    switch (key) {
                        case "int" -> {
                            String[] p = body.split("\\s*,\\s*", 4); if (p.length < 4) continue;
                            var a = new Arg(ArgType.INT, p[0]);
                            a.intVal = Integer.parseInt(p[1].trim()); a.intMin = Integer.parseInt(p[2].trim()); a.intMax = Integer.parseInt(p[3].trim());
                            a.rawPattern = mr.group(); newArgs.add(a);
                        }
                        case "float" -> {
                            String[] p = body.split("\\s*,\\s*", 4); if (p.length < 4) continue;
                            var a = new Arg(ArgType.FLOAT, p[0]);
                            a.floatVal = Float.parseFloat(p[1].trim()); a.floatMin = Float.parseFloat(p[2].trim()); a.floatMax = Float.parseFloat(p[3].trim());
                            a.rawPattern = mr.group(); newArgs.add(a);
                        }
                        case "boolean" -> {
                            String[] p = body.split("\\s*,\\s*", 2); if (p.length < 2) continue;
                            var a = new Arg(ArgType.BOOL, p[0]);
                            a.boolVal = Boolean.parseBoolean(p[1].trim()); a.rawPattern = mr.group(); newArgs.add(a);
                        }
                        case "blockState" -> {
                            String[] p = body.split("\\s*,\\s*", 2); if (p.length < 2) continue;
                            var a = new Arg(ArgType.BLOCKSTATE, p[0]);
                            a.blockName = p[1].trim(); a.rawPattern = mr.group(); newArgs.add(a);
                        }
                    }
                } catch (NumberFormatException ignored) {
                    MoreScriptIDE.addOutput("[RunTool] " + I18n.get("error.prefix") + ": invalid value in " + mr.group());
                }
            }
        }
        args = newArgs;
    }

    private String resolveScript() {
        String raw = lastRaw;
        for (var a : args) {
            String val = switch (a.type) {
                case INT -> String.valueOf(a.intVal); case FLOAT -> String.valueOf(a.floatVal);
                case BOOL -> String.valueOf(a.boolVal);
                case BLOCKSTATE -> a.blockState != null ? String.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(a.blockState.getVanillaState().getBlock())) : String.valueOf(resolveDefaultBlock(a.blockName));
            };
            raw = raw.replace(a.rawPattern, val);
        }
        raw = raw.replace("$brush$", "").replace("$once$", "").replace("$multi$", "").replace("$ignoreMask$", "");
        return raw;
    }

    private static int resolveDefaultBlock(String name) {
        var id = Identifier.tryParse("minecraft:" + name);
        if (id == null) id = Identifier.tryParse(name);
        Block block = null; if (id != null) block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id).orElse(null).value();
        if (block == null) block = Blocks.STONE;
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(block);
    }

    @Override
    public void displayImguiOptions() {
        String raw = MoreScriptIDE.getCurrentScriptContent();
        parseArgs(raw);

        for (var m : Mode.values()) {
            if (ImGui.radioButton(I18n.get(m.label), mode == m)) mode = m;
            if (ImGui.isItemHovered()) ImGuiSafe.setTooltip(I18n.get(m.hint));
            ImGui.sameLine();
        }
        ImGui.newLine();

        if (mode == Mode.BRUSH) { ImGui.separator(); brushWidget.displayImgui(); }
        if (mode == Mode.MULTI) {
            var n = gizmoList.getGizmos().size();
            ImGui.separator(); ImGuiSafe.text(I18n.get("tool.run.control_points", n));
            if (n == 0) ImGuiSafe.textDisabled(I18n.get("tool.run.hint_multi"));
            boolean v = multiPreview;
            if (ImGui.checkbox(I18n.get("tool.run.live_preview"), v)) multiPreview = !v;
        }

        if (!args.isEmpty()) {
            ImGui.separator();
            for (var a : args) {
                String label = a.name.equals("_") ? "" : a.name;
                switch (a.type) {
                    case INT -> { int[] v = {a.intVal}; ImGui.sliderInt(label, v, a.intMin, a.intMax); a.intVal = v[0]; }
                    case FLOAT -> { float[] v = {a.floatVal}; ImGui.sliderFloat(label, v, a.floatMin, a.floatMax); a.floatVal = v[0]; }
                    case BOOL -> { boolean v = a.boolVal; if (ImGui.checkbox(label, v)) a.boolVal = !v; }
                    case BLOCKSTATE -> {
                        if (a.blockPicker == null) a.blockPicker = new SelectBlockWidget(true);
                        if (a.blockState == null) { var bl = EditorUI.getBlockList(); if (bl.getBlocks().isEmpty()) bl.search(""); for (var e : bl.getBlocks()) { if (a.blockName.equals(e.location().getPath())) { a.blockState = e.state(); break; } } if (a.blockState == null) for (var e : bl.getBlocks()) { if ("stone".equals(e.location().getPath())) { a.blockState = e.state(); break; } } }
                        a.blockState = ImGuiHelper.blockStateWidget(a.blockPicker, a.blockState, label, a.name.hashCode() + 3000);
                    }
                }
            }
        }
    }

    @Override
    public void render(AxiomWorldRenderContext ctx) {
        switch (mode) {
            case BRUSH -> {
                var hit = Tool.raycastBlock();
                if (painting) {
                    if (!Tool.isMouseDown(1)) { painting = false; pathProvider.finish(); if (currentRunner != null) { currentRunner.apply(); currentRunner = null; } }
                    else if (pathProvider != null) {
                        pathProvider.update();
                        if (currentRunner != null) {
                            currentRunner.getRegion().render(ctx, Vec3.ZERO, 0.6f, 0.3f);
                        }
                    }
                }
                if (hit != null) brushWidget.renderPreview(ctx, Vec3.atCenterOf(hit.getBlockPos()), 3);
            }
            case SINGLE -> {
                var hit = Tool.raycastBlock();
                if (hit != null) Tool.renderRaycastOverlay(ctx, hit);
            }
            case MULTI -> {
                gizmoList.updateGizmos(ctx); gizmoList.renderGizmos(ctx);
                drawLines(ctx);
                var hit = Tool.raycastBlock();
                if (hit != null) Tool.renderRaycastOverlay(ctx, hit);
                if (multiPreview && !gizmoList.getGizmos().isEmpty()) {
                    updateMultiPreview();
                    if (previewRunner != null) {
                        previewRunner.getRegion().render(ctx, Vec3.ZERO, 0.5f, 0.2f);
                    }
                }
            }
        }
    }

    private void drawLines(AxiomWorldRenderContext ctx) {
        var gizmos = gizmoList.getGizmos(); if (gizmos.size() < 2) return;
        var ps = ctx.poseStack(); var vcp = VertexConsumerProvider.shared();
        var buf = vcp.begin(com.mojang.blaze3d.PrimitiveTopology.LINES, LINES_FORMAT);
        ps.pushPose(); ps.translate(-ctx.position().x, -ctx.position().y, -ctx.position().z); var entry = ps.last();
        for (int i = 1; i < gizmos.size(); i++) Shapes.line(buf, entry, gizmos.get(i-1).getInterpPosition(), gizmos.get(i).getInterpPosition());
        ps.popPose();
        var mesh = vcp.build();
        var drawBuf = new com.moulberry.axiom.core_rendering.AxiomDrawBuffer(com.moulberry.axiom.core_rendering.AxiomBufferUsage.STATIC_READ);
        drawBuf.upload(mesh);
        AxiomRenderer.setShaderColour(0, 1, 0, 1); AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_WITHOUT_WRITE_DEPTH, null, drawBuf);
        AxiomRenderer.setShaderColour(0, 1, 0, 0.35f); AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_IGNORE_DEPTH, null, drawBuf);
        AxiomRenderer.setShaderColour(1, 1, 1, 1);
    }

    @Override
    public UserAction.ActionResult callAction(UserAction action, Object data) {
        if (mode == Mode.MULTI) {
            switch (action) {
                case LEFT_MOUSE -> { if (gizmoList.leftClick()) return UserAction.ActionResult.USED_STOP; }
                case RIGHT_MOUSE -> { var hit = Tool.raycastBlock(); if (hit != null) gizmoList.addGizmo(Vec3.atCenterOf(hit.getBlockPos())); return UserAction.ActionResult.USED_STOP; }
                case UNDO -> {
                    if (!gizmoList.getGizmos().isEmpty()) {
                        gizmoList.undo();
                        return UserAction.ActionResult.USED_STOP;
                    }
                }
                case REDO -> {
                    if (gizmoList.redo()) {
                        return UserAction.ActionResult.USED_STOP;
                    }
                }
                case DELETE -> {
                    if (!gizmoList.getGizmos().isEmpty()) {
                        gizmoList.delete();
                        return UserAction.ActionResult.USED_STOP;
                    }
                }
                case ENTER -> { if (!gizmoList.getGizmos().isEmpty()) executeMulti(); return UserAction.ActionResult.USED_STOP; }
                default -> { return UserAction.ActionResult.NOT_HANDLED; }
            }
            return UserAction.ActionResult.NOT_HANDLED;
        }
        if (action == UserAction.RIGHT_MOUSE) {
            var hit = Tool.raycastBlock();
            if (hit == null) return UserAction.ActionResult.USED_STOP;
            switch (mode) {
                case BRUSH -> startBrushing();
                case SINGLE -> executeSingle(hit.getBlockPos());
            }
            return UserAction.ActionResult.USED_STOP;
        }
        return UserAction.ActionResult.NOT_HANDLED;
    }

    private boolean checkMask(MaskContext ctx, MaskElement mask, int x, int y, int z) {
        if (ignoreMask || mask == null) return true;
        ctx.reset();
        return mask.test(ctx, x, y, z);
    }

    private void startBrushing() {
        String script = resolveScript(); if (script.isBlank()) return;
        var runner = new ScriptEngine((LuaOutputSink) MoreScriptIDE::addOutput);
        var parts = runner.splitOnce(script); runner.clearStaged();
        boolean hasOnce = parts[1] != null;
        if (hasOnce && !parts[0].isBlank()) { try { runner.run(parts[0]); } catch (Exception e) { MoreScriptIDE.addOutput(I18n.get("error.prefix") + ": " + e.getMessage()); return; } }
        String body = hasOnce ? parts[1] : parts[0];
        var compiledBody = runner.compile(body);
        currentRunner = runner; BrushShape shape = brushWidget.getBrushShape();
        var maskCtx = ignoreMask ? null : new MaskContext(Minecraft.getInstance().level);
        var mask = ignoreMask ? null : MaskManager.getDestMask();
        pathProvider = new AsyncToolPathProvider(new AsyncToolPatherUnique(shape, (TriIntConsumer) (x, y, z) -> {
            if (!checkMask(maskCtx, mask, x, y, z)) return;
            runner.setPos(x, y, z);
            try { var result = runner.runCompiled(compiledBody); if (result != null && !result.isnil() && result.isint()) runner.stageBlock(x, y, z, result.toint()); }
            catch (Exception e) { MoreScriptIDE.addOutput(I18n.get("error.prefix") + ": " + e.getMessage()); }
        }));
        painting = true;
    }

    private void executeSingle(BlockPos pos) {
        if (!ignoreMask) {
            var ctx = new MaskContext(Minecraft.getInstance().level);
            var mask = MaskManager.getDestMask();
            if (!checkMask(ctx, mask, pos.getX(), pos.getY(), pos.getZ())) return;
        }
        String script = resolveScript(); if (script.isBlank()) return;
        var runner = new ScriptEngine((LuaOutputSink) MoreScriptIDE::addOutput);
        runner.setPos(pos.getX(), pos.getY(), pos.getZ()); runner.setIndex(0);
        try { var result = runner.run(script); if (result != null && !result.isnil() && result.isint()) runner.stageBlock(pos.getX(), pos.getY(), pos.getZ(), result.toint()); }
        catch (Exception e) { MoreScriptIDE.addOutput(I18n.get("error.prefix") + ": " + e.getMessage()); return; }
        runner.apply();
    }

    private void executeMulti() {
        String script = resolveScript(); if (script.isBlank()) return;
        var runner = new ScriptEngine((LuaOutputSink) MoreScriptIDE::addOutput);
        var parts = runner.splitOnce(script); runner.clearStaged();
        boolean hasOnce = parts[1] != null;
        if (hasOnce && !parts[0].isBlank()) { try { runner.run(parts[0]); } catch (Exception e) { MoreScriptIDE.addOutput(I18n.get("error.prefix") + ": " + e.getMessage()); return; } }
        String body = hasOnce ? parts[1] : parts[0];
        var compiledBody = runner.compile(body);
        var gizmos = gizmoList.getGizmos();
        var positions = new ArrayList<Vec3>();
        for (var g : gizmos) positions.add(g.getInterpPosition());
        runner.setGizmoPositions(positions);
        var maskCtx = ignoreMask ? null : new MaskContext(Minecraft.getInstance().level);
        var mask = ignoreMask ? null : MaskManager.getDestMask();
        int idx = 0;
        for (var g : gizmos) {
            var v = g.getInterpPosition();
            int ix = (int)Math.floor(v.x), iy = (int)Math.floor(v.y), iz = (int)Math.floor(v.z);
            if (!checkMask(maskCtx, mask, ix, iy, iz)) continue;
            runner.setPos(ix, iy, iz); runner.setIndex(idx++);
            try { var result = runner.runCompiled(compiledBody); if (result != null && !result.isnil() && result.isint()) runner.stageBlock(ix, iy, iz, result.toint()); }
            catch (Exception e) { MoreScriptIDE.addOutput(I18n.get("error.prefix") + ": " + e.getMessage()); return; }
        }
        runner.apply();
        MoreScriptIDE.addOutput(I18n.get("tool.run.executed_count", gizmos.size()));
        while (!gizmoList.getGizmos().isEmpty()) gizmoList.undo();
    }

    private void updateMultiPreview() {
        int hash = gizmoHash();
        if (hash == lastGizmoState && previewRunner != null) return;
        lastGizmoState = hash;

        String script = resolveScript();
        if (script.isBlank()) { previewRunner = null; previewCachedScript = null; return; }

        boolean scriptChanged = !script.equals(previewCachedScript);
        if (scriptChanged) {
            previewCachedScript = script;
            previewRunner = new ScriptEngine((LuaOutputSink) MoreScriptIDE::addOutput);
            var parts = previewRunner.splitOnce(script);
            boolean hasOnce = parts[1] != null;
            if (hasOnce && !parts[0].isBlank()) {
                try { previewRunner.run(parts[0]); } catch (Exception ignored) {}
            }
            String body = hasOnce ? parts[1] : parts[0];
            previewCompiledBody = previewRunner.compile(body);
        }

        previewRunner.clearStaged();
        var gizmos = gizmoList.getGizmos();
        var positions = new ArrayList<Vec3>();
        for (var g : gizmos) positions.add(g.getInterpPosition());
        previewRunner.setGizmoPositions(positions);
        var maskCtx = ignoreMask ? null : new MaskContext(Minecraft.getInstance().level);
        var mask = ignoreMask ? null : MaskManager.getDestMask();
        int idx = 0;
        for (var g : gizmos) {
            var v = g.getInterpPosition();
            int ix = (int)Math.floor(v.x), iy = (int)Math.floor(v.y), iz = (int)Math.floor(v.z);
            if (!checkMask(maskCtx, mask, ix, iy, iz)) continue;
            previewRunner.setPos(ix, iy, iz); previewRunner.setIndex(idx++);
            try { var result = previewRunner.runCompiled(previewCompiledBody); if (result != null && !result.isnil() && result.isint()) { previewRunner.stageBlock(ix, iy, iz, result.toint()); } }
            catch (Exception ignored) {}
        }
    }

    private int gizmoHash() {
        int h = lastRaw.hashCode();
        for (var g : gizmoList.getGizmos()) {
            var v = g.getInterpPosition();
            h = 31 * h + Float.floatToIntBits((float)v.x);
            h = 31 * h + Float.floatToIntBits((float)v.y);
            h = 31 * h + Float.floatToIntBits((float)v.z);
        }
        for (var a : args) {
            h = 31 * h + switch (a.type) {
                case INT -> a.intVal; case FLOAT -> Float.floatToIntBits(a.floatVal);
                case BOOL -> a.boolVal ? 1 : 0; case BLOCKSTATE -> a.blockName.hashCode();
            };
        }
        return h;
    }

    @Override public void reset() { painting = false; pathProvider = null; currentRunner = null; multiPreview = false; previewRunner = null; previewCachedScript = null; }
}
