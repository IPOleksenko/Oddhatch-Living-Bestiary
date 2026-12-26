package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.BossRideInput;
import com.ipoleksenko.oddhatch.core.tamed.JuvenileLock;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blocks griefing on tamed/juvenile Withers, hides their boss bar, and enables
 * saddleless flight (WASD, Space up, C down, Ctrl boost, Shift dismount).
 */
@Mixin(WitherBoss.class)
public abstract class WitherBossMixin {
    @Shadow private int destroyBlocksTick;
    @Shadow @Final private ServerBossEvent bossEvent;
    @Shadow @Final private float[] xRotHeads;
    @Shadow @Final private float[] yRotHeads;
    @Shadow @Final private float[] xRotOHeads;
    @Shadow @Final private float[] yRotOHeads;
    @Shadow public abstract void setAlternativeTarget(int headIndex, int entityId);
    @Unique private Vec3 oddhatch$smoothVel = Vec3.ZERO;
    @Unique private boolean oddhatch$wasRidden = false;

    @Inject(method = "setAlternativeTarget", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockWitherSideHeadAggro(int headIndex, int entityId, CallbackInfo ci) {
        if (entityId == 0) {
            return;
        }
        WitherBoss self = (WitherBoss) (Object) this;
        if (JuvenileLock.isLocked(self) || TamedMobController.getOddhatchRider(self) != null) {
            ci.cancel();
            this.setAlternativeTarget(headIndex, 0);
            return;
        }
        var target = self.level().getEntity(entityId);
        if (target != null && TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            ci.cancel();
            this.setAlternativeTarget(headIndex, 0);
        }
    }

    @Inject(method = "startSeenByPlayer", at = @At("HEAD"), cancellable = true)
    private void oddhatch$hideBossBarForTamedWither(ServerPlayer player, CallbackInfo ci) {
        WitherBoss self = (WitherBoss) (Object) this;
        if (TamedMobController.isTamed(self) || JuvenileLock.isLocked(self)) {
            this.bossEvent.removePlayer(player);
            ci.cancel();
        }
    }

    @Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true)
    private void oddhatch$guardWither(ServerLevel level, CallbackInfo ci) {
        WitherBoss self = (WitherBoss) (Object) this;
        if (TamedMobController.isTamed(self) || JuvenileLock.isLocked(self)) {
            this.bossEvent.removeAllPlayers();
        }
        if (JuvenileLock.isLocked(self) || TamedMobController.getOddhatchRider(self) != null) {
            this.destroyBlocksTick = 0;
            ci.cancel();
            return;
        }
        if (TamedMobController.shouldBlockGriefing(self)) {
            this.destroyBlocksTick = 0;
        }
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void oddhatch$dampWitherWhileRidden(CallbackInfo ci) {
        WitherBoss self = (WitherBoss) (Object) this;
        Player rider = TamedMobController.getOddhatchRider(self);
        if (rider == null) {
            oddhatch$wasRidden = false;
            return;
        }
        if (!self.level().isClientSide()) {
            this.bossEvent.removeAllPlayers();
        }
        this.destroyBlocksTick = 0;
        self.setDeltaMovement(oddhatch$smoothVel);
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void oddhatch$steerRiddenWither(CallbackInfo ci) {
        WitherBoss self = (WitherBoss) (Object) this;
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
        this.destroyBlocksTick = 0;

        BossRideInput.InputState st = BossRideInput.readForRider(rider, self.getId(), self.level().isClientSide());
        float prevYaw = self.getYRot();
        float prevBody = self.yBodyRot;
        float prevHead = self.yHeadRot;
        if (!oddhatch$wasRidden) {
            oddhatch$wasRidden = true;
            // Align smoothly on first mount tick to prevent sudden yaw snap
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
        float nextYaw = BossRideInput.turnYawSmooth(prevYaw, st.yaw(), 12.0f);
        self.yRotO = prevYaw;
        self.setYRot(nextYaw);
        self.yBodyRotO = prevBody;
        self.yBodyRot = nextYaw;
        self.yHeadRotO = prevHead;
        self.yHeadRot = nextYaw;
        self.setXRot(st.pitch() * 0.45f);
        float turnDelta = Mth.wrapDegrees(nextYaw - prevYaw);
        float tiltPitch = Math.clamp((float) oddhatch$smoothVel.y * 72.0f, -28.0f, 28.0f);
        float bankRoll = Math.clamp(-turnDelta * 1.6f, -16.0f, 16.0f);
        TamedMobController.updateMountTilt(self, tiltPitch, bankRoll, 0.22f);
        TamedMobController.syncPassengerBodyYaw(self, rider);
        for (int i = 0; i < 2; i++) {
            this.yRotOHeads[i] = this.yRotHeads[i];
            this.xRotOHeads[i] = this.xRotHeads[i];
            this.yRotHeads[i] = nextYaw;
            this.xRotHeads[i] = st.pitch() * 0.5f;
        }

        if (self.level().isClientSide() && !self.isLocalInstanceAuthoritative()) {
            return;
        }
        if (!self.level().isClientSide() && rider instanceof ServerPlayer) {
            return;
        }

        Vec3 targetVel = BossRideInput.computeTargetVelocity(st, 0.44, 0.32, 1.5);
        oddhatch$smoothVel = BossRideInput.smoothVelocity(oddhatch$smoothVel, targetVel, 0.22);

        BlockPos below = BlockPos.containing(self.getX() + oddhatch$smoothVel.x, self.getY() + oddhatch$smoothVel.y - 0.1, self.getZ() + oddhatch$smoothVel.z);
        if (!self.level().getBlockState(below).getCollisionShape(self.level(), below).isEmpty() && oddhatch$smoothVel.y < 0.0) {
            oddhatch$smoothVel = new Vec3(oddhatch$smoothVel.x, 0.0, oddhatch$smoothVel.z);
        }

        self.setDeltaMovement(oddhatch$smoothVel);
        self.move(MoverType.SELF, oddhatch$smoothVel);
        self.resetFallDistance();
    }
}
