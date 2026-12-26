package com.ipoleksenko.oddhatch.api;

import com.ipoleksenko.oddhatch.core.egg.IncubationConditionResult;
import com.ipoleksenko.oddhatch.core.egg.IncubationEnvironmentSnapshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

/**
 * Custom programmatic incubation condition provider allowing third-party mods
 * to define dynamic growth speed rules for custom dimensions, biomes, machines, or rituals.
 */
@FunctionalInterface
public interface IncubationConditionProvider {
    Optional<IncubationConditionResult> evaluate(ServerLevel level, BlockPos pos, IncubationEnvironmentSnapshot snapshot);
}
