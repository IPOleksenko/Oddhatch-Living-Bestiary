package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Copies tamed ownership onto projectiles so shots fired by a tamed mob
 * still respect anti-griefing and pet protection even if the shooter unloads.
 */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Inject(method = "setOwner(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
    private void oddhatch$propagateTamedFlag(Entity owner, CallbackInfo ci) {
        if (owner == null) {
            return;
        }
        TamedMobData ownerData = TamedMobController.getData(owner);
        if (ownerData != null && ownerData.isTamed()) {
            TamedMobData projData = TamedMobController.getData((Projectile) (Object) this);
            if (projData != null) {
                projData.setTamed(true);
                projData.setOwnerUuid(ownerData.getOwnerUuid());
                projData.setJuvenile(ownerData.isJuvenile());
            }
        }
    }
}
