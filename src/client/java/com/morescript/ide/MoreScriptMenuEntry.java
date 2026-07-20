package com.morescript.ide;

import com.morescript.i18n.I18n;
import imgui.moulberry92.ImGui;

public class MoreScriptMenuEntry {

    public static void render() {
        if (ImGui.beginMenu("MoreScript")) {
            if (ImGui.menuItem("IDE")) {
                MoreScriptIDE.open();
            }
            if (ImGui.menuItem(I18n.get("menu.config"))) {
                MoreScriptConfig.open();
            }
            ImGui.endMenu();
        }
    }
}
