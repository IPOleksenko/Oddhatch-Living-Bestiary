package com.ipoleksenko.oddhatch.compat;

import com.ipoleksenko.oddhatch.core.egg.EggSiphonDropHandler;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;

import java.util.Set;

/**
 * Turns a loot book entry into an {@code oddhatch:egg_siphon} enchanted book at roll time (MC 26.4+).
 */
public final class EggSiphonBookLootFunction implements LootItemFunction {
    public static final EggSiphonBookLootFunction INSTANCE = new EggSiphonBookLootFunction();
    public static final MapCodec<EggSiphonBookLootFunction> MAP_CODEC = MapCodec.unit(INSTANCE);

    private EggSiphonBookLootFunction() {
    }

    @Override
    public MapCodec<? extends LootItemFunction> codec() {
        return MAP_CODEC;
    }

    @Override
    public Set<ContextKey<?>> getRequiredParams() {
        return Set.of();
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        var holder = context.getLevel().registryAccess()
            .lookup(Registries.ENCHANTMENT)
            .flatMap(reg -> reg.get(EggSiphonDropHandler.EGG_SIPHON_KEY));
        if (holder.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return EnchantmentHelper.createBook(new EnchantmentInstance(holder.get(), 1));
    }

    public static LootItemFunction.Builder builder() {
        return () -> INSTANCE;
    }
}
