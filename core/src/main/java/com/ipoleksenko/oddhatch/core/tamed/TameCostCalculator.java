package com.ipoleksenko.oddhatch.core.tamed;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EntityTameRuleData;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;

/**
 * Computes how many taming items a hatched baby needs, scaled by egg rarity
 * unless overridden by an API rule or datapack.
 */
public final class TameCostCalculator {
    public static final int MAX_TAME_FEEDS = 1024;

    private TameCostCalculator() {
    }

    /**
     * Priority: manual rule override (clamped 1..1024), boss tier (dragon 160,
     * wither 64, warden 96), giant (16), then natural biome spawn share P(m).
     */
    public static int calculateFeedsRequired(
        String entityId,
        double eggSpawnProbability,
        EntityTameRuleData rule,
        OddhatchConfig config
    ) {
        if (rule != null && rule.tameFeedsRequired().isPresent()) {
            return Math.max(1, Math.min(MAX_TAME_FEEDS, rule.tameFeedsRequired().get()));
        }

        String norm = OddhatchConstants.normalizeEntityId(entityId);
        if (OddhatchConstants.ENTITY_GIANT.equals(norm)) {
            return 16;
        }

        boolean isBoss = (rule != null && rule.boss()) || OddhatchConstants.VANILLA_BOSSES.contains(norm);
        if (isBoss) {
            if (rule != null && rule.customAcquisition().type() != com.ipoleksenko.oddhatch.api.CustomAcquisitionSpec.AcquisitionType.NONE
                && rule.customAcquisition().chance() > 0.0) {
                return bossFeedsForChance(rule.customAcquisition().chance());
            }
            if (OddhatchConstants.ENTITY_ENDER_DRAGON.equals(norm)) {
                double ch = config == null ? 0.01 : config.dragonRepeatKillChance;
                return bossFeedsForChance(ch);
            }
            if (OddhatchConstants.ENTITY_WITHER.equals(norm)) {
                return 64;
            }
            if (OddhatchConstants.ENTITY_WARDEN.equals(norm)) {
                double ch = config == null ? 0.04 : config.wardenAncientCityChestChance;
                return bossFeedsForChance(ch);
            }
            if (OddhatchConstants.ENTITY_GUARDIAN.equals(norm)) {
                return 32;
            }
            if (OddhatchConstants.ENTITY_ELDER_GUARDIAN.equals(norm)) {
                return 48;
            }
            return config == null ? 64 : Math.max(32, config.bossTameFeedsRequired);
        }

        if (eggSpawnProbability > 0.0) {
            if (eggSpawnProbability >= 0.12) return 1;
            if (eggSpawnProbability >= 0.04) return 2;
            if (eggSpawnProbability >= 0.01) return 4;
            if (eggSpawnProbability >= 0.002) return 8;
            return 16;
        }

        return config == null ? 2 : Math.max(1, config.tameFeedsRequired);
    }

    private static int bossFeedsForChance(double chance) {
        if (chance <= 0.015) return 160; // 2.5 stacks (e.g. 1% Ender Dragon)
        if (chance <= 0.03) return 128;  // 2 stacks
        if (chance <= 0.06) return 96;   // 1.5 stacks (e.g. 4% Warden)
        return 64;                       // 1 stack
    }
}
