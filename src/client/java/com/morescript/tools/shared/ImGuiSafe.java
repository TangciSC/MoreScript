package com.morescript.tools.shared;

import imgui.moulberry92.ImGui;

/**
 * Safe wrappers for ImGui printf-style text functions.
 * ImGui::Text/TextDisabled/SetTooltip treat '%' as a format specifier in native
 * code; passing strings containing literal '%' (e.g. formatted percentages or
 * translations) causes undefined behavior and JVM crashes. Always route display
 * text through these helpers.
 */
public final class ImGuiSafe {

    public static void text(String s) {
        ImGui.textUnformatted(s == null ? "" : s);
    }

    public static void textDisabled(String s) {
        ImGui.textDisabled(escape(s));
    }

    public static void textWrapped(String s) {
        ImGui.textWrapped(escape(s));
    }

    public static void setTooltip(String s) {
        ImGui.setTooltip(escape(s));
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("%", "%%");
    }

    private ImGuiSafe() {}
}
