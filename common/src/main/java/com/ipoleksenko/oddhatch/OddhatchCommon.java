package com.ipoleksenko.oddhatch;

import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.config.OddhatchConfigStore;
import com.ipoleksenko.oddhatch.platform.PlatformServices;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;

/**
 * Shared bootstrap executed by both Fabric and Forge entrypoints.
 */
public final class OddhatchCommon {
    public static final Logger LOGGER = LoggerFactory.getLogger(OddhatchConstants.MOD_NAME);
    private static volatile OddhatchConfigStore configStore;

    private OddhatchCommon() {
    }

    public static void init() {
        Path cfgPath = PlatformServices.getConfigDir().resolve(OddhatchConstants.CONFIG_FILE_NAME);
        configStore = new OddhatchConfigStore(cfgPath);
        reloadConfig();
        LOGGER.info("[Oddhatch] Initialized {} v{} by {} on {}",
            OddhatchConstants.MOD_NAME, OddhatchConstants.VERSION, OddhatchConstants.AUTHOR, PlatformServices.getLoaderName());
    }

    public static OddhatchConfigStore getConfigStore() {
        return configStore;
    }

    public static List<String> reloadConfig() {
        if (configStore == null) {
            configStore = new OddhatchConfigStore(PlatformServices.getConfigDir().resolve(OddhatchConstants.CONFIG_FILE_NAME));
        }
        try {
            List<String> warnings = configStore.loadOrCreate();
            OddhatchApi.bindConfig(configStore.getActiveConfig());
            PlatformServices.broadcastConfigSync();
            for (String w : warnings) {
                LOGGER.warn("[Oddhatch] Config warning: {}", w);
            }
            return warnings;
        } catch (Exception e) {
            LOGGER.error("[Oddhatch] Failed to load config {}; using defaults.", configStore.getConfigPath(), e);
            return List.of("Failed to load config: " + e.getMessage());
        }
    }
}
