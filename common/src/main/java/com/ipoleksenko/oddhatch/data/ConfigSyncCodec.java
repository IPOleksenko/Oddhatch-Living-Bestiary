package com.ipoleksenko.oddhatch.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ipoleksenko.oddhatch.OddhatchCommon;
import com.ipoleksenko.oddhatch.api.EntityTameRuleData;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.config.OddhatchConfigValidator;
import com.ipoleksenko.oddhatch.core.egg.IncubationCondition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared JSON payload encoder/decoder syncing active server {@link OddhatchConfig},
 * datapack {@code entity_rules}, and datapack {@code incubation_conditions} to clients.
 */
public final class ConfigSyncCodec {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private ConfigSyncCodec() {
    }

    public static String encodeCurrentServerState() {
        JsonObject root = new JsonObject();
        root.add("config", GSON.toJsonTree(OddhatchApi.getConfig()));

        JsonArray rulesArr = new JsonArray();
        for (EntityTameRuleData r : OddhatchApi.getDatapackRuleDataSnapshot()) {
            rulesArr.add(EntityRuleJsonCodec.toJson(r));
        }
        root.add("rules", rulesArr);

        JsonArray condArr = new JsonArray();
        for (IncubationCondition c : OddhatchApi.getDatapackConditionsSnapshot()) {
            condArr.add(IncubationConditionJsonCodec.toJson(c));
        }
        root.add("conditions", condArr);
        return root.toString();
    }

    public static void applyOnClient(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(rawJson).getAsJsonObject();
            if (root.has("config") && root.get("config").isJsonObject()) {
                OddhatchConfig parsed = GSON.fromJson(root.get("config"), OddhatchConfig.class);
                OddhatchApi.bindConfig(OddhatchConfigValidator.validate(parsed).sanitized());
            }
            Map<String, EntityTameRuleData> rules = new LinkedHashMap<>();
            if (root.has("rules") && root.get("rules").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("rules")) {
                    if (el.isJsonObject()) {
                        EntityTameRuleData r = EntityRuleJsonCodec.fromJson(el.getAsJsonObject());
                        rules.merge(r.entityId(), r, EntityTameRuleData::merge);
                    }
                }
            }
            OddhatchApi.replaceDatapackRules(rules);

            List<IncubationCondition> conds = new ArrayList<>();
            if (root.has("conditions") && root.get("conditions").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("conditions")) {
                    if (el.isJsonObject()) {
                        conds.add(IncubationConditionJsonCodec.fromJson(el.getAsJsonObject()));
                    }
                }
            }
            OddhatchApi.replaceDatapackConditions(conds);
        } catch (Throwable t) {
            OddhatchCommon.LOGGER.warn("[Oddhatch] Failed to apply synced server config: {}", t.toString());
        }
    }
}
