package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Declarative incubation habitat rule usable for dimensions, biomes, or specific entities
 * (including third-party modded dimensions via {@code OddhatchApi} or JSON datapacks).
 */
public final class IncubationCondition {
    public enum TargetScope {
        DIMENSION, BIOME, ENTITY
    }

    private final String id;
    private final TargetScope scope;
    private final String targetId;
    private final Set<String> preferredBlocks;
    private final Set<String> forbiddenBlocks;
    private final Set<String> preferredDimensions;
    private final Set<String> forbiddenDimensions;
    private final Integer minLightLevel;
    private final Integer maxLightLevel;
    private final Integer minY;
    private final Integer maxY;
    private final double optimalMultiplier;
    private final double neutralMultiplier;
    private final double badMultiplier;
    private final double incubatorBonus;
    private final String hintKey;
    private final int priority;

    private IncubationCondition(Builder b) {
        this.id = b.id == null || b.id.isBlank() ? "oddhatch:custom" : b.id.trim();
        this.scope = b.scope == null ? TargetScope.DIMENSION : b.scope;
        this.targetId = b.targetId == null ? "" : OddhatchConstants.normalizeEntityId(b.targetId);
        this.preferredBlocks = Collections.unmodifiableSet(new LinkedHashSet<>(b.preferredBlocks));
        this.forbiddenBlocks = Collections.unmodifiableSet(new LinkedHashSet<>(b.forbiddenBlocks));
        this.preferredDimensions = Collections.unmodifiableSet(new LinkedHashSet<>(b.preferredDimensions));
        this.forbiddenDimensions = Collections.unmodifiableSet(new LinkedHashSet<>(b.forbiddenDimensions));
        this.minLightLevel = b.minLightLevel;
        this.maxLightLevel = b.maxLightLevel;
        this.minY = b.minY;
        this.maxY = b.maxY;
        this.optimalMultiplier = Math.max(0.1, b.optimalMultiplier);
        this.neutralMultiplier = Math.max(0.05, b.neutralMultiplier);
        this.badMultiplier = Math.max(0.01, Math.min(1.0, b.badMultiplier));
        this.incubatorBonus = Math.max(1.0, b.incubatorBonus);
        this.hintKey = (b.hintKey == null || b.hintKey.isBlank()) ? "oddhatch.condition.neutral" : b.hintKey.trim();
        this.priority = b.priority;
    }

    public String id() { return id; }
    public TargetScope scope() { return scope; }
    public String targetId() { return targetId; }
    public Set<String> preferredBlocks() { return preferredBlocks; }
    public Set<String> forbiddenBlocks() { return forbiddenBlocks; }
    public Set<String> preferredDimensions() { return preferredDimensions; }
    public Set<String> forbiddenDimensions() { return forbiddenDimensions; }
    public Integer minLightLevel() { return minLightLevel; }
    public Integer maxLightLevel() { return maxLightLevel; }
    public Integer minY() { return minY; }
    public Integer maxY() { return maxY; }
    public double optimalMultiplier() { return optimalMultiplier; }
    public double neutralMultiplier() { return neutralMultiplier; }
    public double badMultiplier() { return badMultiplier; }
    public double incubatorBonus() { return incubatorBonus; }
    public String hintKey() { return hintKey; }
    public int priority() { return priority; }

    public static Builder builder(String id, TargetScope scope, String targetId) {
        return new Builder(id, scope, targetId);
    }

    public static final class Builder {
        private final String id;
        private final TargetScope scope;
        private final String targetId;
        private final Set<String> preferredBlocks = new LinkedHashSet<>();
        private final Set<String> forbiddenBlocks = new LinkedHashSet<>();
        private final Set<String> preferredDimensions = new LinkedHashSet<>();
        private final Set<String> forbiddenDimensions = new LinkedHashSet<>();
        private Integer minLightLevel;
        private Integer maxLightLevel;
        private Integer minY;
        private Integer maxY;
        private double optimalMultiplier = 1.5;
        private double neutralMultiplier = 1.0;
        private double badMultiplier = 0.10; // 10× slower in poor conditions!
        private double incubatorBonus = 1.35; // ~2.0× when optimal + inside Incubator!
        private String hintKey = "oddhatch.condition.neutral";
        private int priority = 100;

        private Builder(String id, TargetScope scope, String targetId) {
            this.id = id;
            this.scope = scope;
            this.targetId = targetId;
        }

        public Builder preferredBlocks(Set<String> blocks) {
            if (blocks != null) blocks.forEach(s -> this.preferredBlocks.add(OddhatchConstants.normalizeEntityId(s)));
            return this;
        }
        public Builder preferredBlock(String block) {
            if (block != null && !block.isBlank()) this.preferredBlocks.add(OddhatchConstants.normalizeEntityId(block));
            return this;
        }
        public Builder forbiddenBlocks(Set<String> blocks) {
            if (blocks != null) blocks.forEach(s -> this.forbiddenBlocks.add(OddhatchConstants.normalizeEntityId(s)));
            return this;
        }
        public Builder forbiddenBlock(String block) {
            if (block != null && !block.isBlank()) this.forbiddenBlocks.add(OddhatchConstants.normalizeEntityId(block));
            return this;
        }
        public Builder preferredDimensions(Set<String> dims) {
            if (dims != null) dims.forEach(s -> this.preferredDimensions.add(OddhatchConstants.normalizeEntityId(s)));
            return this;
        }
        public Builder preferredDimension(String dim) {
            if (dim != null && !dim.isBlank()) this.preferredDimensions.add(OddhatchConstants.normalizeEntityId(dim));
            return this;
        }
        public Builder forbiddenDimensions(Set<String> dims) {
            if (dims != null) dims.forEach(s -> this.forbiddenDimensions.add(OddhatchConstants.normalizeEntityId(s)));
            return this;
        }
        public Builder lightRange(Integer minLight, Integer maxLight) {
            this.minLightLevel = minLight;
            this.maxLightLevel = maxLight;
            return this;
        }
        public Builder yRange(Integer minY, Integer maxY) {
            this.minY = minY;
            this.maxY = maxY;
            return this;
        }
        public Builder multipliers(double optimal, double neutral, double bad) {
            this.optimalMultiplier = optimal;
            this.neutralMultiplier = neutral;
            this.badMultiplier = bad;
            return this;
        }
        public Builder incubatorBonus(double bonus) {
            this.incubatorBonus = bonus;
            return this;
        }
        public Builder hintKey(String key) {
            this.hintKey = key;
            return this;
        }
        public Builder priority(int priority) {
            this.priority = priority;
            return this;
        }

        public IncubationCondition build() {
            return new IncubationCondition(this);
        }
    }
}
