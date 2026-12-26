package com.ipoleksenko.oddhatch.book;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.List;

/**
 * Canonical entry in the Living Bestiary registry. Never duplicated for natively tameable mobs.
 */
public record BestiaryEntryData(
    String entityId,
    String modId,
    String textureKey,
    boolean nativeTameable,
    boolean boss,
    boolean rareGiantVariant,
    List<String> knownVariants,
    String acquisitionHintKey
) {
    public BestiaryEntryData {
        entityId = OddhatchConstants.normalizeEntityId(entityId);
        modId = (modId == null || modId.isBlank()) ? OddhatchConstants.namespaceOf(entityId) : modId;
        textureKey = (textureKey == null || textureKey.isBlank()) ? OddhatchConstants.TEXTURE_DEFAULT : textureKey;
        knownVariants = knownVariants == null || knownVariants.isEmpty() ? List.of("default") : List.copyOf(knownVariants);
        acquisitionHintKey = acquisitionHintKey == null ? "oddhatch.acquisition.natural" : acquisitionHintKey;
    }
}
