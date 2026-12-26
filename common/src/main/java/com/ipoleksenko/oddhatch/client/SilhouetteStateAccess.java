package com.ipoleksenko.oddhatch.client;

/**
 * Duck-typed flag carried on {@code EntityRenderState} while rendering darkened
 * 3D shadow silhouettes inside the Living Bestiary GUI.
 */
public interface SilhouetteStateAccess {
    boolean oddhatch$isSilhouette();
    void oddhatch$setSilhouette(boolean silhouette);
}
