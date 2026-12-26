package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.BossRideInput;
import com.ipoleksenko.oddhatch.core.tamed.JuvenileLock;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blocks laser targeting on juvenile and owner-friendly Guardians and enables
 * saddleless underwater riding (WASD, Space up, C down, Ctrl boost) with Water Breathing.
 */
@Mixin(Guardian.class)
public abstract class GuardianMixin {
    @Shadow private float clientSideTailAnimationSpeed;
    @Shadow private void setActiveAttackTarget(int entityId) { throw new AssertionError(); }
    @Unique private Vec3 oddhatch$smoothVel = Vec3.ZERO;
    @Unique private boolean oddhatch$wasRidden = false;

    @Inject(method = "setActiveAttackTarget", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockGuardianActiveTarget(int entityId, CallbackInfo ci) {
        if (entityId == 0) {
            return;
        }
        Guardian self = (Guardian) (Object) this;
        if (JuvenileLock.isLocked(self) || TamedMobController.getOddhatchRider(self) != null) {
            ci.cancel();
            this.setActiveAttackTarget(0);
            return;
        }
        var target = self.level().getEntity(entityId);
        if (target != null && TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            ci.cancel();
            this.setActiveAttackTarget(0);
        }
    }

    @Inject(method = "getActiveAttackTarget", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockGuardianLaserWhenJuvenileOrOwner(CallbackInfoReturnable<LivingEntity> cir) {
        Guardian self = (Guardian) (Object) this;
        if (JuvenileLock.isLocked(self) || TamedMobController.getOddhatchRider(self) != null) {
            cir.setReturnValue(null);
            return;
        }
        LivingEntity target = self.getTarget();
        if (target != null && TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void oddhatch$steerRiddenGuardianSwim(CallbackInfo ci) {
        Guardian self = (Guardian) (Object) this;
        if (self.isDeadOrDying()) {
            return;
        }
        Player rider = TamedMobController.getOddhatchRider(self);
        if (rider == null) {
            oddhatch$smoothVel = Vec3.ZERO;
            oddhatch$wasRidden = false;
            TamedMobController.updateMountTilt(self, 0.0f, 0.0f, 0.18f);
            return;
        }
        if (self.level() instanceof ServerLevel && self.tickCount % 10 == 0) {
            rider.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false));
        }
        if (!self.isInWater()) {
            return;
        }

        BossRideInput.InputState st = BossRideInput.readForRider(rider, self.getId(), self.level().isClientSide());
        float prevYaw = self.getYRot();
        float prevBody = self.yBodyRot;
        float prevHead = self.yHeadRot;
        if (!oddhatch$wasRidden) {
            oddhatch$wasRidden = true;
            prevYaw = st.yaw();
            prevBody = st.yaw();
            prevHead = st.yaw();
            self.setYRot(st.yaw());
            self.yRotO = st.yaw();
            self.yBodyRot = st.yaw();
            self.yBodyRotO = st.yaw();
            self.yHeadRot = st.yaw();
            self.yHeadRotO = st.yaw();
        }
        float nextYaw = BossRideInput.turnYawSmooth(prevYaw, st.yaw(), 14.0f);
        self.yRotO = prevYaw;
        self.setYRot(nextYaw);
        self.yBodyRotO = prevBody;
        self.yBodyRot = nextYaw;
        self.yHeadRotO = prevHead;
        self.yHeadRot = nextYaw;
        float turnDelta = Mth.wrapDegrees(nextYaw - prevYaw);
        float tiltPitch = Math.clamp((float) oddhatch$smoothVel.y * 92.0f, -36.0f, 36.0f);
        float bankRoll = Math.clamp(-turnDelta * 1.6f, -18.0f, 18.0f);
        TamedMobController.updateMountTilt(self, tiltPitch, bankRoll, 0.24f);
        TamedMobController.syncPassengerBodyYaw(self, rider);

        if (self.level() instanceof ServerLevel sl && self.tickCount % 3 == 0 && oddhatch$smoothVel.lengthSqr() > 0.02) {
            sl.sendParticles(ParticleTypes.BUBBLE, self.getX(), self.getY() + 0.4, self.getZ(), 3, 0.35, 0.25, 0.35, 0.04);
        }

        if (self.level().isClientSide()) {
            double speedMag = oddhatch$smoothVel.length();
            this.clientSideTailAnimationSpeed = speedMag > 0.04 ? 1.85f : 0.7f;
            if (!self.isLocalInstanceAuthoritative()) {
                return;
            }
        } else if (rider instanceof ServerPlayer) {
            return;
        }

        Vec3 targetVel = BossRideInput.computeTargetVelocity(st, 0.38, 0.28, 1.45);
        oddhatch$smoothVel = BossRideInput.smoothVelocity(oddhatch$smoothVel, targetVel, 0.24);

        // Clamp at the water surface above the Guardian's column.
        if (oddhatch$smoothVel.y > 0.0) {
            BlockPos aboveWater = BlockPos.containing(
                self.getX(),
                self.getY() + self.getBbHeight() * 0.85 + oddhatch$smoothVel.y,
                self.getZ()
            );
            if (self.level().getFluidState(aboveWater).isEmpty()) {
                oddhatch$smoothVel = new Vec3(oddhatch$smoothVel.x, 0.0, oddhatch$smoothVel.z);
            }
        }

        self.setDeltaMovement(oddhatch$smoothVel);
        self.move(MoverType.SELF, oddhatch$smoothVel);
    }
}
