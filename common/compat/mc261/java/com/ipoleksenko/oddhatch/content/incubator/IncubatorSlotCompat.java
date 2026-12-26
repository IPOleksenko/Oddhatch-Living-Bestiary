package com.ipoleksenko.oddhatch.content.incubator;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** MC 26.1-26.3 slot factory (4-arg {@link Slot} constructor). */
public final class IncubatorSlotCompat {
    private IncubatorSlotCompat() {}

    public static Slot createSlot(Container c, int index, int x, int y, boolean fuel, int maxStack, Predicate<ItemStack> filter) {
        return new Slot(c, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return filter.test(stack);
            }

            @Override
            public int getMaxStackSize() {
                return maxStack;
            }
        };
    }
}
