package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Consumer;

/**
 * Single item form of {@code oddhatch:odd_egg}.
 * Keeps the hatched mob hidden (only the texture hints at bosses or custom API eggs)
 * and picks its item sprite via {@link DataComponents#CUSTOM_MODEL_DATA}.
 */
public class OddEggItem extends BlockItem {
    public OddEggItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static ItemStack createStack(OddEggData data) {
        OddEggData effective = data == null ? OddEggData.DEFAULT : data;
        ItemStack stack = new ItemStack(OddhatchRegistry.ODD_EGG_ITEM);
        stack.set(OddhatchRegistry.EGG_DATA_COMPONENT, effective);
        applyModelVariant(stack, effective.textureKey());
        return stack;
    }

    public static void applyModelVariant(ItemStack stack, String textureKey) {
        String variant = EggTextureResolver.toItemModelVariant(textureKey);
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(variant), List.of()));
    }

    public static OddEggData getEggData(ItemStack stack) {
        OddEggData data = stack.get(OddhatchRegistry.EGG_DATA_COMPONENT);
        return data == null ? OddEggData.DEFAULT : data;
    }

    @Override
    public void onCraftedBy(ItemStack stack, Player player) {
        super.onCraftedBy(stack, player);
        Level level = player.level();
        if (level.isClientSide()) {
            return;
        }
        OddEggData data = stack.get(OddhatchRegistry.EGG_DATA_COMPONENT);
        if (data != null && data.originType() == EggOriginType.CRAFTED && data.hatchProgress() == 0) {
            int liveTicks = OddhatchApi.resolveHatchTicks(data.resolvedEntity());
            String liveTex = OddhatchApi.resolveEggTexture(data.resolvedEntity());
            stack.set(OddhatchRegistry.EGG_DATA_COMPONENT, data.withResolvedEntity(data.resolvedEntity(), liveTex, liveTicks));
            applyModelVariant(stack, liveTex);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        OddEggData data = getEggData(stack);
        int pct = Math.round(data.progressFraction() * 100.0f);
        if (pct > 0) {
            tooltip.accept(Component.translatable("tooltip.oddhatch.progress", pct).withStyle(ChatFormatting.GRAY));
        }
    }
}
