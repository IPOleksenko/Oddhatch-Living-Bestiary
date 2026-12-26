package com.ipoleksenko.oddhatch.core.egg;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

/** MC 26.1-26.3 compat base implementing abstract {@code BaseEntityBlock.codec()}. */
public abstract class StrangeEggBlockBase extends BaseEntityBlock {
    private static final MapCodec<StrangeEggBlock> CODEC = simpleCodec(StrangeEggBlock::new);

    protected StrangeEggBlockBase(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
