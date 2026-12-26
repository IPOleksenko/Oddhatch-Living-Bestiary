package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Shared block for every Odd Egg. Entity id, origin biome, incubation timer,
 * and texture key live on {@link StrangeEggBlockEntity} and round-trip through
 * {@code oddhatch:egg_data} on {@link OddEggItem}.
 */
public class StrangeEggBlock extends StrangeEggBlockBase {
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 10.0, 12.0);

    public StrangeEggBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StrangeEggBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        // Drawn by StrangeEggBlockEntityRenderer; block model is only for inventory/fallback.
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof StrangeEggBlockEntity eggBe) {
            OddEggData data = stack.get(OddhatchRegistry.EGG_DATA_COMPONENT);
            if (data != null) {
                eggBe.setEggData(data);
            }
            eggBe.setCreativeEgg(stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM));
            if (placer instanceof Player player) {
                eggBe.setOwnerUuid(player.getUUID());
            }
            eggBe.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof StrangeEggBlockEntity eggBe) {
            if (!level.isClientSide()) {
                if (eggBe.getOwnerUuid() == null) {
                    eggBe.setOwnerUuid(player.getUUID());
                    eggBe.setChanged();
                }
                OddEggData data = eggBe.getEggData();
                int pct = Math.round(data.progressFraction() * 100.0f);
                Component rating = Component.translatable("oddhatch.rating." + eggBe.getConditionRating().getSerialized());
                player.sendOverlayMessage(Component.translatable("message.oddhatch.egg_progress", pct, rating));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof StrangeEggBlockEntity eggBe) {
            ItemStack drop = eggBe.isCreativeEgg()
                ? CreativeOddEggItem.createCreativeStack(eggBe.getEggData())
                : OddEggItem.createStack(eggBe.getEggData());
            return List.of(drop);
        }
        return List.of(OddEggItem.createStack(OddEggData.DEFAULT));
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, OddhatchRegistry.STRANGE_EGG_BE_TYPE, StrangeEggBlockEntity::serverTick);
    }

    public static ItemStack toStackWithComponents(StrangeEggBlockEntity be) {
        ItemStack stack = OddEggItem.createStack(be.getEggData());
        return stack;
    }

    public static void applyComponentToBlockEntity(StrangeEggBlockEntity be, DataComponentMap components) {
        if (components != null && components.has(OddhatchRegistry.EGG_DATA_COMPONENT)) {
            OddEggData data = components.get(OddhatchRegistry.EGG_DATA_COMPONENT);
            if (data != null) {
                be.setEggData(data);
            }
        }
    }
}
