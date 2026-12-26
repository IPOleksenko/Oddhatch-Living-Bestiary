package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.compat.VersionCompat;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/**
 * Creative-only configurable Odd Egg ({@code oddhatch:creative_odd_egg}).
 */
public class CreativeOddEggItem extends OddEggItem {
    public CreativeOddEggItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.getAbilities().instabuild) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.oddhatch.creative_only").withStyle(ChatFormatting.RED));
            }
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            VersionCompat.openCreativeEggScreen(getEggData(stack));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()) {
            return use(context.getLevel(), player, context.getHand());
        }
        return super.useOn(context);
    }

    @Override
    public Component getName(ItemStack stack) {
        OddEggData data = stack.get(OddhatchRegistry.EGG_DATA_COMPONENT);
        if (data != null) {
            String mobName = BuiltInRegistries.ENTITY_TYPE.getOptional(data.resolvedEntity())
                .map(t -> t.getDescription().getString())
                .orElse(OddhatchConstants.pathOf(data.resolvedEntity().toString()));
            return Component.literal(super.getName(stack).getString() + " (" + mobName + ")");
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        OddEggData data = getEggData(stack);
        if (data.variantHint().isPresent()) {
            tooltip.accept(Component.literal(data.variantHint().get()).withStyle(ChatFormatting.GRAY));
        }
    }

    public static ItemStack createCreativeStack(OddEggData data) {
        OddEggData effective = data == null ? OddEggData.DEFAULT : data;
        ItemStack stack = new ItemStack(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM);
        stack.set(OddhatchRegistry.EGG_DATA_COMPONENT, effective);
        applyModelVariant(stack, effective.textureKey());
        return stack;
    }
}
