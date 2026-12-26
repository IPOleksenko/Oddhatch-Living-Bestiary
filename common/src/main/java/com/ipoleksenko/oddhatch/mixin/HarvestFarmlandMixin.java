package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents tamed or juvenile Villagers from altering player farmland and crops. */
@Mixin(HarvestFarmland.class)
public abstract class HarvestFarmlandMixin {
    @Inject(
        method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;)Z",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oddhatch$noTamedVillagerFarmlandGrief(ServerLevel level, Villager villager, CallbackInfoReturnable<Boolean> cir) {
        if (TamedMobController.shouldBlockGriefing(villager)) {
            cir.setReturnValue(false);
        }
    }
}
