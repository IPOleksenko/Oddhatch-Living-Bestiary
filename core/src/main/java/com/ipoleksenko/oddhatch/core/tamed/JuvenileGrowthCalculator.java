package com.ipoleksenko.oddhatch.core.tamed;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EntityTameRuleData;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.core.egg.HatchDurationCalculator;

/**
 * Computes starting juvenile scale and smooth linear growth from juvenile to adult ({@code 1.0}).
 */
public final class JuvenileGrowthCalculator {
    private JuvenileGrowthCalculator() {
    }

    public static float resolveStartingScale(String entityId, EntityTameRuleData rule, OddhatchConfig config) {
        if (rule != null && rule.scaleOverride().isPresent()) {
            return clampScale(rule.scaleOverride().get());
        }
        boolean isBoss = HatchDurationCalculator.isBossEntity(entityId, rule);
        if (OddhatchConstants.ENTITY_GIANT.equals(OddhatchConstants.normalizeEntityId(entityId))) {
            return clampScale(Math.min(config.defaultBossJuvenileScale, 0.25));
        }
        return clampScale(isBoss ? config.defaultBossJuvenileScale : config.defaultJuvenileScale);
    }

    public static float computeCurrentScale(float startScale, int elapsedTicks, int growthDurationTicks) {
        float clampedStart = clampScale(startScale);
        if (growthDurationTicks <= 0 || elapsedTicks >= growthDurationTicks) {
            return 1.0f;
        }
        if (elapsedTicks <= 0) {
            return clampedStart;
        }
        double t = (double) elapsedTicks / (double) growthDurationTicks;
        return (float) Math.min(1.0, clampedStart + (1.0 - clampedStart) * t);
    }

    public static float clampScale(double raw) {
        if (Double.isNaN(raw)) {
            return 0.40f;
        }
        return (float) Math.max(OddhatchConstants.MIN_SAFE_SCALE, Math.min(OddhatchConstants.MAX_SAFE_SCALE, raw));
    }
}
