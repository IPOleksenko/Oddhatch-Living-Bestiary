package com.ipoleksenko.oddhatch.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Loads, validates, and persists {@code config/oddhatch.json}.
 */
public final class OddhatchConfigStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path configPath;
    private volatile OddhatchConfig activeConfig = OddhatchConfig.createDefault();

    public OddhatchConfigStore(Path configPath) {
        this.configPath = configPath;
    }

    public Path getConfigPath() {
        return configPath;
    }

    public OddhatchConfig getActiveConfig() {
        return activeConfig;
    }

    public void setActiveConfig(OddhatchConfig cfg) {
        this.activeConfig = OddhatchConfigValidator.validate(cfg).sanitized();
    }

    public List<String> loadOrCreate() throws IOException {
        if (!Files.exists(configPath)) {
            if (configPath.getParent() != null) {
                Files.createDirectories(configPath.getParent());
            }
            OddhatchConfig defaults = OddhatchConfig.createDefault();
            Files.writeString(configPath, GSON.toJson(defaults) + "\n", StandardCharsets.UTF_8);
            this.activeConfig = defaults;
            return List.of();
        }
        String json = Files.readString(configPath, StandardCharsets.UTF_8);
        OddhatchConfig parsed = GSON.fromJson(json, OddhatchConfig.class);
        OddhatchConfigValidator.ValidationResult result = OddhatchConfigValidator.validate(parsed);
        this.activeConfig = result.sanitized();
        return result.warnings();
    }

    public void saveActive() throws IOException {
        if (configPath.getParent() != null) {
            Files.createDirectories(configPath.getParent());
        }
        Files.writeString(configPath, GSON.toJson(activeConfig) + "\n", StandardCharsets.UTF_8);
    }

    public static OddhatchConfig parseJson(String json) {
        return OddhatchConfigValidator.validate(GSON.fromJson(json, OddhatchConfig.class)).sanitized();
    }

    public static String toJson(OddhatchConfig cfg) {
        return GSON.toJson(cfg);
    }
}
