package com.ipoleksenko.oddhatch.content.incubator;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** MC 26.4+ slot factory supplying {@link Slot.Section}. */
public final class IncubatorSlotCompat {
    private IncubatorSlotCompat() {}

    public static Slot createSlot(Container c, int index, int x, int y, boolean fuel, int maxStack, Predicate<ItemStack> filter) {
        Slot.Section section = fuel ? Slot.Section.FUEL : Slot.Section.INPUT;
        return new Slot(c, index, x, y, section) {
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
