package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** MC 26.4+ compat subclass providing {@code getUpdateTag(HolderGetter.Provider)}. */
public class StrangeEggBlockEntityCompat extends BlockEntity {
    public StrangeEggBlockEntityCompat(BlockPos pos, BlockState state) {
        super(OddhatchRegistry.STRANGE_EGG_BE_TYPE, pos, state);
    }

    protected void fillUpdateTag(CompoundTag tag) {}

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        fillUpdateTag(tag);
        return tag;
    }
}
