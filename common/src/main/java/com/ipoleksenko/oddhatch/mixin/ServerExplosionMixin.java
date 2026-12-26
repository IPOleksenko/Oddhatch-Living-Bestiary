package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.AntiGriefGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
    @Inject(method = "interactWithBlocks", at = @At("HEAD"), cancellable = true)
    private void oddhatch$noTamedExplosionBlockBreak(List<BlockPos> positions, CallbackInfo ci) {
        if (AntiGriefGuard.shouldSuppressExplosionBlockDamage((ServerExplosion) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "createFire", at = @At("HEAD"), cancellable = true)
    private void oddhatch$noTamedExplosionFire(List<BlockPos> positions, CallbackInfo ci) {
        if (AntiGriefGuard.shouldSuppressExplosionBlockDamage((ServerExplosion) (Object) this)) {
            ci.cancel();
        }
    }
}
