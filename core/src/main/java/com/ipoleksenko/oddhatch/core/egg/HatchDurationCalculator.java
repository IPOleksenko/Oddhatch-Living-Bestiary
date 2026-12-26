package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.api.EntityTameRuleData;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;

/**
 * Computes incubation duration in ticks for normal mobs and bosses with per-entity API/datapack multipliers.
 */
public final class HatchDurationCalculator {
    private HatchDurationCalculator() {
    }

    public static int calculateHatchTicks(String entityId, EntityTameRuleData rule, OddhatchConfig config) {
        boolean isBoss = isBossEntity(entityId, rule);
        int baseTicks = isBoss ? config.bossHatchTicks : config.normalHatchTicks;
        double mult = rule != null ? rule.hatchTimeMultiplier() : 1.0;
        return Math.max(20, (int) Math.round(baseTicks * mult));
    }

    public static int calculateGrowthTicks(String entityId, EntityTameRuleData rule, OddhatchConfig config) {
        boolean isBoss = isBossEntity(entityId, rule);
        int baseTicks = isBoss ? config.bossGrowthTicks : config.juvenileGrowthTicks;
        double mult = rule != null ? rule.hatchTimeMultiplier() : 1.0;
        return Math.max(20, (int) Math.round(baseTicks * Math.min(mult, 4.0)));
    }

    public static boolean isBossEntity(String entityId, EntityTameRuleData rule) {
        if (rule != null && rule.boss()) {
            return true;
        }
        return com.ipoleksenko.oddhatch.OddhatchConstants.VANILLA_BOSSES.contains(
            com.ipoleksenko.oddhatch.OddhatchConstants.normalizeEntityId(entityId)
        );
    }
}
