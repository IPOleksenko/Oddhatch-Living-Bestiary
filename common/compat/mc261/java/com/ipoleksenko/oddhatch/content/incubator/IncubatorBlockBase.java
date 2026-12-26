package com.ipoleksenko.oddhatch.content.incubator;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;

public abstract class IncubatorBlockBase extends BaseEntityBlock {
    private static final MapCodec<IncubatorBlock> CODEC = simpleCodec(IncubatorBlock::new);
    protected IncubatorBlockBase(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
}
