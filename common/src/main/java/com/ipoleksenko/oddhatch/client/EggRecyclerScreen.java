package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.content.recycler.EggRecyclerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Three-slot GUI for {@code oddhatch:egg_recycler}.
 */
public class EggRecyclerScreen extends IncubatorScreenBase<EggRecyclerMenu> {
    public EggRecyclerScreen(EggRecyclerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void drawPanel(GuiGraphicsExtractor g) {
        int x = this.leftPos;
        int y = this.topPos;

        g.fill(x - 2, y - 2, x + this.imageWidth + 2, y + this.imageHeight + 2, 0xFF6B538C);
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF33303A);
        g.fill(x + 2, y + 2, x + this.imageWidth - 2, y + 76, 0xFF25232C);

        g.text(this.font, this.title, x + 8, y + 7, 0xFFD9C2FF, false);

        String inLbl = Component.translatable("gui.oddhatch.recycler_inputs").getString();
        String outLbl = Component.translatable("gui.oddhatch.recycler_output").getString();
        g.text(this.font, inLbl, x + 55 - this.font.width(inLbl) / 2, y + 20, 0xFFB8B2C8, false);
        g.text(this.font, outLbl, x + 134 - this.font.width(outLbl) / 2, y + 20, 0xFF9DF0B8, false);

        IncubatorScreen.drawSlotFrame(g, x + 31, y + 31, 0xFF8368A8, 0xFF433E4F);
        g.text(this.font, "+", x + 52, y + 36, 0xFFD9C2FF, false);
        IncubatorScreen.drawSlotFrame(g, x + 59, y + 31, 0xFF8368A8, 0xFF433E4F);

        // Animated progress arrow -> output slot
        int ax = x + 84;
        int ay = y + 36;
        int aw = 34;
        g.fill(ax, ay, ax + aw, ay + 8, 0xFF15131A);
        float frac = Math.min(1.0f, (float) menu.getProcessTicks() / (float) menu.getProcessDuration());
        int fill = Math.round((aw - 2) * frac);
        if (fill > 0) {
            g.fill(ax + 1, ay + 1, ax + 1 + fill, ay + 7, 0xFFA86BFF);
        }

        IncubatorScreen.drawSlotFrame(g, x + 125, y + 31, 0xFF5FB87C, 0xFF3E4A42);

        g.text(this.font, this.playerInventoryTitle, x + 8, y + 73, 0xFFB8B2C8, false);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                IncubatorScreen.drawSlotFrame(g, x + 7 + col * 18, y + 83 + row * 18, 0xFF554F61, 0xFF3B3645);
            }
        }
        for (int col = 0; col < 9; col++) {
            IncubatorScreen.drawSlotFrame(g, x + 7 + col * 18, y + 141, 0xFF554F61, 0xFF3B3645);
        }
    }
}
