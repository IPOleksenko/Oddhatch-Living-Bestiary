package com.ipoleksenko.oddhatch.content.incubator;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

/** MC 26.1-26.3 compat base for {@link AdvancedIncubatorBlock}. */
public abstract class AdvancedIncubatorBlockBase extends BaseEntityBlock {
    public static final MapCodec<AdvancedIncubatorBlock> CODEC = simpleCodec(AdvancedIncubatorBlock::new);

    protected AdvancedIncubatorBlockBase(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
