package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.SilhouetteStateAccess;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** MC 26.1 variant of {@code RenderLayerMixin} (10-parameter {@code submitModel}). */
@Mixin(RenderLayer.class)
public abstract class RenderLayerMixin {
    private static final int SILHOUETTE_TINT = 0xFF0A0908;

    @ModifyArgs(
        method = "renderColoredCutoutModel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"
        )
    )
    private static void oddhatch$tintLayerSilhouette(Args args) {
        Object state = args.get(1);
        if (state instanceof SilhouetteStateAccess access && access.oddhatch$isSilhouette()) {
            args.set(6, SILHOUETTE_TINT);
        }
    }
}
