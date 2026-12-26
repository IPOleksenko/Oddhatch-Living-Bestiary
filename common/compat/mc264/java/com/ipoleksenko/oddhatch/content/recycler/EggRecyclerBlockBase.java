package com.ipoleksenko.oddhatch.content.recycler;

import net.minecraft.world.level.block.BaseEntityBlock;

/** MC 26.4+ compat base for {@link EggRecyclerBlock}. */
public abstract class EggRecyclerBlockBase extends BaseEntityBlock {
    protected EggRecyclerBlockBase(Properties properties) {
        super(properties);
    }
}
