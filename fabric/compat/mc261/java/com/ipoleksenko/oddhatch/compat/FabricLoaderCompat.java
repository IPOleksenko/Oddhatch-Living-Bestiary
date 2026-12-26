package com.ipoleksenko.oddhatch.compat;

import com.ipoleksenko.oddhatch.core.egg.StrangeEggBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/** Fabric MC 26.1-26.3 loader compat helper. */
public final class FabricLoaderCompat {
    private FabricLoaderCompat() {
    }

    public static BlockEntityType<StrangeEggBlockEntity> createStrangeEggBeType(Block oddEggBlock) {
        return FabricBlockEntityTypeBuilder.create(StrangeEggBlockEntity::new, oddEggBlock).build();
    }

    public static BlockEntityType<com.ipoleksenko.oddhatch.content.incubator.IncubatorBlockEntity> createIncubatorBeType(Block incubatorBlock) {
        return FabricBlockEntityTypeBuilder.create(com.ipoleksenko.oddhatch.content.incubator.IncubatorBlockEntity::new, incubatorBlock).build();
    }

    public static BlockEntityType<com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorBlockEntity> createAdvancedIncubatorBeType(Block block) {
        return FabricBlockEntityTypeBuilder.create(com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorBlockEntity::new, block).build();
    }

    public static BlockEntityType<com.ipoleksenko.oddhatch.content.recycler.EggRecyclerBlockEntity> createEggRecyclerBeType(Block block) {
        return FabricBlockEntityTypeBuilder.create(com.ipoleksenko.oddhatch.content.recycler.EggRecyclerBlockEntity::new, block).build();
    }

    public static LootPool.Builder withSingleRoll(LootPool.Builder pool) {
        return pool.setRolls(ConstantValue.exactly(1));
    }
}
