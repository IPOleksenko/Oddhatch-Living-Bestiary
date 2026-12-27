package com.ipoleksenko.oddhatch.fabric;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.compat.EggSiphonBookLootFunction;
import com.ipoleksenko.oddhatch.compat.FabricLoaderCompat;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import com.ipoleksenko.oddhatch.core.egg.OddEggData;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import java.util.Set;

/**
 * Adds Warden eggs to Ancient City chests, Guardian / Elder Guardian eggs to
 * underwater ruins, and Kinberry seeds to selected chests and short grass.
 */
public final class OddhatchFabricLoot {
    private static final Identifier ANCIENT_CITY = Identifier.parse("minecraft:chests/ancient_city");
    private static final Identifier ANCIENT_CITY_ICE = Identifier.parse("minecraft:chests/ancient_city_ice_box");
    private static final Identifier UNDERWATER_RUIN_BIG = Identifier.parse("minecraft:chests/underwater_ruin_big");
    private static final Identifier SHORT_GRASS = Identifier.parse("minecraft:blocks/short_grass");
    private static final Set<Identifier> KINBERRY_CHESTS = Set.of(
        Identifier.parse("minecraft:chests/jungle_temple"),
        Identifier.parse("minecraft:chests/woodland_mansion"),
        Identifier.parse("minecraft:chests/pillager_outpost"),
        Identifier.parse("minecraft:chests/village/village_plains_house"),
        Identifier.parse("minecraft:chests/stronghold_crossing")
    );

    private OddhatchFabricLoot() {
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!source.isBuiltin()) return;
            Identifier id = key.identifier();
            OddhatchConfig cfg = OddhatchApi.getConfig();

            if (ANCIENT_CITY.equals(id) || ANCIENT_CITY_ICE.equals(id)) {
                Identifier wardenId = Identifier.parse(OddhatchConstants.ENTITY_WARDEN);
                double wardenChance = resolveRuleChance(wardenId, cfg.wardenAncientCityChestChance);
                OddEggData eggData = OddEggData.forBoss(
                    wardenId, EggOriginType.CHEST_LOOT,
                    Identifier.parse("minecraft:overworld"),
                    Identifier.parse("minecraft:deep_dark"),
                    OddhatchApi.resolveEggTexture(wardenId),
                    OddhatchApi.resolveHatchTicks(wardenId)
                );
                tableBuilder.withPool(FabricLoaderCompat.withSingleRoll(LootPool.lootPool())
                    .when(LootItemRandomChanceCondition.randomChance((float) wardenChance))
                    .add(LootItem.lootTableItem(OddhatchRegistry.ODD_EGG_ITEM)
                        .apply(SetComponentsFunction.setComponent(OddhatchRegistry.EGG_DATA_COMPONENT, eggData))));

                if (cfg.eggSiphonAncientCityChestChance > 0.0) {
                    tableBuilder.withPool(FabricLoaderCompat.withSingleRoll(LootPool.lootPool())
                        .when(LootItemRandomChanceCondition.randomChance((float) cfg.eggSiphonAncientCityChestChance))
                        .add(LootItem.lootTableItem(Items.BOOK)
                            .apply(EggSiphonBookLootFunction.builder())));
                }
            }

            if (UNDERWATER_RUIN_BIG.equals(id)) {
                Identifier guardianId = Identifier.parse(OddhatchConstants.ENTITY_GUARDIAN);
                double guardianChance = resolveRuleChance(guardianId, cfg.guardianMonumentChance);
                OddEggData eggData = OddEggData.forBoss(
                    guardianId, EggOriginType.CHEST_LOOT,
                    Identifier.parse("minecraft:overworld"),
                    Identifier.parse("minecraft:deep_ocean"),
                    OddhatchApi.resolveEggTexture(guardianId),
                    OddhatchApi.resolveHatchTicks(guardianId)
                );
                tableBuilder.withPool(FabricLoaderCompat.withSingleRoll(LootPool.lootPool())
                    .when(LootItemRandomChanceCondition.randomChance((float) guardianChance))
                    .add(LootItem.lootTableItem(OddhatchRegistry.ODD_EGG_ITEM)
                        .apply(SetComponentsFunction.setComponent(OddhatchRegistry.EGG_DATA_COMPONENT, eggData))));

                Identifier elderId = Identifier.parse(OddhatchConstants.ENTITY_ELDER_GUARDIAN);
                double elderChance = resolveRuleChance(elderId, cfg.elderGuardianMonumentChance);
                OddEggData elderData = OddEggData.forBoss(
                    elderId, EggOriginType.CHEST_LOOT,
                    Identifier.parse("minecraft:overworld"),
                    Identifier.parse("minecraft:deep_ocean"),
                    OddhatchApi.resolveEggTexture(elderId),
                    OddhatchApi.resolveHatchTicks(elderId)
                );
                tableBuilder.withPool(FabricLoaderCompat.withSingleRoll(LootPool.lootPool())
                    .when(LootItemRandomChanceCondition.randomChance((float) elderChance))
                    .add(LootItem.lootTableItem(OddhatchRegistry.ODD_EGG_ITEM)
                        .apply(SetComponentsFunction.setComponent(OddhatchRegistry.EGG_DATA_COMPONENT, elderData))));
            }

            if (KINBERRY_CHESTS.contains(id)) {
                tableBuilder.withPool(FabricLoaderCompat.withSingleRoll(LootPool.lootPool())
                    .when(LootItemRandomChanceCondition.randomChance((float) cfg.kinberryChestChance))
                    .add(LootItem.lootTableItem(OddhatchRegistry.KINBERRY_SEEDS_ITEM)));
            }

            if (SHORT_GRASS.equals(id)) {
                tableBuilder.withPool(FabricLoaderCompat.withSingleRoll(LootPool.lootPool())
                    .when(LootItemRandomChanceCondition.randomChance((float) cfg.kinberrySeedDropChance))
                    .add(LootItem.lootTableItem(OddhatchRegistry.KINBERRY_SEEDS_ITEM)));
            }
        });
    }

    private static double resolveRuleChance(Identifier entityId, double fallback) {
        var rule = OddhatchApi.getMergedRuleData(entityId.toString());
        if (rule != null && rule.customAcquisition().type() != com.ipoleksenko.oddhatch.api.CustomAcquisitionSpec.AcquisitionType.NONE
            && rule.customAcquisition().chance() > 0.0) {
            return rule.customAcquisition().chance();
        }
        return fallback;
    }
}
