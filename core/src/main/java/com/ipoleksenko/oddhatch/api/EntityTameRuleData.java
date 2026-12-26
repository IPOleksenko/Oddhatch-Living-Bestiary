package com.ipoleksenko.oddhatch.api;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Pure Java data representation of a per-entity taming rule shared across API, datapacks, and tests.
 * <p>
 * {@code tameable == false} (opt-out) always wins when merging rules.
 */
public final class EntityTameRuleData {
    private final String entityId;
    private final boolean tameable;
    private final double weightMultiplier;
    private final String eggTexture;
    private final Double scaleOverride;
    private final double hatchTimeMultiplier;
    private final boolean boss;
    private final boolean nativeTameable;
    private final boolean excludeFromNaturalPool;
    private final List<String> variants;
    private final List<String> tameItems;
    private final Integer tameFeedsRequired;
    private final String acquisitionNote;
    private final CustomAcquisitionSpec customAcquisition;
    private final int priority;

    private EntityTameRuleData(Builder b) {
        this.entityId = OddhatchConstants.normalizeEntityId(Objects.requireNonNull(b.entityId, "entityId"));
        this.tameable = b.tameable;
        this.weightMultiplier = Math.max(0.0, b.weightMultiplier);
        this.eggTexture = (b.eggTexture == null || b.eggTexture.isBlank()) ? null : b.eggTexture.trim();
        this.scaleOverride = b.scaleOverride == null ? null
            : Math.max(OddhatchConstants.MIN_SAFE_SCALE, Math.min(OddhatchConstants.MAX_SAFE_SCALE, b.scaleOverride));
        this.hatchTimeMultiplier = Math.max(0.05, Math.min(100.0, b.hatchTimeMultiplier));
        this.boss = b.boss;
        this.nativeTameable = b.nativeTameable;
        this.excludeFromNaturalPool = b.excludeFromNaturalPool;
        this.variants = Collections.unmodifiableList(new ArrayList<>(new LinkedHashSet<>(b.variants)));
        this.tameItems = Collections.unmodifiableList(new ArrayList<>(new LinkedHashSet<>(b.tameItems)));
        this.tameFeedsRequired = b.tameFeedsRequired == null ? null : Math.max(1, Math.min(1024, b.tameFeedsRequired));
        this.acquisitionNote = (b.acquisitionNote == null || b.acquisitionNote.isBlank()) ? null : b.acquisitionNote.trim();
        this.customAcquisition = b.customAcquisition == null ? CustomAcquisitionSpec.none() : b.customAcquisition;
        this.priority = b.priority;
    }

    public String entityId() { return entityId; }
    public boolean tameable() { return tameable; }
    public double weightMultiplier() { return weightMultiplier; }
    public Optional<String> eggTexture() { return Optional.ofNullable(eggTexture); }
    public Optional<Double> scaleOverride() { return Optional.ofNullable(scaleOverride); }
    public double hatchTimeMultiplier() { return hatchTimeMultiplier; }
    public boolean boss() { return boss; }
    public boolean nativeTameable() { return nativeTameable; }
    public boolean excludeFromNaturalPool() { return excludeFromNaturalPool; }
    public List<String> variants() { return variants; }
    public List<String> tameItems() { return tameItems; }
    public Optional<Integer> tameFeedsRequired() { return Optional.ofNullable(tameFeedsRequired); }
    public Optional<String> acquisitionNote() { return Optional.ofNullable(acquisitionNote); }
    public CustomAcquisitionSpec customAcquisition() { return customAcquisition; }
    public int priority() { return priority; }

    /**
     * Merges two rules for the same entity. Opt-out ({@code tameable == false}) takes priority.
     * For other fields, the higher-priority rule wins (falling back to the lower rule when unset).
     */
    public static EntityTameRuleData merge(EntityTameRuleData existing, EntityTameRuleData incoming) {
        if (existing == null) {
            return incoming;
        }
        if (incoming == null) {
            return existing;
        }
        boolean mergedTameable = existing.tameable && incoming.tameable;
        EntityTameRuleData high = incoming.priority >= existing.priority ? incoming : existing;
        EntityTameRuleData low = high == incoming ? existing : incoming;

        Set<String> mergedVariants = new LinkedHashSet<>(low.variants);
        mergedVariants.addAll(high.variants);

        Builder b = builder(high.entityId)
            .tameable(mergedTameable)
            .weightMultiplier(high.weightMultiplier != 1.0 ? high.weightMultiplier : low.weightMultiplier)
            .eggTexture(high.eggTexture != null ? high.eggTexture : low.eggTexture)
            .scaleOverride(high.scaleOverride != null ? high.scaleOverride : low.scaleOverride)
            .hatchTimeMultiplier(high.hatchTimeMultiplier != 1.0 ? high.hatchTimeMultiplier : low.hatchTimeMultiplier)
            .boss(high.boss || low.boss)
            .nativeTameable(high.nativeTameable || low.nativeTameable)
            .excludeFromNaturalPool(high.excludeFromNaturalPool || low.excludeFromNaturalPool)
            .variants(new ArrayList<>(mergedVariants))
            .tameItems(!high.tameItems.isEmpty() ? high.tameItems : low.tameItems)
            .tameFeedsRequired(high.tameFeedsRequired != null ? high.tameFeedsRequired : low.tameFeedsRequired)
            .acquisitionNote(high.acquisitionNote != null ? high.acquisitionNote : low.acquisitionNote)
            .customAcquisition(high.customAcquisition.type() != CustomAcquisitionSpec.AcquisitionType.NONE
                ? high.customAcquisition : low.customAcquisition)
            .priority(Math.max(existing.priority, incoming.priority));
        return b.build();
    }

    public static Builder builder(String entityId) {
        return new Builder(entityId);
    }

    public static final class Builder {
        private final String entityId;
        private boolean tameable = true;
        private double weightMultiplier = 1.0;
        private String eggTexture;
        private Double scaleOverride;
        private double hatchTimeMultiplier = 1.0;
        private boolean boss = false;
        private boolean nativeTameable = false;
        private boolean excludeFromNaturalPool = false;
        private final List<String> variants = new ArrayList<>();
        private final List<String> tameItems = new ArrayList<>();
        private Integer tameFeedsRequired;
        private String acquisitionNote;
        private CustomAcquisitionSpec customAcquisition = CustomAcquisitionSpec.none();
        private int priority = 100;

        private Builder(String entityId) {
            this.entityId = entityId;
        }

        public Builder tameable(boolean tameable) { this.tameable = tameable; return this; }
        public Builder weightMultiplier(double m) { this.weightMultiplier = m; return this; }
        public Builder eggTexture(String tex) { this.eggTexture = tex; return this; }
        public Builder scaleOverride(Double scale) { this.scaleOverride = scale; return this; }
        public Builder hatchTimeMultiplier(double mult) { this.hatchTimeMultiplier = mult; return this; }
        public Builder boss(boolean boss) { this.boss = boss; return this; }
        public Builder nativeTameable(boolean nativeTameable) { this.nativeTameable = nativeTameable; return this; }
        public Builder excludeFromNaturalPool(boolean ex) { this.excludeFromNaturalPool = ex; return this; }
        public Builder variants(List<String> list) {
            this.variants.clear();
            if (list != null) {
                for (String s : list) {
                    if (s != null && !s.isBlank()) {
                        this.variants.add(s.trim());
                    }
                }
            }
            return this;
        }
        public Builder addVariant(String variant) {
            if (variant != null && !variant.isBlank()) {
                this.variants.add(variant.trim());
            }
            return this;
        }
        public Builder tameItems(List<String> items) {
            this.tameItems.clear();
            if (items != null) {
                for (String s : items) {
                    if (s != null && !s.isBlank()) {
                        this.tameItems.add(OddhatchConstants.normalizeEntityId(s));
                    }
                }
            }
            return this;
        }
        public Builder addTameItem(String itemId) {
            if (itemId != null && !itemId.isBlank()) {
                this.tameItems.add(OddhatchConstants.normalizeEntityId(itemId));
            }
            return this;
        }
        public Builder tameFeedsRequired(Integer feeds) {
            this.tameFeedsRequired = feeds;
            return this;
        }
        public Builder acquisitionNote(String note) { this.acquisitionNote = note; return this; }
        public Builder customAcquisition(CustomAcquisitionSpec spec) { this.customAcquisition = spec; return this; }
        public Builder priority(int priority) { this.priority = priority; return this; }

        public EntityTameRuleData build() {
            return new EntityTameRuleData(this);
        }
    }
}
