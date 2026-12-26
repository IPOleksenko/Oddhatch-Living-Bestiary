package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.book.VariantExtractor;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractHorse.class)
public abstract class AbstractHorseMixin {
    @Inject(method = "tameWithName", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockVanillaHorseTameIfExpired(Player player, CallbackInfoReturnable<Boolean> cir) {
        AbstractHorse self = (AbstractHorse) (Object) this;
        if (TamedMobController.isTameExpired(self)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tameWithName", at = @At("TAIL"))
    private void oddhatch$recordNativeHorseTame(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue()) && player != null) {
            AbstractHorse self = (AbstractHorse) (Object) this;
            TamedMobController.recordNativeTaming(self, player.getUUID(), VariantExtractor.extractVariantKey(self));
        }
    }
}
