package com.ipoleksenko.oddhatch.config;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.List;

/**
 * Represents a biome's natural spawn pool within a specific dimension.
 */
public record BiomeSpawnPool(
    String dimensionId,
    String biomeId,
    List<MobSpawnWeight> spawns
) {
    public BiomeSpawnPool {
        dimensionId = OddhatchConstants.normalizeEntityId(dimensionId);
        biomeId = OddhatchConstants.normalizeEntityId(biomeId);
        spawns = spawns == null ? List.of() : List.copyOf(spawns);
    }
}
