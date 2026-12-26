package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.SilhouetteRenderContext;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses attached block models (e.g. Mooshroom red/brown mushrooms, Enderman carried blocks,
 * modded block attachments) while rendering locked Bestiary silhouettes.
 */
@Mixin(BlockModelRenderState.class)
public abstract class BlockModelRenderStateMixin {
    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void oddhatch$hideBlockModelInSilhouette(CallbackInfo ci) {
        if (SilhouetteRenderContext.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "submitOnlyOutline", at = @At("HEAD"), cancellable = true)
    private void oddhatch$hideBlockOutlineInSilhouette(CallbackInfo ci) {
        if (SilhouetteRenderContext.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "submitWithZOffset", at = @At("HEAD"), cancellable = true)
    private void oddhatch$hideBlockZOffsetInSilhouette(CallbackInfo ci) {
        if (SilhouetteRenderContext.isActive()) {
            ci.cancel();
        }
    }
}
