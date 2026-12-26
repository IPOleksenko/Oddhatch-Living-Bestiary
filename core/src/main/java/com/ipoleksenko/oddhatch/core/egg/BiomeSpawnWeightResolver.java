package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.EntityTameRuleData;
import com.ipoleksenko.oddhatch.api.OddEggSpec;
import com.ipoleksenko.oddhatch.api.OddsEntry;
import com.ipoleksenko.oddhatch.config.BiomeSpawnPool;
import com.ipoleksenko.oddhatch.config.MobSpawnWeight;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

/**
 * Resolves hatch probabilities from real biome spawn weights using:
 * <pre>
 * P(m) = (weight_m * multiplier_m) / sum(weight_i * multiplier_i)
 * </pre>
 * with {@code min_effective_weight}, {@code opt-out} (highest priority), non-natural exclusion,
 * empty-pool {@code fallback}, and rare {@code minecraft:zombie -> minecraft:giant} replacement.
 */
public final class BiomeSpawnWeightResolver {
    public record WeightedCandidate(
        String entityId,
        double baseWeight,
        double multiplier,
        double effectiveWeight,
        boolean clampedToMinWeight,
        double probability
    ) {
    }

    private static final Set<String> LAND_PASSIVE_MARKERS = Set.of(
        "minecraft:sheep", "minecraft:pig", "minecraft:cow", "minecraft:chicken", "minecraft:horse", "minecraft:rabbit"
    );

    private BiomeSpawnWeightResolver() {
    }

    /**
     * Appends {@code minecraft:villager} to habitable Overworld land biome pools using the configured
     * {@code villager_egg_weight}, because vanilla spawns villagers only in village structures rather
     * than biome {@code MobSpawnSettings}.
     */
    public static BiomeSpawnPool withSpecialNaturalEntries(BiomeSpawnPool pool, OddhatchConfig config) {
        if (pool == null || config == null || config.villagerEggWeight <= 0.0) {
            return pool;
        }
        if (!"minecraft:overworld".equals(OddhatchConstants.normalizeEntityId(pool.dimensionId()))) {
            return pool;
        }
        boolean hasVillager = false;
        boolean hasLandPassive = false;
        for (MobSpawnWeight w : pool.spawns()) {
            String norm = OddhatchConstants.normalizeEntityId(w.entityId());
            if (OddhatchConstants.ENTITY_VILLAGER.equals(norm)) {
                hasVillager = true;
                break;
            }
            if (LAND_PASSIVE_MARKERS.contains(norm) && w.weight() > 0) {
                hasLandPassive = true;
            }
        }
        if (hasVillager || !hasLandPassive) {
            return pool;
        }
        int villagerWeight = Math.max(1, (int) Math.round(config.villagerEggWeight));
        List<MobSpawnWeight> expanded = new ArrayList<>(pool.spawns());
        expanded.add(new MobSpawnWeight(OddhatchConstants.ENTITY_VILLAGER, villagerWeight, Set.of("minecraft:villager")));
        return new BiomeSpawnPool(pool.dimensionId(), pool.biomeId(), expanded);
    }

    public static boolean isOptedOut(String entityId, OddhatchConfig config, Function<String, EntityTameRuleData> ruleLookup) {
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        if (config != null && config.isOptedOutInConfig(norm)) {
            return true;
        }
        EntityTameRuleData rule = ruleLookup == null ? null : ruleLookup.apply(norm);
        return rule != null && !rule.tameable();
    }

    public static boolean isExcludedNonNatural(String entityId, Function<String, EntityTameRuleData> ruleLookup) {
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        EntityTameRuleData rule = ruleLookup == null ? null : ruleLookup.apply(norm);
        if (rule != null && rule.excludeFromNaturalPool()) {
            return true;
        }
        if (OddhatchConstants.DEFAULT_NON_NATURAL_ENTITIES.contains(norm)) {
            return true;
        }
        return rule != null && rule.boss();
    }

    /**
     * Evaluates the biome pool and returns normalized eligible candidates (excluding giant split).
     */
    public static List<WeightedCandidate> evaluatePool(
        BiomeSpawnPool pool,
        OddhatchConfig config,
        Function<String, EntityTameRuleData> ruleLookup
    ) {
        // Aggregate duplicate entity entries inside the same biome spawn list (sum weights across spawn groups).
        Map<String, Double> aggregatedWeights = new LinkedHashMap<>();
        Map<String, Set<String>> aggregatedTags = new LinkedHashMap<>();

        if (pool != null) {
            for (MobSpawnWeight entry : pool.spawns()) {
                if (entry.weight() <= 0) {
                    continue;
                }
                String norm = OddhatchConstants.normalizeEntityId(entry.entityId());
                aggregatedWeights.merge(norm, (double) entry.weight(), Double::sum);
                aggregatedTags.putIfAbsent(norm, entry.tags());
            }
        }

        List<WeightedCandidate> raw = new ArrayList<>();
        double totalEffective = 0.0;

        for (Map.Entry<String, Double> e : aggregatedWeights.entrySet()) {
            String entityId = e.getKey();
            double baseWeight = e.getValue();
            if (baseWeight <= 0.0) {
                continue;
            }
            if (isOptedOut(entityId, config, ruleLookup) || isExcludedNonNatural(entityId, ruleLookup)) {
                continue;
            }
            EntityTameRuleData rule = ruleLookup == null ? null : ruleLookup.apply(entityId);
            double ruleMult = rule != null ? rule.weightMultiplier() : 1.0;
            double mult = config.resolveWeightMultiplier(entityId, aggregatedTags.get(entityId), ruleMult);
            if (mult <= 0.0) {
                continue;
            }
            double eff = baseWeight * mult;
            boolean clamped = false;
            if (config.minEffectiveWeight > 0.0 && eff < config.minEffectiveWeight) {
                eff = config.minEffectiveWeight;
                clamped = true;
            }
            raw.add(new WeightedCandidate(entityId, baseWeight, mult, eff, clamped, 0.0));
            totalEffective += eff;
        }

        if (totalEffective <= 0.0) {
            return List.of();
        }

        List<WeightedCandidate> normalized = new ArrayList<>(raw.size());
        for (WeightedCandidate c : raw) {
            normalized.add(new WeightedCandidate(
                c.entityId(), c.baseWeight(), c.multiplier(), c.effectiveWeight(),
                c.clampedToMinWeight(), c.effectiveWeight() / totalEffective
            ));
        }
        return normalized;
    }

    /**
     * Rolls a natural Odd Egg spec for a biome/dimension pool and fixes {@code resolved_entity}.
     */
    public static EggResolutionResult rollNaturalEgg(
        BiomeSpawnPool pool,
        OddhatchConfig config,
        Function<String, EntityTameRuleData> ruleLookup,
        Random random
    ) {
        List<WeightedCandidate> candidates = evaluatePool(pool, config, ruleLookup);
        boolean usedFallback = false;
        String chosenId;
        double chosenProb;

        if (candidates.isEmpty()) {
            if (config.fallbackEntity == null || config.fallbackEntity.isBlank()
                || isOptedOut(config.fallbackEntity, config, ruleLookup)) {
                throw new IllegalStateException("Biome pool is empty and no eligible fallback_entity configured for "
                    + (pool == null ? "unknown" : pool.biomeId()));
            }
            chosenId = OddhatchConstants.normalizeEntityId(config.fallbackEntity);
            chosenProb = 1.0;
            usedFallback = true;
        } else {
            double r = random.nextDouble();
            double acc = 0.0;
            WeightedCandidate picked = candidates.get(candidates.size() - 1);
            for (WeightedCandidate c : candidates) {
                acc += c.probability();
                if (r < acc) {
                    picked = c;
                    break;
                }
            }
            chosenId = picked.entityId();
            chosenProb = picked.probability();
        }

        boolean replacedWithGiant = false;
        if (OddhatchConstants.ENTITY_ZOMBIE.equals(chosenId)
            && shouldReplaceZombieWithGiant(config, ruleLookup, random)) {
            chosenId = OddhatchConstants.ENTITY_GIANT;
            chosenProb *= config.giantReplacementChance;
            replacedWithGiant = true;
        }

        EntityTameRuleData rule = ruleLookup == null ? null : ruleLookup.apply(chosenId);
        String textureKey = EggTextureResolver.resolveKey(chosenId, rule);
        int duration = HatchDurationCalculator.calculateHatchTicks(chosenId, rule, config);

        OddEggSpec spec = new OddEggSpec(
            pool == null ? "minecraft:overworld" : pool.dimensionId(),
            pool == null ? "minecraft:plains" : pool.biomeId(),
            chosenId,
            EggOriginType.NATURAL,
            0,
            duration,
            textureKey,
            null
        );
        return new EggResolutionResult(spec, usedFallback, replacedWithGiant, chosenProb);
    }

    /**
     * Checks whether a zombie hatch/resolution rolls the ultra-rare {@code minecraft:giant} replacement.
     * Opt-out on {@code minecraft:giant} disables the replacement cleanly.
     */
    public static boolean shouldReplaceZombieWithGiant(
        OddhatchConfig config,
        Function<String, EntityTameRuleData> ruleLookup,
        Random random
    ) {
        if (config == null || config.giantReplacementChance <= 0.0) {
            return false;
        }
        if (isOptedOut(OddhatchConstants.ENTITY_GIANT, config, ruleLookup)) {
            return false;
        }
        return random.nextDouble() < config.giantReplacementChance;
    }

    /**
     * Builds full table rows for the odds report exporter, including excluded/opted-out rows
     * and the effective split of {@code minecraft:zombie} into {@code minecraft:giant}.
     */
    public static List<OddsEntry> buildReportRows(
        BiomeSpawnPool pool,
        OddhatchConfig config,
        Function<String, EntityTameRuleData> ruleLookup
    ) {
        double eggChance = config.resolveEggSpawnChance(pool.dimensionId(), pool.biomeId());
        List<WeightedCandidate> eligible = evaluatePool(pool, config, ruleLookup);
        Map<String, WeightedCandidate> eligibleMap = new LinkedHashMap<>();
        for (WeightedCandidate c : eligible) {
            eligibleMap.put(c.entityId(), c);
        }

        boolean giantAllowed = !isOptedOut(OddhatchConstants.ENTITY_GIANT, config, ruleLookup)
            && config.giantReplacementChance > 0.0;

        List<OddsEntry> rows = new ArrayList<>();
        double zombieProb = 0.0;

        Map<String, Double> seenBaseWeights = new LinkedHashMap<>();
        for (MobSpawnWeight s : pool.spawns()) {
            seenBaseWeights.merge(OddhatchConstants.normalizeEntityId(s.entityId()), (double) s.weight(), Double::sum);
        }

        for (Map.Entry<String, Double> e : seenBaseWeights.entrySet()) {
            String entityId = e.getKey();
            double baseWeight = e.getValue();
            EntityTameRuleData rule = ruleLookup == null ? null : ruleLookup.apply(entityId);
            String texture = EggTextureResolver.resolveKey(entityId, rule);
            boolean optOut = isOptedOut(entityId, config, ruleLookup);
            boolean nonNatural = isExcludedNonNatural(entityId, ruleLookup);

            if (eligibleMap.containsKey(entityId)) {
                WeightedCandidate c = eligibleMap.get(entityId);
                double p = c.probability();
                String notes = c.clampedToMinWeight() ? "clamped_to_min_effective_weight" : "natural_pool";
                if (OddhatchConstants.ENTITY_ZOMBIE.equals(entityId) && giantAllowed) {
                    zombieProb = p;
                    p = p * (1.0 - config.giantReplacementChance);
                    notes = notes + "; giant_split=" + config.giantReplacementChance;
                }
                rows.add(new OddsEntry(
                    pool.dimensionId(), pool.biomeId(), eggChance, entityId,
                    baseWeight, c.multiplier(), c.effectiveWeight(), c.clampedToMinWeight(),
                    false, false, false, p, texture, notes
                ));
            } else {
                String notes = optOut ? "excluded:opt_out" : (nonNatural ? "excluded:non_natural_or_boss" : "excluded:zero_weight_or_multiplier");
                rows.add(new OddsEntry(
                    pool.dimensionId(), pool.biomeId(), eggChance, entityId,
                    baseWeight, 0.0, 0.0, false, optOut, nonNatural, false, 0.0, texture, notes
                ));
            }
        }

        if (eligible.isEmpty() && config.fallbackEntity != null && !config.fallbackEntity.isBlank()
            && !isOptedOut(config.fallbackEntity, config, ruleLookup)) {
            String fb = OddhatchConstants.normalizeEntityId(config.fallbackEntity);
            EntityTameRuleData rule = ruleLookup == null ? null : ruleLookup.apply(fb);
            double fbProb = 1.0;
            if (OddhatchConstants.ENTITY_ZOMBIE.equals(fb) && giantAllowed) {
                zombieProb = 1.0;
                fbProb = 1.0 - config.giantReplacementChance;
            }
            rows.add(new OddsEntry(
                pool.dimensionId(), pool.biomeId(), eggChance, fb,
                0.0, 1.0, config.minEffectiveWeight > 0 ? config.minEffectiveWeight : 1.0,
                false, false, false, true, fbProb,
                EggTextureResolver.resolveKey(fb, rule), "fallback_empty_pool"
            ));
        }

        if (zombieProb > 0.0 && giantAllowed) {
            EntityTameRuleData gRule = ruleLookup == null ? null : ruleLookup.apply(OddhatchConstants.ENTITY_GIANT);
            rows.add(new OddsEntry(
                pool.dimensionId(), pool.biomeId(), eggChance, OddhatchConstants.ENTITY_GIANT,
                0.0, config.giantReplacementChance, 0.0, false, false, false, false,
                zombieProb * config.giantReplacementChance,
                EggTextureResolver.resolveKey(OddhatchConstants.ENTITY_GIANT, gRule),
                "rare_zombie_replacement"
            ));
        }

        return rows;
    }
}
