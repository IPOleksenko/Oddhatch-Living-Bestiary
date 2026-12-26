package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.EntityRenderStateTiltAccess;
import com.ipoleksenko.oddhatch.compat.VersionCompat;
import com.ipoleksenko.oddhatch.core.tamed.MountMotionAccess;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds cinematic banking roll to turning Ender Dragons matching the exact roll angle applied to their rider.
 */
@Mixin(EnderDragonRenderer.class)
public abstract class EnderDragonRendererMixin {
    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;F)V",
        at = @At("TAIL")
    )
    private void oddhatch$extractDragonBankRoll(
        EnderDragon dragon, EnderDragonRenderState state, float partialTick, CallbackInfo ci
    ) {
        if (state instanceof EntityRenderStateTiltAccess tilt) {
            float roll = 0.0f;
            if (dragon instanceof MountMotionAccess ma) {
                roll = Mth.lerp(partialTick, ma.oddhatch$getMountRollO(), ma.oddhatch$getMountRoll());
            }
            tilt.oddhatch$setSelfTilt(0.0f, roll, 0.0f);
            tilt.oddhatch$setEntityScale(dragon.getScale());
            Minecraft mc = Minecraft.getInstance();
            boolean hide = mc.player != null
                && mc.options.getCameraType().isFirstPerson()
                && mc.player.getVehicle() == dragon;
            tilt.oddhatch$setHiddenFirstPerson(hide);
        }
    }

    @Inject(
        method = "submit(Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oddhatch$hideRiddenDragonInFirstPerson(
        EnderDragonRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci
    ) {
        if (state instanceof EntityRenderStateTiltAccess tilt && tilt.oddhatch$isHiddenFirstPerson()) {
            ci.cancel();
        }
    }

    @Inject(
        method = "submit(Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V",
            ordinal = 0
        )
    )
    private void oddhatch$applyDragonBankRoll(
        EnderDragonRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci
    ) {
        if (state instanceof EntityRenderStateTiltAccess tilt) {
            float roll = tilt.oddhatch$getSelfRoll();
            if (Math.abs(roll) > 0.05f) {
                VersionCompat.rotatePoseZ(poseStack, roll * Mth.DEG_TO_RAD);
            }
            float s = tilt.oddhatch$getEntityScale();
            if (Math.abs(s - 1.0f) > 0.005f) {
                poseStack.scale(s, s, s);
            }
        }
    }
}
