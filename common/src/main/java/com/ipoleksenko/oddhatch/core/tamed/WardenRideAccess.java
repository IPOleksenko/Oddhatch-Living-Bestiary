package com.ipoleksenko.oddhatch.core.tamed;

/**
 * Tiny duck-typing accessor exposed by {@code WardenMixin} so {@code LivingEntityMixin}
 * can suppress {@code IN_WALL} suffocation damage for both the burrowed Warden and its rider.
 */
public interface WardenRideAccess {
    boolean oddhatch$isBurrowed();
    void oddhatch$setBurrowed(boolean burrowed);
}
