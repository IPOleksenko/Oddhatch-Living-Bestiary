package com.ipoleksenko.oddhatch.api;

/**
 * Single row in the generated hatch probability report table.
 */
public record OddsEntry(
    String dimension,
    String biome,
    double eggSpawnChance,
    String entityId,
    double baseWeight,
    double multiplier,
    double effectiveWeight,
    boolean clampedToMinWeight,
    boolean optedOut,
    boolean excludedReasonNonNatural,
    boolean fallbackCandidate,
    double probability,
    String textureKey,
    String notes
) {
}
