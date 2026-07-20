package com.morescript.mixin;

import com.moulberry.axiom.editor.windows.MainMenuBar;
import com.morescript.ide.MoreScriptMenuEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MainMenuBar.class, remap = false)
public class MainMenuBarMixin {

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Limgui/moulberry92/ImGui;endMainMenuBar()V", shift = At.Shift.BEFORE), remap = false)
    private static void beforeEndMainMenuBar(CallbackInfo ci) {
        MoreScriptMenuEntry.render();
    }
}
