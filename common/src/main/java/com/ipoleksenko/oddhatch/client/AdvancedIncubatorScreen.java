package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Two-slot (egg and fuel) GUI for {@code oddhatch:advanced_incubator}.
 */
public class AdvancedIncubatorScreen extends IncubatorScreenBase<AdvancedIncubatorMenu> {
    public AdvancedIncubatorScreen(AdvancedIncubatorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void drawPanel(GuiGraphicsExtractor g) {
        int x = this.leftPos;
        int y = this.topPos;

        // Netherite/obsidian outer border & brass-trimmed dark furnace panel
        g.fill(x - 2, y - 2, x + this.imageWidth + 2, y + this.imageHeight + 2, 0xFFC79B38);
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF332D36);
        g.fill(x + 2, y + 2, x + this.imageWidth - 2, y + 76, 0xFF231F26);

        g.text(this.font, this.title, x + 8, y + 7, 0xFFF5D77F, false);

        // Slot labels
        String eggLbl = Component.translatable("gui.oddhatch.incubator_egg_slot").getString();
        String coalLbl = Component.translatable("gui.oddhatch.incubator_coal_slot").getString();
        g.text(this.font, eggLbl, x + 64 - this.font.width(eggLbl) / 2, y + 20, 0xFFD9CFC0, false);
        g.text(this.font, coalLbl, x + 112 - this.font.width(coalLbl) / 2, y + 20, 0xFFFFB266, false);

        // Slot 0: Egg + Slot 1: Coal
        IncubatorScreen.drawSlotFrame(g, x + 55, y + 31, 0xFFC79B38, 0xFF473E4A);
        IncubatorScreen.drawSlotFrame(g, x + 103, y + 31, 0xFFD96E2B, 0xFF473E4A);

        // Glowing ember indicator connecting coal -> egg
        int fx = x + 82;
        int fy = y + 34;
        boolean burning = menu.isBurning();
        g.fill(fx, fy, fx + 12, fy + 12, burning ? 0xFFE86A17 : 0xFF473E4A);
        g.fill(fx + 2, fy + 2, fx + 10, fy + 10, burning ? 0xFFFFCC33 : 0xFF2F2931);

        // Progress bar
        int barX = x + 28;
        int barY = y + 56;
        int barW = 120;
        int pct = Math.max(0, Math.min(100, menu.getProgressPct()));
        g.fill(barX, barY, barX + barW, barY + 7, 0xFF151218);
        int fillW = Math.round((barW - 2) * (pct / 100.0f));
        int rating = menu.getRatingOrdinal();
        int barColor = burning ? 0xFFFF8C2B : (rating == 0 ? 0xFF55B848 : (rating == 2 ? 0xFFC9493B : 0xFFE0B43E));
        if (fillW > 0) {
            g.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 6, barColor);
        }

        if (menu.hasEgg()) {
            String rKey = rating == 0 ? "oddhatch.rating.optimal" : (rating == 2 ? "oddhatch.rating.poor" : "oddhatch.rating.good");
            String status = pct + "%  " + Component.translatable(rKey).getString();
            g.text(this.font, status, x + 88 - this.font.width(status) / 2, y + 66, 0xFFE8DCC8, false);
        }

        // Player inventory grid
        g.text(this.font, this.playerInventoryTitle, x + 8, y + 73, 0xFFD9CFC0, false);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                IncubatorScreen.drawSlotFrame(g, x + 7 + col * 18, y + 83 + row * 18, 0xFF5A515E, 0xFF3E3741);
            }
        }
        for (int col = 0; col < 9; col++) {
            IncubatorScreen.drawSlotFrame(g, x + 7 + col * 18, y + 141, 0xFF5A515E, 0xFF3E3741);
        }
    }
}
