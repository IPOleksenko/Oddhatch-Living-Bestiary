package com.ipoleksenko.oddhatch.core.tamed;

/**
 * Tracks smoothed pitch (nose up positive, nose down negative) and banking roll (right bank negative)
 * for ridden mounts so both the mount model and its rider lean together coherently.
 */
public interface MountMotionAccess {
    float oddhatch$getMountPitch();
    float oddhatch$getMountPitchO();
    float oddhatch$getMountRoll();
    float oddhatch$getMountRollO();
    void oddhatch$setMountMotion(float pitch, float roll);
}
