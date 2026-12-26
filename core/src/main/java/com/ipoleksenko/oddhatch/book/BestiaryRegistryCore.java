package com.ipoleksenko.oddhatch.book;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EntityTameRuleData;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.core.egg.BiomeSpawnWeightResolver;
import com.ipoleksenko.oddhatch.core.egg.EggTextureResolver;
import com.ipoleksenko.oddhatch.core.egg.HatchDurationCalculator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Builds bestiary tabs with opt-out filtering, canonical ID deduplication
 * (so natively tameable mobs don't get duplicate entries), a separate entry
 * for {@code minecraft:giant}, and no empty mod tabs.
 */
public final class BestiaryRegistryCore {
    public record EntityCandidate(String entityId, boolean isNativeTameable) {
    }

    private BestiaryRegistryCore() {
    }

    /**
     * Maps tamed-copy aliases (like {@code tamed_*} or {@code *_tamed}) back to the base
     * entity ID when one exists, so each mob appears once.
     */
    public static String canonicalizeEntityId(String rawId, Set<String> allKnownIds) {
        String norm = OddhatchConstants.normalizeEntityId(rawId);
        String ns = OddhatchConstants.namespaceOf(norm);
        String path = OddhatchConstants.pathOf(norm);

        if (path.startsWith("tamed_")) {
            String base = ns + ":" + path.substring("tamed_".length());
            if (allKnownIds.contains(base)) {
                return base;
            }
        }
        if (path.endsWith("_tamed")) {
            String base = ns + ":" + path.substring(0, path.length() - "_tamed".length());
            if (allKnownIds.contains(base)) {
                return base;
            }
        }
        return norm;
    }

    public static List<BestiaryTabData> buildTabs(
        List<EntityCandidate> candidates,
        OddhatchConfig config,
        Function<String, EntityTameRuleData> ruleLookup
    ) {
        Set<String> allIds = new LinkedHashSet<>();
        for (EntityCandidate c : candidates) {
            allIds.add(OddhatchConstants.normalizeEntityId(c.entityId()));
        }

        // Canonical deduplicated map keyed by canonical entity_id
        Map<String, BestiaryEntryData> entriesById = new LinkedHashMap<>();

        for (EntityCandidate candidate : candidates) {
            String canonicalId = canonicalizeEntityId(candidate.entityId(), allIds);
            if (BiomeSpawnWeightResolver.isOptedOut(canonicalId, config, ruleLookup)) {
                continue;
            }

            EntityTameRuleData rule = ruleLookup == null ? null : ruleLookup.apply(canonicalId);
            boolean nativeTameable = candidate.isNativeTameable()
                || OddhatchConstants.DEFAULT_NATIVE_TAMEABLE.contains(canonicalId)
                || (rule != null && rule.nativeTameable());

            String texKey = EggTextureResolver.resolveKey(canonicalId, rule);
            boolean isBoss = HatchDurationCalculator.isBossEntity(canonicalId, rule);
            boolean isGiant = OddhatchConstants.ENTITY_GIANT.equals(canonicalId);

            Set<String> variants = new LinkedHashSet<>(BestiaryVariantCatalogue.getDefaultVariants(canonicalId));
            if (rule != null) {
                variants.addAll(rule.variants());
            }

            String acquisitionHint = resolveAcquisitionHint(canonicalId, rule, nativeTameable);
            String modId = OddhatchConstants.namespaceOf(canonicalId);

            BestiaryEntryData entry = new BestiaryEntryData(
                canonicalId, modId, texKey, nativeTameable, isBoss, isGiant,
                new ArrayList<>(variants), acquisitionHint
            );

            // Preserve nativeTameable flag if any candidate merged into this canonical ID was native
            BestiaryEntryData prev = entriesById.get(canonicalId);
            if (prev != null) {
                if (prev.nativeTameable() && !entry.nativeTameable()) {
                    entry = new BestiaryEntryData(
                        canonicalId, modId, texKey, true, isBoss, isGiant,
                        new ArrayList<>(variants), acquisitionHint
                    );
                }
            }
            entriesById.put(canonicalId, entry);
        }

        Map<String, List<BestiaryEntryData>> byMod = new LinkedHashMap<>();
        for (BestiaryEntryData entry : entriesById.values()) {
            byMod.computeIfAbsent(entry.modId(), k -> new ArrayList<>()).add(entry);
        }

        List<BestiaryTabData> tabs = new ArrayList<>();
        List<String> modOrder = new ArrayList<>(byMod.keySet());
        modOrder.sort((a, b) -> {
            if ("minecraft".equals(a) && !"minecraft".equals(b)) return -1;
            if ("minecraft".equals(b) && !"minecraft".equals(a)) return 1;
            return a.compareTo(b);
        });

        for (String modId : modOrder) {
            List<BestiaryEntryData> list = byMod.get(modId);
            if (list == null || list.isEmpty()) {
                continue; // Never show empty tabs!
            }
            list.sort(Comparator.comparing(BestiaryEntryData::entityId));
            tabs.add(new BestiaryTabData(modId, list));
        }

        return tabs;
    }

    private static String resolveAcquisitionHint(String entityId, EntityTameRuleData rule, boolean nativeTameable) {
        if (rule != null && rule.acquisitionNote().isPresent()) {
            return rule.acquisitionNote().get();
        }
        if (OddhatchConstants.ENTITY_ENDER_DRAGON.equals(entityId)) return "oddhatch.acquisition.ender_dragon";
        if (OddhatchConstants.ENTITY_WITHER.equals(entityId)) return "oddhatch.acquisition.wither";
        if (OddhatchConstants.ENTITY_WARDEN.equals(entityId)) return "oddhatch.acquisition.warden";
        if (OddhatchConstants.ENTITY_GUARDIAN.equals(entityId) || OddhatchConstants.ENTITY_ELDER_GUARDIAN.equals(entityId)) {
            return "oddhatch.acquisition.guardian";
        }
        if (OddhatchConstants.ENTITY_GIANT.equals(entityId)) return "oddhatch.acquisition.giant";
        if (nativeTameable) return "oddhatch.acquisition.native_tame";
        if (rule != null && rule.customAcquisition().type() != com.ipoleksenko.oddhatch.api.CustomAcquisitionSpec.AcquisitionType.NONE) {
            return "oddhatch.acquisition.custom_api";
        }
        return "oddhatch.acquisition.natural";
    }
}
