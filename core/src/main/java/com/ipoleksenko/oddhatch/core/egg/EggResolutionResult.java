package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.api.OddEggSpec;

/**
 * Result of resolving a biome spawn pool entry into a fixed {@link OddEggSpec}.
 */
public record EggResolutionResult(
    OddEggSpec eggSpec,
    boolean usedFallback,
    boolean replacedZombieWithGiant,
    double selectedProbability
) {
}
