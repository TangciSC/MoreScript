package com.morescript.bootstrap;

import com.morescript.i18n.I18n;
import com.morescript.ide.LuaOutputSink;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class LuaBootstrapper {

    private static LuaOutputSink outputSink;

    private static final Set<String> importedFiles = new HashSet<>();

    public static void setOutputSink(LuaOutputSink sink) {
        outputSink = sink;
    }

    public static void registerAll(Globals globals) {
        // Clear imported files tracking for this new Globals instance
        // Prevents stale entries from a previous Lua environment
        importedFiles.clear();
        registerImportFunction(globals);
        wrapPrint(globals);
    }

    // ---- Import Lua function: called via import("path") from user scripts ----

    private static void registerImportFunction(Globals globals) {
        globals.set("import", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 1) {
                    throw new LuaError("import requires exactly one argument");
                }
                LuaValue arg = args.arg(1);
                if (!arg.isstring()) {
                    throw new LuaError("import: argument must be a string");
                }
                processImportDirective(arg.tojstring(), globals);
                return LuaValue.NIL;
            }
        });
    }

    private static void processImportDirective(String path, Globals globals) {
        Path scriptsDir = getScriptsDir();
        if (path.equals("*")) {
            importAllRecursively(globals, scriptsDir);
            return;
        }
        String[] parts = path.split("\\.");
        if (parts[parts.length - 1].equals("*")) {
            String[] pathParts = new String[parts.length - 1];
            System.arraycopy(parts, 0, pathParts, 0, parts.length - 1);
            String joined = String.join("/", pathParts);
            Path resolved = scriptsDir.resolve(joined);
            if (Files.isDirectory(resolved)) {
                importAllFilesInDir(globals, resolved);
            } else {
                Path file = scriptsDir.resolve(joined + ".lua");
                if (!Files.exists(file)) {
                    throw new LuaError("import: file not found '" + joined + ".lua'");
                }
                loadLuaFile(globals, file);
            }
            return;
        }
        String joined = String.join("/", parts);
        Path asFile = scriptsDir.resolve(joined + ".lua");
        if (Files.exists(asFile)) {
            loadLuaFile(globals, asFile);
            return;
        }
        if (parts.length >= 2) {
            String[] fileParts = new String[parts.length - 1];
            System.arraycopy(parts, 0, fileParts, 0, parts.length - 1);
            String funcName = parts[parts.length - 1];
            String fileJoined = String.join("/", fileParts);
            Path file = scriptsDir.resolve(fileJoined + ".lua");
            if (!Files.exists(file)) {
                throw new LuaError("import: file not found '" + path + "'");
            }
            loadLuaFile(globals, file);
            LuaValue func = globals.get(funcName);
            if (func.isnil()) {
                throw new LuaError("import: function '" + funcName + "' not found in '" + fileJoined + ".lua'");
            }
            return;
        }
        throw new LuaError("import: invalid path '" + path + "'");
    }

    private static void loadLuaFile(Globals globals, Path file) {
        String absPath = file.toAbsolutePath().normalize().toString();
        synchronized (importedFiles) {
            if (!importedFiles.add(absPath)) return;
        }
        try {
            String code = Files.readString(file);
            globals.load(code).call();
        } catch (IOException e) {
            synchronized (importedFiles) { importedFiles.remove(absPath); }
            throw new LuaError("import: cannot read '" + file.getFileName() + "': " + e.getMessage());
        } catch (RuntimeException e) {
            synchronized (importedFiles) { importedFiles.remove(absPath); }
            throw e;
        }
    }

    private static void importAllFilesInDir(Globals globals, Path dir) {
        if (!Files.isDirectory(dir)) return;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.lua")) {
            for (Path file : stream) {
                loadLuaFile(globals, file);
            }
        } catch (IOException e) {
            throw new LuaError("import: cannot read directory '" + dir.getFileName() + "': " + e.getMessage());
        }
    }

    private static void importAllRecursively(Globals globals, Path root) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            List<Path> dirs = new ArrayList<>();
            for (Path entry : stream) {
                if (Files.isDirectory(entry)) {
                    dirs.add(entry);
                }
            }
            for (Path dir : dirs) {
                importAllFilesInDir(globals, dir);
                importAllRecursively(globals, dir);
            }
        } catch (IOException e) {
            throw new LuaError("import: cannot read directory: " + e.getMessage());
        }
    }

    public static Path getScriptsDir() {
        return Paths.get("config", "morescript", "scripts").toAbsolutePath();
    }

    // ---- Print wrapper ----

    private static void wrapPrint(Globals globals) {
        if (outputSink == null) return;
        LuaValue originalPrint = globals.get("print");
        globals.set("print", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i <= args.narg(); i++) {
                    sb.append(args.arg(i).tojstring());
                }
                outputSink.onOutput(sb.toString());
                var player = net.minecraft.client.Minecraft.getInstance().player;
                if (player != null) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(sb.toString()));
                }
                if (originalPrint != null && !originalPrint.isnil()) {
                    return originalPrint.invoke(args);
                }
                return LuaValue.NIL;
            }
        });
    }
}