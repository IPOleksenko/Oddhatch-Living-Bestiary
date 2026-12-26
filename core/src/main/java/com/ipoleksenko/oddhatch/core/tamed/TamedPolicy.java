package com.ipoleksenko.oddhatch.core.tamed;

import com.ipoleksenko.oddhatch.config.OddhatchConfig;

import java.util.UUID;

/**
 * Shared policy checks for juvenile lock, owner/pet protection, and griefing rules.
 */
public final class TamedPolicy {
    private TamedPolicy() {
    }

    /** While juvenile (tamed or untamed from an egg), the mob can only walk. */
    public static boolean isActionBlockedByJuvenileLock(boolean managed, boolean juvenile) {
        return managed && juvenile;
    }

    /** True while a hatched egg mob can still be tamed before maturing wild. */
    public static boolean canBeTamedFromEgg(boolean tamed, boolean hatchedFromEgg, boolean tameExpired) {
        return !tamed && hatchedFromEgg && !tameExpired;
    }

    /** True when an untamed egg baby reaches adulthood and should turn wild. */
    public static boolean shouldExpireUntamedBaby(boolean tamed, boolean hatchedFromEgg, boolean juvenile, int growthTicks, int growthDuration) {
        return !tamed && hatchedFromEgg && juvenile && growthDuration > 0 && growthTicks >= growthDuration;
    }

    /** True when tamed mobs should be blocked from breaking or exploding blocks. */
    public static boolean shouldBlockGriefing(boolean tamed, OddhatchConfig config) {
        return tamed && (config == null || config.preventTamedGriefing);
    }

    /** Checks whether a tamed attacker may target or hurt the given entity. */
    public static boolean shouldBlockTargetOrAttack(
        boolean attackerTamed,
        boolean attackerJuvenile,
        UUID attackerOwner,
        UUID targetUuid,
        boolean targetTamed,
        UUID targetOwner,
        OddhatchConfig config
    ) {
        return shouldBlockTargetOrAttack(
            attackerTamed,
            attackerJuvenile,
            attackerOwner,
            false,
            targetUuid,
            targetTamed,
            targetOwner,
            config
        );
    }

    /**
     * Checks whether an attacker may target or damage a target entity.
     * Blocks juveniles, attacks on a pet's owner, friendly fire between same-owner pets,
     * and any mob targeting or hurting a player's tamed pet when {@code protect_tamed_pets_from_mobs} is enabled.
     */
    public static boolean shouldBlockTargetOrAttack(
        boolean attackerTamed,
        boolean attackerJuvenile,
        UUID attackerOwner,
        boolean attackerIsMob,
        UUID targetUuid,
        boolean targetTamed,
        UUID targetOwner,
        OddhatchConfig config
    ) {
        if (attackerTamed && attackerJuvenile) {
            return true;
        }
        if (attackerTamed && attackerOwner != null) {
            boolean protectOwner = config == null || config.ownerAggroProtection;
            if (protectOwner && targetUuid != null && attackerOwner.equals(targetUuid)) {
                return true;
            }
            boolean protectPets = config == null || config.preventPetFriendlyFire;
            if (protectPets && targetTamed && attackerOwner.equals(targetOwner)) {
                return true;
            }
        }
        boolean protectFromMobs = config == null || config.protectTamedPetsFromMobs;
        return protectFromMobs && attackerIsMob && targetTamed && targetOwner != null;
    }
}
