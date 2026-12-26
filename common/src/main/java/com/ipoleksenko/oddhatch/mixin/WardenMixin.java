package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.compat.VersionCompat;
import com.ipoleksenko.oddhatch.core.tamed.BossRideInput;
import com.ipoleksenko.oddhatch.core.tamed.JuvenileLock;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.WardenRideAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Guards juvenile and tamed Wardens and handles underground mole riding.
 * Runs at the head of {@code tick()} so {@code noPhysics} applies before gravity.
 * Stays burrowed until returning to open air (or holding Space above ground),
 * clears night vision and restores {@code smartCull} on exit, and surfaces both
 * Warden and rider safely if dismounted underground.
 */
@Mixin(Warden.class)
public abstract class WardenMixin implements WardenRideAccess {
    @Unique private boolean oddhatch$burrowed = false;
    @Unique private boolean oddhatch$wasInsideSolid = false;
    @Unique private int oddhatch$burrowTicks = 0;
    @Unique private boolean oddhatch$wasRidden = false;
    @Unique private float oddhatch$lastYaw = 0.0f;
    @Unique private Player oddhatch$lastRider = null;
    @Unique private Vec3 oddhatch$smoothVel = Vec3.ZERO;
    @Unique private boolean oddhatch$smartCullDisabled = false;

    @Override
    public boolean oddhatch$isBurrowed() {
        return this.oddhatch$burrowed;
    }

    @Override
    public void oddhatch$setBurrowed(boolean burrowed) {
        this.oddhatch$burrowed = burrowed;
    }

    @Inject(method = "canTargetEntity", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockForbiddenWardenTarget(Entity target, CallbackInfoReturnable<Boolean> cir) {
        Warden self = (Warden) (Object) this;
        if (JuvenileLock.isLocked(self) || TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "increaseAngerAt(Lnet/minecraft/world/entity/Entity;IZ)V", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockJuvenileOrOwnerAnger(Entity target, int amount, boolean playListeningSound, CallbackInfo ci) {
        Warden self = (Warden) (Object) this;
        if (JuvenileLock.isLocked(self) || TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            ci.cancel();
        }
    }

    /** Tamed and juvenile Wardens don't apply Darkness. */
    @Inject(method = "applyDarknessAround", at = @At("HEAD"), cancellable = true)
    private static void oddhatch$noDarknessFromTamedWarden(
        ServerLevel level, Vec3 pos, Entity source, int range, CallbackInfo ci
    ) {
        if (source instanceof Warden w && (TamedMobController.isTamed(w) || JuvenileLock.isLocked(w))) {
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void oddhatch$wardenMoleRidingHead(CallbackInfo ci) {
        Warden self = (Warden) (Object) this;
        if (self.isDeadOrDying()) {
            oddhatch$exitBurrowCleanup(self, oddhatch$lastRider);
            oddhatch$lastRider = null;
            return;
        }
        Player rider = TamedMobController.getOddhatchRider(self);
        if (rider == null) {
            if (oddhatch$wasRidden && oddhatch$burrowed) {
                oddhatch$surfaceSafely(self, oddhatch$lastRider);
            } else {
                oddhatch$restoreSmartCull(self);
                TamedMobController.updateMountTilt(self, 0.0f, 0.0f, 0.20f);
            }
            oddhatch$wasRidden = false;
            oddhatch$lastRider = null;
            oddhatch$smoothVel = Vec3.ZERO;
            return;
        }

        if (!oddhatch$wasRidden) {
            oddhatch$wasRidden = true;
            oddhatch$lastYaw = rider.getYRot();
            self.setYRot(oddhatch$lastYaw);
            self.yRotO = oddhatch$lastYaw;
            self.yBodyRot = oddhatch$lastYaw;
            self.yBodyRotO = oddhatch$lastYaw;
            self.yHeadRot = oddhatch$lastYaw;
            self.yHeadRotO = oddhatch$lastYaw;
        }
        oddhatch$lastRider = rider;

        // Keep standing pose and cancel vanilla dig/roar/sniff animations while ridden.
        self.diggingAnimationState.stop();
        self.emergeAnimationState.stop();
        self.roarAnimationState.stop();
        self.sniffAnimationState.stop();
        if (!self.hasPose(Pose.STANDING)) {
            self.setPose(Pose.STANDING);
        }

        BossRideInput.InputState st = BossRideInput.readForRider(rider, self.getId(), self.level().isClientSide());

        // Only burrow when pressing C (descend), not during normal walking.
        if (!oddhatch$burrowed && st.descend()) {
            oddhatch$burrowed = true;
            oddhatch$burrowTicks = 0;
            oddhatch$wasInsideSolid = false;
            self.noPhysics = true;
            self.setNoGravity(true);
            if (self.level().isClientSide() && self.isLocalInstanceAuthoritative()) {
                VersionCompat.setLocalSmartCull(false);
                oddhatch$smartCullDisabled = true;
            }
            if (self.level() instanceof ServerLevel sl) {
                sl.playSound(null, self.blockPosition(), SoundEvents.WARDEN_DIG, SoundSource.NEUTRAL, 0.9f, 1.0f);
                BlockState ground = sl.getBlockState(self.blockPosition().below());
                if (!ground.isAir()) {
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                        self.getX(), self.getY() + 0.15, self.getZ(), 20, 0.6, 0.2, 0.6, 0.08);
                }
                sl.sendParticles(ParticleTypes.SCULK_SOUL, self.getX(), self.getY() + 0.6, self.getZ(), 10, 0.5, 0.35, 0.5, 0.03);
            }
        }

        if (!oddhatch$burrowed) {
            self.noPhysics = false;
            self.setNoGravity(false);
            oddhatch$restoreSmartCull(self);
            // Upright walking tilt when not burrowed.
            float turnDelta = Mth.wrapDegrees(self.yBodyRot - self.yBodyRotO);
            TamedMobController.updateMountTilt(self, 0.0f, Math.clamp(-turnDelta * 0.45f, -6.0f, 6.0f), 0.22f);
            return;
        }

        oddhatch$burrowTicks++;
        self.noPhysics = true;
        self.setNoGravity(true);

        if (self.level().isClientSide() && self.isLocalInstanceAuthoritative() && !oddhatch$smartCullDisabled) {
            VersionCompat.setLocalSmartCull(false);
            oddhatch$smartCullDisabled = true;
        }

        if (self.level() instanceof ServerLevel sl && self.tickCount % 6 == 0) {
            if (self.tickCount % 12 == 0) {
                rider.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 50, 0, true, false));
            }
            BlockState digState = sl.getBlockState(self.blockPosition());
            if (!digState.isAir()) {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, digState),
                    self.getX(), self.getY() + 0.7, self.getZ(), 6, 0.45, 0.35, 0.45, 0.06);
            }
            sl.sendParticles(ParticleTypes.SCULK_SOUL, self.getX(), self.getY() + 0.7, self.getZ(), 3, 0.45, 0.35, 0.45, 0.01);
        }

        float prevYaw = self.getYRot();
        float prevBody = self.yBodyRot;
        float prevHead = self.yHeadRot;
        float nextYaw = BossRideInput.turnYawSmooth(prevYaw, st.yaw(), 12.0f);
        oddhatch$lastYaw = nextYaw;
        self.yRotO = prevYaw;
        self.setYRot(nextYaw);
        self.yBodyRotO = prevBody;
        self.yBodyRot = nextYaw;
        self.yHeadRotO = prevHead;
        self.yHeadRot = nextYaw;
        TamedMobController.syncPassengerBodyYaw(self, rider);

        // Smooth mole-dive & swim posture: nose down when diving/cruising underground, nose up when surfacing
        float targetPitch = oddhatch$wasInsideSolid
            ? Math.clamp((float) oddhatch$smoothVel.y * 115.0f - 10.0f, -38.0f, 38.0f)
            : -32.0f;
        float turnDelta = Mth.wrapDegrees(nextYaw - prevYaw);
        float targetRoll = Math.clamp(-turnDelta * 0.9f, -12.0f, 12.0f);
        TamedMobController.updateMountTilt(self, targetPitch, targetRoll, 0.22f);

        if (self.level().isClientSide()) {
            double speed = oddhatch$smoothVel.length();
            if (speed > 0.02) {
                self.walkAnimation.update((float) Math.min(1.0, speed * 2.5), 0.45f, 1.0f);
            }
            if (self.isLocalInstanceAuthoritative()) {
                oddhatch$moveBurrowed(self, st);
            }
        } else if (!(rider instanceof ServerPlayer)) {
            oddhatch$moveBurrowed(self, st);
        }

        BlockPos feetPos = BlockPos.containing(self.getX(), self.getY() + 0.25, self.getZ());
        BlockPos headPos = BlockPos.containing(self.getX(), self.getY() + self.getBbHeight() * 0.75, self.getZ());
        boolean inSolid = !self.level().getBlockState(feetPos).getCollisionShape(self.level(), feetPos).isEmpty()
            || !self.level().getBlockState(headPos).getCollisionShape(self.level(), headPos).isEmpty();
        if (inSolid) {
            oddhatch$wasInsideSolid = true;
        }

        // Emerge once back in open air after going underground or climbing with Space.
        boolean readyToEmerge = !inSolid && !st.descend()
            && ((oddhatch$wasInsideSolid && st.ascend())
                || (oddhatch$wasInsideSolid && oddhatch$burrowTicks > 15 && st.pitch() <= -10.0f)
                || (!oddhatch$wasInsideSolid && oddhatch$burrowTicks > 20 && st.pitch() <= 0.0f && st.ascend()));
        if (readyToEmerge) {
            oddhatch$exitBurrowCleanup(self, rider);
            if (self.level() instanceof ServerLevel sl) {
                sl.playSound(null, self.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.NEUTRAL, 0.9f, 1.0f);
                sl.sendParticles(ParticleTypes.SCULK_SOUL, self.getX(), self.getY() + 0.5, self.getZ(), 12, 0.6, 0.4, 0.6, 0.03);
            }
        }
    }

    @Unique
    private void oddhatch$moveBurrowed(Warden self, BossRideInput.InputState st) {
        Vec3 targetVel = BossRideInput.computeTargetVelocity(st, 0.34, 0.30, 1.45);
        // Push downward when starting a burrow from the surface.
        if (!oddhatch$wasInsideSolid && st.descend() && targetVel.y > -0.22) {
            targetVel = new Vec3(targetVel.x, -0.28, targetVel.z);
        }
        oddhatch$smoothVel = BossRideInput.smoothVelocity(oddhatch$smoothVel, targetVel, 0.35);

        double minY = self.level().getMinY();
        double maxY = self.level().getMaxY() - self.getBbHeight();
        double dx = oddhatch$smoothVel.x;
        double dy = oddhatch$smoothVel.y;
        double dz = oddhatch$smoothVel.z;
        if (self.getY() + dy < minY) {
            dy = Math.max(0.0, minY - self.getY());
        } else if (self.getY() + dy > maxY) {
            dy = Math.min(0.0, maxY - self.getY());
        }

        // Slide along bedrock and barrier blocks instead of clipping through them.
        Vec3 clamped = TamedMobController.clampBurrowMovement(
            self.level(), self.getBoundingBox(), new Vec3(dx, dy, dz)
        );
        oddhatch$smoothVel = new Vec3(
            Math.abs(clamped.x - dx) > 1.0E-4 ? 0.0 : oddhatch$smoothVel.x,
            Math.abs(clamped.y - dy) > 1.0E-4 ? 0.0 : oddhatch$smoothVel.y,
            Math.abs(clamped.z - dz) > 1.0E-4 ? 0.0 : oddhatch$smoothVel.z
        );

        self.setDeltaMovement(clamped);
        self.move(MoverType.SELF, clamped);
        self.resetFallDistance();
    }

    @Unique
    private void oddhatch$restoreSmartCull(Warden self) {
        if (oddhatch$smartCullDisabled && self.level().isClientSide()) {
            VersionCompat.setLocalSmartCull(true);
            oddhatch$smartCullDisabled = false;
        }
    }

    @Unique
    private void oddhatch$exitBurrowCleanup(Warden self, Player rider) {
        oddhatch$burrowed = false;
        oddhatch$wasInsideSolid = false;
        oddhatch$burrowTicks = 0;
        self.noPhysics = false;
        self.setNoGravity(false);
        self.setPose(Pose.STANDING);
        oddhatch$smoothVel = Vec3.ZERO;
        self.setDeltaMovement(Vec3.ZERO);
        oddhatch$restoreSmartCull(self);
        if (rider != null && !self.level().isClientSide()) {
            rider.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    @Unique
    private void oddhatch$surfaceSafely(Warden self, Player rider) {
        BlockPos p = self.blockPosition();
        int maxSearch = Math.min(self.level().getMaxY() - 4, p.getY() + 96);
        double sx = self.getX();
        double sy = self.getY();
        double sz = self.getZ();

        boolean blockedHere = !self.level().getBlockState(p).getCollisionShape(self.level(), p).isEmpty()
            || !self.level().getBlockState(p.above()).getCollisionShape(self.level(), p.above()).isEmpty();
        int startY = p.getY();
        if (!blockedHere) {
            for (int dy = 2; dy <= 10; dy++) {
                BlockPos ceil = p.above(dy);
                if (!self.level().getBlockState(ceil).getCollisionShape(self.level(), ceil).isEmpty()) {
                    startY = ceil.getY() + 1;
                    blockedHere = true;
                    break;
                }
            }
        }
        if (blockedHere) {
            boolean found = false;
            for (int y = startY; y <= maxSearch; y++) {
                BlockPos check = new BlockPos(p.getX(), y, p.getZ());
                // Don't pop through bedrock or barrier ceilings (like the Nether roof).
                if (TamedMobController.isImpassableForBurrow(self.level().getBlockState(check))
                    || TamedMobController.isImpassableForBurrow(self.level().getBlockState(check.above()))
                    || TamedMobController.isImpassableForBurrow(self.level().getBlockState(check.above(2)))) {
                    break;
                }
                BlockPos below = check.below();
                boolean floorOk = !self.level().getBlockState(below).getCollisionShape(self.level(), below).isEmpty();
                if (floorOk
                    && self.level().getBlockState(check).getCollisionShape(self.level(), check).isEmpty()
                    && self.level().getBlockState(check.above()).getCollisionShape(self.level(), check.above()).isEmpty()
                    && self.level().getBlockState(check.above(2)).getCollisionShape(self.level(), check.above(2)).isEmpty()) {
                    sy = check.getY() + 0.05;
                    found = true;
                    break;
                }
            }
            // If blocked by a bedrock ceiling above, look downward for open ground.
            if (!found) {
                int minSearch = Math.max(self.level().getMinY() + 1, p.getY() - 32);
                for (int y = p.getY() - 1; y >= minSearch; y--) {
                    BlockPos check = new BlockPos(p.getX(), y, p.getZ());
                    if (TamedMobController.isImpassableForBurrow(self.level().getBlockState(check))
                        || TamedMobController.isImpassableForBurrow(self.level().getBlockState(check.above()))
                        || TamedMobController.isImpassableForBurrow(self.level().getBlockState(check.above(2)))) {
                        break;
                    }
                    BlockPos below = check.below();
                    boolean floorOk = !self.level().getBlockState(below).getCollisionShape(self.level(), below).isEmpty();
                    if (floorOk
                        && self.level().getBlockState(check).getCollisionShape(self.level(), check).isEmpty()
                        && self.level().getBlockState(check.above()).getCollisionShape(self.level(), check.above()).isEmpty()
                        && self.level().getBlockState(check.above(2)).getCollisionShape(self.level(), check.above(2)).isEmpty()) {
                        sy = check.getY() + 0.05;
                        break;
                    }
                }
            }
        }

        oddhatch$exitBurrowCleanup(self, rider);
        // Keep facing direction so the Warden doesn't snap around on dismount.
        self.setYRot(oddhatch$lastYaw);
        self.yRotO = oddhatch$lastYaw;
        self.yBodyRot = oddhatch$lastYaw;
        self.yHeadRot = oddhatch$lastYaw;
        self.getNavigation().stop();

        if (self.level() instanceof ServerLevel sl) {
            self.teleportTo(sx, sy, sz);
            sl.playSound(null, self.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.NEUTRAL, 0.9f, 1.0f);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, sx, sy + 0.5, sz, 16, 0.6, 0.4, 0.6, 0.04);
            if (rider instanceof ServerPlayer sp && sp.level() == sl) {
                BlockPos rp = sp.blockPosition();
                boolean riderBlocked = !sl.getBlockState(rp).getCollisionShape(sl, rp).isEmpty()
                    || !sl.getBlockState(rp.above()).getCollisionShape(sl, rp.above()).isEmpty();
                if (riderBlocked) {
                    sp.teleportTo(sl, sx, sy + 0.1, sz, java.util.Set.of(), sp.getYRot(), sp.getXRot(), true);
                }
            }
        } else {
            self.setPos(sx, sy, sz);
        }
    }
}
