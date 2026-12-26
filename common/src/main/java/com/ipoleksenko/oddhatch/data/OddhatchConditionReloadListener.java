package com.ipoleksenko.oddhatch.data;

import com.google.gson.JsonElement;
import com.ipoleksenko.oddhatch.OddhatchCommon;
import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.core.egg.IncubationCondition;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Loads datapack incubation conditions from {@code data/<namespace>/oddhatch/incubation_conditions/*.json}.
 */
public final class OddhatchConditionReloadListener extends SimpleJsonResourceReloadListener<JsonElement> {
    public static final String DIRECTORY = OddhatchConstants.MOD_ID + "/incubation_conditions";
    public static final Identifier ID = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "incubation_conditions");

    public OddhatchConditionReloadListener() {
        super(ExtraCodecs.JSON, FileToIdConverter.json(DIRECTORY));
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> objects, ResourceManager resourceManager, ProfilerFiller profiler) {
        List<IncubationCondition> list = new ArrayList<>();
        for (Map.Entry<Identifier, JsonElement> e : objects.entrySet()) {
            try {
                if (!e.getValue().isJsonObject()) continue;
                list.add(IncubationConditionJsonCodec.fromJson(e.getValue().getAsJsonObject()));
            } catch (Exception ex) {
                OddhatchCommon.LOGGER.warn("[Oddhatch] Failed to parse incubation condition {}: {}", e.getKey(), ex.getMessage());
            }
        }
        OddhatchApi.replaceDatapackConditions(list);
        com.ipoleksenko.oddhatch.platform.PlatformServices.broadcastConfigSync();
        OddhatchCommon.LOGGER.info("[Oddhatch] Loaded {} datapack incubation conditions.", list.size());
    }
}
