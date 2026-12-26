package com.ipoleksenko.oddhatch.api;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.Objects;

/**
 * Platform-independent immutable data model matching the {@code oddhatch:egg_data} DataComponent
 * and {@code StrangeEggBlockEntity} persistent payload.
 */
public record OddEggSpec(
    String dimension,
    String biome,
    String resolvedEntity,
    EggOriginType originType,
    int hatchProgress,
    int hatchDuration,
    String textureKey,
    String variantHint
) {
    public OddEggSpec {
        dimension = (dimension == null || dimension.isBlank()) ? "minecraft:overworld" : OddhatchConstants.normalizeEntityId(dimension);
        biome = (biome == null || biome.isBlank()) ? "minecraft:plains" : OddhatchConstants.normalizeEntityId(biome);
        resolvedEntity = (resolvedEntity == null || resolvedEntity.isBlank()) ? "minecraft:pig" : OddhatchConstants.normalizeEntityId(resolvedEntity);
        originType = originType == null ? EggOriginType.NATURAL : originType;
        hatchDuration = Math.max(1, hatchDuration);
        hatchProgress = Math.max(0, Math.min(hatchProgress, hatchDuration));
        textureKey = (textureKey == null || textureKey.isBlank()) ? OddhatchConstants.TEXTURE_DEFAULT : textureKey.trim();
        variantHint = (variantHint == null || variantHint.isBlank()) ? null : variantHint.trim();
    }

    public OddEggSpec withProgress(int newProgress) {
        return new OddEggSpec(dimension, biome, resolvedEntity, originType, newProgress, hatchDuration, textureKey, variantHint);
    }

    public OddEggSpec withResolvedEntity(String entityId, String newTextureKey, int newDuration) {
        return new OddEggSpec(dimension, biome, entityId, originType, hatchProgress, newDuration, newTextureKey, variantHint);
    }

    public OddEggSpec withVariant(String variant) {
        return new OddEggSpec(dimension, biome, resolvedEntity, originType, hatchProgress, hatchDuration, textureKey, variant);
    }

    public boolean isReadyToHatch() {
        return hatchProgress >= hatchDuration;
    }

    public double progressFraction() {
        return Math.min(1.0, (double) hatchProgress / (double) hatchDuration);
    }

    public static OddEggSpec createDefault(String entityId, EggOriginType origin, int hatchDuration, String textureKey) {
        Objects.requireNonNull(entityId, "entityId");
        return new OddEggSpec("minecraft:overworld", "minecraft:plains", entityId, origin, 0, hatchDuration, textureKey, null);
    }
}
