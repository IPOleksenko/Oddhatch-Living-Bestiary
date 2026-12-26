package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.Map;
import java.util.Set;

/**
 * Evaluates incubation speed multiplier based on egg origin dimension, biome, or entity ID
 * against the egg's current world surroundings (nearby blocks, light, elevation, dimension, Incubator).
 * <p>
 * Poor or mismatched conditions slow hatching down to {@code 0.10x}.
 */
public final class IncubationConditionEvaluator {
    private IncubationConditionEvaluator() {
    }

    public static final IncubationCondition NETHER_HEAT = IncubationCondition.builder(
            "oddhatch:builtin/nether_heat", IncubationCondition.TargetScope.DIMENSION, "minecraft:the_nether")
        .preferredBlocks(Set.of("minecraft:lava", "minecraft:magma_block", "minecraft:fire", "minecraft:soul_fire", "minecraft:netherrack", "minecraft:basalt", "minecraft:blackstone", "minecraft:soul_sand"))
        .forbiddenBlocks(Set.of("minecraft:water", "minecraft:ice", "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:snow", "minecraft:snow_block", "minecraft:powder_snow"))
        .multipliers(1.5, 0.75, 0.10)
        .incubatorBonus(1.35)
        .hintKey("oddhatch.condition.nether_heat")
        .priority(10)
        .build();

    public static final IncubationCondition END_VOID = IncubationCondition.builder(
            "oddhatch:builtin/end_void", IncubationCondition.TargetScope.DIMENSION, "minecraft:the_end")
        .preferredBlocks(Set.of("minecraft:end_stone", "minecraft:end_stone_bricks", "minecraft:purpur_block", "minecraft:obsidian", "minecraft:crying_obsidian", "minecraft:chorus_plant"))
        .forbiddenBlocks(Set.of("minecraft:water", "minecraft:lava"))
        .multipliers(1.5, 0.75, 0.10)
        .incubatorBonus(1.35)
        .hintKey("oddhatch.condition.end_void")
        .priority(10)
        .build();

    public static final IncubationCondition DEEP_DARK = IncubationCondition.builder(
            "oddhatch:builtin/deep_dark", IncubationCondition.TargetScope.BIOME, "minecraft:deep_dark")
        .preferredBlocks(Set.of("minecraft:sculk", "minecraft:sculk_vein", "minecraft:sculk_catalyst", "minecraft:sculk_shrieker", "minecraft:deepslate", "minecraft:reinforced_deepslate"))
        .forbiddenBlocks(Set.of("minecraft:glowstone", "minecraft:sea_lantern", "minecraft:torch", "minecraft:lantern"))
        .lightRange(0, 4)
        .multipliers(1.5, 0.7, 0.10)
        .incubatorBonus(1.35)
        .hintKey("oddhatch.condition.deep_dark")
        .priority(20)
        .build();

    public static final IncubationCondition AQUATIC = IncubationCondition.builder(
            "oddhatch:builtin/aquatic", IncubationCondition.TargetScope.BIOME, "minecraft:ocean")
        .preferredBlocks(Set.of("minecraft:water", "minecraft:prismarine", "minecraft:prismarine_bricks", "minecraft:dark_prismarine", "minecraft:sea_lantern", "minecraft:kelp", "minecraft:sponge"))
        .forbiddenBlocks(Set.of("minecraft:lava", "minecraft:magma_block", "minecraft:fire", "minecraft:netherrack"))
        .forbiddenDimensions(Set.of("minecraft:the_nether"))
        .multipliers(1.5, 0.75, 0.10)
        .incubatorBonus(1.35)
        .hintKey("oddhatch.condition.aquatic")
        .priority(20)
        .build();

    public static final IncubationCondition COLD_FROST = IncubationCondition.builder(
            "oddhatch:builtin/cold_frost", IncubationCondition.TargetScope.BIOME, "minecraft:snowy_plains")
        .preferredBlocks(Set.of("minecraft:snow", "minecraft:snow_block", "minecraft:ice", "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:powder_snow"))
        .forbiddenBlocks(Set.of("minecraft:lava", "minecraft:magma_block", "minecraft:fire", "minecraft:sand"))
        .forbiddenDimensions(Set.of("minecraft:the_nether"))
        .multipliers(1.5, 0.75, 0.10)
        .incubatorBonus(1.35)
        .hintKey("oddhatch.condition.cold_frost")
        .priority(20)
        .build();

    public static final IncubationCondition ARID_SAND = IncubationCondition.builder(
            "oddhatch:builtin/arid_sand", IncubationCondition.TargetScope.BIOME, "minecraft:desert")
        .preferredBlocks(Set.of("minecraft:sand", "minecraft:red_sand", "minecraft:sandstone", "minecraft:terracotta", "minecraft:cactus"))
        .forbiddenBlocks(Set.of("minecraft:ice", "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:snow_block"))
        .lightRange(10, 15)
        .multipliers(1.5, 0.85, 0.10)
        .incubatorBonus(1.35)
        .hintKey("oddhatch.condition.arid_sand")
        .priority(20)
        .build();

    public static final IncubationCondition MUSHROOM = IncubationCondition.builder(
            "oddhatch:builtin/mushroom", IncubationCondition.TargetScope.BIOME, "minecraft:mushroom_fields")
        .preferredBlocks(Set.of("minecraft:mycelium", "minecraft:red_mushroom_block", "minecraft:brown_mushroom_block", "minecraft:red_mushroom", "minecraft:brown_mushroom"))
        .forbiddenBlocks(Set.of("minecraft:lava", "minecraft:magma_block"))
        .multipliers(1.5, 0.9, 0.10)
        .incubatorBonus(1.35)
        .hintKey("oddhatch.condition.mushroom")
        .priority(20)
        .build();

    public static final IncubationCondition TEMPERATE_OVERWORLD = IncubationCondition.builder(
            "oddhatch:builtin/temperate", IncubationCondition.TargetScope.DIMENSION, "minecraft:overworld")
        .preferredBlocks(Set.of("minecraft:grass_block", "minecraft:moss_block", "minecraft:dirt", "minecraft:oak_leaves", "minecraft:hay_block"))
        .forbiddenBlocks(Set.of("minecraft:lava", "minecraft:netherrack"))
        .forbiddenDimensions(Set.of("minecraft:the_nether", "minecraft:the_end"))
        .multipliers(1.4, 1.0, 0.10)
        .incubatorBonus(1.35)
        .hintKey("oddhatch.condition.temperate")
        .priority(5)
        .build();

    public static IncubationCondition selectCondition(
        IncubationEnvironmentSnapshot env,
        Map<String, IncubationCondition> entityConditions,
        Map<String, IncubationCondition> biomeConditions,
        Map<String, IncubationCondition> dimensionConditions
    ) {
        if (entityConditions != null && entityConditions.containsKey(env.eggEntityId())) {
            return entityConditions.get(env.eggEntityId());
        }
        if (biomeConditions != null && biomeConditions.containsKey(env.eggOriginBiome())) {
            return biomeConditions.get(env.eggOriginBiome());
        }
        if (dimensionConditions != null && dimensionConditions.containsKey(env.eggOriginDimension())) {
            return dimensionConditions.get(env.eggOriginDimension());
        }
        return selectBuiltinFallback(env);
    }

    public static IncubationCondition selectBuiltinFallback(IncubationEnvironmentSnapshot env) {
        String id = env.eggEntityId();
        String biome = env.eggOriginBiome();
        String dim = env.eggOriginDimension();

        if (id.equals(OddhatchConstants.ENTITY_WARDEN) || biome.contains("deep_dark")) return DEEP_DARK;
        if (id.equals(OddhatchConstants.ENTITY_WITHER) || dim.equals("minecraft:the_nether")
            || id.equals("minecraft:blaze") || id.equals("minecraft:ghast") || id.equals("minecraft:strider")
            || id.equals("minecraft:piglin") || id.equals("minecraft:hoglin") || id.equals("minecraft:magma_cube")) {
            return NETHER_HEAT;
        }
        if (id.equals(OddhatchConstants.ENTITY_ENDER_DRAGON) || dim.equals("minecraft:the_end")
            || id.equals("minecraft:shulker") || id.equals("minecraft:endermite")) {
            return END_VOID;
        }
        if (id.equals(OddhatchConstants.ENTITY_GUARDIAN) || id.equals(OddhatchConstants.ENTITY_ELDER_GUARDIAN)
            || id.equals("minecraft:axolotl") || id.equals("minecraft:dolphin") || id.equals("minecraft:squid")
            || id.equals("minecraft:cod") || id.equals("minecraft:salmon") || id.equals("minecraft:nautilus")
            || biome.contains("ocean") || biome.contains("river")) {
            return AQUATIC;
        }
        if (id.equals("minecraft:polar_bear") || id.equals("minecraft:stray")
            || biome.contains("snow") || biome.contains("frozen") || biome.contains("ice") || biome.contains("glacier")) {
            return COLD_FROST;
        }
        if (id.equals("minecraft:camel") || id.equals("minecraft:husk") || id.equals("minecraft:parched")
            || biome.contains("desert") || biome.contains("badlands")) {
            return ARID_SAND;
        }
        if (id.equals("minecraft:mooshroom") || biome.contains("mushroom")) {
            return MUSHROOM;
        }
        return TEMPERATE_OVERWORLD;
    }

    public static IncubationConditionResult evaluate(IncubationEnvironmentSnapshot env, IncubationCondition condition) {
        if (condition == null) {
            double mult = env.insideIncubator() ? 1.35 : 1.0;
            return new IncubationConditionResult(IncubationConditionResult.Rating.GOOD, mult, "oddhatch:default", "oddhatch.condition.neutral", "neutral");
        }

        boolean inForbiddenDim = !condition.forbiddenDimensions().isEmpty()
            && condition.forbiddenDimensions().contains(env.currentDimension());
        boolean inPreferredDim = condition.preferredDimensions().isEmpty()
            || condition.preferredDimensions().contains(env.currentDimension());

        boolean hasForbiddenBlock = matchesAny(env.nearbyBlocks(), condition.forbiddenBlocks());
        boolean hasPreferredBlock = matchesAny(env.nearbyBlocks(), condition.preferredBlocks());

        boolean badLight = (condition.minLightLevel() != null && env.lightLevel() < condition.minLightLevel())
            || (condition.maxLightLevel() != null && env.lightLevel() > condition.maxLightLevel());
        boolean badY = (condition.minY() != null && env.posY() < condition.minY())
            || (condition.maxY() != null && env.posY() > condition.maxY());

        if (inForbiddenDim || hasForbiddenBlock || badLight || badY) {
            String reason = inForbiddenDim ? "forbidden_dimension" : (hasForbiddenBlock ? "forbidden_block" : (badLight ? "bad_light" : "bad_elevation"));
            double mult = condition.badMultiplier();
            return new IncubationConditionResult(IncubationConditionResult.Rating.POOR, mult, condition.id(), condition.hintKey(), reason);
        }

        if (hasPreferredBlock && inPreferredDim) {
            double mult = env.insideIncubator()
                ? Math.max(2.0, condition.optimalMultiplier() * condition.incubatorBonus())
                : condition.optimalMultiplier();
            return new IncubationConditionResult(IncubationConditionResult.Rating.OPTIMAL, mult, condition.id(), condition.hintKey(),
                env.insideIncubator() ? "optimal_incubator" : "optimal_habitat");
        }

        // Inside an Incubator, neutral habitats still speed incubation up (1.5x).
        double mult = env.insideIncubator()
            ? Math.max(1.5, condition.neutralMultiplier() * 1.6)
            : condition.neutralMultiplier();
        return new IncubationConditionResult(IncubationConditionResult.Rating.GOOD, mult, condition.id(), condition.hintKey(),
            env.insideIncubator() ? "good_incubator" : "neutral_habitat");
    }

    public static IncubationConditionResult evaluateWithRegistries(
        IncubationEnvironmentSnapshot env,
        Map<String, IncubationCondition> entityConditions,
        Map<String, IncubationCondition> biomeConditions,
        Map<String, IncubationCondition> dimensionConditions
    ) {
        IncubationCondition selected = selectCondition(env, entityConditions, biomeConditions, dimensionConditions);
        return evaluate(env, selected);
    }

    private static boolean matchesAny(Set<String> present, Set<String> targets) {
        if (present == null || present.isEmpty() || targets == null || targets.isEmpty()) {
            return false;
        }
        for (String p : present) {
            if (targets.contains(p)) {
                return true;
            }
        }
        return false;
    }
}
