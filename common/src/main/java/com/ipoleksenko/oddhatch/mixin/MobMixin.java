package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.JuvenileLock;
import com.ipoleksenko.oddhatch.core.tamed.MobPersistenceAccess;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobMixin implements MobPersistenceAccess {
    @Shadow @Final protected GoalSelector goalSelector;
    @Shadow private boolean persistenceRequired;
    @Unique private boolean oddhatch$strippedGriefGoals = false;

    @Override
    public void oddhatch$setPersistenceRequired(boolean required) {
        this.persistenceRequired = required;
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"))
    private void oddhatch$tickTamedMob(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (!oddhatch$strippedGriefGoals && TamedMobController.shouldBlockGriefing(self)) {
            oddhatch$strippedGriefGoals = true;
            this.goalSelector.removeAllGoals(g -> {
                String n = g.getClass().getSimpleName();
                return n.contains("TakeBlock")
                    || n.contains("LeaveBlock")
                    || n.contains("BreakDoor")
                    || n.contains("EatBlock")
                    || n.contains("RemoveBlock")
                    || n.contains("RaidGarden")
                    || n.contains("SilverfishMergeWithStone")
                    || n.contains("FoxEatBerries")
                    || n.contains("StepAndDestroyBlock")
                    || n.contains("DestroyEgg")
                    || n.contains("StompMonsterEgg");
            });
            if (self instanceof net.minecraft.world.entity.monster.zombie.Zombie z && z.canBreakDoors()) {
                z.setCanBreakDoors(false);
            }
        }
        TamedMobController.tickMob(self);
        LivingEntity curTarget = self.getTarget();
        if (curTarget != null && TamedMobController.shouldBlockTargetOrAttack(self, curTarget)) {
            self.setTarget(null);
            self.setAggressive(false);
        }
        LivingEntity lastHurt = self.getLastHurtByMob();
        if (lastHurt != null && TamedMobController.shouldBlockTargetOrAttack(self, lastHurt)) {
            self.setLastHurtByMob(null);
        }
        TamedMobController.clearBlockedBrainTargets(self);
        if (!self.isVehicle() && self instanceof com.ipoleksenko.oddhatch.core.tamed.MountMotionAccess ma
            && (Math.abs(ma.oddhatch$getMountPitch()) > 0.05f || Math.abs(ma.oddhatch$getMountRoll()) > 0.05f)) {
            TamedMobController.updateMountTilt(self, 0.0f, 0.0f, 0.22f);
        }
    }

    @Inject(method = "serverAiStep", at = @At("TAIL"))
    private void oddhatch$enforceSitting(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (JuvenileLock.isLocked(self)) {
            JuvenileLock.enforcePassiveState(self);
        }
        TamedMobController.enforceSitting(self);
    }

    /**
     * Hook Mob.interact instead of mobInteract because subclasses like Fox, Villager,
     * Wolf, Cat, and Horse override mobInteract without always calling super.
     */
    @Inject(
        method = "interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/InteractionResult;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oddhatch$handleTameAndSit(Player player, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult result = TamedMobController.handleMobInteract((Mob) (Object) this, player, hand);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void oddhatch$cannotAttackProtectedTarget(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (target == null) {
            return;
        }
        Mob self = (Mob) (Object) this;
        if (TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockForbiddenTarget(LivingEntity target, CallbackInfo ci) {
        if (target == null) {
            return;
        }
        Mob self = (Mob) (Object) this;
        if (TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            ci.cancel();
        }
    }

    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockForbiddenAttack(ServerLevel level, Entity target, CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob) (Object) this;
        if (JuvenileLock.isLocked(self) || TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "removeWhenFarAway", at = @At("HEAD"), cancellable = true)
    private void oddhatch$neverDespawnManaged(double distanceToClosestPlayer, CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob) (Object) this;
        var data = TamedMobController.getData(self);
        if (data != null && data.isManaged()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
    private void oddhatch$cancelDespawnCheck(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        var data = TamedMobController.getData(self);
        if (data != null && data.isManaged()) {
            ci.cancel();
        }
    }

    @Inject(method = "getControllingPassenger", at = @At("HEAD"), cancellable = true)
    private void oddhatch$allowOwnerSteering(CallbackInfoReturnable<LivingEntity> cir) {
        Player rider = TamedMobController.getOddhatchRider((Mob) (Object) this);
        if (rider != null) {
            cir.setReturnValue(rider);
        }
    }

    /**
     * Keeps tamed state, owner, growth, sitting flag, and variant across mob conversions
     * (curing zombie villagers, drowning zombies, shearing mooshrooms, tadpole growth, etc.).
     */
    @Inject(
        method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;",
        at = @At("RETURN")
    )
    private <T extends Mob> void oddhatch$preserveTamedOnConversion(
        EntityType<T> entityType,
        ConversionParams params,
        EntitySpawnReason reason,
        ConversionParams.AfterConversion<T> afterConversion,
        CallbackInfoReturnable<T> cir
    ) {
        T converted = cir.getReturnValue();
        if (converted != null) {
            TamedMobController.copyTamedDataOnConversion((Mob) (Object) this, converted);
        }
    }
}
