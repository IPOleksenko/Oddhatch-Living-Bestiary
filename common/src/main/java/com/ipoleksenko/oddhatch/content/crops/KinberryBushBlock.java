package com.ipoleksenko.oddhatch.content.crops;

import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Reusable rare berry bush ({@code oddhatch:kinberry_bush}).
 * Harvesting drops 1 to 2 {@code oddhatch:kinberry} (plus rare bonus seeds) and resets the bush
 * back to {@code age = 1} instead of removing it.
 */
public class KinberryBushBlock extends KinberryBushBlockBase {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape SMALL_SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 8.0, 13.0);
    private static final VoxelShape LARGE_SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 15.0, 15.0);

    public KinberryBushBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AGE) <= 1 ? SMALL_SHAPE : LARGE_SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.MOSS_REPLACEABLE);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < KinberryGrowthPolicy.MAX_AGE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < KinberryGrowthPolicy.MAX_AGE && level.getRawBrightness(pos.above(), 0) >= 9) {
            int nextAge = KinberryGrowthPolicy.nextGrowthAge(age, random.nextDouble(), OddhatchApi.getConfig().kinberryGrowthChance);
            if (nextAge != age) {
                level.setBlock(pos, state.setValue(AGE, nextAge), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int age = state.getValue(AGE);
        if (!KinberryGrowthPolicy.isMature(age)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            var outcome = KinberryGrowthPolicy.harvest(
                age,
                level.getRandom().nextDouble(),
                OddhatchApi.getConfig().kinberryBonusSeedChance,
                level.getRandom().nextInt(2)
            );
            if (outcome.berryCount() > 0) {
                popResource(level, pos, new ItemStack(OddhatchRegistry.KINBERRY_ITEM, outcome.berryCount()));
            }
            if (outcome.bonusSeedDropped()) {
                popResource(level, pos, new ItemStack(OddhatchRegistry.KINBERRY_SEEDS_ITEM, 1));
            }
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0f, 0.9f + level.getRandom().nextFloat() * 0.3f);
            // Reset to immature stage so the bush keeps regrowing.
            level.setBlock(pos, state.setValue(AGE, outcome.newAge()), Block.UPDATE_CLIENTS);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected boolean canBonemeal(BlockState state) {
        return state.getValue(AGE) < KinberryGrowthPolicy.MAX_AGE;
    }

    @Override
    protected boolean rollBonemeal(RandomSource random) {
        return random.nextFloat() < 0.45f;
    }

    @Override
    protected void applyBonemeal(ServerLevel level, BlockPos pos, BlockState state) {
        int next = Math.min(KinberryGrowthPolicy.MAX_AGE, state.getValue(AGE) + 1);
        level.setBlock(pos, state.setValue(AGE, next), Block.UPDATE_CLIENTS);
    }
}
