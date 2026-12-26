package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.Random;

/**
 * Special drop hooks for vanilla bosses:
 * Ender Dragon drops on repeat kills, Wither is crafted, Warden spawns in
 * Ancient City chests, and Guardian / Elder Guardian drop in Ocean Monuments
 * and underwater ruins.
 */
public final class BossEggHooks {
    private static final Random RNG = new Random();

    private BossEggHooks() {
    }

    private static double resolveBossChance(Identifier entityId, double configFallback) {
        var rule = OddhatchApi.getMergedRuleData(entityId.toString());
        if (rule != null && rule.customAcquisition().type() != com.ipoleksenko.oddhatch.api.CustomAcquisitionSpec.AcquisitionType.NONE
            && rule.customAcquisition().chance() > 0.0) {
            return rule.customAcquisition().chance();
        }
        return configFallback;
    }

    public static boolean onEnderDragonKilled(ServerLevel level, BlockPos portalPos, boolean previouslyKilled) {
        if (!previouslyKilled) {
            return false; // First dragon kill never drops an Odd Egg.
        }
        OddhatchConfig cfg = OddhatchApi.getConfig();
        Identifier id = Identifier.parse(OddhatchConstants.ENTITY_ENDER_DRAGON);
        if (!OddhatchApi.isTameable(id)) {
            return false;
        }
        if (RNG.nextDouble() >= resolveBossChance(id, cfg.dragonRepeatKillChance)) {
            return false;
        }
        OddEggData data = OddEggData.forBoss(
            id,
            EggOriginType.BOSS_DROP,
            level.dimension().identifier(),
            level.getBiome(portalPos).unwrapKey().map(k -> k.identifier()).orElse(Identifier.parse("minecraft:the_end")),
            OddhatchApi.resolveEggTexture(id),
            OddhatchApi.resolveHatchTicks(id)
        );
        ItemStack stack = OddEggItem.createStack(data);
        Block.popResource(level, portalPos.above(2), stack);
        return true;
    }

    public static void onEntityKilled(ServerLevel level, LivingEntity dead) {
        // Skip Oddhatch-managed mobs so players can't farm infinite boss eggs.
        var data = com.ipoleksenko.oddhatch.core.tamed.TamedMobController.getData(dead);
        if (data != null && data.isManaged()) {
            return;
        }
        OddhatchConfig cfg = OddhatchApi.getConfig();
        if (dead instanceof ElderGuardian) {
            if (isInsideOceanMonument(level, dead.blockPosition())) {
                tryDropMonumentEgg(level, dead.blockPosition(), OddhatchConstants.ENTITY_ELDER_GUARDIAN,
                    resolveBossChance(Identifier.parse(OddhatchConstants.ENTITY_ELDER_GUARDIAN), cfg.elderGuardianMonumentChance));
            }
        } else if (dead instanceof Guardian) {
            if (isInsideOceanMonument(level, dead.blockPosition())) {
                tryDropMonumentEgg(level, dead.blockPosition(), OddhatchConstants.ENTITY_GUARDIAN,
                    resolveBossChance(Identifier.parse(OddhatchConstants.ENTITY_GUARDIAN), cfg.guardianMonumentChance));
            }
        }
    }

    private static boolean isInsideOceanMonument(ServerLevel level, BlockPos pos) {
        try {
            var start = level.structureManager().getStructureWithPieceAt(
                pos,
                holder -> holder.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.OCEAN_MONUMENT)
            );
            return start != null && !start.getPieces().isEmpty();
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void tryDropMonumentEgg(ServerLevel level, BlockPos pos, String entityIdStr, double chance) {
        if (chance <= 0.0) return;
        Identifier id = Identifier.parse(entityIdStr);
        if (!OddhatchApi.isTameable(id)) return;
        if (RNG.nextDouble() >= chance) return;

        OddEggData data = OddEggData.forBoss(
            id,
            EggOriginType.BOSS_DROP,
            level.dimension().identifier(),
            level.getBiome(pos).unwrapKey().map(k -> k.identifier()).orElse(Identifier.parse("minecraft:deep_ocean")),
            OddhatchApi.resolveEggTexture(id),
            OddhatchApi.resolveHatchTicks(id)
        );
        Block.popResource(level, pos, OddEggItem.createStack(data));
    }

    public static ItemStack createWardenChestEgg() {
        Identifier id = Identifier.parse(OddhatchConstants.ENTITY_WARDEN);
        OddEggData data = OddEggData.forBoss(
            id,
            EggOriginType.CHEST_LOOT,
            Identifier.parse("minecraft:overworld"),
            Identifier.parse("minecraft:deep_dark"),
            OddhatchApi.resolveEggTexture(id),
            OddhatchApi.resolveHatchTicks(id)
        );
        return OddEggItem.createStack(data);
    }

    public static ItemStack createGuardianChestEgg(boolean elder) {
        Identifier id = Identifier.parse(elder ? OddhatchConstants.ENTITY_ELDER_GUARDIAN : OddhatchConstants.ENTITY_GUARDIAN);
        OddEggData data = OddEggData.forBoss(
            id,
            EggOriginType.CHEST_LOOT,
            Identifier.parse("minecraft:overworld"),
            Identifier.parse("minecraft:deep_ocean"),
            OddhatchApi.resolveEggTexture(id),
            OddhatchApi.resolveHatchTicks(id)
        );
        return OddEggItem.createStack(data);
    }
}
