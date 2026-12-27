package com.ipoleksenko.oddhatch.config;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sanitizes and validates {@link OddhatchConfig} values into safe operational bounds.
 */
public final class OddhatchConfigValidator {
    public record ValidationResult(OddhatchConfig sanitized, List<String> warnings) {
    }

    private OddhatchConfigValidator() {
    }

    public static ValidationResult validate(OddhatchConfig raw) {
        OddhatchConfig cfg = raw == null ? OddhatchConfig.createDefault() : raw.copy();
        List<String> warnings = new ArrayList<>();

        cfg.dimensionEggChances = sanitizeProbabilityMap(cfg.dimensionEggChances, "dimension_egg_chances", warnings, true);
        if (cfg.dimensionEggChances.isEmpty()) {
            cfg.dimensionEggChances = OddhatchConfig.defaultDimensionChances();
            warnings.add("dimension_egg_chances was empty; restored defaults.");
        }
        cfg.biomeEggChances = sanitizeProbabilityMap(cfg.biomeEggChances, "biome_egg_chances", warnings, false);
        cfg.entityWeightMultipliers = sanitizeNonNegativeMap(cfg.entityWeightMultipliers, "entity_weight_multipliers", warnings);
        cfg.tagWeightMultipliers = sanitizeNonNegativeMap(cfg.tagWeightMultipliers, "tag_weight_multipliers", warnings);

        cfg.naturalEggCheckIntervalTicks = clampInt(cfg.naturalEggCheckIntervalTicks, 20, 72000, "natural_egg_check_interval_ticks", warnings);
        cfg.naturalEggMaxNearbyRadius = clampInt(cfg.naturalEggMaxNearbyRadius, 8, 128, "natural_egg_max_nearby_radius", warnings);
        cfg.naturalEggMinPlayerDistance = clampInt(cfg.naturalEggMinPlayerDistance, 4, 64, "natural_egg_min_player_distance", warnings);
        cfg.naturalEggMaxPlayerDistance = clampInt(cfg.naturalEggMaxPlayerDistance, cfg.naturalEggMinPlayerDistance + 2, 128, "natural_egg_max_player_distance", warnings);
        cfg.naturalEggPerPlayerCap = clampInt(cfg.naturalEggPerPlayerCap, 1, 16, "natural_egg_per_player_cap", warnings);

        cfg.dragonRepeatKillChance = clampUnit(cfg.dragonRepeatKillChance, "dragon_repeat_kill_chance", warnings);
        cfg.wardenAncientCityChestChance = clampUnit(cfg.wardenAncientCityChestChance, "warden_ancient_city_chest_chance", warnings);
        cfg.eggSiphonAncientCityChestChance = clampUnit(cfg.eggSiphonAncientCityChestChance, "egg_siphon_ancient_city_chest_chance", warnings);
        cfg.guardianMonumentChance = clampUnit(cfg.guardianMonumentChance, "guardian_monument_chance", warnings);
        cfg.elderGuardianMonumentChance = clampUnit(cfg.elderGuardianMonumentChance, "elder_guardian_monument_chance", warnings);
        cfg.giantReplacementChance = clampUnit(cfg.giantReplacementChance, "giant_replacement_chance", warnings);
        cfg.villagerEggWeight = clampDouble(cfg.villagerEggWeight, 0.0, 100.0, "villager_egg_weight", warnings);
        cfg.kinberrySeedDropChance = clampUnit(cfg.kinberrySeedDropChance, "kinberry_seed_drop_chance", warnings);
        cfg.kinberryChestChance = clampUnit(cfg.kinberryChestChance, "kinberry_chest_chance", warnings);
        cfg.kinberryGrowthChance = clampUnit(cfg.kinberryGrowthChance, "kinberry_growth_chance", warnings);
        cfg.kinberryBonusSeedChance = clampUnit(cfg.kinberryBonusSeedChance, "kinberry_bonus_seed_chance", warnings);
        cfg.variantMutationChance = clampUnit(cfg.variantMutationChance, "variant_mutation_chance", warnings);

        if (Double.isNaN(cfg.minEffectiveWeight) || cfg.minEffectiveWeight < 0.0) {
            warnings.add("min_effective_weight invalid (" + cfg.minEffectiveWeight + "); clamped to 0.0");
            cfg.minEffectiveWeight = 0.0;
        }
        if (cfg.fallbackEntity != null && !cfg.fallbackEntity.isBlank()) {
            cfg.fallbackEntity = OddhatchConstants.normalizeEntityId(cfg.fallbackEntity);
        } else {
            cfg.fallbackEntity = null;
        }

        cfg.normalHatchTicks = clampInt(cfg.normalHatchTicks, 20, 1728000, "normal_hatch_ticks", warnings);
        cfg.bossHatchTicks = clampInt(cfg.bossHatchTicks, 20, 1728000, "boss_hatch_ticks", warnings);
        cfg.juvenileGrowthTicks = clampInt(cfg.juvenileGrowthTicks, 20, 1728000, "juvenile_growth_ticks", warnings);
        cfg.bossGrowthTicks = clampInt(cfg.bossGrowthTicks, 20, 1728000, "boss_growth_ticks", warnings);
        cfg.tameFeedsRequired = clampInt(cfg.tameFeedsRequired, 1, 1024, "tame_feeds_required", warnings);
        cfg.bossTameFeedsRequired = clampInt(cfg.bossTameFeedsRequired, 1, 1024, "boss_tame_feeds_required", warnings);

        cfg.defaultJuvenileScale = clampDouble(cfg.defaultJuvenileScale, OddhatchConstants.MIN_SAFE_SCALE, OddhatchConstants.MAX_SAFE_SCALE, "default_juvenile_scale", warnings);
        cfg.defaultBossJuvenileScale = clampDouble(cfg.defaultBossJuvenileScale, OddhatchConstants.MIN_SAFE_SCALE, OddhatchConstants.MAX_SAFE_SCALE, "default_boss_juvenile_scale", warnings);

        if (cfg.optOutEntities != null) {
            List<String> normalized = new ArrayList<>();
            for (String s : cfg.optOutEntities) {
                if (s != null && !s.isBlank()) {
                    normalized.add(OddhatchConstants.normalizeEntityId(s));
                }
            }
            cfg.optOutEntities = normalized;
        } else {
            cfg.optOutEntities = new ArrayList<>();
        }

        return new ValidationResult(cfg, warnings);
    }

    private static Map<String, Double> sanitizeProbabilityMap(Map<String, Double> in, String field, List<String> warnings, boolean allowWildcard) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (in == null) {
            return out;
        }
        for (Map.Entry<String, Double> e : in.entrySet()) {
            String key = (allowWildcard && "*".equals(e.getKey())) ? "*" : OddhatchConstants.normalizeEntityId(e.getKey());
            if (key.isBlank()) {
                continue;
            }
            double val = e.getValue() == null ? 0.0 : e.getValue();
            if (Double.isNaN(val) || val < 0.0 || val > 1.0) {
                warnings.add(field + "[" + key + "] out of [0,1]; clamped.");
                val = Double.isNaN(val) ? 0.0 : Math.max(0.0, Math.min(1.0, val));
            }
            out.put(key, val);
        }
        return out;
    }

    private static Map<String, Double> sanitizeNonNegativeMap(Map<String, Double> in, String field, List<String> warnings) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (in == null) {
            return out;
        }
        for (Map.Entry<String, Double> e : in.entrySet()) {
            String rawKey = e.getKey() == null ? "" : e.getKey().trim();
            if (rawKey.isEmpty()) {
                continue;
            }
            String key = rawKey.startsWith("#") ? "#" + OddhatchConstants.normalizeEntityId(rawKey.substring(1))
                : OddhatchConstants.normalizeEntityId(rawKey);
            double val = e.getValue() == null ? 1.0 : e.getValue();
            if (Double.isNaN(val) || val < 0.0) {
                warnings.add(field + "[" + key + "] negative/NaN; clamped to 0.0");
                val = 0.0;
            }
            out.put(key, val);
        }
        return out;
    }

    private static int clampInt(int v, int min, int max, String field, List<String> warnings) {
        if (v < min || v > max) {
            int clamped = Math.max(min, Math.min(max, v));
            warnings.add(field + " out of [" + min + "," + max + "]; clamped " + v + " -> " + clamped);
            return clamped;
        }
        return v;
    }

    private static double clampUnit(double v, String field, List<String> warnings) {
        return clampDouble(v, 0.0, 1.0, field, warnings);
    }

    private static double clampDouble(double v, double min, double max, String field, List<String> warnings) {
        if (Double.isNaN(v) || v < min || v > max) {
            double clamped = Double.isNaN(v) ? min : Math.max(min, Math.min(max, v));
            warnings.add(field + " out of [" + min + "," + max + "]; clamped " + v + " -> " + clamped);
            return clamped;
        }
        return v;
    }
}
