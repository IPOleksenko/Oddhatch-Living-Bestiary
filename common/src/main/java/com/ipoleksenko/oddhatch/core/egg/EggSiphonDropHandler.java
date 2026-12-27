package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.config.BiomeSpawnPool;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Drops an Odd Egg when a non-boss mob is killed with a sword enchanted with
 * {@code oddhatch:egg_siphon}, scaling linearly with enchantment level (1x / 2x / 3x
 * the mob's natural egg spawn chance).
 */
public final class EggSiphonDropHandler {
    public static final Identifier EGG_SIPHON_ID =
        Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "egg_siphon");
    public static final ResourceKey<Enchantment> EGG_SIPHON_KEY =
        ResourceKey.create(Registries.ENCHANTMENT, EGG_SIPHON_ID);
    public static final int MAX_LEVEL = 3;

    private static final Random RNG = new Random();

    private EggSiphonDropHandler() {
    }

    public static double computeDropChance(double biomeEggChance, double conditionalMobProbability, int level) {
        if (biomeEggChance <= 0.0 || conditionalMobProbability <= 0.0 || level <= 0) {
            return 0.0;
        }
        return Math.min(1.0, biomeEggChance * conditionalMobProbability * Math.min(MAX_LEVEL, level));
    }

    public static int getEggSiphonLevel(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(EGG_SIPHON_KEY)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    public static double resolveMobConditionalProbability(
        Identifier entityId,
        BiomeSpawnPool pool,
        OddhatchConfig cfg
    ) {
        String norm = OddhatchConstants.normalizeEntityId(entityId.toString());
        List<BiomeSpawnWeightResolver.WeightedCandidate> candidates =
            BiomeSpawnWeightResolver.evaluatePool(pool, cfg, OddhatchApi::getMergedRuleData);
        if (candidates.isEmpty()) {
            return 0.0;
        }
        boolean giantAllowed = cfg != null
            && cfg.giantReplacementChance > 0.0
            && !BiomeSpawnWeightResolver.isOptedOut(OddhatchConstants.ENTITY_GIANT, cfg, OddhatchApi::getMergedRuleData);

        if (OddhatchConstants.ENTITY_GIANT.equals(norm)) {
            if (!giantAllowed) {
                return 0.0;
            }
            for (BiomeSpawnWeightResolver.WeightedCandidate c : candidates) {
                if (OddhatchConstants.ENTITY_ZOMBIE.equals(c.entityId())) {
                    return c.probability() * cfg.giantReplacementChance;
                }
            }
            return 0.0;
        }

        for (BiomeSpawnWeightResolver.WeightedCandidate c : candidates) {
            if (norm.equals(c.entityId())) {
                if (OddhatchConstants.ENTITY_ZOMBIE.equals(norm) && giantAllowed) {
                    return c.probability() * (1.0 - cfg.giantReplacementChance);
                }
                return c.probability();
            }
        }
        return 0.0;
    }

    public static boolean onEntityKilled(ServerLevel level, LivingEntity dead, DamageSource damageSource) {
        if (dead == null || damageSource == null || dead instanceof Player) {
            return false;
        }
        if (!(damageSource.getEntity() instanceof LivingEntity killer)) {
            return false;
        }
        if (damageSource.getDirectEntity() != killer) {
            return false;
        }
        ItemStack mainHand = killer.getMainHandItem();
        if (mainHand.isEmpty() || !mainHand.is(ItemTags.SWORDS)) {
            return false;
        }
        var enchantHolder = level.registryAccess()
            .lookup(Registries.ENCHANTMENT)
            .flatMap(reg -> reg.get(EGG_SIPHON_KEY));
        if (enchantHolder.isEmpty()) {
            return false;
        }
        int enchantLevel = EnchantmentHelper.getItemEnchantmentLevel(enchantHolder.get(), mainHand);
        if (enchantLevel <= 0) {
            return false;
        }

        var tamedData = TamedMobController.getData(dead);
        if (tamedData != null && tamedData.isManaged()) {
            return false;
        }

        Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
        if (OddhatchApi.isBossEntity(entityId) || !OddhatchApi.isTameable(entityId)) {
            return false;
        }

        OddhatchConfig cfg = OddhatchApi.getConfig();
        Identifier dimId = level.dimension().identifier();
        Holder<Biome> biomeHolder = level.getBiome(dead.blockPosition());
        Identifier biomeId = biomeHolder.unwrapKey().map(k -> k.identifier()).orElse(OddEggData.DEFAULT_BIOME);

        double biomeEggChance = cfg.resolveEggSpawnChance(dimId.toString(), biomeId.toString());
        if (biomeEggChance <= 0.0) {
            return false;
        }
        BiomeSpawnPool pool = NaturalEggSpawner.extractBiomePool(dimId, biomeId, biomeHolder.value());
        double mobProb = resolveMobConditionalProbability(entityId, pool, cfg);
        double dropChance = computeDropChance(biomeEggChance, mobProb, enchantLevel);
        if (dropChance <= 0.0 || RNG.nextDouble() >= dropChance) {
            return false;
        }

        OddEggData eggData = new OddEggData(
            dimId,
            biomeId,
            entityId,
            EggOriginType.NATURAL,
            0,
            OddhatchApi.resolveHatchTicks(entityId),
            OddhatchApi.resolveEggTexture(entityId),
            Optional.empty()
        );
        Block.popResource(level, dead.blockPosition(), OddEggItem.createStack(eggData));
        return true;
    }
}
