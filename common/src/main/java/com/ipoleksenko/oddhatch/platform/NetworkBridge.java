package com.ipoleksenko.oddhatch.platform;

import com.ipoleksenko.oddhatch.book.BestiaryPlayerStats;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

/**
 * Platform-neutral network callback bridge implemented by Fabric and Forge entrypoints.
 */
public interface NetworkBridge {
    void sendBestiarySync(ServerPlayer player, Map<String, BestiaryPlayerStats> stats, boolean openScreen);
}
