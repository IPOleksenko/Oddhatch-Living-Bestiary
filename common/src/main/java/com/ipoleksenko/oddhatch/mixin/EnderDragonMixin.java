package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.BossRideInput;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Companion AI and saddleless riding for hatched/tamed Ender Dragons.
 * Uses {@code move(MoverType.SELF, vel)} inside {@code aiStep} so wing animations
 * and neck/tail segments interpolate smoothly.
 * Controls: WASD, Space (up), C (down), Ctrl (boost), Shift (dismount).
 * Patrols high above ground and flies down when the player looks at it.
 */
@Mixin(EnderDragon.class)
public abstract class EnderDragonMixin {
    @Unique private boolean oddhatch$homeInitialized = false;
    @Unique private double oddhatch$homeX;
    @Unique private double oddhatch$homeY;
    @Unique private double oddhatch$homeZ;

    @Unique private boolean oddhatch$perched = true;
    @Unique private int oddhatch$moodTicks = 20;
    @Unique private int oddhatch$hopsRemaining = 0;
    @Unique private Vec3 oddhatch$flightGoal = null;

    @Unique private Vec3 oddhatch$smoothVel = Vec3.ZERO;
    @Unique private Vec3 oddhatch$activeFlightVel = null;
    @Unique private boolean oddhatch$movedThisTick = false;
    @Unique private boolean oddhatch$wasRidden = false;

    @Inject(method = "sanitizeScale", at = @At("HEAD"), cancellable = true)
    private void oddhatch$allowManagedDragonScaling(float rawScale, CallbackInfoReturnable<Float> cir) {
        EnderDragon self = (EnderDragon) (Object) this;
        TamedMobData data = TamedMobController.getData(self);
        if (data != null && data.isManaged()) {
            cir.setReturnValue(Math.clamp(rawScale, 0.15f, 1.0f));
        }
    }

    @Inject(
        method = "hurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/boss/enderdragon/EnderDragonPart;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oddhatch$protectTamedDragonParts(
        ServerLevel level, EnderDragonPart part, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir
    ) {
        if (source == null) {
            return;
        }
        Entity attacker = source.getEntity();
        if (attacker == null && source.getDirectEntity() instanceof Projectile proj) {
            attacker = proj.getOwner() != null ? proj.getOwner() : proj;
        }
        if (attacker != null && TamedMobController.shouldBlockTargetOrAttack(attacker, (EnderDragon) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "checkWalls", at = @At("HEAD"), cancellable = true)
    private void oddhatch$noTamedDragonBlockBreak(ServerLevel level, AABB bb, CallbackInfoReturnable<Boolean> cir) {
        EnderDragon self = (EnderDragon) (Object) this;
        if (TamedMobController.shouldBlockGriefing(self)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void oddhatch$savePatrolHome(ValueOutput out, CallbackInfo ci) {
        if (!oddhatch$homeInitialized) return;
        out.putBoolean("oddhatch_home_init", true);
        out.putDouble("oddhatch_home_x", oddhatch$homeX);
        out.putDouble("oddhatch_home_y", oddhatch$homeY);
        out.putDouble("oddhatch_home_z", oddhatch$homeZ);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void oddhatch$loadPatrolHome(ValueInput in, CallbackInfo ci) {
        if (in.getBooleanOr("oddhatch_home_init", false)) {
            oddhatch$homeInitialized = true;
            oddhatch$homeX = in.getDoubleOr("oddhatch_home_x", 0.0);
            oddhatch$homeY = in.getDoubleOr("oddhatch_home_y", 64.0);
            oddhatch$homeZ = in.getDoubleOr("oddhatch_home_z", 0.0);
        }
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void oddhatch$manageCompanionDragonHead(CallbackInfo ci) {
        oddhatch$activeFlightVel = null;
        oddhatch$movedThisTick = false;

        EnderDragon self = (EnderDragon) (Object) this;
        if (self.isDeadOrDying()) {
            return;
        }
        TamedMobData data = TamedMobController.getData(self);
        if (data == null || !data.isManaged()) {
            return;
        }

        // Saddleless smooth flight when ridden by its owner
        Player rider = TamedMobController.getOddhatchRider(self);
        if (rider != null) {
            self.yRotA = 0.0f;
            oddhatch$perched = false;
            oddhatch$flightGoal = null;
            oddhatch$homeX = self.getX();
            oddhatch$homeY = self.getY();
            oddhatch$homeZ = self.getZ();

            if (!self.level().isClientSide() && self.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.HOVERING) {
                self.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
            }

            if (self.level().isClientSide() && !self.isLocalInstanceAuthoritative()) {
                return;
            }
            if (!self.level().isClientSide() && rider instanceof ServerPlayer) {
                // Keep reading server-side cached state just for smooth head/body orientation without fighting client position packets
                BossRideInput.InputState st = BossRideInput.readForRider(rider, self.getId(), false);
                // EnderDragon yRot=0 faces -Z (+90 is +X, 180 is +Z), so offset rider yaw by 180.
                float desiredYaw = Mth.wrapDegrees(180.0f + st.yaw());
                float prevYaw = self.getYRot();
                float prevBody = self.yBodyRot;
                float prevHead = self.yHeadRot;
                if (!oddhatch$wasRidden) {
                    oddhatch$wasRidden = true;
                    prevYaw = desiredYaw;
                    prevBody = desiredYaw;
                    prevHead = desiredYaw;
                    self.setYRot(desiredYaw);
                }
                float nextYaw = BossRideInput.turnYawSmooth(prevYaw, desiredYaw, 10.5f);
                self.yRotO = prevYaw;
                self.setYRot(nextYaw);
                self.yBodyRotO = prevBody;
                self.yBodyRot = nextYaw;
                self.yHeadRotO = prevHead;
                self.yHeadRot = nextYaw;
                float turnDelta = Mth.wrapDegrees(nextYaw - prevYaw);
                float bankRoll = Math.clamp(-turnDelta * 2.2f, -22.0f, 22.0f);
                TamedMobController.updateMountTilt(self, 0.0f, bankRoll, 0.20f);
                TamedMobController.syncPassengerBodyYaw(self, rider);
                oddhatch$activeFlightVel = Vec3.ZERO;
                return;
            }

            BossRideInput.InputState st = BossRideInput.readForRider(rider, self.getId(), self.level().isClientSide());
            float desiredYaw = Mth.wrapDegrees(180.0f + st.yaw());
            float prevYaw = self.getYRot();
            float prevBody = self.yBodyRot;
            float prevHead = self.yHeadRot;
            if (!oddhatch$wasRidden) {
                oddhatch$wasRidden = true;
                prevYaw = desiredYaw;
                prevBody = desiredYaw;
                prevHead = desiredYaw;
                self.setYRot(desiredYaw);
            }
            float nextYaw = BossRideInput.turnYawSmooth(prevYaw, desiredYaw, 10.5f);
            self.yRotO = prevYaw;
            self.setYRot(nextYaw);
            self.yBodyRotO = prevBody;
            self.yBodyRot = nextYaw;
            self.yHeadRotO = prevHead;
            self.yHeadRot = nextYaw;
            float turnDelta = Mth.wrapDegrees(nextYaw - prevYaw);
            float bankRoll = Math.clamp(-turnDelta * 2.2f, -22.0f, 22.0f);
            TamedMobController.updateMountTilt(self, 0.0f, bankRoll, 0.20f);
            TamedMobController.syncPassengerBodyYaw(self, rider);

            Vec3 targetVel = BossRideInput.computeTargetVelocity(st, 0.52, 0.36, 1.55);
            oddhatch$smoothVel = BossRideInput.smoothVelocity(oddhatch$smoothVel, targetVel, 0.22);

            double nextY = self.getY() + oddhatch$smoothVel.y;
            BlockPos below = BlockPos.containing(self.getX() + oddhatch$smoothVel.x, nextY - 0.15, self.getZ() + oddhatch$smoothVel.z);
            if (!self.level().getBlockState(below).getCollisionShape(self.level(), below).isEmpty() && oddhatch$smoothVel.y < 0.0) {
                oddhatch$smoothVel = new Vec3(oddhatch$smoothVel.x, 0.0, oddhatch$smoothVel.z);
            }
            oddhatch$activeFlightVel = oddhatch$smoothVel;
            self.setDeltaMovement(oddhatch$smoothVel);
            return;
        }
        oddhatch$wasRidden = false;
        TamedMobController.updateMountTilt(self, 0.0f, 0.0f, 0.14f);

        if (!(self.level() instanceof ServerLevel sl)) {
            return;
        }

        if (!oddhatch$homeInitialized) {
            oddhatch$homeInitialized = true;
            oddhatch$homeX = self.getX();
            oddhatch$homeY = self.getY();
            oddhatch$homeZ = self.getZ();
            oddhatch$perched = false;
            oddhatch$moodTicks = 12;
            oddhatch$hopsRemaining = 3;
        }
        TamedMobController.tickMob(self);
        if (self.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.HOVERING) {
            self.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        }

        self.yRotA = 0.0f;

        boolean sitting = data.isTamed() && data.isSitting();
        boolean untamedBaby = data.isHatchedFromEgg() && !data.isTamed();

        Vec3 desiredVel;
        if (sitting) {
            oddhatch$perched = true;
            oddhatch$flightGoal = null;
            oddhatch$hopsRemaining = 0;
            desiredVel = isSolidBelow(sl, self) ? Vec3.ZERO : new Vec3(0.0, -0.10, 0.0);
        } else {
            ServerPlayer owner = (data.isTamed() && data.getOwnerUuid() != null)
                ? sl.getServer().getPlayerList().getPlayer(data.getOwnerUuid())
                : null;
            if (owner != null && owner.level() == sl) {
                double homeDist = Math.hypot(owner.getX() - oddhatch$homeX, owner.getZ() - oddhatch$homeZ);
                if (homeDist > 64.0) {
                    oddhatch$homeX = owner.getX();
                    oddhatch$homeY = owner.getY();
                    oddhatch$homeZ = owner.getZ();
                    oddhatch$flightGoal = null;
                }
            }

            Player observer = findObserverLookingAtDragon(sl, self, owner);
            if (observer != null) {
                oddhatch$perched = false;
                oddhatch$flightGoal = null;
                double dxO = self.getX() - observer.getX();
                double dzO = self.getZ() - observer.getZ();
                double horizToPlayer = Math.hypot(dxO, dzO);
                double scale = Math.max(0.25, horizToPlayer);
                double approachX = observer.getX() + (dxO / scale) * 4.5;
                double approachZ = observer.getZ() + (dzO / scale) * 4.5;
                double approachY = observer.getY() + 2.0;

                double dx = approachX - self.getX();
                double dy = approachY - self.getY();
                double dz = approachZ - self.getZ();
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

                oddhatch$turnSmoothlyToward(self, observer.getX() - self.getX(), observer.getZ() - self.getZ(), 7.0f);
                if (dist > 1.0) {
                    double speed = Math.min(0.46, Math.max(0.20, dist * 0.04));
                    desiredVel = new Vec3((dx / dist) * speed, (dy / dist) * speed, (dz / dist) * speed);
                } else {
                    desiredVel = Vec3.ZERO;
                }
            } else if (untamedBaby) {
                desiredVel = runFlightCycle(sl, self, oddhatch$homeX, oddhatch$homeY, oddhatch$homeZ, 6.0, 15.0, 8.0, 16.0, 0.22, 0.30, true);
            } else {
                // Patrol high above ground inside entity tracking range.
                desiredVel = runFlightCycle(sl, self, oddhatch$homeX, oddhatch$homeY, oddhatch$homeZ, 14.0, 32.0, 75.0, 110.0, 0.30, 0.42, false);
            }
        }

        oddhatch$smoothVel = BossRideInput.smoothVelocity(oddhatch$smoothVel, desiredVel, 0.14);
        BlockPos below = BlockPos.containing(self.getX() + oddhatch$smoothVel.x, self.getY() + oddhatch$smoothVel.y - 0.1, self.getZ() + oddhatch$smoothVel.z);
        if (!sl.getBlockState(below).getCollisionShape(sl, below).isEmpty() && oddhatch$smoothVel.y < 0.0) {
            oddhatch$smoothVel = new Vec3(oddhatch$smoothVel.x, 0.0, oddhatch$smoothVel.z);
        }
        oddhatch$activeFlightVel = oddhatch$smoothVel;
        self.setDeltaMovement(oddhatch$smoothVel);
    }

    @Redirect(
        method = "aiStep",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
        )
    )
    private void oddhatch$applySmoothDragonMove(EnderDragon self, MoverType type, Vec3 vanillaDelta) {
        if (oddhatch$activeFlightVel != null) {
            oddhatch$movedThisTick = true;
            self.setDeltaMovement(oddhatch$activeFlightVel);
            self.move(type, oddhatch$activeFlightVel);
            return;
        }
        self.move(type, vanillaDelta);
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void oddhatch$finishDragonMove(CallbackInfo ci) {
        EnderDragon self = (EnderDragon) (Object) this;
        if (oddhatch$activeFlightVel != null && !oddhatch$movedThisTick && !oddhatch$activeFlightVel.equals(Vec3.ZERO)) {
            self.setDeltaMovement(oddhatch$activeFlightVel);
            self.move(MoverType.SELF, oddhatch$activeFlightVel);
        }
        oddhatch$activeFlightVel = null;
        TamedMobData data = TamedMobController.getData(self);
        if (data != null && data.isManaged()) {
            self.yRotA = 0.0f;
            float s = self.getScale();
            if (s < 0.995f) {
                for (var part : self.getSubEntities()) {
                    double dx = (part.getX() - self.getX()) * s;
                    double dy = (part.getY() - self.getY()) * s;
                    double dz = (part.getZ() - self.getZ()) * s;
                    part.setPos(self.getX() + dx, self.getY() + dy, self.getZ() + dz);
                    part.refreshDimensions();
                }
            }
        }
    }

    @Unique
    private static Player findObserverLookingAtDragon(ServerLevel sl, EnderDragon self, ServerPlayer owner) {
        if (owner != null && owner.level() == sl && isPlayerLookingAtDragon(owner, self)) {
            return owner;
        }
        if (owner == null) {
            Player nearest = sl.getNearestPlayer(self, 48.0);
            if (nearest != null && isPlayerLookingAtDragon(nearest, self)) {
                return nearest;
            }
        }
        return null;
    }

    @Unique
    private static boolean isPlayerLookingAtDragon(Player player, EnderDragon dragon) {
        if (player.isSpectator()) {
            return false;
        }
        double dist = player.distanceTo(dragon);
        if (dist > 140.0 || dist < 1.5) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 target = new Vec3(dragon.getX(), dragon.getY() + dragon.getBbHeight() * 0.45, dragon.getZ());
        Vec3 toDragon = target.subtract(eye);
        double len = toDragon.length();
        if (len < 1e-4) {
            return false;
        }
        double dot = player.getLookAngle().normalize().dot(toDragon.scale(1.0 / len));
        return dot > 0.90 && player.hasLineOfSight(dragon);
    }

    @Unique
    private Vec3 runFlightCycle(
        ServerLevel sl, EnderDragon self,
        double cx, double cy, double cz,
        double minR, double maxR, double minH, double maxH,
        double minSpeed, double maxSpeed, boolean canRest
    ) {
        if (oddhatch$perched && canRest) {
            if (--oddhatch$moodTicks <= 0) {
                oddhatch$perched = false;
                oddhatch$hopsRemaining = 2 + self.getRandom().nextInt(3);
                oddhatch$flightGoal = pickSkyGoal(sl, self, cx, cy, cz, minR, maxR, minH, maxH);
                oddhatch$moodTicks = 140 + self.getRandom().nextInt(80);
            }
            return isSolidBelow(sl, self) ? Vec3.ZERO : new Vec3(0.0, -0.10, 0.0);
        }

        oddhatch$perched = false;
        if (oddhatch$flightGoal == null) {
            oddhatch$flightGoal = pickSkyGoal(sl, self, cx, cy, cz, minR, maxR, minH, maxH);
        }
        double dx = oddhatch$flightGoal.x - self.getX();
        double dy = oddhatch$flightGoal.y - self.getY();
        double dz = oddhatch$flightGoal.z - self.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 2.5 || --oddhatch$moodTicks <= 0) {
            if (oddhatch$hopsRemaining > 0 || !canRest) {
                if (oddhatch$hopsRemaining > 0) oddhatch$hopsRemaining--;
                oddhatch$flightGoal = pickSkyGoal(sl, self, cx, cy, cz, minR, maxR, minH, maxH);
                oddhatch$moodTicks = 140 + self.getRandom().nextInt(90);
            } else {
                oddhatch$perched = true;
                oddhatch$flightGoal = null;
                oddhatch$moodTicks = 60 + self.getRandom().nextInt(50);
                return Vec3.ZERO;
            }
            dx = oddhatch$flightGoal.x - self.getX();
            dy = oddhatch$flightGoal.y - self.getY();
            dz = oddhatch$flightGoal.z - self.getZ();
            dist = Math.max(0.001, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }

        oddhatch$turnSmoothlyToward(self, dx, dz, 6.0f);
        double speed = Math.min(maxSpeed, Math.max(minSpeed, 0.22 + dist * 0.012));
        return new Vec3((dx / dist) * speed, (dy / dist) * speed, (dz / dist) * speed);
    }

    @Unique
    private static Vec3 pickSkyGoal(
        ServerLevel sl, EnderDragon self,
        double cx, double cy, double cz,
        double minR, double maxR, double minH, double maxH
    ) {
        double angle = self.getRandom().nextDouble() * Math.PI * 2.0;
        double dist = minR + self.getRandom().nextDouble() * (maxR - minR);
        double tx = cx + Math.cos(angle) * dist;
        double tz = cz + Math.sin(angle) * dist;
        double groundY = cy;
        for (int dy = 6; dy >= -6; dy--) {
            BlockPos check = BlockPos.containing(tx, cy + dy, tz);
            if (!sl.getBlockState(check).getCollisionShape(sl, check).isEmpty()) {
                groundY = check.getY() + 1.0;
                break;
            }
        }
        double ceiling = sl.getMaxY() - 28.0;
        double highMin = Math.min(ceiling - 8.0, groundY + minH);
        double highMax = Math.min(ceiling, groundY + maxH);
        double ty = highMin + self.getRandom().nextDouble() * Math.max(2.0, highMax - highMin);
        return new Vec3(tx, ty, tz);
    }

    @Unique
    private static boolean isSolidBelow(ServerLevel level, EnderDragon dragon) {
        BlockPos below = BlockPos.containing(dragon.getX(), dragon.getY() - 0.15, dragon.getZ());
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }

    @Unique
    private static void oddhatch$turnSmoothlyToward(EnderDragon dragon, double dx, double dz, float maxTurnDeg) {
        if (dx * dx + dz * dz < 0.04) {
            return;
        }
        float desiredYaw = Mth.wrapDegrees(180.0f - (float) (Mth.atan2(dx, dz) * (180.0 / Math.PI)));
        float nextYaw = BossRideInput.turnYawSmooth(dragon.getYRot(), desiredYaw, maxTurnDeg);
        dragon.setYRot(nextYaw);
        dragon.yBodyRot = nextYaw;
        dragon.yHeadRot = nextYaw;
    }
}
