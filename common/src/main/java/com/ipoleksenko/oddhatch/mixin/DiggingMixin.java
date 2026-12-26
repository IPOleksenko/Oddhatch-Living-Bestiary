package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.warden.Digging;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents hatched/tamed Wardens from digging into the ground and despawning when idle/passive.
 */
@Mixin(Digging.class)
public abstract class DiggingMixin {
    @Inject(
        method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/warden/Warden;)Z",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oddhatch$preventManagedWardenDig(ServerLevel level, Warden warden, CallbackInfoReturnable<Boolean> cir) {
        var data = TamedMobController.getData(warden);
        if (data != null && data.isManaged()) {
            cir.setReturnValue(false);
        }
    }
}
