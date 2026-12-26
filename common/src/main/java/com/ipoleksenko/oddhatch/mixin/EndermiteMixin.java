package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.world.entity.monster.Endermite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents hatched/tamed Endermites from expiring after their 2400-tick vanilla lifespan.
 */
@Mixin(Endermite.class)
public abstract class EndermiteMixin {
    @Shadow private int life;

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void oddhatch$keepManagedEndermiteAlive(CallbackInfo ci) {
        var data = TamedMobController.getData((Endermite) (Object) this);
        if (data != null && data.isManaged()) {
            this.life = 0;
        }
    }
}
