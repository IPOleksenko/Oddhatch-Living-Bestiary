package com.ipoleksenko.oddhatch.api;

/**
 * Functional interface allowing third-party mods to supply custom egg acquisition,
 * loot/drop logic, or direct spawning/taming for mobs without normal natural spawns.
 */
@FunctionalInterface
public interface CustomAcquisitionRule {
    AcquisitionContext.AcquisitionResult tryAcquire(AcquisitionContext context);

    static CustomAcquisitionRule noop() {
        return ctx -> AcquisitionContext.AcquisitionResult.notHandled();
    }
}
