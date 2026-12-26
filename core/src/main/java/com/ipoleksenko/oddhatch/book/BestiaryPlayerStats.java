package com.ipoleksenko.oddhatch.book;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Per-player progress record for one canonical {@code entity_id} in the Living Bestiary.
 */
public final class BestiaryPlayerStats {
    private boolean discovered;
    private int hatchedCount;
    private int bredCount;
    private final Set<String> unlockedVariants = new LinkedHashSet<>();

    public BestiaryPlayerStats() {
    }

    public BestiaryPlayerStats(boolean discovered, int hatchedCount, int bredCount, Set<String> unlockedVariants) {
        this.discovered = discovered;
        this.hatchedCount = Math.max(0, hatchedCount);
        this.bredCount = Math.max(0, bredCount);
        if (unlockedVariants != null) {
            this.unlockedVariants.addAll(unlockedVariants);
        }
    }

    public boolean isDiscovered() { return discovered; }
    public int getHatchedCount() { return hatchedCount; }
    public int getBredCount() { return bredCount; }
    public Set<String> getUnlockedVariants() { return Collections.unmodifiableSet(unlockedVariants); }

    public void recordTamed(String variant) {
        this.discovered = true;
        addVariant(variant);
    }

    public void recordHatched(String variant) {
        this.discovered = true;
        this.hatchedCount++;
        addVariant(variant);
    }

    public void recordBred(String variant) {
        this.discovered = true;
        this.bredCount++;
        addVariant(variant);
    }

    public void addVariant(String variant) {
        if (variant != null && !variant.isBlank()) {
            this.unlockedVariants.add(variant.trim());
        } else {
            this.unlockedVariants.add("default");
        }
    }

    public BestiaryPlayerStats copy() {
        return new BestiaryPlayerStats(discovered, hatchedCount, bredCount, new LinkedHashSet<>(unlockedVariants));
    }
}
