package com.ipoleksenko.oddhatch.content.recycler;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

/** MC 26.1-26.3 compat base for {@link EggRecyclerBlock}. */
public abstract class EggRecyclerBlockBase extends BaseEntityBlock {
    public static final MapCodec<EggRecyclerBlock> CODEC = simpleCodec(EggRecyclerBlock::new);

    protected EggRecyclerBlockBase(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
