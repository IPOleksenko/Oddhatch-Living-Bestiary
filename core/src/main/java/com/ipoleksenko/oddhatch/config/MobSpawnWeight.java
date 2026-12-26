package com.ipoleksenko.oddhatch.config;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.Collections;
import java.util.Set;

/**
 * Single mob spawn entry extracted from a biome's {@code MobSpawnSettings} (or fixture for tests/reports).
 */
public record MobSpawnWeight(
    String entityId,
    int weight,
    Set<String> tags
) {
    public MobSpawnWeight {
        entityId = OddhatchConstants.normalizeEntityId(entityId);
        weight = Math.max(0, weight);
        tags = tags == null ? Set.of() : Collections.unmodifiableSet(tags);
    }

    public MobSpawnWeight(String entityId, int weight) {
        this(entityId, weight, Set.of());
    }
}
