package com.ipoleksenko.oddhatch.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ipoleksenko.oddhatch.api.CustomAcquisitionSpec;
import com.ipoleksenko.oddhatch.api.EntityTameRuleData;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure Java JSON parser/serializer for datapack {@code entity_rules/*.json}.
 */
public final class EntityRuleJsonCodec {
    private EntityRuleJsonCodec() {
    }

    public static EntityTameRuleData parse(String json) {
        JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
        return fromJson(obj);
    }

    public static EntityTameRuleData fromJson(JsonObject obj) {
        if (!obj.has("entity") || obj.get("entity").isJsonNull()) {
            throw new IllegalArgumentException("Oddhatch entity rule missing required field 'entity'");
        }
        String entityId = obj.get("entity").getAsString();
        EntityTameRuleData.Builder b = EntityTameRuleData.builder(entityId);

        if (obj.has("tameable")) b.tameable(obj.get("tameable").getAsBoolean());
        if (obj.has("weight_multiplier")) b.weightMultiplier(obj.get("weight_multiplier").getAsDouble());
        if (obj.has("egg_texture") && !obj.get("egg_texture").isJsonNull()) b.eggTexture(obj.get("egg_texture").getAsString());
        if (obj.has("scale_override") && !obj.get("scale_override").isJsonNull()) b.scaleOverride(obj.get("scale_override").getAsDouble());
        if (obj.has("hatch_time_multiplier")) b.hatchTimeMultiplier(obj.get("hatch_time_multiplier").getAsDouble());
        if (obj.has("boss")) b.boss(obj.get("boss").getAsBoolean());
        if (obj.has("native_tameable")) b.nativeTameable(obj.get("native_tameable").getAsBoolean());
        if (obj.has("exclude_from_natural_pool")) b.excludeFromNaturalPool(obj.get("exclude_from_natural_pool").getAsBoolean());
        if (obj.has("acquisition_note") && !obj.get("acquisition_note").isJsonNull()) b.acquisitionNote(obj.get("acquisition_note").getAsString());
        if (obj.has("priority")) b.priority(obj.get("priority").getAsInt());

        if (obj.has("variants") && obj.get("variants").isJsonArray()) {
            List<String> vars = new ArrayList<>();
            for (JsonElement el : obj.getAsJsonArray("variants")) {
                if (el != null && el.isJsonPrimitive()) {
                    vars.add(el.getAsString());
                }
            }
            b.variants(vars);
        }

        if (obj.has("tame_items") && obj.get("tame_items").isJsonArray()) {
            List<String> items = new ArrayList<>();
            for (JsonElement el : obj.getAsJsonArray("tame_items")) {
                if (el != null && el.isJsonPrimitive()) {
                    items.add(el.getAsString());
                }
            }
            b.tameItems(items);
        }

        if (obj.has("tame_feeds_required") && !obj.get("tame_feeds_required").isJsonNull()) {
            b.tameFeedsRequired(obj.get("tame_feeds_required").getAsInt());
        }

        if (obj.has("custom_acquisition") && obj.get("custom_acquisition").isJsonObject()) {
            JsonObject ca = obj.getAsJsonObject("custom_acquisition");
            CustomAcquisitionSpec.AcquisitionType type = ca.has("type")
                ? CustomAcquisitionSpec.AcquisitionType.fromSerialized(ca.get("type").getAsString())
                : CustomAcquisitionSpec.AcquisitionType.NONE;
            String sourceId = ca.has("source_id") && !ca.get("source_id").isJsonNull() ? ca.get("source_id").getAsString() : null;
            double chance = ca.has("chance") ? ca.get("chance").getAsDouble() : 0.0;
            boolean repeat = ca.has("requires_repeat_kill") && ca.get("requires_repeat_kill").getAsBoolean();
            b.customAcquisition(new CustomAcquisitionSpec(type, sourceId, chance, repeat));
        }

        return b.build();
    }

    public static JsonObject toJson(EntityTameRuleData rule) {
        JsonObject obj = new JsonObject();
        obj.addProperty("entity", rule.entityId());
        obj.addProperty("tameable", rule.tameable());
        obj.addProperty("weight_multiplier", rule.weightMultiplier());
        rule.eggTexture().ifPresent(t -> obj.addProperty("egg_texture", t));
        rule.scaleOverride().ifPresent(s -> obj.addProperty("scale_override", s));
        obj.addProperty("hatch_time_multiplier", rule.hatchTimeMultiplier());
        obj.addProperty("boss", rule.boss());
        obj.addProperty("native_tameable", rule.nativeTameable());
        obj.addProperty("exclude_from_natural_pool", rule.excludeFromNaturalPool());
        if (!rule.variants().isEmpty()) {
            JsonArray arr = new JsonArray();
            rule.variants().forEach(arr::add);
            obj.add("variants", arr);
        }
        if (!rule.tameItems().isEmpty()) {
            JsonArray items = new JsonArray();
            rule.tameItems().forEach(items::add);
            obj.add("tame_items", items);
        }
        rule.tameFeedsRequired().ifPresent(n -> obj.addProperty("tame_feeds_required", n));
        rule.acquisitionNote().ifPresent(n -> obj.addProperty("acquisition_note", n));
        if (rule.customAcquisition().type() != CustomAcquisitionSpec.AcquisitionType.NONE) {
            JsonObject ca = new JsonObject();
            ca.addProperty("type", rule.customAcquisition().type().getSerialized());
            if (rule.customAcquisition().sourceId() != null) {
                ca.addProperty("source_id", rule.customAcquisition().sourceId());
            }
            ca.addProperty("chance", rule.customAcquisition().chance());
            if (rule.customAcquisition().requiresRepeatKill()) {
                ca.addProperty("requires_repeat_kill", true);
            }
            obj.add("custom_acquisition", ca);
        }
        obj.addProperty("priority", rule.priority());
        return obj;
    }
}
