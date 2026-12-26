package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.api.OddhatchApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

/**
 * Samples blocks and sky light around a placed Odd Egg or Incubator
 * (blocks within radius 4, light level, Y elevation, current dimension/biome) and evaluates
 * the egg's effective growth multiplier via {@link OddhatchApi#evaluateIncubation}.
 */
public final class IncubationEnvironmentSampler {
    private static final int SCAN_RADIUS = 3;

    private IncubationEnvironmentSampler() {
    }

    public static IncubationConditionResult evaluateAt(ServerLevel level, BlockPos pos, OddEggData eggData, boolean insideIncubator) {
        Set<String> nearby = new HashSet<>();
        for (BlockPos p : BlockPos.betweenClosed(
            pos.offset(-SCAN_RADIUS, -2, -SCAN_RADIUS),
            pos.offset(SCAN_RADIUS, 2, SCAN_RADIUS)
        )) {
            if (!level.hasChunkAt(p)) continue;
            BlockState st = level.getBlockState(p);
            if (st.isAir()) continue;
            Identifier id = BuiltInRegistries.BLOCK.getKey(st.getBlock());
            nearby.add(id.toString());
        }

        Identifier currentDim = level.dimension().identifier();
        Identifier currentBiome = level.getBiome(pos).unwrapKey().map(k -> k.identifier()).orElse(OddEggData.DEFAULT_BIOME);
        int light = level.getMaxLocalRawBrightness(pos.above());

        IncubationEnvironmentSnapshot snap = new IncubationEnvironmentSnapshot(
            eggData.resolvedEntity().toString(),
            eggData.dimension().toString(),
            eggData.biome().toString(),
            currentDim.toString(),
            currentBiome.toString(),
            nearby,
            light,
            pos.getY(),
            insideIncubator
        );
        return OddhatchApi.evaluateIncubation(level, pos, snap);
    }
}
