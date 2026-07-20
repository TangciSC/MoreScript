package com.morescript.ide;

import com.morescript.tools.shared.ImGuiSafe;
import imgui.moulberry92.ImGui;
import imgui.moulberry92.flag.ImGuiCol;
import imgui.moulberry92.flag.ImGuiCond;
import imgui.moulberry92.flag.ImGuiTabBarFlags;
import imgui.moulberry92.type.ImBoolean;

import com.morescript.ide.ImportManager.ImportEntry;
import com.morescript.i18n.I18n;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MoreScriptIDE {

    private static final ImBoolean open = new ImBoolean(false);
    private static boolean firstOpen = true;
    private static final ScriptEditor editor = new ScriptEditor();
    private static Path currentFile;
    private static final List<String> outputMessages = new ArrayList<>();
    private static String activeTab = "编辑器";
    private static long lastAutoSaveTime = System.currentTimeMillis();

    private static final Map<Path, String> fileContentCache = new LinkedHashMap<>();
    private static final Set<Path> dirtyFilesSet = new HashSet<>();

    public static void open() {
        open.set(true);
        if (firstOpen) {
            ScriptFileBrowser.init();
            firstOpen = false;
        }
        ScriptFileBrowser.refresh();
    }

    public static void close() {
        open.set(false);
    }

    public static boolean isOpen() {
        return open.get();
    }

    public static Path getCurrentFile() {
        return currentFile;
    }

    public static void switchToTab(String tab) {
        activeTab = tab;
    }

    public static String getCurrentScriptContent() {
        return editor.getContent();
    }

    public static void openFile(Path file) {
        flushCurrentEditorToCache();

        currentFile = file;
        try {
            String content;
            boolean wasDirty;
            synchronized (fileContentCache) {
                if (fileContentCache.containsKey(file)) {
                    content = fileContentCache.get(file);
                    wasDirty = dirtyFilesSet.contains(file);
                } else {
                    content = Files.readString(file);
                    fileContentCache.put(file, content);
                    wasDirty = false;
                }
            }
            editor.setContent(content);
            if (wasDirty) {
                editor.setDirty(true);
            }
            outputMessages.clear();
            analyzeImports(content);
            addOutput("✓ 已打开: " + file.getFileName());
        } catch (IOException e) {
            addOutput(I18n.get("ide.open_failed", e.getMessage()));
        }
    }

    private static void flushCurrentEditorToCache() {
        if (currentFile == null) return;
        synchronized (fileContentCache) {
            String content = editor.getContent();
            fileContentCache.put(currentFile, content);
            if (editor.isDirty()) {
                dirtyFilesSet.add(currentFile);
            }
        }
    }

    public static void saveFile() {
        if (currentFile == null) return;
        try {
            String content = editor.getContent();
            Files.writeString(currentFile, content);
            editor.markClean();
            synchronized (fileContentCache) {
                fileContentCache.put(currentFile, content);
                dirtyFilesSet.remove(currentFile);
            }
            addOutput(I18n.get("ide.saved", currentFile.getFileName()));
        } catch (IOException e) {
            addOutput(I18n.get("ide.save_failed", e.getMessage()));
        }
    }

    public static void saveAllFiles() {
        flushCurrentEditorToCache();

        List<String> savedNames = new ArrayList<>();
        synchronized (fileContentCache) {
            List<Path> dirtyPaths = new ArrayList<>(dirtyFilesSet);
            for (Path path : dirtyPaths) {
                String content = fileContentCache.get(path);
                if (content == null) continue;
                try {
                    Files.writeString(path, content);
                    savedNames.add(path.getFileName().toString());
                    dirtyFilesSet.remove(path);
                } catch (IOException e) {
                    addOutput(I18n.get("ide.save_failed", e.getMessage()));
                }
            }
        }

        if (currentFile != null && !dirtyFilesSet.contains(currentFile)) {
            editor.markClean();
        }

        if (!savedNames.isEmpty()) {
            addOutput(I18n.get("ide.saved_all", savedNames.size()));
            addOutput(I18n.get("ide.saved", String.join(", ", savedNames)));
        }
    }

    public static void addOutput(String msg) {
        outputMessages.add(msg);
        if (outputMessages.size() > 100) {
            outputMessages.remove(0);
        }
    }

    private static void analyzeImports(String code) {
        List<ImportEntry> entries = ImportManager.parseImports(code);
        List<String> warnings = ImportManager.validateImports(entries);
        if (!entries.isEmpty()) {
            String names = entries.stream().map(ImportEntry::toString).collect(Collectors.joining(", "));
            addOutput(I18n.get("ide.found_imports", names));
        }
        for (String w : warnings) {
            addOutput(w);
        }
    }

    public static String getActiveTab() {
        return activeTab;
    }

    public static void render() {
        if (!isOpen()) return;

        checkAutoSave();

        ImGui.setNextWindowSize(900, 600, ImGuiCond.FirstUseEver);
        ImGui.setNextWindowSizeConstraints(500, 300, Float.MAX_VALUE, Float.MAX_VALUE);
        if (ImGui.begin(I18n.get("ide.title"), open)) {

            float fileBrowserWidth;
            if (ScriptFileBrowser.isCollapsed()) {
                fileBrowserWidth = 22;
            } else {
                fileBrowserWidth = Math.max(160, ImGui.getContentRegionAvailX() * 0.22f);
            }
            float statusBarHeight = 20;

            ImGui.beginChild("##FileBrowser", fileBrowserWidth, -statusBarHeight - 4, true);
            ScriptFileBrowser.render();
            ImGui.endChild();
            ImGui.sameLine();

            ImGui.beginChild("##TabArea", 0, -statusBarHeight - 4, false);

            if (ImGui.beginTabBar("##MainTabs", ImGuiTabBarFlags.None)) {

                if (ImGui.beginTabItem(I18n.get("ide.editor"))) {
                    if (!I18n.get("ide.editor").equals(activeTab)) {
                        activeTab = I18n.get("ide.editor");
                    }
                    renderEditorTab();
                    ImGui.endTabItem();
                }

                if (ImGui.beginTabItem(I18n.get("ide.console"))) {
                    if (!I18n.get("ide.console").equals(activeTab)) {
                        activeTab = I18n.get("ide.console");
                    }
                    renderConsoleTab();
                    ImGui.endTabItem();
                }

                ImGui.endTabBar();
            }

            ImGui.endChild();

            renderStatusBar();
        }
        ImGui.end();
    }

    private static void renderStatusBar() {
        float statusBarHeight = 20;

        StringBuilder sb = new StringBuilder();
        if (currentFile != null) {
            String dirty = editor.isDirty() ? " ●" : "";
            sb.append(String.format("  Ln %d, Col %d  | %s%s",
                editor.getLineCount(), editor.getCol(), currentFile.getFileName(), dirty));

            int extraDirty;
            synchronized (fileContentCache) {
                extraDirty = dirtyFilesSet.size();
                if (currentFile != null && editor.isDirty()) {
                    extraDirty = Math.max(0, extraDirty - 1);
                }
            }
            if (extraDirty > 0) {
                sb.append(" | +").append(extraDirty).append(" ").append(I18n.get("ide.dirty_extra"));
            }

            if (MoreScriptConfig.isAutoSaveEnabled()) {
                sb.append(" [A]");
            }
            sb.append(" | MoreScript API v2");
        } else {
            sb.append(I18n.get("ide.status_no_file"));
        }

        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0.08f, 0.08f, 0.12f, 1.0f);
        ImGui.pushStyleColor(ImGuiCol.Text, 0.5f, 0.5f, 0.55f, 1.0f);
        ImGui.beginChild("##StatusBar", 0, statusBarHeight, false);
        ImGuiSafe.text(sb.toString());
        ImGui.endChild();
        ImGui.popStyleColor(2);
    }

    private static void checkAutoSave() {
        if (!MoreScriptConfig.isAutoSaveEnabled()) {
            lastAutoSaveTime = System.currentTimeMillis();
            return;
        }

        boolean anyDirty;
        synchronized (fileContentCache) {
            anyDirty = !dirtyFilesSet.isEmpty();
        }
        if (!anyDirty) {
            lastAutoSaveTime = System.currentTimeMillis();
            return;
        }

        long now = System.currentTimeMillis();
        long intervalMs = MoreScriptConfig.getAutoSaveIntervalMinutes() * 60L * 1000L;
        if (now - lastAutoSaveTime >= intervalMs) {
            saveAllFiles();
            lastAutoSaveTime = now;
        }
    }

    private static void renderEditorTab() {
        if (currentFile != null) {
            ImGui.pushStyleColor(ImGuiCol.Text, 0.5f, 0.5f, 0.5f, 1.0f);
            ImGuiSafe.text(currentFile.getFileName().toString());
            ImGui.popStyleColor();
            ImGui.sameLine();
            if (editor.isDirty()) {
                ImGui.pushStyleColor(ImGuiCol.Text, 1.0f, 0.85f, 0.0f, 1.0f);
                ImGuiSafe.text("●");
                ImGui.popStyleColor();
                ImGui.sameLine();
            }
        } else {
            ImGuiSafe.textDisabled("(" + I18n.get("ide.no_file") + ")");
        }

        float btnAreaWidth = 200;
        float padX = Math.max(8, ImGui.getContentRegionAvailX() - btnAreaWidth);
        ImGui.setCursorPosX(padX);

        ImGui.pushStyleColor(ImGuiCol.Button, 0.16f, 0.20f, 0.24f, 1.0f);
        ImGui.pushStyleColor(ImGuiCol.ButtonHovered, 0.22f, 0.28f, 0.33f, 1.0f);

        if (ImGui.button(I18n.get("ide.save_all") + "  ")) {
            saveAllFiles();
        }
        ImGui.sameLine();
        if (ImGui.button(I18n.get("ide.save") + "  ")) {
            saveFile();
        }

        ImGui.popStyleColor(2);

        ImGui.spacing();
        ImGui.separator();
        ImGui.spacing();

        editor.render();
    }

    private static void renderConsoleTab() {
        ImGui.pushStyleColor(ImGuiCol.ChildBg, 0.07f, 0.04f, 0.06f, 1.0f);
        float availY = ImGui.getContentRegionAvailY();
        float btnH = 26;
        float scrollH = Math.max(80, availY - btnH - 12);
        ImGui.beginChild("##ConsoleScroll", 0, scrollH, true);
        for (String msg : outputMessages) {
            if (msg.startsWith("错误:") || msg.startsWith("Error:")) {
                ImGui.pushStyleColor(ImGuiCol.Text, 1.0f, 0.3f, 0.3f, 1.0f);
            } else if (msg.startsWith("警告:") || msg.startsWith("Warning:")) {
                ImGui.pushStyleColor(ImGuiCol.Text, 1.0f, 0.8f, 0.2f, 1.0f);
            } else if (msg.startsWith("✓")) {
                ImGui.pushStyleColor(ImGuiCol.Text, 0.3f, 1.0f, 0.3f, 1.0f);
            } else {
                ImGui.pushStyleColor(ImGuiCol.Text, 0.65f, 0.65f, 0.68f, 1.0f);
            }
            ImGuiSafe.textWrapped(msg);
            ImGui.popStyleColor();
        }
        ImGui.endChild();
        ImGui.popStyleColor();

        ImGui.spacing();
        if (ImGui.button(I18n.get("ide.clear_console"))) {
            outputMessages.clear();
        }
    }

    public static boolean isFileDirty(Path path) {
        synchronized (fileContentCache) {
            return dirtyFilesSet.contains(path);
        }
    }
}
