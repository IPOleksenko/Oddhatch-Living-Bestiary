package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Ravager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Prevents tamed or juvenile Ravagers from smashing leaves, crops, or blocks. */
@Mixin(Ravager.class)
public abstract class RavagerMixin {
    @Redirect(
        method = "aiStep",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;)Z"
        )
    )
    private boolean oddhatch$noTamedRavagerDestroy(ServerLevel level, BlockPos pos, boolean drop, Entity entity) {
        if (TamedMobController.shouldBlockGriefing((Ravager) (Object) this)) {
            return false;
        }
        return level.destroyBlock(pos, drop, entity);
    }
}
