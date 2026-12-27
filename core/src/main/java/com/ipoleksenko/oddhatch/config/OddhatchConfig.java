package com.ipoleksenko.oddhatch.config;

import com.google.gson.annotations.SerializedName;
import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Full configurable chance and behavior schema for {@code config/oddhatch.json}.
 */
public class OddhatchConfig {
    @SerializedName("config_version")
    public int configVersion = 1;

    @SerializedName("dimension_egg_chances")
    public Map<String, Double> dimensionEggChances = defaultDimensionChances();

    @SerializedName("biome_egg_chances")
    public Map<String, Double> biomeEggChances = defaultBiomeChances();

    @SerializedName("natural_egg_check_interval_ticks")
    public int naturalEggCheckIntervalTicks = 1200;

    @SerializedName("natural_egg_max_nearby_radius")
    public int naturalEggMaxNearbyRadius = 48;

    @SerializedName("natural_egg_min_player_distance")
    public int naturalEggMinPlayerDistance = 12;

    @SerializedName("natural_egg_max_player_distance")
    public int naturalEggMaxPlayerDistance = 40;

    @SerializedName("natural_egg_per_player_cap")
    public int naturalEggPerPlayerCap = 2;

    @SerializedName("dragon_repeat_kill_chance")
    public double dragonRepeatKillChance = 0.01;

    @SerializedName("warden_ancient_city_chest_chance")
    public double wardenAncientCityChestChance = 0.04;

    @SerializedName("egg_siphon_ancient_city_chest_chance")
    public double eggSiphonAncientCityChestChance = 0.01;

    @SerializedName("guardian_monument_chance")
    public double guardianMonumentChance = 0.02;

    @SerializedName("elder_guardian_monument_chance")
    public double elderGuardianMonumentChance = 0.08;

    @SerializedName("entity_weight_multipliers")
    public Map<String, Double> entityWeightMultipliers = new LinkedHashMap<>();

    @SerializedName("tag_weight_multipliers")
    public Map<String, Double> tagWeightMultipliers = new LinkedHashMap<>();

    @SerializedName("min_effective_weight")
    public double minEffectiveWeight = 0.25;

    @SerializedName("fallback_entity")
    public String fallbackEntity = "minecraft:pig";

    @SerializedName("giant_replacement_chance")
    public double giantReplacementChance = 0.002;

    @SerializedName("villager_egg_weight")
    public double villagerEggWeight = 2.0;

    @SerializedName("kinberry_seed_drop_chance")
    public double kinberrySeedDropChance = 0.003;

    @SerializedName("kinberry_chest_chance")
    public double kinberryChestChance = 0.06;

    @SerializedName("kinberry_growth_chance")
    public double kinberryGrowthChance = 0.12;

    @SerializedName("kinberry_bonus_seed_chance")
    public double kinberryBonusSeedChance = 0.08;

    @SerializedName("variant_mutation_chance")
    public double variantMutationChance = 0.05;

    @SerializedName("normal_hatch_ticks")
    public int normalHatchTicks = 24000;

    @SerializedName("boss_hatch_ticks")
    public int bossHatchTicks = 72000;

    @SerializedName("default_juvenile_scale")
    public double defaultJuvenileScale = 0.40;

    @SerializedName("default_boss_juvenile_scale")
    public double defaultBossJuvenileScale = 0.25;

    @SerializedName("juvenile_growth_ticks")
    public int juvenileGrowthTicks = 24000;

    @SerializedName("boss_growth_ticks")
    public int bossGrowthTicks = 48000;

    @SerializedName("tame_feeds_required")
    public int tameFeedsRequired = 2;

    @SerializedName("boss_tame_feeds_required")
    public int bossTameFeedsRequired = 64;

    @SerializedName("opt_out_entities")
    public List<String> optOutEntities = new ArrayList<>();

    @SerializedName("owner_aggro_protection")
    public boolean ownerAggroProtection = true;

    @SerializedName("prevent_pet_friendly_fire")
    public boolean preventPetFriendlyFire = true;

    @SerializedName("protect_tamed_pets_from_mobs")
    public boolean protectTamedPetsFromMobs = true;

    @SerializedName("prevent_tamed_griefing")
    public boolean preventTamedGriefing = true;

    public static Map<String, Double> defaultDimensionChances() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("minecraft:overworld", 0.004);
        m.put("minecraft:the_nether", 0.003);
        m.put("minecraft:the_end", 0.0025);
        m.put("*", 0.002);
        return m;
    }

    public static Map<String, Double> defaultBiomeChances() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("minecraft:mushroom_fields", 0.006);
        m.put("minecraft:deep_dark", 0.0015);
        m.put("minecraft:warped_forest", 0.0035);
        m.put("minecraft:end_highlands", 0.003);
        return m;
    }

    public static OddhatchConfig createDefault() {
        return new OddhatchConfig();
    }

    /**
     * Resolves the natural egg spawn chance for a specific dimension and biome.
     * Priority: exact biome override > exact dimension > wildcard '*' > 0.0.
     */
    public double resolveEggSpawnChance(String dimensionId, String biomeId) {
        String normBiome = OddhatchConstants.normalizeEntityId(biomeId);
        String normDim = OddhatchConstants.normalizeEntityId(dimensionId);
        if (biomeEggChances != null && biomeEggChances.containsKey(normBiome)) {
            return clampUnit(biomeEggChances.get(normBiome));
        }
        if (dimensionEggChances != null) {
            if (dimensionEggChances.containsKey(normDim)) {
                return clampUnit(dimensionEggChances.get(normDim));
            }
            if (dimensionEggChances.containsKey("*")) {
                return clampUnit(dimensionEggChances.get("*"));
            }
        }
        return 0.0;
    }

    /**
     * Computes the combined multiplier for an entity from exact entity_id and any matching entity tags.
     */
    public double resolveWeightMultiplier(String entityId, Set<String> entityTags, double ruleMultiplier) {
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        double mult = Math.max(0.0, ruleMultiplier);
        if (entityWeightMultipliers != null && entityWeightMultipliers.containsKey(norm)) {
            mult *= Math.max(0.0, entityWeightMultipliers.get(norm));
        }
        if (tagWeightMultipliers != null && entityTags != null) {
            for (String rawTag : entityTags) {
                String tag = rawTag.startsWith("#") ? rawTag : "#" + rawTag;
                if (tagWeightMultipliers.containsKey(tag)) {
                    mult *= Math.max(0.0, tagWeightMultipliers.get(tag));
                } else if (tagWeightMultipliers.containsKey(rawTag)) {
                    mult *= Math.max(0.0, tagWeightMultipliers.get(rawTag));
                }
            }
        }
        return mult;
    }

    public boolean isOptedOutInConfig(String entityId) {
        if (optOutEntities == null || optOutEntities.isEmpty()) {
            return false;
        }
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        for (String s : optOutEntities) {
            if (OddhatchConstants.normalizeEntityId(s).equals(norm)) {
                return true;
            }
        }
        return false;
    }

    public OddhatchConfig copy() {
        OddhatchConfig c = new OddhatchConfig();
        c.configVersion = this.configVersion;
        c.dimensionEggChances = this.dimensionEggChances == null ? new LinkedHashMap<>() : new LinkedHashMap<>(this.dimensionEggChances);
        c.biomeEggChances = this.biomeEggChances == null ? new LinkedHashMap<>() : new LinkedHashMap<>(this.biomeEggChances);
        c.naturalEggCheckIntervalTicks = this.naturalEggCheckIntervalTicks;
        c.naturalEggMaxNearbyRadius = this.naturalEggMaxNearbyRadius;
        c.naturalEggMinPlayerDistance = this.naturalEggMinPlayerDistance;
        c.naturalEggMaxPlayerDistance = this.naturalEggMaxPlayerDistance;
        c.naturalEggPerPlayerCap = this.naturalEggPerPlayerCap;
        c.dragonRepeatKillChance = this.dragonRepeatKillChance;
        c.wardenAncientCityChestChance = this.wardenAncientCityChestChance;
        c.eggSiphonAncientCityChestChance = this.eggSiphonAncientCityChestChance;
        c.guardianMonumentChance = this.guardianMonumentChance;
        c.elderGuardianMonumentChance = this.elderGuardianMonumentChance;
        c.entityWeightMultipliers = this.entityWeightMultipliers == null ? new LinkedHashMap<>() : new LinkedHashMap<>(this.entityWeightMultipliers);
        c.tagWeightMultipliers = this.tagWeightMultipliers == null ? new LinkedHashMap<>() : new LinkedHashMap<>(this.tagWeightMultipliers);
        c.minEffectiveWeight = this.minEffectiveWeight;
        c.fallbackEntity = this.fallbackEntity;
        c.giantReplacementChance = this.giantReplacementChance;
        c.villagerEggWeight = this.villagerEggWeight;
        c.kinberrySeedDropChance = this.kinberrySeedDropChance;
        c.kinberryChestChance = this.kinberryChestChance;
        c.kinberryGrowthChance = this.kinberryGrowthChance;
        c.kinberryBonusSeedChance = this.kinberryBonusSeedChance;
        c.variantMutationChance = this.variantMutationChance;
        c.normalHatchTicks = this.normalHatchTicks;
        c.bossHatchTicks = this.bossHatchTicks;
        c.defaultJuvenileScale = this.defaultJuvenileScale;
        c.defaultBossJuvenileScale = this.defaultBossJuvenileScale;
        c.juvenileGrowthTicks = this.juvenileGrowthTicks;
        c.bossGrowthTicks = this.bossGrowthTicks;
        c.tameFeedsRequired = this.tameFeedsRequired;
        c.bossTameFeedsRequired = this.bossTameFeedsRequired;
        c.optOutEntities = this.optOutEntities == null ? new ArrayList<>() : new ArrayList<>(new LinkedHashSet<>(this.optOutEntities));
        c.ownerAggroProtection = this.ownerAggroProtection;
        c.preventPetFriendlyFire = this.preventPetFriendlyFire;
        c.protectTamedPetsFromMobs = this.protectTamedPetsFromMobs;
        c.preventTamedGriefing = this.preventTamedGriefing;
        return c;
    }

    private static double clampUnit(Double v) {
        if (v == null || Double.isNaN(v)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, v));
    }
}
