package com.ipoleksenko.oddhatch.content.crops;

/**
 * Policy for the reusable {@code oddhatch:kinberry_bush}.
 * Harvesting resets age to {@link #POST_HARVEST_AGE} instead of breaking the block.
 */
public final class KinberryGrowthPolicy {
    public static final int MIN_AGE = 0;
    public static final int POST_HARVEST_AGE = 1;
    public static final int MAX_AGE = 3;

    public record HarvestOutcome(int newAge, int berryCount, boolean bonusSeedDropped, boolean bushDestroyed) {
    }

    private KinberryGrowthPolicy() {
    }

    public static boolean isMature(int age) {
        return age >= MAX_AGE;
    }

    public static int nextGrowthAge(int currentAge, double roll, double growthChance) {
        if (currentAge >= MAX_AGE) {
            return MAX_AGE;
        }
        if (roll < Math.max(0.0, Math.min(1.0, growthChance))) {
            return currentAge + 1;
        }
        return currentAge;
    }

    public static HarvestOutcome harvest(int currentAge, double bonusSeedRoll, double bonusSeedChance, int berryRoll0Or1) {
        if (!isMature(currentAge)) {
            return new HarvestOutcome(currentAge, 0, false, false);
        }
        int berries = 1 + Math.max(0, Math.min(1, berryRoll0Or1));
        boolean bonusSeed = bonusSeedRoll < Math.max(0.0, Math.min(1.0, bonusSeedChance));
        // Keep the bush planted after harvesting.
        return new HarvestOutcome(POST_HARVEST_AGE, berries, bonusSeed, false);
    }
}
