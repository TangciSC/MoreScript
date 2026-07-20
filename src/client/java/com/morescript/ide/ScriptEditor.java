package com.morescript.ide;
 
import com.moulberry.axiom.editor.EditorUI;
import imgui.moulberry92.ImGui;
import imgui.moulberry92.extension.texteditor.TextEditor;
import imgui.moulberry92.extension.texteditor.TextEditorLanguage;
import imgui.moulberry92.flag.ImGuiCol;

public class ScriptEditor {

    private final TextEditor editor;
    private String lastContent = "";
    private boolean dirty = false;
    private int lineCount = 1;
    private int col = 1;

    public ScriptEditor() {
        this.editor = new TextEditor();
        this.editor.setLanguage(TextEditorLanguage.Lua());
        this.editor.setShowWhitespacesEnabled(false);
        this.editor.setTabSize(4);
        this.editor.setAutoIndentEnabled(true);
        this.editor.setDarkPalette();
        this.editor.setShowLineNumbersEnabled(true);
    }

    public boolean setContent(String content) {
        editor.setText(content != null ? content : "");
        lastContent = content != null ? content : "";
        dirty = false;
        updateCursorInfo();
        return true;
    }

    public String getContent() { return editor.getText(); }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }
    public void setDirty(boolean d) { dirty = d; }
    public int getLineCount() { return lineCount; }
    public int getCol() { return col; }

    private void updateCursorInfo() {
        String text = editor.getText();
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') lines++;
        }
        lineCount = Math.max(lines, 1);
    }

    public void render() {
        float availW = ImGui.getContentRegionAvailX();
        float availH = Math.max(60, ImGui.getContentRegionAvailY() - 8);

        ImGui.pushStyleColor(ImGuiCol.FrameBg, 0.07f, 0.07f, 0.09f, 1.0f);
        ImGui.beginChild("##EditorPane", 0, availH, true);

        if (EditorUI.monospace != null) {
            ImGui.pushFont(EditorUI.monospace, EditorUI.monospace.getLegacySize());
        }

        editor.render("##ScriptEditor");

        if (EditorUI.monospace != null) {
            ImGui.popFont();
        }

        ImGui.endChild();
        ImGui.popStyleColor();

        String current = editor.getText();
        if (!current.equals(lastContent)) {
            dirty = true;
            lastContent = current;
        }
        updateCursorInfo();
    }
}
