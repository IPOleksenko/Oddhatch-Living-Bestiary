package com.ipoleksenko.oddhatch.client;

/**
 * Thread-local flag active while rendering a darkened shadow silhouette inside the Living Bestiary.
 * Allows {@code SubmitNodeCollectionMixin} to tint EVERY model layer and suppress block/item layers
 * universally for both vanilla and third-party modded entities.
 */
public final class SilhouetteRenderContext {
    public static final int SILHOUETTE_COLOR = 0xFF0A0908;
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private SilhouetteRenderContext() {
    }

    public static boolean isActive() {
        return Boolean.TRUE.equals(ACTIVE.get());
    }

    public static void setActive(boolean active) {
        ACTIVE.set(active);
    }
}
