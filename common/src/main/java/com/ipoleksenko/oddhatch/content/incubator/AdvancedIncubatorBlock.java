package com.ipoleksenko.oddhatch.content.incubator;

import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import com.ipoleksenko.oddhatch.core.egg.OddEggData;
import com.ipoleksenko.oddhatch.core.egg.OddEggItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Expensive coal-accelerated Incubator block ({@code oddhatch:advanced_incubator}).
 */
public class AdvancedIncubatorBlock extends AdvancedIncubatorBlockBase {
    public AdvancedIncubatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdvancedIncubatorBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AdvancedIncubatorBlockEntity adv)) {
            return InteractionResult.PASS;
        }
        boolean isEgg = stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM);
        if (isEgg && !adv.hasEgg()) {
            if (!level.isClientSide()) {
                OddEggData data = OddEggItem.getEggData(stack);
                adv.insertEgg(data, player.getUUID(), stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM));
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide()) {
            player.openMenu(adv);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AdvancedIncubatorBlockEntity adv)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown() && adv.hasEgg()) {
                ItemStack extracted = adv.createEggItemStack();
                adv.extractEgg();
                if (!extracted.isEmpty()) {
                    Block.popResource(level, pos.above(), extracted);
                }
            } else {
                player.openMenu(adv);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OddhatchRegistry.ADVANCED_INCUBATOR_BE_TYPE, AdvancedIncubatorBlockEntity::serverTick);
    }
}
