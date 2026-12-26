package com.ipoleksenko.oddhatch.data;

import com.google.gson.JsonElement;
import com.ipoleksenko.oddhatch.OddhatchCommon;
import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EntityTameRuleData;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.content.recycler.EggRecyclerBlockEntity;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Loads third-party and user datapack rules from {@code data/<namespace>/oddhatch/entity_rules/*.json}.
 */
public final class OddhatchRuleReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    public static final String DIRECTORY = OddhatchConstants.MOD_ID + "/entity_rules";
    public static final Identifier ID = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "entity_rules");

    public OddhatchRuleReloadListener() {
        super(ExtraCodecs.JSON, FileToIdConverter.json(DIRECTORY));
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<String, EntityTameRuleData> merged = new LinkedHashMap<>();
        for (Map.Entry<Identifier, JsonElement> entry : objects.entrySet()) {
            try {
                if (!entry.getValue().isJsonObject()) continue;
                EntityTameRuleData parsed = EntityRuleJsonCodec.fromJson(entry.getValue().getAsJsonObject());
                merged.merge(parsed.entityId(), parsed, EntityTameRuleData::merge);
            } catch (Exception e) {
                OddhatchCommon.LOGGER.warn("[Oddhatch] Failed to parse datapack rule {}: {}", entry.getKey(), e.getMessage());
            }
        }
        OddhatchApi.replaceDatapackRules(merged);
        EggRecyclerBlockEntity.invalidatePoolCache();
        com.ipoleksenko.oddhatch.platform.PlatformServices.broadcastConfigSync();
        OddhatchCommon.LOGGER.info("[Oddhatch] Loaded {} datapack entity rules.", merged.size());
    }
}
