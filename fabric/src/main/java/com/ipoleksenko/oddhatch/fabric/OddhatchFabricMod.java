package com.ipoleksenko.oddhatch.fabric;

import com.ipoleksenko.oddhatch.OddhatchCommon;
import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.OddhatchPlugin;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import com.ipoleksenko.oddhatch.core.egg.BossEggHooks;
import com.ipoleksenko.oddhatch.core.egg.EggSiphonDropHandler;
import com.ipoleksenko.oddhatch.core.egg.NaturalEggSpawner;
import com.ipoleksenko.oddhatch.data.OddhatchRuleReloadListener;
import com.ipoleksenko.oddhatch.platform.PlatformServices;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;

/**
 * Fabric entrypoint for Oddhatch: Living Bestiary (Minecraft 26.1+).
 */
public final class OddhatchFabricMod implements ModInitializer {
    @Override
    public void onInitialize() {
        PlatformServices.install(
            FabricLoader.getInstance().getConfigDir(),
            FabricLoader.getInstance().getGameDir(),
            "Fabric",
            OddhatchFabricNetworking::sendBestiarySync
        );
        PlatformServices.installEntitySync(
            OddhatchFabricNetworking::broadcastEntityTamedSync,
            OddhatchFabricNetworking::sendEntityTamedSyncToPlayer
        );
        PlatformServices.installConfigSync(
            OddhatchFabricNetworking::broadcastConfigSync,
            OddhatchFabricNetworking::sendConfigSyncToPlayer
        );
        PlatformServices.installModNameResolver(modId ->
            FabricLoader.getInstance().getModContainer(modId)
                .map(c -> c.getMetadata().getName())
                .filter(s -> s != null && !s.isBlank())
                .orElse(modId)
        );

        OddhatchCommon.init();

        // Register DataComponent, Blocks, BlockEntityType, and Items using shared common builders
        OddhatchRegistry.EGG_DATA_COMPONENT = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            OddhatchRegistry.ID_EGG_DATA,
            OddhatchRegistry.createEggDataComponent()
        );
        OddhatchRegistry.ODD_EGG_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK,
            OddhatchRegistry.ID_ODD_EGG,
            OddhatchRegistry.createOddEggBlock()
        );
        OddhatchRegistry.INCUBATOR_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK,
            OddhatchRegistry.ID_INCUBATOR,
            OddhatchRegistry.createIncubatorBlock()
        );
        OddhatchRegistry.ADVANCED_INCUBATOR_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK,
            OddhatchRegistry.ID_ADVANCED_INCUBATOR,
            OddhatchRegistry.createAdvancedIncubatorBlock()
        );
        OddhatchRegistry.EGG_RECYCLER_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK,
            OddhatchRegistry.ID_EGG_RECYCLER,
            OddhatchRegistry.createEggRecyclerBlock()
        );
        OddhatchRegistry.KINBERRY_BUSH_BLOCK = Registry.register(
            BuiltInRegistries.BLOCK,
            OddhatchRegistry.ID_KINBERRY_BUSH,
            OddhatchRegistry.createKinberryBushBlock()
        );
        OddhatchRegistry.STRANGE_EGG_BE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            OddhatchRegistry.ID_ODD_EGG,
            com.ipoleksenko.oddhatch.compat.FabricLoaderCompat.createStrangeEggBeType(OddhatchRegistry.ODD_EGG_BLOCK)
        );
        OddhatchRegistry.INCUBATOR_BE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            OddhatchRegistry.ID_INCUBATOR,
            com.ipoleksenko.oddhatch.compat.FabricLoaderCompat.createIncubatorBeType(OddhatchRegistry.INCUBATOR_BLOCK)
        );
        OddhatchRegistry.ADVANCED_INCUBATOR_BE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            OddhatchRegistry.ID_ADVANCED_INCUBATOR,
            com.ipoleksenko.oddhatch.compat.FabricLoaderCompat.createAdvancedIncubatorBeType(OddhatchRegistry.ADVANCED_INCUBATOR_BLOCK)
        );
        OddhatchRegistry.EGG_RECYCLER_BE_TYPE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            OddhatchRegistry.ID_EGG_RECYCLER,
            com.ipoleksenko.oddhatch.compat.FabricLoaderCompat.createEggRecyclerBeType(OddhatchRegistry.EGG_RECYCLER_BLOCK)
        );
        OddhatchRegistry.INCUBATOR_MENU_TYPE = Registry.register(
            BuiltInRegistries.MENU,
            OddhatchRegistry.ID_INCUBATOR,
            new net.minecraft.world.inventory.MenuType<>(
                com.ipoleksenko.oddhatch.content.incubator.IncubatorMenu::new,
                net.minecraft.world.flag.FeatureFlags.VANILLA_SET
            )
        );
        OddhatchRegistry.ADVANCED_INCUBATOR_MENU_TYPE = Registry.register(
            BuiltInRegistries.MENU,
            OddhatchRegistry.ID_ADVANCED_INCUBATOR,
            new net.minecraft.world.inventory.MenuType<>(
                com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorMenu::new,
                net.minecraft.world.flag.FeatureFlags.VANILLA_SET
            )
        );
        OddhatchRegistry.EGG_RECYCLER_MENU_TYPE = Registry.register(
            BuiltInRegistries.MENU,
            OddhatchRegistry.ID_EGG_RECYCLER,
            new net.minecraft.world.inventory.MenuType<>(
                com.ipoleksenko.oddhatch.content.recycler.EggRecyclerMenu::new,
                net.minecraft.world.flag.FeatureFlags.VANILLA_SET
            )
        );
        OddhatchRegistry.INCUBATOR_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_INCUBATOR,
            OddhatchRegistry.createIncubatorItem(OddhatchRegistry.INCUBATOR_BLOCK)
        );
        OddhatchRegistry.ADVANCED_INCUBATOR_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_ADVANCED_INCUBATOR,
            OddhatchRegistry.createAdvancedIncubatorItem(OddhatchRegistry.ADVANCED_INCUBATOR_BLOCK)
        );
        OddhatchRegistry.EGG_RECYCLER_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_EGG_RECYCLER,
            OddhatchRegistry.createEggRecyclerItem(OddhatchRegistry.EGG_RECYCLER_BLOCK)
        );
        OddhatchRegistry.PET_CAGE_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_PET_CAGE,
            OddhatchRegistry.createPetCageItem()
        );
        OddhatchRegistry.ODD_EGG_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_ODD_EGG,
            OddhatchRegistry.createOddEggItem(OddhatchRegistry.ODD_EGG_BLOCK)
        );
        OddhatchRegistry.CREATIVE_ODD_EGG_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_CREATIVE_ODD_EGG,
            OddhatchRegistry.createCreativeOddEggItem(OddhatchRegistry.ODD_EGG_BLOCK)
        );
        OddhatchRegistry.LIVING_BESTIARY_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_LIVING_BESTIARY,
            OddhatchRegistry.createLivingBestiaryItem()
        );
        OddhatchRegistry.KINBERRY_SEEDS_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_KINBERRY_SEEDS,
            OddhatchRegistry.createKinberrySeedsItem(OddhatchRegistry.KINBERRY_BUSH_BLOCK)
        );
        OddhatchRegistry.KINBERRY_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            OddhatchRegistry.ID_KINBERRY,
            OddhatchRegistry.createKinberryItem()
        );
        Registry.register(
            BuiltInRegistries.LOOT_FUNCTION_TYPE,
            OddhatchRegistry.ID_EGG_SIPHON_BOOK,
            com.ipoleksenko.oddhatch.compat.EggSiphonBookLootFunction.MAP_CODEC
        );

        // Creative Mode Tab
        Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            OddhatchRegistry.ID_CREATIVE_TAB,
            net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder()
                .title(net.minecraft.network.chat.Component.translatable("itemGroup.oddhatch.main"))
                .icon(() -> new net.minecraft.world.item.ItemStack(OddhatchRegistry.LIVING_BESTIARY_ITEM))
                .displayItems((params, output) -> OddhatchRegistry.populateCreativeTab(output))
                .build()
        );

        // Networking & Loot table injections
        OddhatchFabricNetworking.registerPayloads();
        OddhatchFabricLoot.register();

        // Third-party API plugin entrypoints ("oddhatch")
        FabricLoader.getInstance()
            .getEntrypoints(OddhatchConstants.MOD_ID, OddhatchPlugin.class)
            .forEach(plugin -> {
                try {
                    plugin.registerRules();
                } catch (Exception e) {
                    OddhatchCommon.LOGGER.error("[Oddhatch] Plugin failed during registration", e);
                }
            });

        // Datapack reload listeners: entity_rules & incubation_conditions
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
            OddhatchRuleReloadListener.ID,
            new OddhatchRuleReloadListener()
        );
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
            com.ipoleksenko.oddhatch.data.OddhatchConditionReloadListener.ID,
            new com.ipoleksenko.oddhatch.data.OddhatchConditionReloadListener()
        );

        // World tick for rare natural egg placement
        ServerTickEvents.END_LEVEL_TICK.register(NaturalEggSpawner::onServerTick);

        // Sync Oddhatch tamed/juvenile/sitting state when any client begins tracking an entity
        EntityTrackingEvents.START_TRACKING.register((entity, player) ->
            OddhatchFabricNetworking.sendEntityTamedSyncToPlayer(player, entity)
        );

        // Sync server config/rules/conditions & Bestiary stats on player login
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            OddhatchFabricNetworking.setActiveServer(server);
            OddhatchFabricNetworking.sendConfigSyncToPlayer(handler.player);
            com.ipoleksenko.oddhatch.book.BestiarySavedData.syncToPlayer(handler.player, server.overworld(), false);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(OddhatchFabricNetworking::setActiveServer);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> OddhatchFabricNetworking.setActiveServer(null));

        // Guardian / Elder Guardian drops inside monument biomes and Egg Siphon sword drops
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity.level() instanceof ServerLevel serverLevel) {
                BossEggHooks.onEntityKilled(serverLevel, entity);
                EggSiphonDropHandler.onEntityKilled(serverLevel, entity, damageSource);
            }
        });
    }
}
