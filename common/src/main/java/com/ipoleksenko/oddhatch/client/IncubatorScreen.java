package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.content.incubator.IncubatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Single-slot GUI for {@code oddhatch:incubator}.
 */
public class IncubatorScreen extends IncubatorScreenBase<IncubatorMenu> {
    public IncubatorScreen(IncubatorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void drawPanel(GuiGraphicsExtractor g) {
        int x = this.leftPos;
        int y = this.topPos;

        // Outer copper rim & warm panel body
        g.fill(x - 2, y - 2, x + this.imageWidth + 2, y + this.imageHeight + 2, 0xFF7B4D2B);
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFFD9C7A3);
        g.fill(x + 2, y + 2, x + this.imageWidth - 2, y + 76, 0xFFEEE0C4);

        g.text(this.font, this.title, x + 8, y + 7, 0xFF3E2817, false);

        // Recessed Egg Slot frame
        drawSlotFrame(g, x + 79, y + 31, 0xFF8C7553, 0xFFC5B18C);
        if (!menu.hasEgg()) {
            String hint = Component.translatable("gui.oddhatch.incubator_egg_slot").getString();
            g.text(this.font, hint, x + 88 - this.font.width(hint) / 2, y + 19, 0xFF7A614B, false);
        }

        // Progress bar (color reflects habitat: green Optimal, gold Good, red Poor)
        int barX = x + 36;
        int barY = y + 54;
        int barW = 104;
        int pct = Math.max(0, Math.min(100, menu.getProgressPct()));
        g.fill(barX, barY, barX + barW, barY + 8, 0xFF4A3A28);
        int fillW = Math.round((barW - 2) * (pct / 100.0f));
        int rating = menu.getRatingOrdinal();
        int barColor = rating == 0 ? 0xFF55B848 : (rating == 2 ? 0xFFC9493B : 0xFFE0B43E);
        if (fillW > 0) {
            g.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 7, barColor);
        }
        if (menu.hasEgg()) {
            String rKey = rating == 0 ? "oddhatch.rating.optimal" : (rating == 2 ? "oddhatch.rating.poor" : "oddhatch.rating.good");
            String status = pct + "%  " + Component.translatable(rKey).getString();
            g.text(this.font, status, x + 88 - this.font.width(status) / 2, y + 65, 0xFF3E2817, false);
        }

        // Player inventory slots
        g.text(this.font, this.playerInventoryTitle, x + 8, y + 73, 0xFF3E2817, false);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(g, x + 7 + col * 18, y + 83 + row * 18, 0xFF8B7759, 0xFFC5B18C);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(g, x + 7 + col * 18, y + 141, 0xFF8B7759, 0xFFC5B18C);
        }
    }

    static void drawSlotFrame(GuiGraphicsExtractor g, int sx, int sy, int border, int bg) {
        g.fill(sx, sy, sx + 18, sy + 18, border);
        g.fill(sx + 1, sy + 1, sx + 17, sy + 17, bg);
    }
}
