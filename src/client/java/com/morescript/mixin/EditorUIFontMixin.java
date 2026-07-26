package com.morescript.mixin;

import com.morescript.client.MoreScriptClient;
import com.moulberry.axiom.editor.EditorUI;

import imgui.moulberry92.ImFontAtlas;
import imgui.moulberry92.ImFontConfig;
import imgui.moulberry92.ImGuiIO;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;

@Mixin(value = EditorUI.class, remap = false)
public class EditorUIFontMixin {

    @Inject(method = "initFonts", at = @At(value = "INVOKE", target = "Limgui/moulberry92/ImFontConfig;setMergeMode(Z)V", ordinal = 1, shift = At.Shift.AFTER), remap = false)
    private static void initFonts(String languageCode, CallbackInfo ci,
                                   @Local ImGuiIO io,
                                   @Local(ordinal = 0) int size,
                                   @Local(ordinal = 0) ImFontConfig fontConfig) {
        fontConfig.setName(MoreScriptClient.ICON_FONT_NAME);

        ImFontAtlas atlas = io.getFonts();
        byte[] fontData = MoreScriptClient.loadFont("moreaxiomicons.ttf");
        MoreScriptClient.icons = atlas.addFontFromMemoryTTF(
            fontData, size * 2, fontConfig, MoreScriptClient.GLYPH_RANGES);
    }
}
