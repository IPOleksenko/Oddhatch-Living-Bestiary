package com.ipoleksenko.oddhatch.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** MC 26.4+ compat base for {@code Screen.extractRenderState(g)} and invisible native card hitboxes. */
public abstract class BestiaryScreenBase extends Screen {
    protected int lastMouseX = -1;
    protected int lastMouseY = -1;

    protected BestiaryScreenBase(Component title) {
        super(title);
    }

    protected abstract void renderBestiary(GuiGraphicsExtractor g);

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        this.lastMouseX = g.mouseX();
        this.lastMouseY = g.mouseY();
        renderBestiary(g);
        super.extractRenderState(g);
    }

    protected boolean isLeftButton(MouseButtonEvent event) {
        return event.buttonInfo().isLeftMouse();
    }

    protected AbstractWidget createCardHitbox(int x, int y, int w, int h, Runnable onClick) {
        return new AbstractWidget(x, y, w, h, Component.empty()) {
            @Override
            protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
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
