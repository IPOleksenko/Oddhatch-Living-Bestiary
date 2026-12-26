package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Prevents tamed or juvenile Snow Golems from placing snow layers across builds. */
@Mixin(SnowGolem.class)
public abstract class SnowGolemMixin {
    @Redirect(
        method = "aiStep",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"
        )
    )
    private boolean oddhatch$noTamedSnowTrail(Level level, BlockPos pos, BlockState state) {
        if (TamedMobController.shouldBlockGriefing((SnowGolem) (Object) this)) {
            return false;
        }
        return level.setBlockAndUpdate(pos, state);
    }
}
