package com.ipoleksenko.oddhatch.core.tamed;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.warden.Warden;

/**
 * Enforces the strict {@code juvenile_lock} contract:
 * while a managed mob is still a juvenile, it can only walk.
 * Attacks, targets, aggro, projectiles, explosions, abilities, auras, and block interactions are disabled.
 */
public final class JuvenileLock {
    private JuvenileLock() {
    }

    public static boolean isLocked(Mob mob) {
        return TamedMobController.isJuvenile(mob);
    }

    public static void enforcePassiveState(Mob mob) {
        if (mob.getTarget() != null) {
            mob.setTarget(null);
        }
        mob.setLastHurtByMob(null);
        mob.setLastHurtMob(null);
        mob.setAggressive(false);

        // Erase combat / anger / attack memories for Brain-driven mobs (Warden, Piglin, Hoglin, Breeze, etc.)
        var brain = mob.getBrain();
        if (brain != null) {
            clearMemory(brain, MemoryModuleType.ATTACK_TARGET);
            clearMemory(brain, MemoryModuleType.ANGRY_AT);
            clearMemory(brain, MemoryModuleType.ROAR_TARGET);
            clearMemory(brain, MemoryModuleType.HURT_BY_ENTITY);
            clearMemory(brain, MemoryModuleType.DISTURBANCE_LOCATION);
            clearMemory(brain, MemoryModuleType.ATTACK_COOLING_DOWN);
        }

        if (mob instanceof Creeper creeper) {
            creeper.setSwellDir(-1);
        }
        if (mob instanceof Warden warden) {
            // Suppress Warden anger accumulation on nearby targets while juvenile
            warden.getAngerManagement().clearAnger(null);
        }
        if (mob instanceof Chicken chicken) {
            chicken.eggTime = Math.max(chicken.eggTime, 6000);
        }
    }

    private static <T> void clearMemory(net.minecraft.world.entity.ai.Brain<?> brain, MemoryModuleType<T> type) {
        try {
            if (brain.hasMemoryValue(type)) {
                brain.eraseMemory(type);
            }
        } catch (Exception ignored) {
            // Some mobs' brains do not declare every memory module; skip safely.
        }
    }
}
