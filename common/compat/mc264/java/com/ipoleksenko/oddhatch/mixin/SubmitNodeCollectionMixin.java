package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.SilhouetteRenderContext;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MC 26.4+ silhouette tinting across entity models, coats, layers, and translucent shells,
 * and suppression of attached block/item layers while rendering locked entries in the Living Bestiary.
 */
@Mixin(SubmitNodeCollection.class)
public abstract class SubmitNodeCollectionMixin {
    @ModifyVariable(method = "submitModel", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int oddhatch$forceSilhouetteColor(int tintedColor) {
        return SilhouetteRenderContext.isActive() ? SilhouetteRenderContext.SILHOUETTE_COLOR : tintedColor;
    }

    @ModifyVariable(method = "submitModel", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int oddhatch$forceSilhouetteLight(int lightCoords) {
        return SilhouetteRenderContext.isActive() ? 0 : lightCoords;
    }

    @Inject(method = "submitBlockModel", at = @At("HEAD"), cancellable = true)
    private void oddhatch$hideBlockLayersInSilhouette(CallbackInfo ci) {
        if (SilhouetteRenderContext.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "submitItem", at = @At("HEAD"), cancellable = true)
    private void oddhatch$hideItemLayersInSilhouette(CallbackInfo ci) {
        if (SilhouetteRenderContext.isActive()) {
            ci.cancel();
        }
    }
}
