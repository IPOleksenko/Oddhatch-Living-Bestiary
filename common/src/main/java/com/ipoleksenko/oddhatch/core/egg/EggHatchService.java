package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.HatchContext;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.book.VariantExtractor;
import com.ipoleksenko.oddhatch.config.BiomeSpawnPool;
import com.ipoleksenko.oddhatch.config.MobSpawnWeight;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.core.tamed.DynamicVariantApplier;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * Hatches a {@link StrangeEggBlockEntity} into a passive juvenile mob.
 * Regular eggs spawn untamed with a rarity-scaled feed count; creative eggs
 * can override variant, attributes, starting scale, and tamed state.
 */
public final class EggHatchService {
    private static final Random RNG = new Random();

    private EggHatchService() {
    }

    public static boolean tryHatch(ServerLevel level, BlockPos pos, StrangeEggBlockEntity be) {
        return hatchInternal(level, pos, be.getEggData(), be.getOwnerUuid(), true);
    }

    /** Hatches an egg from an Incubator directly without creating a temporary BlockEntity or deleting blocks above. */
    public static boolean tryHatchFromIncubator(ServerLevel level, BlockPos spawnPos, OddEggData data, UUID ownerUuid) {
        return hatchInternal(level, spawnPos, data, ownerUuid, false);
    }

    private static boolean hatchInternal(ServerLevel level, BlockPos pos, OddEggData data, UUID placerUuid, boolean removeBlock) {
        OddhatchConfig cfg = OddhatchApi.getConfig();

        Identifier targetId = data.resolvedEntity();
        boolean replacedWithGiant = false;

        if (!data.startTamed() && data.attributeOverrides().isEmpty()
            && OddhatchConstants.ENTITY_ZOMBIE.equals(targetId.toString())
            && BiomeSpawnWeightResolver.shouldReplaceZombieWithGiant(cfg, OddhatchApi::getMergedRuleData, RNG)) {
            targetId = Identifier.parse(OddhatchConstants.ENTITY_GIANT);
            replacedWithGiant = true;
        }

        if (!OddhatchApi.isTameable(targetId)) {
            if (removeBlock) level.removeBlock(pos, false);
            return false;
        }

        Optional<EntityType<?>> optType = BuiltInRegistries.ENTITY_TYPE.getOptional(targetId);
        if (optType.isEmpty()) {
            return false;
        }

        EntityType<?> type = optType.get();
        var created = type.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (!(created instanceof Mob mob)) {
            if (created != null) created.discard();
            return false;
        }

        mob.setPos(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5);
        mob.setYRot(RNG.nextFloat() * 360.0f);

        // Apply configured variant (vanilla or modded).
        if (data.variantHint().isPresent()) {
            DynamicVariantApplier.apply(level, mob, targetId.toString(), data.variantHint().get());
        }

        String variant = data.variantHint().orElseGet(() -> VariantExtractor.extractVariantKey(mob));
        int growthTicks = OddhatchApi.resolveGrowthTicks(targetId);
        final Identifier resolvedTarget = targetId;
        float startScale = data.startingScaleOverride().orElseGet(() -> OddhatchApi.resolveStartingScale(resolvedTarget));

        if (data.startTamed() && placerUuid != null) {
            TamedMobController.markNewlyHatched(mob, placerUuid, growthTicks, startScale, data.originType().getSerializedName(), variant);
            com.ipoleksenko.oddhatch.book.BestiarySavedData.get(level).recordHatched(placerUuid, targetId.toString(), variant);
            var sp = level.getServer().getPlayerList().getPlayer(placerUuid);
            if (sp != null) {
                com.ipoleksenko.oddhatch.book.BestiarySavedData.syncToPlayer(sp, level, false);
            }
        } else {
            double spawnShare = estimateSpawnShare(level, pos, data, targetId, cfg);
            int tameRequired = OddhatchApi.resolveTameFeedsRequired(targetId, spawnShare);
            TamedMobController.markNewlyHatchedUntamed(mob, growthTicks, startScale, data.originType().getSerializedName(), variant, tameRequired);
        }

        // Apply any Creative Odd Egg attribute overrides.
        applyDynamicAttributes(mob, data.attributeOverrides());

        level.addFreshEntity(mob);
        com.ipoleksenko.oddhatch.platform.PlatformServices.broadcastTamedSync(mob);
        if (removeBlock) {
            level.removeBlock(pos, false);
        }

        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.35, 0.35, 0.35, 0.05);

        OddEggData effectiveData = replacedWithGiant
            ? data.withResolvedEntity(targetId, OddhatchApi.resolveEggTexture(targetId), data.hatchDuration())
            : data;

        OddhatchApi.fireOnHatch(new HatchContext(level, pos, mob, placerUuid, effectiveData, replacedWithGiant));
        return true;
    }

    private static void applyDynamicAttributes(Mob mob, Map<String, Double> overrides) {
        if (overrides == null || overrides.isEmpty()) {
            return;
        }
        boolean healToFull = false;
        for (Map.Entry<String, Double> e : overrides.entrySet()) {
            try {
                Identifier attrId = Identifier.parse(e.getKey());
                Optional<Holder.Reference<Attribute>> optAttr = BuiltInRegistries.ATTRIBUTE.get(attrId);
                if (optAttr.isEmpty()) continue;
                AttributeInstance inst = mob.getAttribute(optAttr.get());
                if (inst == null) continue;
                double val = e.getValue();
                if (!Double.isFinite(val)) continue;
                inst.setBaseValue(val);
                if (optAttr.get().is(Attributes.MAX_HEALTH)) {
                    healToFull = true;
                }
            } catch (Throwable ignored) {
            }
        }
        if (healToFull) {
            mob.setHealth(mob.getMaxHealth());
        }
        mob.refreshDimensions();
    }

    private static double estimateSpawnShare(ServerLevel level, BlockPos pos, OddEggData data, Identifier targetId, OddhatchConfig cfg) {
        try {
            var biomeHolder = level.getBiome(pos);
            BiomeSpawnPool pool = NaturalEggSpawner.extractBiomePool(data.dimension(), data.biome(), biomeHolder.value());
            if (pool.spawns().isEmpty()) return 0.0;
            String target = targetId.toString();
            for (var row : BiomeSpawnWeightResolver.buildReportRows(pool, cfg, OddhatchApi::getMergedRuleData)) {
                if (row.entityId().equals(target) && !row.optedOut()) {
                    return row.probability();
                }
            }
        } catch (Throwable ignored) {
        }
        return 0.0;
    }
}
