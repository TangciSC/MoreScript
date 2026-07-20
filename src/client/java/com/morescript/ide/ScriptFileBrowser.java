package com.morescript.ide;

import com.morescript.i18n.I18n;
import com.morescript.tools.shared.ImGuiSafe;
import imgui.moulberry92.ImGui;
import imgui.moulberry92.flag.ImGuiTreeNodeFlags;
import imgui.moulberry92.type.ImString;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ScriptFileBrowser {

    private static Path scriptsDir;
    private static Path defaultDir;
    private static List<Path> files = new ArrayList<>();
    private static ImString newFileNameBuffer = new ImString(256);
    private static boolean showNewFilePopup = false;
    private static boolean needsRefresh = true;
    private static boolean collapsed = false;

    public static boolean isCollapsed() {
        return collapsed;
    }

    public static void init() {
        scriptsDir = Paths.get("config", "morescript", "scripts").toAbsolutePath();
        defaultDir = scriptsDir.resolve("default");
        try {
            Files.createDirectories(defaultDir);
        } catch (IOException ignored) {
        }
    }

    public static Path getScriptsDir() {
        return scriptsDir;
    }

    public static void refresh() {
        needsRefresh = true;
    }

    public static void render() {
        if (collapsed) {
            ImGui.beginChild("##CollapsedBrowser", 20, 0, false);
            if (ImGui.button(">>")) {
                collapsed = false;
            }
            ImGui.endChild();
            return;
        }

        if (ImGui.button("« ")) {
            collapsed = true;
        }
        ImGui.sameLine();
        ImGuiSafe.text(" ");
        ImGui.sameLine();
        if (ImGui.button("+ " + I18n.get("filebrowser.new"))) {
            newFileNameBuffer.set("");
            showNewFilePopup = true;
            ImGui.openPopup("##NewScriptPopup");
        }
        ImGui.sameLine();
        if (ImGui.button(I18n.get("filebrowser.refresh"))) {
            refresh();
        }

        ImGuiSafe.text(I18n.get("filebrowser.files"));
        ImGui.separator();

        if (needsRefresh) {
            files.clear();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(scriptsDir)) {
                for (Path p : stream) {
                    if (Files.isDirectory(p)) {
                        files.add(p);
                        try (DirectoryStream<Path> subStream = Files.newDirectoryStream(p, "*.lua")) {
                            for (Path sub : subStream) {
                                files.add(sub);
                            }
                        } catch (IOException ignored) {
                        }
                    } else if (p.toString().endsWith(".lua")) {
                        files.add(p);
                    }
                }
            } catch (IOException e) {
                try {
                    Files.createDirectories(defaultDir);
                } catch (IOException ignored) {
                }
                MoreScriptIDE.addOutput(I18n.get("filebrowser.dir_recreated"));
                needsRefresh = false;
                return;
            }
            files.sort(Comparator.comparing(Path::toString));
            needsRefresh = false;
        }

        if (files.isEmpty()) {
            ImGuiSafe.textDisabled(I18n.get("filebrowser.no_scripts"));
        }

        ImGui.beginChild("##FileList", 0, 0, false);
        for (Path file : files) {
            if (Files.isDirectory(file)) {
                if (ImGui.treeNodeEx(file.getFileName().toString(), ImGuiTreeNodeFlags.DefaultOpen)) {
                    for (Path child : files) {
                        if (!Files.isDirectory(child) && child.getParent() != null && child.getParent().equals(file)) {
                            String childName = child.getFileName().toString();
                            boolean isSelected = MoreScriptIDE.getCurrentFile() != null
                                && MoreScriptIDE.getCurrentFile().toAbsolutePath().equals(child.toAbsolutePath());
                            if (ImGui.selectable(childName, isSelected)) {
                                MoreScriptIDE.openFile(child);
                                 MoreScriptIDE.switchToTab(I18n.get("ide.editor"));
                            }
                        }
                    }
                    ImGui.treePop();
                }
            } else if (file.toString().endsWith(".lua") && file.getParent() != null && file.getParent().equals(scriptsDir)) {
                String displayName = scriptsDir.relativize(file).toString();
                boolean isSelected = MoreScriptIDE.getCurrentFile() != null
                    && MoreScriptIDE.getCurrentFile().toAbsolutePath().equals(file.toAbsolutePath());
                if (ImGui.selectable(displayName, isSelected)) {
                    MoreScriptIDE.openFile(file);
                    MoreScriptIDE.switchToTab("编辑器");
                }
            }
        }
        ImGui.endChild();

        renderNewFilePopup();
    }

    private static void renderNewFilePopup() {
        if (ImGui.beginPopup("##NewScriptPopup")) {
            ImGuiSafe.text(I18n.get("filebrowser.new_script"));
            ImGui.separator();
            ImGuiSafe.text(I18n.get("filebrowser.filename"));
            ImGui.inputText("##NewFileName", newFileNameBuffer);
            if (ImGui.button(I18n.get("filebrowser.create"))) {
                String name = newFileNameBuffer.get().trim();
                if (!name.isEmpty()) {
                    if (!name.endsWith(".lua")) {
                        name += ".lua";
                    }
                    Path newFile = defaultDir.resolve(name);
                    try {
                        Files.createDirectories(defaultDir);
                        Files.writeString(newFile, "-- New Script\n");
                        MoreScriptIDE.openFile(newFile);
                        refresh();
                        showNewFilePopup = false;
                        ImGui.closeCurrentPopup();
                    } catch (IOException e) {
                        MoreScriptIDE.addOutput(I18n.get("filebrowser.create_failed", e.getMessage()));
                    }
                }
            }
            ImGui.sameLine();
            if (ImGui.button(I18n.get("filebrowser.cancel"))) {
                showNewFilePopup = false;
                ImGui.closeCurrentPopup();
            }
            ImGui.endPopup();
        }
    }
}