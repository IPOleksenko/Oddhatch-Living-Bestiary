package com.ipoleksenko.oddhatch.core.tamed;

import java.util.UUID;

/**
 * Persistent per-mob taming, juvenile, and sitting state saved on every entity via {@code EntityMixin}.
 */
public final class TamedMobData {
    private boolean tamed;
    private boolean hatchedFromEgg;
    private boolean tameExpired;
    private boolean sitting;
    private int tameProgress;
    private int tameRequired = 2;
    private UUID ownerUuid;
    private boolean juvenile;
    private int growthTicks;
    private int growthDuration;
    private float startScale = 0.40f;
    private boolean usesNativeBaby;
    private String origin = "natural";
    private String variant = "default";
    private int kinberryLoveTicks;
    private int breedingCooldownTicks;

    public boolean isTamed() { return tamed; }
    public void setTamed(boolean tamed) { this.tamed = tamed; }

    public boolean isHatchedFromEgg() { return hatchedFromEgg; }
    public void setHatchedFromEgg(boolean hatchedFromEgg) { this.hatchedFromEgg = hatchedFromEgg; }

    public boolean isTameExpired() { return tameExpired; }
    public void setTameExpired(boolean tameExpired) { this.tameExpired = tameExpired; }

    public boolean isSitting() { return sitting; }
    public void setSitting(boolean sitting) { this.sitting = sitting; }

    public int getTameProgress() { return tameProgress; }
    public void setTameProgress(int tameProgress) { this.tameProgress = Math.max(0, tameProgress); }

    public int getTameRequired() { return tameRequired; }
    public void setTameRequired(int tameRequired) { this.tameRequired = Math.max(1, tameRequired); }

    public boolean isManaged() { return tamed || hatchedFromEgg; }

    public UUID getOwnerUuid() { return ownerUuid; }
    public void setOwnerUuid(UUID ownerUuid) { this.ownerUuid = ownerUuid; }

    public boolean isJuvenile() { return juvenile; }
    public void setJuvenile(boolean juvenile) { this.juvenile = juvenile; }

    public int getGrowthTicks() { return growthTicks; }
    public void setGrowthTicks(int growthTicks) { this.growthTicks = Math.max(0, growthTicks); }

    public int getGrowthDuration() { return growthDuration; }
    public void setGrowthDuration(int growthDuration) { this.growthDuration = Math.max(1, growthDuration); }

    public float getStartScale() { return startScale; }
    public void setStartScale(float startScale) { this.startScale = JuvenileGrowthCalculator.clampScale(startScale); }

    public boolean isUsesNativeBaby() { return usesNativeBaby; }
    public void setUsesNativeBaby(boolean usesNativeBaby) { this.usesNativeBaby = usesNativeBaby; }

    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = (origin == null || origin.isBlank()) ? "natural" : origin; }

    public String getVariant() { return variant; }
    public void setVariant(String variant) { this.variant = (variant == null || variant.isBlank()) ? "default" : variant; }

    public int getKinberryLoveTicks() { return kinberryLoveTicks; }
    public void setKinberryLoveTicks(int ticks) { this.kinberryLoveTicks = Math.max(0, ticks); }

    public boolean isInLove() { return kinberryLoveTicks > 0; }

    public int getBreedingCooldownTicks() { return breedingCooldownTicks; }
    public void setBreedingCooldownTicks(int ticks) { this.breedingCooldownTicks = Math.max(0, ticks); }

    public void copyFrom(TamedMobData other) {
        if (other == null) {
            return;
        }
        this.tamed = other.tamed;
        this.hatchedFromEgg = other.hatchedFromEgg;
        this.tameExpired = other.tameExpired;
        this.sitting = other.sitting;
        this.tameProgress = other.tameProgress;
        this.tameRequired = other.tameRequired;
        this.ownerUuid = other.ownerUuid;
        this.juvenile = other.juvenile;
        this.growthTicks = other.growthTicks;
        this.growthDuration = other.growthDuration;
        this.startScale = other.startScale;
        this.usesNativeBaby = other.usesNativeBaby;
        this.origin = other.origin;
        this.variant = other.variant;
        this.kinberryLoveTicks = 0;
        this.breedingCooldownTicks = other.breedingCooldownTicks;
    }
}
