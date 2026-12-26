package com.ipoleksenko.oddhatch.content.recycler;

import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import com.ipoleksenko.oddhatch.content.incubator.IncubatorSlotCompat;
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
 * 3-slot container menu for {@code oddhatch:egg_recycler}: 2 non-boss egg inputs → 1 random non-boss egg output.
 */
public class EggRecyclerMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public EggRecyclerMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, new SimpleContainer(3), new SimpleContainerData(3));
    }

    public EggRecyclerMenu(int containerId, Inventory playerInv, Container container, ContainerData data) {
        super(OddhatchRegistry.EGG_RECYCLER_MENU_TYPE, containerId);
        checkContainerSize(container, 3);
        checkContainerDataCount(data, 3);
        this.container = container;
        this.data = data;

        // Slot 0: Input Egg A
        this.addSlot(IncubatorSlotCompat.createSlot(container, 0, 32, 32, false, 1, EggRecyclerBlockEntity::isValidInputEgg));
        // Slot 1: Input Egg B
        this.addSlot(IncubatorSlotCompat.createSlot(container, 1, 60, 32, false, 1, EggRecyclerBlockEntity::isValidInputEgg));
        // Slot 2: Output Egg (take only)
        this.addSlot(IncubatorSlotCompat.createSlot(container, 2, 126, 32, false, 1, stack -> false));

        this.addStandardInventorySlots(playerInv, 8, 84);
        this.addDataSlots(data);
    }

    public int getProcessTicks() { return data.get(0); }
    public int getProcessDuration() { return Math.max(1, data.get(1)); }
    public boolean isActive() { return data.get(2) != 0; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack empty = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return empty;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 3) {
            if (!this.moveItemStackTo(stack, 3, 39, true)) return empty;
        } else if (EggRecyclerBlockEntity.isValidInputEgg(stack)) {
            if (!this.moveItemStackTo(stack, 0, 2, false)) return empty;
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
