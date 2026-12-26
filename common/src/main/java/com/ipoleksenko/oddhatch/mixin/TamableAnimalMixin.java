package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.book.VariantExtractor;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TamableAnimal.class)
public abstract class TamableAnimalMixin {
    @Inject(method = "tame", at = @At("HEAD"), cancellable = true)
    private void oddhatch$blockVanillaTameIfExpired(Player player, CallbackInfo ci) {
        TamableAnimal self = (TamableAnimal) (Object) this;
        if (TamedMobController.isTameExpired(self)) {
            ci.cancel();
        }
    }

    @Inject(method = "tame", at = @At("TAIL"))
    private void oddhatch$recordNativeTame(Player player, CallbackInfo ci) {
        TamableAnimal self = (TamableAnimal) (Object) this;
        if (player != null && !TamedMobController.isTameExpired(self)) {
            TamedMobController.recordNativeTaming(self, player.getUUID(), VariantExtractor.extractVariantKey(self));
        }
    }
}
