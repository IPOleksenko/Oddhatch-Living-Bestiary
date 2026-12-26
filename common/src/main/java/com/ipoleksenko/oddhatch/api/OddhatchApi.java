package com.ipoleksenko.oddhatch.api;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.core.egg.BiomeSpawnWeightResolver;
import com.ipoleksenko.oddhatch.core.egg.EggTextureResolver;
import com.ipoleksenko.oddhatch.core.egg.HatchDurationCalculator;
import com.ipoleksenko.oddhatch.core.egg.IncubationCondition;
import com.ipoleksenko.oddhatch.core.egg.IncubationConditionEvaluator;
import com.ipoleksenko.oddhatch.core.egg.IncubationConditionResult;
import com.ipoleksenko.oddhatch.core.egg.IncubationEnvironmentSnapshot;
import com.ipoleksenko.oddhatch.core.tamed.JuvenileGrowthCalculator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Public entry point for third-party mod integration with Oddhatch: Living Bestiary.
 * <p>
 * Supports Java registration alongside JSON datapacks under {@code data/<namespace>/oddhatch/entity_rules/*.json}.
 * Opt-out ({@code tameable = false}) takes priority across config, API, and datapacks.
 */
public final class OddhatchApi {
    private static final Map<String, EntityTameRule> API_RULES = new ConcurrentHashMap<>();
    private static final Map<String, EntityTameRule> DATAPACK_RULES = new ConcurrentHashMap<>();
    private static final Set<String> NATIVE_TAMEABLE_IDS = ConcurrentHashMap.newKeySet();

    private static final Map<String, IncubationCondition> DIM_CONDITIONS = new ConcurrentHashMap<>();
    private static final Map<String, IncubationCondition> BIOME_CONDITIONS = new ConcurrentHashMap<>();
    private static final Map<String, IncubationCondition> ENTITY_CONDITIONS = new ConcurrentHashMap<>();
    private static final java.util.List<IncubationConditionProvider> CONDITION_PROVIDERS = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final Map<String, IncubationCondition> DP_DIM_CONDITIONS = new ConcurrentHashMap<>();
    private static final Map<String, IncubationCondition> DP_BIOME_CONDITIONS = new ConcurrentHashMap<>();
    private static final Map<String, IncubationCondition> DP_ENTITY_CONDITIONS = new ConcurrentHashMap<>();

    private static volatile OddhatchConfig activeConfig = OddhatchConfig.createDefault();

    private OddhatchApi() {
    }

    public static void bindConfig(OddhatchConfig config) {
        if (config != null) {
            activeConfig = config;
        }
    }

    public static OddhatchConfig getConfig() {
        return activeConfig;
    }

    /** Register a full rule from Java code (API layer). */
    public static void registerRule(EntityTameRule rule) {
        if (rule == null) return;
        String id = rule.data().entityId();
        API_RULES.merge(id, rule, EntityTameRule::merge);
        if (rule.data().nativeTameable()) {
            NATIVE_TAMEABLE_IDS.add(id);
        }
    }

    /** Register a declarative data rule from Java code. */
    public static void registerRule(EntityTameRuleData data) {
        registerRule(EntityTameRule.fromData(data));
    }

    /** Opt out an entity completely (highest priority: removes from eggs, breeding, and Bestiary). */
    public static void optOut(Identifier entityId) {
        registerRule(EntityTameRuleData.builder(entityId.toString()).tameable(false).priority(Integer.MAX_VALUE / 2).build());
    }

    /** Register a custom acquisition handler for entities without standard natural spawns. */
    public static void registerCustomAcquisition(Identifier entityId, CustomAcquisitionRule handler) {
        EntityTameRuleData data = EntityTameRuleData.builder(entityId.toString())
            .excludeFromNaturalPool(true)
            .customAcquisition(new CustomAcquisitionSpec(CustomAcquisitionSpec.AcquisitionType.API_HOOK, entityId.toString(), 1.0, false))
            .build();
        registerRule(new EntityTameRule(data, handler, null));
    }

    /** Register an {@code onHatch} callback executed immediately after spawning the juvenile entity. */
    public static void registerOnHatch(Identifier entityId, Consumer<HatchContext> callback) {
        EntityTameRuleData data = EntityTameRuleData.builder(entityId.toString()).build();
        registerRule(new EntityTameRule(data, null, callback));
    }

    /** Register an entity that already implements native/modded taming (avoids duplicates in the Bestiary). */
    public static void registerNativeTameable(Identifier entityId, List<String> variants, String customEggTexture) {
        String id = OddhatchConstants.normalizeEntityId(entityId.toString());
        NATIVE_TAMEABLE_IDS.add(id);
        EntityTameRuleData.Builder b = EntityTameRuleData.builder(id).nativeTameable(true);
        if (variants != null && !variants.isEmpty()) b.variants(variants);
        if (customEggTexture != null && !customEggTexture.isBlank()) b.eggTexture(customEggTexture);
        registerRule(b.build());
    }

    public static void replaceDatapackRules(Map<String, EntityTameRuleData> newRules) {
        DATAPACK_RULES.clear();
        if (newRules == null) return;
        for (Map.Entry<String, EntityTameRuleData> e : newRules.entrySet()) {
            String id = OddhatchConstants.normalizeEntityId(e.getKey());
            DATAPACK_RULES.put(id, EntityTameRule.fromData(e.getValue()));
            if (e.getValue().nativeTameable()) {
                NATIVE_TAMEABLE_IDS.add(id);
            }
        }
    }

    public static Optional<EntityTameRule> getMergedRule(String entityId) {
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        EntityTameRule api = API_RULES.get(norm);
        EntityTameRule dp = DATAPACK_RULES.get(norm);
        EntityTameRule merged = EntityTameRule.merge(api, dp);
        return Optional.ofNullable(merged);
    }

    public static EntityTameRuleData getMergedRuleData(String entityId) {
        return getMergedRule(entityId).map(EntityTameRule::data).orElse(null);
    }

    public static boolean isTameable(Identifier entityId) {
        return !BiomeSpawnWeightResolver.isOptedOut(entityId.toString(), activeConfig, OddhatchApi::getMergedRuleData);
    }

    /** Returns {@code true} for vanilla bosses (or entities in the {@code oddhatch:bosses} tag). */
    public static boolean isBossEntity(Identifier entityId) {
        if (entityId == null) return false;
        String norm = OddhatchConstants.normalizeEntityId(entityId.toString());
        if (OddhatchConstants.VANILLA_BOSSES.contains(norm)) {
            return true;
        }
        try {
            var opt = BuiltInRegistries.ENTITY_TYPE.get(entityId);
            if (opt.isPresent()) {
                var bossTag = net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "bosses")
                );
                return opt.get().is(bossTag);
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean isNativeTameable(Identifier entityId) {
        String norm = OddhatchConstants.normalizeEntityId(entityId.toString());
        if (NATIVE_TAMEABLE_IDS.contains(norm) || OddhatchConstants.DEFAULT_NATIVE_TAMEABLE.contains(norm)) {
            return true;
        }
        try {
            var opt = BuiltInRegistries.ENTITY_TYPE.get(entityId);
            if (opt.isPresent()) {
                var nativeTag = net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "native_tameable")
                );
                if (opt.get().is(nativeTag)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        EntityTameRuleData data = getMergedRuleData(norm);
        return data != null && data.nativeTameable();
    }

    public static String resolveEggTexture(Identifier entityId) {
        return EggTextureResolver.resolveKey(entityId.toString(), getMergedRuleData(entityId.toString()));
    }

    public static int resolveHatchTicks(Identifier entityId) {
        return HatchDurationCalculator.calculateHatchTicks(entityId.toString(), getMergedRuleData(entityId.toString()), activeConfig);
    }

    public static int resolveGrowthTicks(Identifier entityId) {
        return HatchDurationCalculator.calculateGrowthTicks(entityId.toString(), getMergedRuleData(entityId.toString()), activeConfig);
    }

    public static float resolveStartingScale(Identifier entityId) {
        return JuvenileGrowthCalculator.resolveStartingScale(entityId.toString(), getMergedRuleData(entityId.toString()), activeConfig);
    }

    /**
     * Configure custom item(s) used to feed and tame a hatched juvenile of {@code entityId}.
     * Falls back to {@code oddhatch:kinberry} when unset.
     */
    public static void registerTameItems(Identifier entityId, List<Identifier> items) {
        if (entityId == null || items == null || items.isEmpty()) return;
        List<String> ids = items.stream().map(Identifier::toString).toList();
        registerRule(EntityTameRuleData.builder(entityId.toString()).tameItems(ids).build());
    }

    /**
     * Configure custom taming item(s) and exact number of feeds required to tame a hatched juvenile.
     */
    public static void registerTameItems(Identifier entityId, List<Identifier> items, int feedsRequired) {
        if (entityId == null) return;
        EntityTameRuleData.Builder b = EntityTameRuleData.builder(entityId.toString())
            .tameFeedsRequired(Math.max(1, feedsRequired));
        if (items != null && !items.isEmpty()) {
            b.tameItems(items.stream().map(Identifier::toString).toList());
        }
        registerRule(b.build());
    }

    /** Returns the configured taming food item IDs for {@code entityId} (defaults to {@code ["oddhatch:kinberry"]}). */
    public static List<String> getTameItems(Identifier entityId) {
        EntityTameRuleData data = entityId == null ? null : getMergedRuleData(entityId.toString());
        if (data != null && !data.tameItems().isEmpty()) {
            return data.tameItems();
        }
        return List.of(OddhatchConstants.MOD_ID + ":kinberry");
    }

    /** Checks whether {@code stack} can be fed to tame a hatched baby of {@code entityId}. */
    public static boolean isTameItemFor(Identifier entityId, ItemStack stack) {
        if (entityId == null || stack == null || stack.isEmpty()) {
            return false;
        }
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return getTameItems(entityId).contains(itemId);
    }

    /** Manual API override for the exact number of food feeds required to tame {@code entityId}. */
    public static void registerTameFeedsRequired(Identifier entityId, int feedsRequired) {
        if (entityId == null) return;
        registerRule(EntityTameRuleData.builder(entityId.toString()).tameFeedsRequired(Math.max(1, feedsRequired)).build());
    }

    /** Resolves how many matching food feeds are needed to tame a hatched baby of {@code entityId}. */
    public static int resolveTameFeedsRequired(Identifier entityId) {
        return resolveTameFeedsRequired(entityId, 0.0);
    }

    /** Resolves how many matching food feeds are needed based on egg spawn probability (with manual API/datapack override). */
    public static int resolveTameFeedsRequired(Identifier entityId, double eggSpawnProbability) {
        String id = entityId == null ? "" : entityId.toString();
        return com.ipoleksenko.oddhatch.core.tamed.TameCostCalculator.calculateFeedsRequired(
            id, eggSpawnProbability, getMergedRuleData(id), activeConfig
        );
    }

    public static void fireOnHatch(HatchContext context) {
        getMergedRule(context.eggData().resolvedEntity().toString()).ifPresent(r -> r.fireOnHatch(context));
    }

    public static AcquisitionContext.AcquisitionResult tryCustomAcquisition(AcquisitionContext context) {
        Optional<EntityTameRule> rule = getMergedRule(context.entityId().toString());
        if (rule.isEmpty()) {
            return AcquisitionContext.AcquisitionResult.notHandled();
        }
        return rule.get().acquisitionHandler().tryAcquire(context);
    }

    public static Collection<EntityTameRule> getAllMergedRules() {
        Map<String, EntityTameRule> all = new LinkedHashMap<>(API_RULES);
        DATAPACK_RULES.forEach((k, v) -> all.merge(k, v, EntityTameRule::merge));
        return Collections.unmodifiableCollection(all.values());
    }

    /** Register incubation conditions for third-party modded dimensions (e.g. Aether, Twilight Forest). */
    public static void registerDimensionCondition(Identifier dimensionId, IncubationCondition condition) {
        if (dimensionId != null && condition != null) {
            DIM_CONDITIONS.put(OddhatchConstants.normalizeEntityId(dimensionId.toString()), condition);
        }
    }

    /** Register incubation conditions for specific vanilla or modded biomes. */
    public static void registerBiomeCondition(Identifier biomeId, IncubationCondition condition) {
        if (biomeId != null && condition != null) {
            BIOME_CONDITIONS.put(OddhatchConstants.normalizeEntityId(biomeId.toString()), condition);
        }
    }

    /** Register incubation conditions for a specific entity (highest declarative priority). */
    public static void registerEntityCondition(Identifier entityId, IncubationCondition condition) {
        if (entityId != null && condition != null) {
            ENTITY_CONDITIONS.put(OddhatchConstants.normalizeEntityId(entityId.toString()), condition);
        }
    }

    /** Register a programmatic condition evaluator for custom modded world/machine rules. */
    public static void registerConditionProvider(IncubationConditionProvider provider) {
        if (provider != null) {
            CONDITION_PROVIDERS.add(provider);
        }
    }

    public static void replaceDatapackConditions(Collection<IncubationCondition> conditions) {
        DP_DIM_CONDITIONS.clear();
        DP_BIOME_CONDITIONS.clear();
        DP_ENTITY_CONDITIONS.clear();
        if (conditions == null) return;
        for (IncubationCondition c : conditions) {
            switch (c.scope()) {
                case DIMENSION -> DP_DIM_CONDITIONS.put(c.targetId(), c);
                case BIOME -> DP_BIOME_CONDITIONS.put(c.targetId(), c);
                case ENTITY -> DP_ENTITY_CONDITIONS.put(c.targetId(), c);
            }
        }
    }

    /** Selects the active incubation condition for display (honoring API/datapack rules before vanilla fallback). */
    public static IncubationCondition selectDisplayCondition(String entityId) {
        IncubationEnvironmentSnapshot env = new IncubationEnvironmentSnapshot(
            entityId, "minecraft:overworld", "minecraft:plains",
            "minecraft:overworld", "minecraft:plains", Set.of(), 15, 64, false
        );
        IncubationCondition entityCond = ENTITY_CONDITIONS.getOrDefault(entityId, DP_ENTITY_CONDITIONS.get(entityId));
        if (entityCond != null) return entityCond;
        Map<String, IncubationCondition> mergedBiomes = new LinkedHashMap<>(DP_BIOME_CONDITIONS);
        mergedBiomes.putAll(BIOME_CONDITIONS);
        Map<String, IncubationCondition> mergedDims = new LinkedHashMap<>(DP_DIM_CONDITIONS);
        mergedDims.putAll(DIM_CONDITIONS);
        return IncubationConditionEvaluator.selectCondition(env, Map.of(), mergedBiomes, mergedDims);
    }

    public static Collection<EntityTameRuleData> getDatapackRuleDataSnapshot() {
        return DATAPACK_RULES.values().stream().map(EntityTameRule::data).toList();
    }

    public static Collection<IncubationCondition> getDatapackConditionsSnapshot() {
        java.util.List<IncubationCondition> all = new java.util.ArrayList<>();
        all.addAll(DP_ENTITY_CONDITIONS.values());
        all.addAll(DP_BIOME_CONDITIONS.values());
        all.addAll(DP_DIM_CONDITIONS.values());
        return all;
    }

    public static IncubationConditionResult evaluateIncubation(ServerLevel level, BlockPos pos, IncubationEnvironmentSnapshot snapshot) {
        // Priority: API entity > DP entity > custom provider > API biome > DP biome > API dim > DP dim > vanilla fallback
        IncubationCondition entityCond = ENTITY_CONDITIONS.getOrDefault(snapshot.eggEntityId(), DP_ENTITY_CONDITIONS.get(snapshot.eggEntityId()));
        if (entityCond != null) {
            return IncubationConditionEvaluator.evaluate(snapshot, entityCond);
        }
        for (IncubationConditionProvider provider : CONDITION_PROVIDERS) {
            try {
                Optional<IncubationConditionResult> custom = provider.evaluate(level, pos, snapshot);
                if (custom.isPresent()) {
                    return custom.get();
                }
            } catch (Throwable ignored) {
            }
        }
        Map<String, IncubationCondition> mergedBiomes = new LinkedHashMap<>(DP_BIOME_CONDITIONS);
        mergedBiomes.putAll(BIOME_CONDITIONS);
        Map<String, IncubationCondition> mergedDims = new LinkedHashMap<>(DP_DIM_CONDITIONS);
        mergedDims.putAll(DIM_CONDITIONS);
        return IncubationConditionEvaluator.evaluateWithRegistries(snapshot, Map.of(), mergedBiomes, mergedDims);
    }
}
