package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.core.egg.EggSiphonDropHandler;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Only allows combining two items that both carry {@code oddhatch:egg_siphon} when
 * their levels match (so 1 + 1 -> 2 and 2 + 2 -> 3 work, while 1 + 2 is blocked).
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow @Final private DataSlot cost;
    @Shadow private int repairItemCountCost;

    protected AnvilMenuMixin(MenuType<?> type, int containerId, Inventory playerInventory,
                             ContainerLevelAccess access, ItemCombinerMenuSlotDefinition slotDefinition) {
        super(type, containerId, playerInventory, access, slotDefinition);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void oddhatch$requireMatchingEggSiphonLevels(CallbackInfo ci) {
        int leftLevel = EggSiphonDropHandler.getEggSiphonLevel(this.inputSlots.getItem(0));
        int rightLevel = EggSiphonDropHandler.getEggSiphonLevel(this.inputSlots.getItem(1));
        if (leftLevel > 0 && rightLevel > 0 && leftLevel != rightLevel) {
            this.resultSlots.setItem(0, ItemStack.EMPTY);
            this.cost.set(0);
            this.repairItemCountCost = 0;
            this.broadcastChanges();
        }
    }
}
