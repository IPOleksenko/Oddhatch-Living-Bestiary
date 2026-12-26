package com.ipoleksenko.oddhatch.content.incubator;

import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 1-egg-slot container menu for the standard {@code oddhatch:incubator}.
 */
public class IncubatorMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public IncubatorMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, new SimpleContainer(1), new SimpleContainerData(4));
    }

    public IncubatorMenu(int containerId, Inventory playerInv, Container container, ContainerData data) {
        super(OddhatchRegistry.INCUBATOR_MENU_TYPE, containerId);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, 4);
        this.container = container;
        this.data = data;

        this.addSlot(IncubatorSlotCompat.createSlot(
            container, 0, 80, 32, false, 1,
            stack -> stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM)
        ));

        this.addStandardInventorySlots(playerInv, 8, 84);
        this.addDataSlots(data);
    }

    public int getProgressPct() { return data.get(0); }
    public double getSpeedMultiplier() { return data.get(1) / 10.0; }
    public int getRatingOrdinal() { return data.get(2); }
    public boolean hasEgg() { return data.get(3) != 0; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack empty = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return empty;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, 37, true)) return empty;
        } else if (stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM)) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) return empty;
        } else {
            return empty;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
