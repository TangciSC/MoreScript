package com.morescript.i18n;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class I18n {
    private static final Logger LOGGER = LoggerFactory.getLogger("morescript-i18n");
    private static final Gson GSON = new Gson();
    private static final Map<String, String> translations = new HashMap<>();
    private static final Map<String, String> fallback = new HashMap<>();
    private static String currentLang = "zh_cn";

    private I18n() {}

    public static void setLanguage(String lang) {
        if (lang == null) return;
        String normalized = lang.toLowerCase(Locale.ROOT);
        if (normalized.equals(currentLang)) return;
        currentLang = normalized;
        LOGGER.info("MoreScript language set to: {}", currentLang);
        load(currentLang);
    }

    public static String get(String key) {
        String value = translations.get(key);
        if (value != null) return value;
        value = fallback.get(key);
        if (value != null) return value;
        LOGGER.debug("Missing translation for key: {}", key);
        return key;
    }

    public static String get(String key, Object... args) {
        String template = get(key);
        try {
            return String.format(template, args);
        } catch (Exception e) {
            return template;
        }
    }

    public static String getCurrentLanguage() {
        return currentLang;
    }

    private static void load(String lang) {
        Map<String, String> loaded = loadFile("/assets/morescript/lang/" + lang + ".json");
        translations.clear();
        translations.putAll(loaded);
        LOGGER.info("Loaded {} translations for '{}'", translations.size(), lang);
    }

    private static Map<String, String> loadFile(String path) {
        try (Reader reader = new InputStreamReader(
                I18n.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            java.lang.reflect.Type type = new TypeToken<Map<String, String>>(){}.getType();
            Map<String, String> map = GSON.fromJson(reader, type);
            if (map != null) return map;
        } catch (Exception e) {
            LOGGER.warn("Failed to load language file: {} ({})", path, e.getMessage());
        }
        return new HashMap<>();
    }

    static {
        fallback.putAll(loadFile("/assets/morescript/lang/en_us.json"));
        load("en_us");
        currentLang = "en_us";
    }
}