package com.ipoleksenko.oddhatch.mixin;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Scales {@link EnderDragonPart} hitbox dimensions proportionally to juvenile {@link EnderDragon} scale. */
@Mixin(EnderDragonPart.class)
public abstract class EnderDragonPartMixin {
    @Shadow @Final public EnderDragon parentMob;
    @Shadow @Final private EntityDimensions size;

    @Inject(method = "getDimensions", at = @At("HEAD"), cancellable = true)
    private void oddhatch$scalePartDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (this.parentMob != null) {
            float s = this.parentMob.getScale();
            if (s < 0.995f) {
                cir.setReturnValue(this.size.scale(s));
            }
        }
    }
}
