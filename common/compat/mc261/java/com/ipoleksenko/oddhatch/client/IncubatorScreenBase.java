package com.ipoleksenko.oddhatch.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** MC 26.1-26.3 compat base for incubator container screens. */
public abstract class IncubatorScreenBase<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected IncubatorScreenBase(T menu, Inventory inv, Component title, int width, int height) {
        super(menu, inv, title, width, height);
    }

    protected abstract void drawPanel(GuiGraphicsExtractor g);

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0x88000000);
        drawPanel(g);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // Rendered cleanly inside drawPanel
    }
}
