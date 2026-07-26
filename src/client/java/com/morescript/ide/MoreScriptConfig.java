package com.morescript.ide;

import com.morescript.i18n.I18n;
import com.morescript.tools.shared.ImGuiSafe;
import imgui.moulberry92.ImGui;
import imgui.moulberry92.flag.ImGuiCond;
import imgui.moulberry92.type.ImBoolean;

public class MoreScriptConfig {

    private static final ImBoolean open = new ImBoolean(false);
    public static final ImBoolean autoSaveEnabled = new ImBoolean(true);
    private static final int[] sliderValue = {5};

    private static final float[] voxelEps = {0.001f};

    private static final float[] shapeWeight = {0.7f};
    public static final ImBoolean paletteExcludeFluid = new ImBoolean(true);
    public static final ImBoolean paletteExcludeGlass = new ImBoolean(true);
    public static final ImBoolean paletteExcludeLuminous = new ImBoolean(true);
    public static final ImBoolean simplifyWireframe = new ImBoolean(false);

    public static void open()  { open.set(true); }
    public static void close() { open.set(false); }
    public static boolean isOpen() { return open.get(); }

    public static boolean isAutoSaveEnabled() { return autoSaveEnabled.get(); }
    public static int getAutoSaveIntervalMinutes() { return sliderValue[0]; }

    public static float getVoxelEps() { return voxelEps[0]; }

    public static float getShapeWeight() { return shapeWeight[0]; }
    public static boolean isPaletteExcludeFluid() { return paletteExcludeFluid.get(); }
    public static boolean isPaletteExcludeGlass() { return paletteExcludeGlass.get(); }
    public static boolean isPaletteExcludeLuminous() { return paletteExcludeLuminous.get(); }
    public static boolean isSimplifyWireframe() { return simplifyWireframe.get(); }

    public static void render() {
        if (!open.get()) return;
        ImGui.setNextWindowSize(380, 180, ImGuiCond.FirstUseEver);
        if (ImGui.begin("MoreScript " + I18n.get("menu.config"), open)) {
            ImGuiSafe.text(I18n.get("config.auto_save"));
            ImGui.sameLine();
            ImGui.checkbox("##autoSaveToggle", autoSaveEnabled);

            if (autoSaveEnabled.get()) {
                ImGui.pushStyleColor(imgui.moulberry92.flag.ImGuiCol.Text, 0.5f, 0.5f, 0.5f, 1.0f);
            } else {
                ImGui.pushStyleColor(imgui.moulberry92.flag.ImGuiCol.Text, 0.3f, 0.3f, 0.3f, 1.0f);
            }
            ImGuiSafe.text(I18n.get("config.interval"));
            ImGui.sameLine();
            ImGui.sliderInt("##intervalSlider", sliderValue, 1, 60);
            ImGui.popStyleColor();

            if (!autoSaveEnabled.get()) {
                ImGuiSafe.textDisabled("(" + I18n.get("config.disabled_hint") + ")");
            }

            ImGui.separator();
            ImGuiSafe.text(I18n.get("config.voxel_eps"));
            ImGui.sliderFloat("##voxelEps", voxelEps, 0.0001f, 0.01f, "%.4f");

            ImGui.separator();
            ImGuiSafe.text(I18n.get("config.coloring_section"));
            ImGuiSafe.textDisabled(I18n.get("config.shape_weight_hint"));
            ImGui.sliderFloat("##shapeWeight", shapeWeight, 0.0f, 1.0f, "%.2f");
            ImGui.checkbox(I18n.get("config.palette_exclude_fluid"), paletteExcludeFluid);
            ImGui.checkbox(I18n.get("config.palette_exclude_glass"), paletteExcludeGlass);
            ImGui.checkbox(I18n.get("config.palette_exclude_luminous"), paletteExcludeLuminous);

            ImGui.separator();
            ImGui.checkbox(I18n.get("config.simplify_wireframe"), simplifyWireframe);
            ImGui.separator();

            ImGui.spacing();
            ImGui.separator();
            ImGui.spacing();
            ImGuiSafe.textDisabled(I18n.get("config.auto_save_note"));
        }
        ImGui.end();
    }
}
