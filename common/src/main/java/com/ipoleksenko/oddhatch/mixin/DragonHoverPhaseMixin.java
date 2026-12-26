package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoverPhase;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses vanilla {@link DragonHoverPhase}'s fixed-point fly target for hatched/tamed Ender Dragons
 * so they stop spinning in circles around a point while keeping wing animations, sinuous tail motion,
 * and all 8 {@code EnderDragonPart} hitboxes updated each tick. Wild End dragons are untouched.
 */
@Mixin(DragonHoverPhase.class)
public abstract class DragonHoverPhaseMixin extends AbstractDragonPhaseInstance {
    protected DragonHoverPhaseMixin(EnderDragon dragon) {
        super(dragon);
    }

    @Inject(method = "getFlyTargetLocation", at = @At("HEAD"), cancellable = true)
    private void oddhatch$suppressCirclingTarget(CallbackInfoReturnable<Vec3> cir) {
        if (this.dragon != null) {
            var data = TamedMobController.getData(this.dragon);
            if (data != null && data.isManaged()) {
                cir.setReturnValue(null);
            }
        }
    }
}
