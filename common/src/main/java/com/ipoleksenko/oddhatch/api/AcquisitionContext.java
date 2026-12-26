package com.ipoleksenko.oddhatch.api;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;
import java.util.UUID;

/**
 * Context passed to {@link CustomAcquisitionRule} when a third-party mod defines
 * non-standard egg spawning, drops, or direct taming logic.
 */
public record AcquisitionContext(
    ServerLevel level,
    BlockPos pos,
    Identifier biomeId,
    Identifier dimensionId,
    Identifier entityId,
    Optional<ServerPlayer> player,
    Optional<LivingEntity> sourceEntity
) {
    public Optional<UUID> playerUuid() {
        return player.map(ServerPlayer::getUUID);
    }

    public record AcquisitionResult(
        boolean handled,
        Optional<ItemStack> eggStack,
        boolean spawnedDirectly
    ) {
        public static AcquisitionResult notHandled() {
            return new AcquisitionResult(false, Optional.empty(), false);
        }

        public static AcquisitionResult dropEgg(ItemStack stack) {
            return new AcquisitionResult(true, Optional.of(stack), false);
        }

        public static AcquisitionResult handledDirectly() {
            return new AcquisitionResult(true, Optional.empty(), true);
        }
    }
}
