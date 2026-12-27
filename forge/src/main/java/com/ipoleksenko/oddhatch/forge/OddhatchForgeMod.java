package com.ipoleksenko.oddhatch.forge;

import com.ipoleksenko.oddhatch.OddhatchCommon;
import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import com.ipoleksenko.oddhatch.core.egg.BossEggHooks;
import com.ipoleksenko.oddhatch.core.egg.EggSiphonDropHandler;
import com.ipoleksenko.oddhatch.core.egg.NaturalEggSpawner;
import com.ipoleksenko.oddhatch.core.egg.OddEggData;
import com.ipoleksenko.oddhatch.core.egg.StrangeEggBlockEntity;
import com.ipoleksenko.oddhatch.data.OddhatchRuleReloadListener;
import com.ipoleksenko.oddhatch.forge.client.OddhatchForgeClient;
import com.ipoleksenko.oddhatch.platform.PlatformServices;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.DeferredRegister;

/**
 * Forge 62-68+ (EventBus 7 / Minecraft 26.1+) entrypoint for Oddhatch: Living Bestiary.
 */
@Mod(OddhatchConstants.MOD_ID)
public final class OddhatchForgeMod {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
        DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, OddhatchConstants.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(Registries.BLOCK, OddhatchConstants.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OddhatchConstants.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(Registries.ITEM, OddhatchConstants.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, OddhatchConstants.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.item.CreativeModeTab> CREATIVE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OddhatchConstants.MOD_ID);
    private static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.storage.loot.functions.LootItemFunction>> LOOT_FUNCTIONS =
        DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, OddhatchConstants.MOD_ID);

    static {
        COMPONENTS.register("egg_data", () -> {
            OddhatchRegistry.EGG_DATA_COMPONENT = OddhatchRegistry.createEggDataComponent();
            return OddhatchRegistry.EGG_DATA_COMPONENT;
        });
        BLOCKS.register("odd_egg", () -> {
            OddhatchRegistry.ODD_EGG_BLOCK = OddhatchRegistry.createOddEggBlock();
            return OddhatchRegistry.ODD_EGG_BLOCK;
        });
        BLOCKS.register("incubator", () -> {
            OddhatchRegistry.INCUBATOR_BLOCK = OddhatchRegistry.createIncubatorBlock();
            return OddhatchRegistry.INCUBATOR_BLOCK;
        });
        BLOCKS.register("advanced_incubator", () -> {
            OddhatchRegistry.ADVANCED_INCUBATOR_BLOCK = OddhatchRegistry.createAdvancedIncubatorBlock();
            return OddhatchRegistry.ADVANCED_INCUBATOR_BLOCK;
        });
        BLOCKS.register("egg_recycler", () -> {
            OddhatchRegistry.EGG_RECYCLER_BLOCK = OddhatchRegistry.createEggRecyclerBlock();
            return OddhatchRegistry.EGG_RECYCLER_BLOCK;
        });
        BLOCKS.register("kinberry_bush", () -> {
            OddhatchRegistry.KINBERRY_BUSH_BLOCK = OddhatchRegistry.createKinberryBushBlock();
            return OddhatchRegistry.KINBERRY_BUSH_BLOCK;
        });
        BLOCK_ENTITIES.register("odd_egg", () -> {
            BlockEntityType<StrangeEggBlockEntity> type = com.ipoleksenko.oddhatch.compat.ForgeLoaderCompat.createStrangeEggBeType(OddhatchRegistry.ODD_EGG_BLOCK);
            OddhatchRegistry.STRANGE_EGG_BE_TYPE = type;
            return type;
        });
        BLOCK_ENTITIES.register("incubator", () -> {
            var type = com.ipoleksenko.oddhatch.compat.ForgeLoaderCompat.createIncubatorBeType(OddhatchRegistry.INCUBATOR_BLOCK);
            OddhatchRegistry.INCUBATOR_BE_TYPE = type;
            return type;
        });
        BLOCK_ENTITIES.register("advanced_incubator", () -> {
            var type = com.ipoleksenko.oddhatch.compat.ForgeLoaderCompat.createAdvancedIncubatorBeType(OddhatchRegistry.ADVANCED_INCUBATOR_BLOCK);
            OddhatchRegistry.ADVANCED_INCUBATOR_BE_TYPE = type;
            return type;
        });
        BLOCK_ENTITIES.register("egg_recycler", () -> {
            var type = com.ipoleksenko.oddhatch.compat.ForgeLoaderCompat.createEggRecyclerBeType(OddhatchRegistry.EGG_RECYCLER_BLOCK);
            OddhatchRegistry.EGG_RECYCLER_BE_TYPE = type;
            return type;
        });
        MENUS.register("incubator", () -> {
            OddhatchRegistry.INCUBATOR_MENU_TYPE = new net.minecraft.world.inventory.MenuType<>(
                com.ipoleksenko.oddhatch.content.incubator.IncubatorMenu::new,
                net.minecraft.world.flag.FeatureFlags.VANILLA_SET
            );
            return OddhatchRegistry.INCUBATOR_MENU_TYPE;
        });
        MENUS.register("advanced_incubator", () -> {
            OddhatchRegistry.ADVANCED_INCUBATOR_MENU_TYPE = new net.minecraft.world.inventory.MenuType<>(
                com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorMenu::new,
                net.minecraft.world.flag.FeatureFlags.VANILLA_SET
            );
            return OddhatchRegistry.ADVANCED_INCUBATOR_MENU_TYPE;
        });
        MENUS.register("egg_recycler", () -> {
            OddhatchRegistry.EGG_RECYCLER_MENU_TYPE = new net.minecraft.world.inventory.MenuType<>(
                com.ipoleksenko.oddhatch.content.recycler.EggRecyclerMenu::new,
                net.minecraft.world.flag.FeatureFlags.VANILLA_SET
            );
            return OddhatchRegistry.EGG_RECYCLER_MENU_TYPE;
        });
        ITEMS.register("incubator", () -> {
            OddhatchRegistry.INCUBATOR_ITEM = OddhatchRegistry.createIncubatorItem(OddhatchRegistry.INCUBATOR_BLOCK);
            return OddhatchRegistry.INCUBATOR_ITEM;
        });
        ITEMS.register("advanced_incubator", () -> {
            OddhatchRegistry.ADVANCED_INCUBATOR_ITEM = OddhatchRegistry.createAdvancedIncubatorItem(OddhatchRegistry.ADVANCED_INCUBATOR_BLOCK);
            return OddhatchRegistry.ADVANCED_INCUBATOR_ITEM;
        });
        ITEMS.register("egg_recycler", () -> {
            OddhatchRegistry.EGG_RECYCLER_ITEM = OddhatchRegistry.createEggRecyclerItem(OddhatchRegistry.EGG_RECYCLER_BLOCK);
            return OddhatchRegistry.EGG_RECYCLER_ITEM;
        });
        ITEMS.register("pet_cage", () -> {
            OddhatchRegistry.PET_CAGE_ITEM = OddhatchRegistry.createPetCageItem();
            return OddhatchRegistry.PET_CAGE_ITEM;
        });
        ITEMS.register("odd_egg", () -> {
            OddhatchRegistry.ODD_EGG_ITEM = OddhatchRegistry.createOddEggItem(OddhatchRegistry.ODD_EGG_BLOCK);
            return OddhatchRegistry.ODD_EGG_ITEM;
        });
        ITEMS.register("creative_odd_egg", () -> {
            OddhatchRegistry.CREATIVE_ODD_EGG_ITEM = OddhatchRegistry.createCreativeOddEggItem(OddhatchRegistry.ODD_EGG_BLOCK);
            return OddhatchRegistry.CREATIVE_ODD_EGG_ITEM;
        });
        CREATIVE_TABS.register("main", () ->
            net.minecraft.world.item.CreativeModeTab.builder(net.minecraft.world.item.CreativeModeTab.Row.TOP, 0)
                .title(net.minecraft.network.chat.Component.translatable("itemGroup.oddhatch.main"))
                .icon(() -> new net.minecraft.world.item.ItemStack(OddhatchRegistry.LIVING_BESTIARY_ITEM))
                .displayItems((params, output) -> OddhatchRegistry.populateCreativeTab(output))
                .build()
        );
        ITEMS.register("living_bestiary", () -> {
            OddhatchRegistry.LIVING_BESTIARY_ITEM = OddhatchRegistry.createLivingBestiaryItem();
            return OddhatchRegistry.LIVING_BESTIARY_ITEM;
        });
        ITEMS.register("kinberry_seeds", () -> {
            OddhatchRegistry.KINBERRY_SEEDS_ITEM = OddhatchRegistry.createKinberrySeedsItem(OddhatchRegistry.KINBERRY_BUSH_BLOCK);
            return OddhatchRegistry.KINBERRY_SEEDS_ITEM;
        });
        ITEMS.register("kinberry", () -> {
            OddhatchRegistry.KINBERRY_ITEM = OddhatchRegistry.createKinberryItem();
            return OddhatchRegistry.KINBERRY_ITEM;
        });
        LOOT_FUNCTIONS.register("egg_siphon_book", () ->
            com.ipoleksenko.oddhatch.compat.EggSiphonBookLootFunction.MAP_CODEC
        );
    }

    public OddhatchForgeMod(FMLJavaModLoadingContext context) {
        BusGroup modBus = context.getModBusGroup();
        PlatformServices.install(
            FMLPaths.CONFIGDIR.get(),
            FMLPaths.GAMEDIR.get(),
            "Forge",
            OddhatchForgeNetworking::sendBestiarySync
        );
        PlatformServices.installEntitySync(
            OddhatchForgeNetworking::broadcastEntityTamedSync,
            OddhatchForgeNetworking::sendEntityTamedSyncToPlayer
        );
        PlatformServices.installConfigSync(
            OddhatchForgeNetworking::broadcastConfigSync,
            OddhatchForgeNetworking::sendConfigSyncToPlayer
        );
        PlatformServices.installModNameResolver(modId ->
            net.minecraftforge.fml.ModList.getModContainerById(modId)
                .map(c -> c.getModInfo().getDisplayName())
                .filter(s -> s != null && !s.isBlank())
                .orElse(modId)
        );

        OddhatchCommon.init();

        COMPONENTS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        CREATIVE_TABS.register(modBus);
        LOOT_FUNCTIONS.register(modBus);

        OddhatchForgeNetworking.register();
        OddhatchForgeLoot.register();

        // Load third-party API plugins via ServiceLoader (mirrors Fabric "oddhatch" entrypoints)
        try {
            java.util.ServiceLoader.load(com.ipoleksenko.oddhatch.api.OddhatchPlugin.class).forEach(plugin -> {
                try {
                    plugin.registerRules();
                } catch (Exception e) {
                    OddhatchCommon.LOGGER.error("[Oddhatch] Forge plugin failed during registration", e);
                }
            });
        } catch (Throwable t) {
            OddhatchCommon.LOGGER.warn("[Oddhatch] Could not scan OddhatchPlugin services: {}", t.toString());
        }

        if (FMLEnvironment.dist == Dist.CLIENT) {
            OddhatchForgeClient.register(modBus);
        }

        AddReloadListenerEvent.BUS.addListener(e -> {
            e.addListener(new OddhatchRuleReloadListener());
            e.addListener(new com.ipoleksenko.oddhatch.data.OddhatchConditionReloadListener());
        });
        TickEvent.LevelTickEvent.Post.BUS.addListener(e -> {
            if (e.level() instanceof ServerLevel serverLevel) {
                NaturalEggSpawner.onServerTick(serverLevel);
            }
        });
        LivingDeathEvent.BUS.addListener(e -> {
            if (e.getEntity().level() instanceof ServerLevel serverLevel) {
                BossEggHooks.onEntityKilled(serverLevel, e.getEntity());
                EggSiphonDropHandler.onEntityKilled(serverLevel, e.getEntity(), e.getSource());
            }
        });
        net.minecraftforge.event.entity.player.PlayerEvent.StartTracking.BUS.addListener(e -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp) {
                OddhatchForgeNetworking.sendEntityTamedSyncToPlayer(sp, e.getTarget());
            }
        });
        net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent.BUS.addListener(e -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer sp && sp.level() instanceof ServerLevel sl) {
                OddhatchForgeNetworking.sendConfigSyncToPlayer(sp);
                com.ipoleksenko.oddhatch.book.BestiarySavedData.syncToPlayer(sp, sl, false);
            }
        });
    }
}
