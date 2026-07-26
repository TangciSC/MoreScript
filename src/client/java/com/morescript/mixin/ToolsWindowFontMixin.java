package com.morescript.mixin;

import com.morescript.client.MoreScriptClient;
import com.moulberry.axiom.editor.windows.ToolsWindow;
import com.moulberry.axiom.tools.Tool;

import imgui.moulberry92.ImGui;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;

import java.util.Objects;

@Mixin(value = ToolsWindow.class, remap = false)
public class ToolsWindowFontMixin {

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/moulberry/axiom/tools/Tool;iconChar()C", shift = At.Shift.AFTER), remap = false)
    private static void renderAfterIconChar(CallbackInfo ci, @Local Tool tool) {
        if (MoreScriptClient.isMoreScriptIcon(tool.iconChar())) {
            ImGui.popFont();
            ImGui.pushFont(MoreScriptClient.icons, MoreScriptClient.icons.getLegacySize());
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Limgui/moulberry92/ImGui;pushFont(Limgui/moulberry92/ImFont;F)V", ordinal = 1, shift = At.Shift.AFTER), remap = false)
    private static void renderAfterPushFont1(CallbackInfo ci, @Local Tool tool) {
        if (MoreScriptClient.isMoreScriptIcon(tool.iconChar())) {
            ImGui.popFont();
            ImGui.pushFont(MoreScriptClient.icons, MoreScriptClient.icons.getLegacySize());
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Limgui/moulberry92/ImGui;pushFont(Limgui/moulberry92/ImFont;F)V", ordinal = 2, shift = At.Shift.AFTER), remap = false)
    private static void renderAfterPushFont2(CallbackInfo ci, @Local Tool tool) {
        if (MoreScriptClient.isMoreScriptIcon(tool.iconChar())) {
            ImGui.popFont();
            ImGui.pushFont(MoreScriptClient.icons, MoreScriptClient.icons.getLegacySize());
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Limgui/moulberry92/ImGui;popFont()V", shift = At.Shift.AFTER), remap = false)
    private static void renderAfterPopFontEnd(CallbackInfo ci) {
        if (Objects.equals(ImGui.getFont().getDebugName(), MoreScriptClient.ICON_FONT_NAME)) {
            ImGui.popFont();
        }
    }
}
