package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.Collections;
import java.util.Set;

/**
 * Snapshot of the world environment around an Odd Egg or Incubator.
 */
public record IncubationEnvironmentSnapshot(
    String eggEntityId,
    String eggOriginDimension,
    String eggOriginBiome,
    String currentDimension,
    String currentBiome,
    Set<String> nearbyBlocks,
    int lightLevel,
    int posY,
    boolean insideIncubator
) {
    public IncubationEnvironmentSnapshot {
        eggEntityId = OddhatchConstants.normalizeEntityId(eggEntityId);
        eggOriginDimension = OddhatchConstants.normalizeEntityId(eggOriginDimension);
        eggOriginBiome = OddhatchConstants.normalizeEntityId(eggOriginBiome);
        currentDimension = OddhatchConstants.normalizeEntityId(currentDimension);
        currentBiome = OddhatchConstants.normalizeEntityId(currentBiome);
        nearbyBlocks = nearbyBlocks == null ? Set.of() : Collections.unmodifiableSet(nearbyBlocks);
        lightLevel = Math.max(0, Math.min(15, lightLevel));
    }
}
