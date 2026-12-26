package com.ipoleksenko.oddhatch.book;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Craftable Living Bestiary book ({@code oddhatch:living_bestiary}).
 * Right-clicking syncs the player's latest server-side Bestiary stats and opens the GUI.
 */
public class LivingBestiaryItem extends Item {
    public LivingBestiaryItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            BestiarySavedData.syncToPlayer(serverPlayer, serverLevel, true);
        }
        return InteractionResult.SUCCESS;
    }
}
