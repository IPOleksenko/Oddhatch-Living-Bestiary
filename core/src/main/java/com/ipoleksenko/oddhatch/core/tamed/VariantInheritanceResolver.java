package com.ipoleksenko.oddhatch.core.tamed;

import java.util.List;
import java.util.Random;

/**
 * Resolves offspring variant inheritance and mutation when breeding tamed mobs with Kinberry.
 */
public final class VariantInheritanceResolver {
    private VariantInheritanceResolver() {
    }

    public static String resolveOffspringVariant(
        String parentAVariant,
        String parentBVariant,
        List<String> knownVariants,
        double mutationChance,
        Random random
    ) {
        if (knownVariants != null && !knownVariants.isEmpty() && random.nextDouble() < Math.max(0.0, Math.min(1.0, mutationChance))) {
            return knownVariants.get(random.nextInt(knownVariants.size()));
        }
        boolean hasA = parentAVariant != null && !parentAVariant.isBlank();
        boolean hasB = parentBVariant != null && !parentBVariant.isBlank();
        if (hasA && hasB) {
            return random.nextBoolean() ? parentAVariant : parentBVariant;
        }
        if (hasA) {
            return parentAVariant;
        }
        if (hasB) {
            return parentBVariant;
        }
        if (knownVariants != null && !knownVariants.isEmpty()) {
            return knownVariants.get(random.nextInt(knownVariants.size()));
        }
        return "default";
    }
}
