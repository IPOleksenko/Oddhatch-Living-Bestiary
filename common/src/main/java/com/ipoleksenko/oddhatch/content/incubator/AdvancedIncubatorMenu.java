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
import net.minecraft.world.level.Level;

/**
 * 2-slot container menu (egg + coal fuel) for {@code oddhatch:advanced_incubator}.
 */
public class AdvancedIncubatorMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public AdvancedIncubatorMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, new SimpleContainer(2), new SimpleContainerData(6));
    }

    public AdvancedIncubatorMenu(int containerId, Inventory playerInv, Container container, ContainerData data) {
        super(OddhatchRegistry.ADVANCED_INCUBATOR_MENU_TYPE, containerId);
        checkContainerSize(container, 2);
        checkContainerDataCount(data, 6);
        this.container = container;
        this.data = data;

        // Slot 0: Egg
        this.addSlot(IncubatorSlotCompat.createSlot(
            container, 0, 56, 32, false, 1,
            stack -> stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM)
        ));

        // Slot 1: Any vanilla or modded furnace fuel (FuelValues on 26.1 / DataComponents.COOKING_FUEL on 26.4+)
        Level playerLevel = playerInv.player.level();
        this.addSlot(IncubatorSlotCompat.createSlot(
            container, 1, 104, 32, true, 64,
            stack -> AdvancedIncubatorBlockEntity.isFuel(playerLevel, stack)
        ));

        this.addStandardInventorySlots(playerInv, 8, 84);
        this.addDataSlots(data);
    }

    public int getProgressPct() { return data.get(0); }
    public double getSpeedMultiplier() { return data.get(1) / 10.0; }
    public int getRatingOrdinal() { return data.get(2); }
    public boolean hasEgg() { return data.get(3) != 0; }
    public int getCoalCount() { return data.get(4); }
    public boolean isBurning() { return data.get(5) != 0; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack empty = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return empty;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(stack, 2, 38, true)) return empty;
        } else if (stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM)) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) return empty;
        } else if (AdvancedIncubatorBlockEntity.isFuel(player.level(), stack)) {
            if (!this.moveItemStackTo(stack, 1, 2, false)) return empty;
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
