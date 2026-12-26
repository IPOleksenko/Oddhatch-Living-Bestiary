package com.ipoleksenko.oddhatch.client;

/**
 * Carries interpolated pitch/roll lean angles from a mount to both the mount's own render state
 * and its rider's render state so rider and mount tilt together in {@code setupRotations}.
 */
public interface EntityRenderStateTiltAccess {
    float oddhatch$getSelfPitch();
    float oddhatch$getSelfRoll();
    float oddhatch$getSelfPivotY();
    void oddhatch$setSelfTilt(float pitch, float roll, float pivotY);

    float oddhatch$getRiderPitch();
    float oddhatch$getRiderRoll();
    float oddhatch$getRiderPivotY();
    void oddhatch$setRiderTilt(float pitch, float roll, float pivotY);

    default float oddhatch$getEntityScale() { return 1.0f; }
    default void oddhatch$setEntityScale(float scale) {}

    default boolean oddhatch$isHiddenFirstPerson() { return false; }
    default void oddhatch$setHiddenFirstPerson(boolean hidden) {}
}
