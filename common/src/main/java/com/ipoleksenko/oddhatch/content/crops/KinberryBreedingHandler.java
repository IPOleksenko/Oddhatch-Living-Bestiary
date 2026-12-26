package com.ipoleksenko.oddhatch.content.crops;

import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.book.BestiarySavedData;
import com.ipoleksenko.oddhatch.book.BestiaryVariantCatalogue;
import com.ipoleksenko.oddhatch.core.tamed.DynamicVariantApplier;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobData;
import com.ipoleksenko.oddhatch.core.tamed.VariantInheritanceResolver;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Breeds two adult tamed mobs of the same entity type with {@code oddhatch:kinberry},
 * spawning a passive juvenile offspring and updating the bestiary bred count.
 */
public final class KinberryBreedingHandler {
    private static final int LOVE_DURATION_TICKS = 600;
    private static final int BREEDING_COOLDOWN_TICKS = 6000; // 5 minutes
    private static final double MATE_SEARCH_RADIUS = 10.0;
    private static final Random RNG = new Random();

    private KinberryBreedingHandler() {
    }

    public static boolean tryFeedKinberry(Player player, Mob mob, ItemStack stack) {
        TamedMobData data = TamedMobController.getData(mob);
        if (data == null || !data.isTamed() || data.isJuvenile()) {
            return false;
        }
        if (data.getOwnerUuid() != null && !data.getOwnerUuid().equals(player.getUUID())) {
            return false;
        }
        Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (!OddhatchApi.isTameable(entityId)) {
            return false;
        }
        // Bosses eat the berry without breeding or showing a message.
        if (OddhatchApi.isBossEntity(entityId)) {
            if (mob.level() instanceof ServerLevel serverLevel) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                serverLevel.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.8f, 1.2f);
            }
            return true;
        }
        if (data.getBreedingCooldownTicks() > 0) {
            return true;
        }
        if (data.isInLove()) {
            return false;
        }

        if (!(mob.level() instanceof ServerLevel serverLevel)) {
            return true;
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        data.setKinberryLoveTicks(LOVE_DURATION_TICKS);
        serverLevel.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(), 7, 0.3, 0.3, 0.3, 0.02);
        serverLevel.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.8f, 1.2f);

        tryFindMateAndBreed(serverLevel, mob, data, entityId, player.getUUID());
        return true;
    }

    private static void tryFindMateAndBreed(ServerLevel level, Mob parentA, TamedMobData dataA, Identifier entityId, UUID ownerUuid) {
        AABB box = parentA.getBoundingBox().inflate(MATE_SEARCH_RADIUS);
        List<Mob> candidates = level.getEntitiesOfClass(Mob.class, box, other -> {
            if (other == parentA || other.getType() != parentA.getType()) return false;
            TamedMobData d = TamedMobController.getData(other);
            return d != null && d.isTamed() && !d.isJuvenile() && d.isInLove() && d.getBreedingCooldownTicks() <= 0
                && (d.getOwnerUuid() == null || d.getOwnerUuid().equals(ownerUuid));
        });

        if (candidates.isEmpty()) {
            return;
        }

        Mob parentB = candidates.get(0);
        TamedMobData dataB = TamedMobController.getData(parentB);
        dataA.setKinberryLoveTicks(0);
        dataB.setKinberryLoveTicks(0);
        dataA.setBreedingCooldownTicks(BREEDING_COOLDOWN_TICKS);
        dataB.setBreedingCooldownTicks(BREEDING_COOLDOWN_TICKS);

        Set<String> variantSet = new LinkedHashSet<>(BestiaryVariantCatalogue.getDefaultVariants(entityId.toString()));
        var rule = OddhatchApi.getMergedRuleData(entityId.toString());
        if (rule != null) variantSet.addAll(rule.variants());
        List<String> knownVariants = new ArrayList<>(variantSet);

        String offspringVariant = VariantInheritanceResolver.resolveOffspringVariant(
            dataA.getVariant(), dataB.getVariant(), knownVariants, OddhatchApi.getConfig().variantMutationChance, RNG
        );

        var created = parentA.getType().create(level, EntitySpawnReason.BREEDING);
        if (!(created instanceof Mob baby)) {
            if (created != null) created.discard();
            return;
        }
        double mx = (parentA.getX() + parentB.getX()) * 0.5;
        double my = Math.max(parentA.getY(), parentB.getY()) + 0.1;
        double mz = (parentA.getZ() + parentB.getZ()) * 0.5;
        baby.setPos(mx, my, mz);

        // Apply inherited or mutated variant to the offspring.
        DynamicVariantApplier.apply(level, baby, entityId.toString(), offspringVariant);

        TamedMobController.markNewlyHatched(
            baby,
            ownerUuid,
            OddhatchApi.resolveGrowthTicks(entityId),
            OddhatchApi.resolveStartingScale(entityId),
            "kinberry_bred",
            offspringVariant
        );
        level.addFreshEntity(baby);
        com.ipoleksenko.oddhatch.platform.PlatformServices.broadcastTamedSync(baby);
        level.sendParticles(ParticleTypes.HEART, mx, my + 0.6, mz, 14, 0.4, 0.4, 0.4, 0.04);

        BestiarySavedData.get(level).recordBred(ownerUuid, entityId.toString(), offspringVariant);
        ServerPlayer sp = level.getServer().getPlayerList().getPlayer(ownerUuid);
        if (sp != null) {
            BestiarySavedData.syncToPlayer(sp, level, false);
        }
    }
}
