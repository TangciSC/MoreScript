package com.morescript.mixin;

import com.moulberry.axiom.editor.EditorUI;
import com.morescript.client.MoreScriptClient;
import com.morescript.ide.MoreScriptIDE;
import com.morescript.ide.MoreScriptConfig;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EditorUI.class, remap = false)
public class EditorUIRenderMixin {

    @Inject(method = "drawOverlayInternal", at = @At(value = "INVOKE", target = "Limgui/moulberry92/ImGui;render()V", ordinal = 1, shift = At.Shift.BEFORE), remap = false)
    private static void beforeSecondImGuiRender(CallbackInfo ci) {
        MoreScriptIDE.render();
        MoreScriptConfig.render();
    }
}
