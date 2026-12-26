package com.ipoleksenko.oddhatch.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ipoleksenko.oddhatch.core.egg.IncubationCondition;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * JSON codec for datapack {@code data/<namespace>/oddhatch/incubation_conditions/*.json}.
 * Enables third-party mods and packmakers to declare custom incubation conditions for modded dimensions, biomes, and mobs.
 */
public final class IncubationConditionJsonCodec {
    private IncubationConditionJsonCodec() {
    }

    public static IncubationCondition parse(String json) {
        return fromJson(JsonParser.parseString(json).getAsJsonObject());
    }

    public static IncubationCondition fromJson(JsonObject obj) {
        String id = obj.has("id") ? obj.get("id").getAsString() : "oddhatch:custom";
        String scopeRaw = obj.has("scope") ? obj.get("scope").getAsString().toUpperCase(Locale.ROOT) : "DIMENSION";
        IncubationCondition.TargetScope scope = IncubationCondition.TargetScope.valueOf(scopeRaw);
        String target = obj.get("target").getAsString();

        IncubationCondition.Builder b = IncubationCondition.builder(id, scope, target);
        if (obj.has("preferred_blocks")) b.preferredBlocks(readStringSet(obj.getAsJsonArray("preferred_blocks")));
        if (obj.has("forbidden_blocks")) b.forbiddenBlocks(readStringSet(obj.getAsJsonArray("forbidden_blocks")));
        if (obj.has("preferred_dimensions")) b.preferredDimensions(readStringSet(obj.getAsJsonArray("preferred_dimensions")));
        if (obj.has("forbidden_dimensions")) b.forbiddenDimensions(readStringSet(obj.getAsJsonArray("forbidden_dimensions")));

        Integer minL = obj.has("min_light") && !obj.get("min_light").isJsonNull() ? obj.get("min_light").getAsInt() : null;
        Integer maxL = obj.has("max_light") && !obj.get("max_light").isJsonNull() ? obj.get("max_light").getAsInt() : null;
        if (minL != null || maxL != null) b.lightRange(minL, maxL);

        Integer minY = obj.has("min_y") && !obj.get("min_y").isJsonNull() ? obj.get("min_y").getAsInt() : null;
        Integer maxY = obj.has("max_y") && !obj.get("max_y").isJsonNull() ? obj.get("max_y").getAsInt() : null;
        if (minY != null || maxY != null) b.yRange(minY, maxY);

        double opt = obj.has("optimal_multiplier") ? obj.get("optimal_multiplier").getAsDouble() : 1.5;
        double neu = obj.has("neutral_multiplier") ? obj.get("neutral_multiplier").getAsDouble() : 1.0;
        double bad = obj.has("bad_multiplier") ? obj.get("bad_multiplier").getAsDouble() : 0.10;
        b.multipliers(opt, neu, bad);

        if (obj.has("incubator_bonus")) b.incubatorBonus(obj.get("incubator_bonus").getAsDouble());
        if (obj.has("hint_key")) b.hintKey(obj.get("hint_key").getAsString());
        if (obj.has("priority")) b.priority(obj.get("priority").getAsInt());
        return b.build();
    }

    public static JsonObject toJson(IncubationCondition c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("id", c.id());
        obj.addProperty("scope", c.scope().name().toLowerCase(Locale.ROOT));
        obj.addProperty("target", c.targetId());
        if (!c.preferredBlocks().isEmpty()) obj.add("preferred_blocks", toArray(c.preferredBlocks()));
        if (!c.forbiddenBlocks().isEmpty()) obj.add("forbidden_blocks", toArray(c.forbiddenBlocks()));
        if (!c.preferredDimensions().isEmpty()) obj.add("preferred_dimensions", toArray(c.preferredDimensions()));
        if (!c.forbiddenDimensions().isEmpty()) obj.add("forbidden_dimensions", toArray(c.forbiddenDimensions()));
        if (c.minLightLevel() != null) obj.addProperty("min_light", c.minLightLevel());
        if (c.maxLightLevel() != null) obj.addProperty("max_light", c.maxLightLevel());
        if (c.minY() != null) obj.addProperty("min_y", c.minY());
        if (c.maxY() != null) obj.addProperty("max_y", c.maxY());
        obj.addProperty("optimal_multiplier", c.optimalMultiplier());
        obj.addProperty("neutral_multiplier", c.neutralMultiplier());
        obj.addProperty("bad_multiplier", c.badMultiplier());
        obj.addProperty("incubator_bonus", c.incubatorBonus());
        obj.addProperty("hint_key", c.hintKey());
        obj.addProperty("priority", c.priority());
        return obj;
    }

    private static Set<String> readStringSet(JsonArray arr) {
        Set<String> set = new LinkedHashSet<>();
        if (arr == null) return set;
        for (JsonElement el : arr) {
            if (el != null && el.isJsonPrimitive()) set.add(el.getAsString());
        }
        return set;
    }

    private static JsonArray toArray(Set<String> values) {
        JsonArray arr = new JsonArray();
        values.forEach(arr::add);
        return arr;
    }
}
