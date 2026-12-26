package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.EntityRenderStateTiltAccess;
import com.ipoleksenko.oddhatch.client.SilhouetteStateAccess;
import com.ipoleksenko.oddhatch.compat.VersionCompat;
import com.ipoleksenko.oddhatch.core.tamed.MountMotionAccess;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /**
     * Deep shadow tint for locked mobs & variants rendered in the Living Bestiary.
     * Slightly lifted off pure black so the 3D form reads distinctly against the dark slot background.
     */
    private static final int SILHOUETTE_TINT = 0xFF0A0908;

    @Inject(method = "getModelTint", at = @At("RETURN"), cancellable = true)
    private void oddhatch$silhouetteModelTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
        if (state instanceof SilhouetteStateAccess access && access.oddhatch$isSilhouette()) {
            cir.setReturnValue(SILHOUETTE_TINT);
        }
    }

    /**
     * Matches a rider's torso and legs to the mount's facing direction (including
     * Ender Dragon's reversed {@code flightHistory} yaw).
     */
    @Inject(method = "solveBodyRot", at = @At("HEAD"), cancellable = true)
    private static void oddhatch$lockRiderBodyToMount(
        LivingEntity entity, float yHeadRot, float partialTick, CallbackInfoReturnable<Float> cir
    ) {
        if (entity.getVehicle() instanceof LivingEntity mount) {
            cir.setReturnValue(oddhatch$computeMountFacingYaw(mount, partialTick));
        }
    }

    /**
     * Clamps rider head rotation and copies mount pitch/roll so rider and mount tilt together.
     */
    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL")
    )
    private void oddhatch$extractHeadClampAndMountTilt(
        LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci
    ) {
        if (state instanceof EntityRenderStateTiltAccess tilt) {
            tilt.oddhatch$setSelfTilt(0.0f, 0.0f, 0.0f);
            tilt.oddhatch$setRiderTilt(0.0f, 0.0f, 0.0f);
            if (!(entity instanceof EnderDragon) && entity instanceof MountMotionAccess selfMa) {
                float p = Mth.lerp(partialTick, selfMa.oddhatch$getMountPitchO(), selfMa.oddhatch$getMountPitch());
                float r = Mth.lerp(partialTick, selfMa.oddhatch$getMountRollO(), selfMa.oddhatch$getMountRoll());
                if (Math.abs(p) > 0.05f || Math.abs(r) > 0.05f) {
                    tilt.oddhatch$setSelfTilt(p, r, entity.getBbHeight() * 0.5f);
                }
            }
            if (entity.getVehicle() instanceof LivingEntity mount) {
                float mp = oddhatch$computeMountVisualPitch(mount, partialTick);
                float mr = oddhatch$computeMountVisualRoll(mount, partialTick);
                if (Math.abs(mp) > 0.05f || Math.abs(mr) > 0.05f) {
                    // Pivot near the rider's hips so legs stay anchored on the mount's back.
                    tilt.oddhatch$setRiderTilt(mp, mr, 0.28f);
                }
            }
        }
        if (entity.getVehicle() instanceof LivingEntity) {
            state.yRot = Math.clamp(Mth.wrapDegrees(state.yRot), -65.0f, 65.0f);
        }
    }

    @Inject(
        method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
        at = @At("TAIL")
    )
    private void oddhatch$applyMountAndRiderTilt(
        LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci
    ) {
        if (!(state instanceof EntityRenderStateTiltAccess tilt)) {
            return;
        }
        float sp = tilt.oddhatch$getSelfPitch();
        float sr = tilt.oddhatch$getSelfRoll();
        if (Math.abs(sp) > 0.05f || Math.abs(sr) > 0.05f) {
            float py = tilt.oddhatch$getSelfPivotY();
            poseStack.translate(0.0f, py, 0.0f);
            VersionCompat.rotatePoseX(poseStack, sp * Mth.DEG_TO_RAD);
            VersionCompat.rotatePoseZ(poseStack, sr * Mth.DEG_TO_RAD);
            poseStack.translate(0.0f, -py, 0.0f);
        }
        float rp = tilt.oddhatch$getRiderPitch();
        float rr = tilt.oddhatch$getRiderRoll();
        if (Math.abs(rp) > 0.05f || Math.abs(rr) > 0.05f) {
            float py = tilt.oddhatch$getRiderPivotY();
            poseStack.translate(0.0f, py, 0.0f);
            VersionCompat.rotatePoseX(poseStack, rp * Mth.DEG_TO_RAD);
            VersionCompat.rotatePoseZ(poseStack, rr * Mth.DEG_TO_RAD);
            poseStack.translate(0.0f, -py, 0.0f);
        }
    }

    @Unique
    private static float oddhatch$computeMountFacingYaw(LivingEntity mount, float partialTick) {
        if (mount instanceof EnderDragon dragon) {
            // EnderDragonRenderer rotates the body by -flightHistory.get(7, partialTick).yRot() (nose along -Z),
            // which corresponds to standard Minecraft entity facing yaw = wrapDegrees(dragonVisualYRot - 180).
            float dragonVisualYaw = dragon.flightHistory.get(7, partialTick).yRot();
            return Mth.wrapDegrees(dragonVisualYaw - 180.0f);
        }
        return Mth.rotLerp(partialTick, mount.yBodyRotO, mount.yBodyRot);
    }

    @Unique
    private static float oddhatch$computeMountVisualPitch(LivingEntity mount, float partialTick) {
        if (mount instanceof EnderDragon dragon) {
            // Match EnderDragonRenderer's exact pitch tilt formula: (hist(5).y - hist(10).y) * 10
            double dy = dragon.flightHistory.get(5, partialTick).y() - dragon.flightHistory.get(10, partialTick).y();
            return Math.clamp((float) dy * 10.0f, -32.0f, 32.0f);
        }
        if (mount instanceof MountMotionAccess ma) {
            return Mth.lerp(partialTick, ma.oddhatch$getMountPitchO(), ma.oddhatch$getMountPitch());
        }
        return 0.0f;
    }

    @Unique
    private static float oddhatch$computeMountVisualRoll(LivingEntity mount, float partialTick) {
        if (mount instanceof MountMotionAccess ma) {
            return Mth.lerp(partialTick, ma.oddhatch$getMountRollO(), ma.oddhatch$getMountRoll());
        }
        return 0.0f;
    }
}
