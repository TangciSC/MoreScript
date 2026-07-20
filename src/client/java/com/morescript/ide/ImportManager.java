package com.morescript.ide;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ImportManager {

    public static class ImportEntry {
        public final String path;

        public ImportEntry(String path) {
            this.path = path;
        }

        @Override
        public String toString() {
            return path;
        }
    }

    public static List<ImportEntry> parseImports(String code) {
        List<ImportEntry> entries = new ArrayList<>();
        if (code == null || code.isEmpty()) return entries;
        for (String line : code.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("import ")) {
                String path = trimmed.substring(7).trim();
                // Strip surrounding quotes if present: "path" -> path
                if (path.startsWith("\"") && path.endsWith("\"")) {
                    path = path.substring(1, path.length() - 1);
                }
                if (!path.isEmpty()) {
                    entries.add(new ImportEntry(path));
                }
            }
        }
        return entries;
    }

    public static List<String> validateImports(List<ImportEntry> entries) {
        List<String> warnings = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        Path scriptsDir = getScriptsDir();

        for (ImportEntry entry : entries) {
            String path = entry.path;

            if (path.equals("*")) {
                if (!seen.add("*")) {
                    warnings.add("Warning: duplicate import '" + path + "'");
                }
                continue;
            }

            if (!seen.add(path)) {
                warnings.add("Warning: duplicate import '" + path + "'");
                continue;
            }

            String[] parts = path.split("\\.");

            if (parts[parts.length - 1].equals("*")) {
                String[] pathParts = new String[parts.length - 1];
                System.arraycopy(parts, 0, pathParts, 0, parts.length - 1);
                String joined = String.join("/", pathParts);
                Path resolved = scriptsDir.resolve(joined);

                if (Files.isDirectory(resolved)) {
                    boolean hasLua = false;
                    try (DirectoryStream<Path> stream = Files.newDirectoryStream(resolved, "*.lua")) {
                        if (stream.iterator().hasNext()) hasLua = true;
                    } catch (Exception ignored) {}
                    if (!hasLua) {
                        warnings.add("Warning: no .lua files found in '" + joined + "'");
                    }
                } else {
                    Path file = scriptsDir.resolve(joined + ".lua");
                    if (!Files.exists(file)) {
                        warnings.add("Warning: file not found '" + joined + ".lua'");
                    }
                }
                continue;
            }

            String joined = String.join("/", parts);
            Path asFile = scriptsDir.resolve(joined + ".lua");

            if (Files.exists(asFile)) {
                continue;
            }

            if (parts.length >= 2) {
                String[] fileParts = new String[parts.length - 1];
                System.arraycopy(parts, 0, fileParts, 0, parts.length - 1);
                String fileJoined = String.join("/", fileParts);
                Path file = scriptsDir.resolve(fileJoined + ".lua");

                if (Files.exists(file)) {
                    continue;
                }
            }

            warnings.add("Warning: file not found '" + path + "'");
        }
        return warnings;
    }

    public static Path getScriptsDir() {
        return Paths.get("config", "morescript", "scripts").toAbsolutePath();
    }
}