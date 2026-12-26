package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.BossRideInput;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.WardenRideAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void oddhatch$protectOwnerAndEnforceJuvenilePacifism(
        ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir
    ) {
        if (source == null) {
            return;
        }
        LivingEntity victim = (LivingEntity) (Object) this;

        // Prevent suffocation damage for burrowed Wardens and their riders.
        if (source.is(DamageTypes.IN_WALL)) {
            if (victim instanceof WardenRideAccess wr && wr.oddhatch$isBurrowed()) {
                cir.setReturnValue(false);
                return;
            }
            if (victim.getVehicle() instanceof WardenRideAccess wr && wr.oddhatch$isBurrowed()) {
                cir.setReturnValue(false);
                return;
            }
        }

        Entity attacker = source.getEntity();
        if (attacker == null && source.getDirectEntity() instanceof Projectile proj) {
            attacker = proj.getOwner() != null ? proj.getOwner() : proj;
        }
        if (attacker == null) {
            return;
        }
        if (TamedMobController.shouldBlockTargetOrAttack(attacker, victim)) {
            cir.setReturnValue(false);
        }
    }

    /**
     * Basic WASD + jump steering for tamed adults ridden without a dedicated boss mixin
     * (spiders, ravagers, chickens, hoglins, zoglins, and similar mounts).
     */
    @Inject(method = "tickRidden", at = @At("HEAD"))
    private void oddhatch$syncRiddenOrientationAndJump(Player rider, Vec3 input, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (oddhatch$hasCustomBossSteering(self) || TamedMobController.getOddhatchRider(self) != rider) {
            return;
        }
        float prevYaw = self.getYRot();
        float prevBody = self.yBodyRot;
        float prevHead = self.yHeadRot;
        float nextYaw = BossRideInput.turnYawSmooth(prevYaw, rider.getYRot(), 20.0f);
        self.yRotO = prevYaw;
        self.setYRot(nextYaw);
        self.setXRot(rider.getXRot() * 0.5f);
        self.yBodyRotO = prevBody;
        self.yBodyRot = nextYaw;
        self.yHeadRotO = prevHead;
        self.yHeadRot = nextYaw;
        float turnDelta = Mth.wrapDegrees(nextYaw - prevYaw);
        float tiltPitch = Math.clamp((float) self.getDeltaMovement().y * 42.0f, -18.0f, 18.0f);
        float bankRoll = Math.clamp(-turnDelta * 0.85f, -12.0f, 12.0f);
        TamedMobController.updateMountTilt(self, tiltPitch, bankRoll, 0.24f);
        TamedMobController.syncPassengerBodyYaw(self, rider);

        if (self.isNoGravity()) {
            Vec3 dm = self.getDeltaMovement();
            double vy = rider.isJumping() ? 0.28 : (dm.y * 0.6);
            self.setDeltaMovement(dm.x, vy, dm.z);
        } else if (rider.isJumping() && self.onGround()) {
            self.jumpFromGround();
        }
    }

    @Inject(method = "getRiddenInput", at = @At("HEAD"), cancellable = true)
    private void oddhatch$provideOwnerRiddenInput(Player rider, Vec3 input, CallbackInfoReturnable<Vec3> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (oddhatch$hasCustomBossSteering(self) || TamedMobController.getOddhatchRider(self) != rider) {
            return;
        }
        double forward = rider.zza;
        double strafe = rider.xxa * 0.65;
        if (forward < 0.0) {
            forward *= 0.45;
        }
        cir.setReturnValue(new Vec3(strafe, 0.0, forward));
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void oddhatch$skipVanillaTravelWhenBurrowed(Vec3 travelVector, CallbackInfo ci) {
        if ((Object) this instanceof WardenRideAccess wr && wr.oddhatch$isBurrowed()) {
            ci.cancel();
        }
    }

    @Inject(method = "getRiddenSpeed", at = @At("HEAD"), cancellable = true)
    private void oddhatch$provideOwnerRiddenSpeed(Player rider, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (oddhatch$hasCustomBossSteering(self) || TamedMobController.getOddhatchRider(self) != rider) {
            return;
        }
        float speed = 0.22f;
        try {
            speed = Math.max(0.20f, (float) self.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.85f);
        } catch (Throwable ignored) {
        }
        cir.setReturnValue(speed);
    }

    private static boolean oddhatch$hasCustomBossSteering(LivingEntity self) {
        return self instanceof AbstractHorse
            || self instanceof EnderDragon
            || self instanceof WitherBoss
            || (self instanceof Guardian && self.isInWater())
            || (self instanceof WardenRideAccess wr && wr.oddhatch$isBurrowed());
    }
}
