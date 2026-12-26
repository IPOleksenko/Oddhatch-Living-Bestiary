package com.ipoleksenko.oddhatch.core.egg;

import net.minecraft.world.level.block.BaseEntityBlock;

/** MC 26.4+ compat base (BaseEntityBlock no longer requires {@code codec()}). */
public abstract class StrangeEggBlockBase extends BaseEntityBlock {
    protected StrangeEggBlockBase(Properties properties) {
        super(properties);
    }
}
