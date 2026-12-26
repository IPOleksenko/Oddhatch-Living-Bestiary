package com.ipoleksenko.oddhatch.api;

import java.util.Locale;

/**
 * Source origin of an Odd Egg.
 */
public enum EggOriginType {
    NATURAL("natural"),
    BOSS_DROP("boss_drop"),
    CHEST_LOOT("chest_loot"),
    CRAFTED("crafted"),
    CUSTOM_API("custom_api");

    private final String serializedName;

    EggOriginType(String serializedName) {
        this.serializedName = serializedName;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public static EggOriginType fromSerialized(String value) {
        if (value == null || value.isBlank()) {
            return NATURAL;
        }
        String lower = value.trim().toLowerCase(Locale.ROOT);
        for (EggOriginType type : values()) {
            if (type.serializedName.equals(lower) || type.name().toLowerCase(Locale.ROOT).equals(lower)) {
                return type;
            }
        }
        return NATURAL;
    }
}
