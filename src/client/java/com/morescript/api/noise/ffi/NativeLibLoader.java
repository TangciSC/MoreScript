package com.morescript.api.noise.ffi;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class NativeLibLoader {

    private static volatile boolean noiseLoaded;
    private static volatile boolean voxelLoaded;

    private static String libExt() {
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) return ".dll";
        if (os.contains("mac")) return ".dylib";
        return ".so";
    }

    private static String libPrefix() {
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) return "";
        return "lib";
    }

    private static void loadLib(String libBase, Runnable setFlag) {
        String name = libPrefix() + libBase + libExt();
        String resourcePath = "/native/" + name;
        InputStream in = NativeLibLoader.class.getResourceAsStream(resourcePath);
        if (in == null) {
            System.loadLibrary(libBase);
        } else {
            try {
                Path tmp = Files.createTempFile(libBase + "_", "_" + name);
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                System.load(tmp.toAbsolutePath().toString());
                tmp.toFile().deleteOnExit();
            } catch (Throwable t) {
                System.err.println("[MoreScript] Failed to extract native lib: " + name);
            }
        }
        setFlag.run();
    }

    public static synchronized void ensureLoaded() {
        if (noiseLoaded) return;
        loadLib("noise_jni", () -> noiseLoaded = true);
    }

    public static synchronized void ensureVoxelLoaded() {
        if (voxelLoaded) return;
        loadLib("voxel_jni", () -> voxelLoaded = true);
    }

    public static boolean isLoaded() {
        return noiseLoaded;
    }
}
