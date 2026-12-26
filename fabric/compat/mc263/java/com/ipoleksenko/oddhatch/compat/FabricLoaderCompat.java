package com.ipoleksenko.oddhatch.compat;

import com.ipoleksenko.oddhatch.core.egg.StrangeEggBlockEntity;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;

import java.util.Set;

/** Fabric MC 26.4+ loader compat helper. */
public final class FabricLoaderCompat {
    private FabricLoaderCompat() {
    }

    public static BlockEntityType<StrangeEggBlockEntity> createStrangeEggBeType(Block oddEggBlock) {
        return new BlockEntityType<>(StrangeEggBlockEntity::new, Set.of(oddEggBlock));
    }

    public static BlockEntityType<com.ipoleksenko.oddhatch.content.incubator.IncubatorBlockEntity> createIncubatorBeType(Block incubatorBlock) {
        return new BlockEntityType<>(com.ipoleksenko.oddhatch.content.incubator.IncubatorBlockEntity::new, Set.of(incubatorBlock));
    }

    public static BlockEntityType<com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorBlockEntity> createAdvancedIncubatorBeType(Block block) {
        return new BlockEntityType<>(com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorBlockEntity::new, Set.of(block));
    }

    public static BlockEntityType<com.ipoleksenko.oddhatch.content.recycler.EggRecyclerBlockEntity> createEggRecyclerBeType(Block block) {
        return new BlockEntityType<>(com.ipoleksenko.oddhatch.content.recycler.EggRecyclerBlockEntity::new, Set.of(block));
    }

    public static LootPool.Builder withSingleRoll(LootPool.Builder pool) {
        return pool.setRolls(Holder.direct(new ConstantValue(1)));
    }
}
