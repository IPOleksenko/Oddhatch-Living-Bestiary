package com.ipoleksenko.oddhatch.content.recycler;

import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** MC 26.1-26.3 compat base for {@link EggRecyclerBlockEntity}. */
public abstract class EggRecyclerBlockEntityCompat extends BlockEntity {
    protected EggRecyclerBlockEntityCompat(BlockPos pos, BlockState state) {
        super(OddhatchRegistry.EGG_RECYCLER_BE_TYPE, pos, state);
    }

    protected abstract void fillUpdateTag(CompoundTag tag);

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        fillUpdateTag(tag);
        return tag;
    }
}
