package com.ipoleksenko.oddhatch.content.crops;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;

/** MC 26.1-26.3 compat base for {@code BonemealableBlock} (3/4-arg signatures without BonemealSource). */
public abstract class KinberryBushBlockBase extends BushBlock implements BonemealableBlock {
    protected KinberryBushBlockBase(Properties properties) {
        super(properties);
    }

    protected abstract boolean canBonemeal(BlockState state);
    protected abstract boolean rollBonemeal(RandomSource random);
    protected abstract void applyBonemeal(ServerLevel level, BlockPos pos, BlockState state);

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return canBonemeal(state);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return rollBonemeal(random);
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        applyBonemeal(level, pos, state);
    }
}
