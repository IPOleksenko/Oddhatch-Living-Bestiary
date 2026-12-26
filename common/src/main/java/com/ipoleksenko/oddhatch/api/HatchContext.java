package com.ipoleksenko.oddhatch.api;

import com.ipoleksenko.oddhatch.core.egg.OddEggData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

import java.util.UUID;

/**
 * Context passed to {@link EntityTameRule#onHatch()} callbacks right after a mob hatches
 * and receives its Oddhatch taming/juvenile state.
 */
public record HatchContext(
    ServerLevel level,
    BlockPos eggPos,
    Mob spawnedEntity,
    UUID ownerUuid,
    OddEggData eggData,
    boolean replacedZombieWithGiant
) {
}
