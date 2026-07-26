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

import imgui.moulberry92.ImFont;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.MissingResourceException;

public class MoreScriptClient implements ClientModInitializer {

    public static final String ICON_FONT_NAME = "MoreScript Icons";
    public static final short[] GLYPH_RANGES = { (short)0xE930, (short)0xE934, 0 };
    public static ImFont icons;

    @Override
    public void onInitializeClient() {

        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.options != null) {
                I18n.setLanguage(mc.getLanguageManager().getSelected());
            }
        } catch (Exception ignored) {}

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try {
                I18n.setLanguage(client.getLanguageManager().getSelected());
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

    public static byte[] loadFont(String fileName) {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        Identifier identifier = Identifier.fromNamespaceAndPath("morescript", fileName);
        Resource resource = resourceManager.getResource(identifier)
            .orElseThrow(() -> new MissingResourceException("Font " + fileName + " not found", "Font", ""));
        try (InputStream is = resource.open()) {
            return is.readAllBytes();
        } catch (Exception e) {
            throw new RuntimeException("Failed to load font: " + fileName, e);
        }
    }

    public static boolean isMoreScriptIcon(char c) {
        return c == 0xE930 || c == 0xE931 || c == 0xE932 || c == 0xE933;
    }

    private static void registerTools() {
        try {
            com.moulberry.axiom.tools.ToolManager.addTool(new RunTool((char)0xE930));
            System.out.println("[MoreScript] Registered RunTool");
            com.moulberry.axiom.tools.ToolManager.addTool(new ModellingTool((char)0xE931));
            System.out.println("[MoreScript] Registered ModellingTool");
            com.moulberry.axiom.tools.ToolManager.addTool(new ShapeTool((char)0xE932));
            System.out.println("[MoreScript] Registered ShapeTool");
            com.moulberry.axiom.tools.ToolManager.addTool(new ImportTool((char)0xE933));
            System.out.println("[MoreScript] Registered ImportTool");
        } catch (Throwable t) {
            System.err.println("[MoreScript] Failed to register tools: " + t.getMessage());
        }
    }
}
