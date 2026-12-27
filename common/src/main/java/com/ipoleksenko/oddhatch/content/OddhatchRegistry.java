package com.ipoleksenko.oddhatch.content;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.book.LivingBestiaryItem;
import com.ipoleksenko.oddhatch.compat.VersionCompat;
import com.ipoleksenko.oddhatch.content.crops.KinberryBushBlock;
import com.ipoleksenko.oddhatch.content.incubator.IncubatorBlock;
import com.ipoleksenko.oddhatch.content.incubator.IncubatorBlockEntity;
import com.ipoleksenko.oddhatch.content.crops.KinberryItem;
import com.ipoleksenko.oddhatch.content.crops.KinberrySeedItem;
import com.ipoleksenko.oddhatch.core.egg.OddEggData;
import com.ipoleksenko.oddhatch.core.egg.OddEggItem;
import com.ipoleksenko.oddhatch.core.egg.StrangeEggBlock;
import com.ipoleksenko.oddhatch.core.egg.StrangeEggBlockEntity;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.Set;

/**
 * Shared registry object holder populated by Fabric or Forge registration adapters.
 * Uses Minecraft 26.x {@code setId(ResourceKey)} property builders.
 */
public final class OddhatchRegistry {
    public static final Identifier ID_ODD_EGG = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "odd_egg");
    public static final Identifier ID_CREATIVE_ODD_EGG = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "creative_odd_egg");
    public static final Identifier ID_CREATIVE_TAB = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "main");
    public static final Identifier ID_INCUBATOR = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "incubator");
    public static final Identifier ID_ADVANCED_INCUBATOR = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "advanced_incubator");
    public static final Identifier ID_EGG_RECYCLER = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "egg_recycler");
    public static final Identifier ID_PET_CAGE = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "pet_cage");
    public static final Identifier ID_LIVING_BESTIARY = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "living_bestiary");
    public static final Identifier ID_KINBERRY_SEEDS = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "kinberry_seeds");
    public static final Identifier ID_KINBERRY_BUSH = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "kinberry_bush");
    public static final Identifier ID_KINBERRY = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "kinberry");
    public static final Identifier ID_EGG_DATA = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "egg_data");
    public static final Identifier ID_EGG_SIPHON_BOOK = Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "egg_siphon_book");

    public static Block ODD_EGG_BLOCK;
    public static Block INCUBATOR_BLOCK;
    public static Block ADVANCED_INCUBATOR_BLOCK;
    public static Block EGG_RECYCLER_BLOCK;
    public static Block KINBERRY_BUSH_BLOCK;
    public static Item ODD_EGG_ITEM;
    public static Item CREATIVE_ODD_EGG_ITEM;
    public static Item INCUBATOR_ITEM;
    public static Item ADVANCED_INCUBATOR_ITEM;
    public static Item EGG_RECYCLER_ITEM;
    public static Item PET_CAGE_ITEM;
    public static Item LIVING_BESTIARY_ITEM;
    public static Item KINBERRY_SEEDS_ITEM;
    public static Item KINBERRY_ITEM;
    public static BlockEntityType<StrangeEggBlockEntity> STRANGE_EGG_BE_TYPE;
    public static BlockEntityType<IncubatorBlockEntity> INCUBATOR_BE_TYPE;
    public static BlockEntityType<com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorBlockEntity> ADVANCED_INCUBATOR_BE_TYPE;
    public static BlockEntityType<com.ipoleksenko.oddhatch.content.recycler.EggRecyclerBlockEntity> EGG_RECYCLER_BE_TYPE;
    public static net.minecraft.world.inventory.MenuType<com.ipoleksenko.oddhatch.content.incubator.IncubatorMenu> INCUBATOR_MENU_TYPE;
    public static net.minecraft.world.inventory.MenuType<com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorMenu> ADVANCED_INCUBATOR_MENU_TYPE;
    public static net.minecraft.world.inventory.MenuType<com.ipoleksenko.oddhatch.content.recycler.EggRecyclerMenu> EGG_RECYCLER_MENU_TYPE;
    public static DataComponentType<OddEggData> EGG_DATA_COMPONENT;

    private OddhatchRegistry() {
    }

    public static StrangeEggBlock createOddEggBlock() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ID_ODD_EGG);
        return new StrangeEggBlock(VersionCompat.eggBlockProps(BlockBehaviour.Properties.of()
            .setId(key)
            .mapColor(MapColor.SAND)
            .strength(1.2f, 6.0f)
            .noOcclusion()));
    }

    public static IncubatorBlock createIncubatorBlock() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ID_INCUBATOR);
        return new IncubatorBlock(BlockBehaviour.Properties.of()
            .setId(key)
            .mapColor(MapColor.COLOR_ORANGE)
            .strength(2.5f, 6.0f)
            .noOcclusion());
    }

    public static net.minecraft.world.item.BlockItem createIncubatorItem(Block block) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_INCUBATOR);
        return new net.minecraft.world.item.BlockItem(block, new Item.Properties().setId(key));
    }

    public static com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorBlock createAdvancedIncubatorBlock() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ID_ADVANCED_INCUBATOR);
        return new com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorBlock(BlockBehaviour.Properties.of()
            .setId(key)
            .mapColor(MapColor.COLOR_BLACK)
            .strength(4.0f, 12.0f)
            .noOcclusion());
    }

    public static net.minecraft.world.item.BlockItem createAdvancedIncubatorItem(Block block) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_ADVANCED_INCUBATOR);
        return new net.minecraft.world.item.BlockItem(block, new Item.Properties().setId(key));
    }

    public static com.ipoleksenko.oddhatch.content.recycler.EggRecyclerBlock createEggRecyclerBlock() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ID_EGG_RECYCLER);
        return new com.ipoleksenko.oddhatch.content.recycler.EggRecyclerBlock(BlockBehaviour.Properties.of()
            .setId(key)
            .mapColor(MapColor.COLOR_PURPLE)
            .strength(3.0f, 8.0f)
            .noOcclusion());
    }

    public static net.minecraft.world.item.BlockItem createEggRecyclerItem(Block block) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_EGG_RECYCLER);
        return new net.minecraft.world.item.BlockItem(block, new Item.Properties().setId(key));
    }

    public static com.ipoleksenko.oddhatch.content.items.PetCageItem createPetCageItem() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_PET_CAGE);
        return new com.ipoleksenko.oddhatch.content.items.PetCageItem(new Item.Properties()
            .setId(key)
            .stacksTo(1));
    }

    public static KinberryBushBlock createKinberryBushBlock() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ID_KINBERRY_BUSH);
        return new KinberryBushBlock(VersionCompat.bushBlockProps(BlockBehaviour.Properties.of()
            .setId(key)
            .mapColor(MapColor.PLANT)
            .randomTicks()
            .noCollision()));
    }

    public static OddEggItem createOddEggItem(Block block) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_ODD_EGG);
        return new OddEggItem(block, new Item.Properties()
            .setId(key)
            .stacksTo(1)
            .component(EGG_DATA_COMPONENT, OddEggData.DEFAULT));
    }

    public static com.ipoleksenko.oddhatch.core.egg.CreativeOddEggItem createCreativeOddEggItem(Block block) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_CREATIVE_ODD_EGG);
        return new com.ipoleksenko.oddhatch.core.egg.CreativeOddEggItem(block, new Item.Properties()
            .setId(key)
            .stacksTo(1)
            .component(EGG_DATA_COMPONENT, OddEggData.DEFAULT));
    }

    public static void populateCreativeTab(
        net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters params,
        net.minecraft.world.item.CreativeModeTab.Output out
    ) {
        out.accept(LIVING_BESTIARY_ITEM);
        out.accept(CREATIVE_ODD_EGG_ITEM);
        out.accept(ODD_EGG_ITEM);
        out.accept(INCUBATOR_ITEM);
        out.accept(ADVANCED_INCUBATOR_ITEM);
        out.accept(EGG_RECYCLER_ITEM);
        out.accept(PET_CAGE_ITEM);
        out.accept(KINBERRY_SEEDS_ITEM);
        out.accept(KINBERRY_ITEM);
        if (params != null && params.holders() != null) {
            params.holders()
                .lookup(Registries.ENCHANTMENT)
                .flatMap(reg -> reg.get(com.ipoleksenko.oddhatch.core.egg.EggSiphonDropHandler.EGG_SIPHON_KEY))
                .ifPresent(holder -> {
                    for (int lvl = 1; lvl <= com.ipoleksenko.oddhatch.core.egg.EggSiphonDropHandler.MAX_LEVEL; lvl++) {
                        out.accept(net.minecraft.world.item.enchantment.EnchantmentHelper.createBook(
                            new net.minecraft.world.item.enchantment.EnchantmentInstance(holder, lvl)
                        ));
                    }
                });
        }
        for (String bossId : OddhatchConstants.VANILLA_BOSSES) {
            Identifier id = Identifier.parse(bossId);
            out.accept(com.ipoleksenko.oddhatch.core.egg.OddEggItem.createStack(
                OddEggData.forBoss(
                    id,
                    com.ipoleksenko.oddhatch.api.EggOriginType.BOSS_DROP,
                    OddEggData.DEFAULT_DIM,
                    OddEggData.DEFAULT_BIOME,
                    com.ipoleksenko.oddhatch.api.OddhatchApi.resolveEggTexture(id),
                    com.ipoleksenko.oddhatch.api.OddhatchApi.resolveHatchTicks(id)
                )
            ));
        }
    }

    public static LivingBestiaryItem createLivingBestiaryItem() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_LIVING_BESTIARY);
        return new LivingBestiaryItem(new Item.Properties()
            .setId(key)
            .stacksTo(1));
    }

    public static KinberrySeedItem createKinberrySeedsItem(Block bush) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_KINBERRY_SEEDS);
        return new KinberrySeedItem(bush, new Item.Properties().setId(key));
    }

    public static KinberryItem createKinberryItem() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ID_KINBERRY);
        FoodProperties food = new FoodProperties.Builder()
            .nutrition(2)
            .saturationModifier(0.25f)
            .alwaysEdible()
            .build();
        return new KinberryItem(new Item.Properties().setId(key).food(food));
    }

    public static DataComponentType<OddEggData> createEggDataComponent() {
        return DataComponentType.<OddEggData>builder()
            .persistent(OddEggData.CODEC)
            .networkSynchronized(OddEggData.STREAM_CODEC)
            .build();
    }
}
