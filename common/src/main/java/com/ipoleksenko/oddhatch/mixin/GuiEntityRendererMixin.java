package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.SilhouetteRenderContext;
import com.ipoleksenko.oddhatch.client.SilhouetteStateAccess;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiEntityRenderer.class)
public abstract class GuiEntityRendererMixin {
    @Inject(
        method = "renderToTexture(Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
        at = @At("HEAD")
    )
    private void oddhatch$enterSilhouette(GuiEntityRenderState guiState, PoseStack poseStack, SubmitNodeCollector collector, CallbackInfo ci) {
        if (guiState.renderState() instanceof SilhouetteStateAccess access && access.oddhatch$isSilhouette()) {
            SilhouetteRenderContext.setActive(true);
        }
    }

    @Inject(
        method = "renderToTexture(Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
        at = @At("RETURN")
    )
    private void oddhatch$exitSilhouette(GuiEntityRenderState guiState, PoseStack poseStack, SubmitNodeCollector collector, CallbackInfo ci) {
        if (SilhouetteRenderContext.isActive()) {
            SilhouetteRenderContext.setActive(false);
        }
    }
}
