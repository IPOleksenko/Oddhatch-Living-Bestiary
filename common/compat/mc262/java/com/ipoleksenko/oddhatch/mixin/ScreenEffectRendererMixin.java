package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.WardenRideAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MC 26.2+ hides the suffocating block overlay while riding a burrowed Warden (just like Spectator).
 */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
    @Inject(method = "submitBlockSprite", at = @At("HEAD"), cancellable = true)
    private static void oddhatch$hideBlockOverlayWhileBurrowed(
        Identifier atlas, float u0, float v0, float u1, float v1,
        PoseStack poseStack, SubmitNodeCollector collector, int color, CallbackInfo ci
    ) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() instanceof WardenRideAccess wr && wr.oddhatch$isBurrowed()) {
            ci.cancel();
        }
    }
}
