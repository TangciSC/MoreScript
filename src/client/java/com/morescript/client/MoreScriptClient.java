package com.morescript.client;


import com.morescript.bootstrap.LuaBootstrapper;
import com.morescript.ide.LuaOutputSink;
import com.morescript.ide.MoreScriptIDE;
import com.morescript.ide.ScriptFileBrowser;
import com.morescript.i18n.I18n;
import com.morescript.tools.ImportTool;
import com.morescript.tools.ModellingTool;
import com.morescript.tools.ShapeTool;
import com.morescript.tools.RunTool;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;

public class MoreScriptClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {

        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.options != null) {
                I18n.setLanguage(mc.options.language);
            }
        } catch (Exception ignored) {}

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                I18n.setLanguage(client.getLanguageManager().getLanguage());
            } catch (Exception ignored) {}
        });

        LuaBootstrapper.setOutputSink(new LuaOutputSink() {
            @Override
            public void onOutput(String message) {
                MoreScriptIDE.addOutput(message);
            }
        });
        ScriptFileBrowser.init();

        registerTools();
    }

    private static void registerTools() {
        try {
            com.moulberry.axiom.tools.ToolManager.addTool(new RunTool());
            System.out.println("[MoreScript] Registered RunTool");
            com.moulberry.axiom.tools.ToolManager.addTool(new ModellingTool());
            System.out.println("[MoreScript] Registered ModellingTool");
            com.moulberry.axiom.tools.ToolManager.addTool(new ShapeTool());
            System.out.println("[MoreScript] Registered ShapeTool");
            com.moulberry.axiom.tools.ToolManager.addTool(new ImportTool());
            System.out.println("[MoreScript] Registered ImportTool");
        } catch (Throwable t) {
            System.err.println("[MoreScript] Failed to register tools: " + t.getMessage());
        }
    }
}
