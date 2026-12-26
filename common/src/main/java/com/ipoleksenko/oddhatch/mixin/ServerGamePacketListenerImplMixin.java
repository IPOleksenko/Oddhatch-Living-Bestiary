package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.WardenRideAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Allows a player riding a burrowed Warden to move smoothly through solid underground blocks
 * without {@code handleMoveVehicle} rejecting the packet or snapping the vehicle back.
 * Bedrock and barrier blocks still block movement.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    private boolean isEntityCollidingWithAnythingNew(
        LevelReader level, Entity entity, AABB oldBox, double toX, double toY, double toZ
    ) {
        throw new AssertionError();
    }

    @Redirect(
        method = "handleMoveVehicle",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"
        )
    )
    private boolean oddhatch$allowBurrowedWardenVehicle(ServerLevel level, Entity entity, AABB box) {
        if (entity instanceof WardenRideAccess wr && wr.oddhatch$isBurrowed()) {
            return !TamedMobController.intersectsBedrock(level, entity.getBoundingBox());
        }
        return level.noCollision(entity, box);
    }

    @Redirect(
        method = "handleMoveVehicle",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;isEntityCollidingWithAnythingNew(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;DDD)Z"
        )
    )
    private boolean oddhatch$skipNewCollisionWhenBurrowed(
        ServerGamePacketListenerImpl instance, LevelReader level, Entity entity, AABB oldBox, double toX, double toY, double toZ
    ) {
        if (entity instanceof WardenRideAccess wr && wr.oddhatch$isBurrowed()) {
            // entity.move already moved the bounding box to (toX, toY, toZ).
            return TamedMobController.intersectsBedrock(level, entity.getBoundingBox());
        }
        return this.isEntityCollidingWithAnythingNew(level, entity, oldBox, toX, toY, toZ);
    }
}
