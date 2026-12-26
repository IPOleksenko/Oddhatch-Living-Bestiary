package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.JuvenileLock;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobData;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.ElderGuardian;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the blanket Elder Guardian Mining Fatigue aura on tamed adults.
 * Juveniles have no aura; adults only curse a targeted enemy that hit the owner
 * or the Guardian itself.
 */
@Mixin(ElderGuardian.class)
public abstract class ElderGuardianMixin {
    @Inject(method = "customServerAiStep", at = @At("HEAD"), cancellable = true)
    private void oddhatch$targetedMiningFatigueAura(ServerLevel level, CallbackInfo ci) {
        ElderGuardian self = (ElderGuardian) (Object) this;
        if (JuvenileLock.isLocked(self)) {
            ci.cancel();
            return;
        }
        TamedMobData data = TamedMobController.getData(self);
        if (data == null || !data.isTamed()) {
            return; // Wild Elder Guardian keeps vanilla behavior
        }
        ci.cancel();

        if (self.tickCount % 40 != 0) {
            return;
        }
        LivingEntity target = self.getTarget();
        if (target == null || !target.isAlive() || TamedMobController.shouldBlockTargetOrAttack(self, target)) {
            return;
        }
        boolean hitOwner = false;
        if (data.getOwnerUuid() != null) {
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(data.getOwnerUuid());
            if (owner != null && owner.getLastHurtByMob() == target) {
                hitOwner = true;
            }
        }
        boolean hitGuardian = self.getLastHurtByMob() == target;
        if ((hitOwner || hitGuardian) && target.distanceToSqr(self) <= 2500.0) {
            target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 400, 2, false, true));
            if (target instanceof ServerPlayer enemyPlayer) {
                enemyPlayer.connection.send(new ClientboundGameEventPacket(
                    ClientboundGameEventPacket.GUARDIAN_ELDER_EFFECT,
                    self.isSilent() ? 0.0f : 1.0f
                ));
            }
        }
    }
}
