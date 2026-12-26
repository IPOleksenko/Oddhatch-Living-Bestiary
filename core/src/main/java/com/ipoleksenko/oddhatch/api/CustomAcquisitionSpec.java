package com.ipoleksenko.oddhatch.api;

import java.util.Locale;

/**
 * Declarative custom acquisition descriptor loadable from JSON datapacks or registered via API.
 */
public record CustomAcquisitionSpec(
    AcquisitionType type,
    String sourceId,
    double chance,
    boolean requiresRepeatKill
) {
    public enum AcquisitionType {
        NONE("none"),
        LOOT_TABLE("loot_table"),
        BOSS_DROP("boss_drop"),
        STRUCTURE_SPAWN("structure_spawn"),
        RECIPE("recipe"),
        API_HOOK("api_hook");

        private final String serialized;

        AcquisitionType(String serialized) {
            this.serialized = serialized;
        }

        public String getSerialized() {
            return serialized;
        }

        public static AcquisitionType fromSerialized(String value) {
            if (value == null || value.isBlank()) {
                return NONE;
            }
            String lower = value.trim().toLowerCase(Locale.ROOT);
            for (AcquisitionType t : values()) {
                if (t.serialized.equals(lower) || t.name().toLowerCase(Locale.ROOT).equals(lower)) {
                    return t;
                }
            }
            return NONE;
        }
    }

    public CustomAcquisitionSpec {
        type = type == null ? AcquisitionType.NONE : type;
        sourceId = (sourceId == null || sourceId.isBlank()) ? null : sourceId.trim();
        chance = Math.max(0.0, Math.min(1.0, chance));
    }

    public static CustomAcquisitionSpec none() {
        return new CustomAcquisitionSpec(AcquisitionType.NONE, null, 0.0, false);
    }
}
