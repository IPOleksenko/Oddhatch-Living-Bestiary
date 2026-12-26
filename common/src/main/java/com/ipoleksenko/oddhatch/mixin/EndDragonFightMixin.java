package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.egg.BossEggHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragonFight.class)
public abstract class EndDragonFightMixin {
    @Shadow private ServerLevel level;
    @Shadow private boolean hasPreviouslyKilledDragon;
    @Shadow private BlockPos exitPortalLocation;

    @Inject(method = "setDragonKilled", at = @At("HEAD"))
    private void oddhatch$onRepeatDragonKilled(EnderDragon dragon, CallbackInfo ci) {
        BlockPos pos = this.exitPortalLocation != null ? this.exitPortalLocation : dragon.blockPosition();
        BossEggHooks.onEnderDragonKilled(this.level, pos, this.hasPreviouslyKilledDragon);
    }
}
