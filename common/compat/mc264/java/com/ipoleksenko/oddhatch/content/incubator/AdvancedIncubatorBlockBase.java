package com.ipoleksenko.oddhatch.content.incubator;

import net.minecraft.world.level.block.BaseEntityBlock;

/** MC 26.4+ compat base for {@link AdvancedIncubatorBlock}. */
public abstract class AdvancedIncubatorBlockBase extends BaseEntityBlock {
    protected AdvancedIncubatorBlockBase(Properties properties) {
        super(properties);
    }
}
