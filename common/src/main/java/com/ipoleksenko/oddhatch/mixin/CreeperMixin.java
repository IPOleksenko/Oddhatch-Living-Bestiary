package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.JuvenileLock;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blocks juvenile creepers from swelling or exploding. Adult tamed creepers still
 * explode on enemies, with block damage cancelled by {@code AntiGriefGuard}.
 */
@Mixin(Creeper.class)
public abstract class CreeperMixin {
    @Inject(method = "explodeCreeper", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockJuvenileCreeperExplosion(CallbackInfo ci) {
        Creeper self = (Creeper) (Object) this;
        if (JuvenileLock.isLocked(self)) {
            ci.cancel();
        }
    }

    @Inject(method = "setSwellDir", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockJuvenileSwell(int dir, CallbackInfo ci) {
        Creeper self = (Creeper) (Object) this;
        if (dir > 0 && JuvenileLock.isLocked(self)) {
            ci.cancel();
        }
    }
}
