package com.ipoleksenko.oddhatch.core.tamed;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ServerExplosion;

/**
 * Helper used by {@code ServerExplosionMixin} and mob mixins to stop tamed mobs
 * and their projectiles from breaking or burning blocks.
 */
public final class AntiGriefGuard {
    private AntiGriefGuard() {
    }

    public static boolean shouldSuppressExplosionBlockDamage(ServerExplosion explosion) {
        if (explosion == null) {
            return false;
        }
        Entity source = explosion.getDirectSourceEntity();
        Entity indirect = explosion.getIndirectSourceEntity();
        var ds = explosion.getDamageSource();
        Entity dsEntity = ds == null ? null : ds.getEntity();
        Entity dsDirect = ds == null ? null : ds.getDirectEntity();
        return isTamedOrOwnedProjectile(source)
            || isTamedOrOwnedProjectile(indirect)
            || isTamedOrOwnedProjectile(dsEntity)
            || isTamedOrOwnedProjectile(dsDirect);
    }

    public static boolean isTamedOrOwnedProjectile(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (TamedMobController.shouldBlockGriefing(entity)) {
            return true;
        }
        if (entity instanceof Projectile proj) {
            Entity owner = proj.getOwner();
            return owner != null && TamedMobController.shouldBlockGriefing(owner);
        }
        return false;
    }
}
