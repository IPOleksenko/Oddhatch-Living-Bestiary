package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.api.AcquisitionContext;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.config.BiomeSpawnPool;
import com.ipoleksenko.oddhatch.config.MobSpawnWeight;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Periodically places rare natural Odd Eggs around players using biome {@link MobSpawnSettings}
 * weights and config chances ({@code dimension_egg_chances} / {@code biome_egg_chances}).
 */
public final class NaturalEggSpawner {
    private static final Random RNG = new Random();

    private NaturalEggSpawner() {
    }

    public static void onServerTick(ServerLevel level) {
        OddhatchConfig cfg = OddhatchApi.getConfig();
        if (level.getGameTime() % Math.max(20, cfg.naturalEggCheckIntervalTicks) != 0) {
            return;
        }
        if (level.players().isEmpty()) {
            return;
        }

        for (ServerPlayer player : level.players()) {
            BlockPos center = player.blockPosition();
            if (countNearbyEggs(level, center, cfg.naturalEggMaxNearbyRadius) >= cfg.naturalEggPerPlayerCap) {
                continue;
            }
            BlockPos candidate = findSafeEggSpot(level, center, cfg.naturalEggMinPlayerDistance, cfg.naturalEggMaxPlayerDistance);
            if (candidate == null) {
                continue;
            }

            Holder<Biome> biomeHolder = level.getBiome(candidate);
            Identifier biomeId = biomeHolder.unwrapKey().map(k -> k.identifier()).orElse(OddEggData.DEFAULT_BIOME);
            Identifier dimId = level.dimension().identifier();

            double spawnChance = cfg.resolveEggSpawnChance(dimId.toString(), biomeId.toString());
            if (spawnChance <= 0.0 || RNG.nextDouble() >= spawnChance) {
                continue;
            }

            BiomeSpawnPool pool = extractBiomePool(dimId, biomeId, biomeHolder.value());
            EggResolutionResult result = BiomeSpawnWeightResolver.rollNaturalEgg(pool, cfg, OddhatchApi::getMergedRuleData, RNG);

            // Allow third-party CustomAcquisitionRule to intercept if registered for this entity
            Identifier resolvedId = Identifier.parse(result.eggSpec().resolvedEntity());
            AcquisitionContext.AcquisitionResult custom = OddhatchApi.tryCustomAcquisition(new AcquisitionContext(
                level, candidate, biomeId, dimId, resolvedId, Optional.of(player), Optional.empty()
            ));
            if (custom.handled()) {
                if (custom.eggStack().isPresent()) {
                    Block.popResource(level, candidate, custom.eggStack().get());
                }
                continue;
            }

            placeNaturalEgg(level, candidate, OddEggData.fromSpec(result.eggSpec()), null);
        }
    }

    public static boolean placeNaturalEgg(ServerLevel level, BlockPos pos, OddEggData data, ServerPlayer optionalOwner) {
        if (!level.getBlockState(pos).isAir()) {
            return false;
        }
        level.setBlock(pos, OddhatchRegistry.ODD_EGG_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof StrangeEggBlockEntity be) {
            be.setEggData(data);
            if (optionalOwner != null) {
                be.setOwnerUuid(optionalOwner.getUUID());
            }
            be.setChanged();
            level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), Block.UPDATE_ALL);
            return true;
        }
        return false;
    }

    /**
     * Extracts real mob spawn weights directly from Minecraft 26.x biome settings via {@code VersionCompat}.
     */
    public static BiomeSpawnPool extractBiomePool(Identifier dimId, Identifier biomeId, Biome biome) {
        List<MobSpawnWeight> weights = com.ipoleksenko.oddhatch.compat.VersionCompat.extractSpawns(biome);
        BiomeSpawnPool base = new BiomeSpawnPool(dimId.toString(), biomeId.toString(), weights);
        return BiomeSpawnWeightResolver.withSpecialNaturalEntries(base, OddhatchApi.getConfig());
    }

    private static int countNearbyEggs(ServerLevel level, BlockPos center, int radius) {
        int count = 0;
        int rSq = radius * radius;
        // Sample chunk-resident block entities instead of iterating millions of blocks
        int minCx = (center.getX() - radius) >> 4;
        int maxCx = (center.getX() + radius) >> 4;
        int minCz = (center.getZ() - radius) >> 4;
        int maxCz = (center.getZ() + radius) >> 4;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                var chunk = level.getChunk(cx, cz);
                for (var be : chunk.getBlockEntities().values()) {
                    if (be instanceof StrangeEggBlockEntity && be.getBlockPos().distSqr(center) <= rSq) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static BlockPos findSafeEggSpot(ServerLevel level, BlockPos center, int minDist, int maxDist) {
        for (int i = 0; i < 6; i++) {
            double angle = RNG.nextDouble() * Math.PI * 2.0;
            double dist = minDist + RNG.nextDouble() * Math.max(1, maxDist - minDist);
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;

            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (level.dimensionType().hasCeiling()) {
                y = findNetherFloorY(level, x, center.getY(), z);
                if (y < level.getMinY() + 1) continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            BlockPos below = pos.below();
            if (level.getBlockState(pos).isAir()
                && level.getBlockState(below).isSolidRender()
                && !level.getBlockState(below).is(Blocks.MAGMA_BLOCK)
                && level.getFluidState(below).isEmpty()) {
                return pos;
            }
        }
        return null;
    }

    private static int findNetherFloorY(ServerLevel level, int x, int refY, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, refY, z);
        for (int dy = 0; dy <= 16; dy++) {
            for (int sign : new int[]{1, -1}) {
                int y = refY + dy * sign;
                if (y <= level.getMinY() + 1 || y >= level.getMaxY() - 2) continue;
                m.set(x, y, z);
                if (level.getBlockState(m).isAir() && level.getBlockState(m.below()).isSolidRender()) {
                    return y;
                }
            }
        }
        return Integer.MIN_VALUE;
    }
}
