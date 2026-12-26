package com.ipoleksenko.oddhatch;

import java.util.Set;

/**
 * Shared immutable identifiers and default constants for Oddhatch: Living Bestiary.
 */
public final class OddhatchConstants {
    public static final String MOD_ID = "oddhatch";
    public static final String MOD_NAME = "Oddhatch: Living Bestiary";
    public static final String AUTHOR = "IPOleksenko";
    public static final String VERSION = "1.0.0";
    public static final String CONFIG_FILE_NAME = "oddhatch.json";

    public static final String ID_ODD_EGG = "oddhatch:odd_egg";
    public static final String ID_LIVING_BESTIARY = "oddhatch:living_bestiary";
    public static final String ID_KINBERRY_SEEDS = "oddhatch:kinberry_seeds";
    public static final String ID_KINBERRY_BUSH = "oddhatch:kinberry_bush";
    public static final String ID_KINBERRY = "oddhatch:kinberry";
    public static final String ID_EGG_DATA_COMPONENT = "oddhatch:egg_data";

    public static final String TEXTURE_DEFAULT = "oddhatch:default";
    public static final String TEXTURE_BOSS_ENDER_DRAGON = "oddhatch:boss/ender_dragon";
    public static final String TEXTURE_BOSS_WITHER = "oddhatch:boss/wither";
    public static final String TEXTURE_BOSS_WARDEN = "oddhatch:boss/warden";
    public static final String TEXTURE_BOSS_GUARDIAN = "oddhatch:boss/guardian";
    public static final String TEXTURE_BOSS_ELDER_GUARDIAN = "oddhatch:boss/elder_guardian";

    public static final String ENTITY_ZOMBIE = "minecraft:zombie";
    public static final String ENTITY_GIANT = "minecraft:giant";
    public static final String ENTITY_VILLAGER = "minecraft:villager";
    public static final String ENTITY_ENDER_DRAGON = "minecraft:ender_dragon";
    public static final String ENTITY_WITHER = "minecraft:wither";
    public static final String ENTITY_WARDEN = "minecraft:warden";
    public static final String ENTITY_GUARDIAN = "minecraft:guardian";
    public static final String ENTITY_ELDER_GUARDIAN = "minecraft:elder_guardian";

    /** Non-boss mobs tagged {@code MobCategory.MISC} in vanilla that still belong in Oddhatch. */
    public static final Set<String> SPECIAL_MISC_ENTITIES = Set.of(
        ENTITY_VILLAGER
    );

    public static final Set<String> VANILLA_BOSSES = Set.of(
        ENTITY_ENDER_DRAGON,
        ENTITY_WITHER,
        ENTITY_WARDEN,
        ENTITY_GUARDIAN,
        ENTITY_ELDER_GUARDIAN
    );

    public static final Set<String> DEFAULT_NON_NATURAL_ENTITIES = Set.of(
        ENTITY_ENDER_DRAGON,
        ENTITY_WITHER,
        ENTITY_WARDEN,
        ENTITY_GUARDIAN,
        ENTITY_ELDER_GUARDIAN,
        ENTITY_GIANT
    );

    public static final Set<String> DEFAULT_NATIVE_TAMEABLE = Set.of(
        "minecraft:wolf",
        "minecraft:cat",
        "minecraft:parrot",
        "minecraft:horse",
        "minecraft:donkey",
        "minecraft:mule",
        "minecraft:llama",
        "minecraft:trader_llama",
        "minecraft:camel",
        "minecraft:skeleton_horse",
        "minecraft:zombie_horse"
    );

    public static final double MIN_SAFE_SCALE = 0.15;
    public static final double MAX_SAFE_SCALE = 0.95;

    private OddhatchConstants() {
    }

    public static String namespaceOf(String id) {
        if (id == null || id.isBlank()) {
            return "minecraft";
        }
        int idx = id.indexOf(':');
        return idx > 0 ? id.substring(0, idx) : "minecraft";
    }

    public static String pathOf(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        int idx = id.indexOf(':');
        return idx >= 0 ? id.substring(idx + 1) : id;
    }

    public static String normalizeEntityId(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        String trimmed = id.trim().toLowerCase(java.util.Locale.ROOT);
        return trimmed.contains(":") ? trimmed : "minecraft:" + trimmed;
    }
}
