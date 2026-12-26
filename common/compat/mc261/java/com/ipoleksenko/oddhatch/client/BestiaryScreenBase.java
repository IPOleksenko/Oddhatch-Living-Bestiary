package com.ipoleksenko.oddhatch.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** MC 26.1-26.3 compat base for {@code Screen.extractRenderState(g, mouseX, mouseY, partialTick)} and card hitboxes. */
public abstract class BestiaryScreenBase extends Screen {
    protected int lastMouseX = -1;
    protected int lastMouseY = -1;

    protected BestiaryScreenBase(Component title) {
        super(title);
    }

    protected abstract void renderBestiary(GuiGraphicsExtractor g);

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        renderBestiary(g);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    protected boolean isLeftButton(MouseButtonEvent event) {
        return event.button() == 0;
    }

    protected AbstractWidget createCardHitbox(int x, int y, int w, int h, Runnable onClick) {
        return new AbstractWidget(x, y, w, h, Component.empty()) {
            @Override
            protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
                // Transparent hitbox; LivingBestiaryScreen draws the card frame and 3D model.
            }

            @Override
            public void onClick(MouseButtonEvent event, boolean doubleClick) {
                onClick.run();
            }

            @Override
            protected void updateWidgetNarration(NarrationElementOutput output) {
            }
        };
    }
}
