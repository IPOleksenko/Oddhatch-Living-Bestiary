package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.WardenRideAccess;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pulls third-person camera back on large boss mounts and skips solid-block
 * clipping while riding a burrowed Warden.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private float oddhatch$expandBossCameraDistance(float maxZoom) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return maxZoom;
        Entity vehicle = mc.player.getVehicle();
        if (vehicle instanceof EnderDragon) {
            return Math.max(maxZoom, 11.5f);
        }
        if (vehicle instanceof WitherBoss) {
            return Math.max(maxZoom, 7.0f);
        }
        if (vehicle instanceof Warden) {
            return Math.max(maxZoom, 6.0f);
        }
        if (vehicle instanceof Guardian) {
            return Math.max(maxZoom, 6.0f);
        }
        return maxZoom;
    }

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void oddhatch$spectatorCameraWhenBurrowed(float maxZoom, CallbackInfoReturnable<Float> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Entity vehicle = mc.player.getVehicle();
        if (vehicle instanceof WardenRideAccess wr && wr.oddhatch$isBurrowed()) {
            // Skip solid-block raycast while burrowed underground so caves stay visible.
            cir.setReturnValue(5.5f);
        }
    }
}
