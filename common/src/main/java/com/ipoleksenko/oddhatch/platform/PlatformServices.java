package com.ipoleksenko.oddhatch.platform;

import com.ipoleksenko.oddhatch.core.egg.OddEggData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.nio.file.Path;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Tiny platform bridge installed by Fabric and Forge entrypoints before common initialization.
 */
public final class PlatformServices {
    private static volatile Path configDir = Path.of("config");
    private static volatile Path gameDir = Path.of(".");
    private static volatile String loaderName = "common";
    private static volatile NetworkBridge networkBridge = (player, stats, openScreen) -> {};
    private static volatile Consumer<OddEggData> creativeEggSender = data -> {};
    private static volatile Consumer<Entity> entityTamedBroadcaster = entity -> {};
    private static volatile BiConsumer<ServerPlayer, Entity> entityTamedPlayerSender = (player, entity) -> {};
    private static volatile BiConsumer<Integer, com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState> bossRideSender = (id, st) -> {};
    private static volatile Runnable configSyncBroadcaster = () -> {};
    private static volatile Consumer<ServerPlayer> configSyncPlayerSender = player -> {};
    private static volatile Function<String, String> modNameResolver = modId -> modId;

    private PlatformServices() {
    }

    public static void install(Path cfgDir, Path gDir, String loader, NetworkBridge bridge) {
        if (cfgDir != null) configDir = cfgDir;
        if (gDir != null) gameDir = gDir;
        if (loader != null) loaderName = loader;
        if (bridge != null) networkBridge = bridge;
    }

    public static void installEntitySync(Consumer<Entity> broadcaster, BiConsumer<ServerPlayer, Entity> playerSender) {
        if (broadcaster != null) entityTamedBroadcaster = broadcaster;
        if (playerSender != null) entityTamedPlayerSender = playerSender;
    }

    public static void installConfigSync(Runnable broadcaster, Consumer<ServerPlayer> playerSender) {
        if (broadcaster != null) configSyncBroadcaster = broadcaster;
        if (playerSender != null) configSyncPlayerSender = playerSender;
    }

    public static void broadcastConfigSync() {
        configSyncBroadcaster.run();
    }

    public static void sendConfigSyncToPlayer(ServerPlayer player) {
        if (player != null) {
            configSyncPlayerSender.accept(player);
        }
    }

    public static void broadcastTamedSync(Entity entity) {
        if (entity != null && !entity.level().isClientSide()) {
            entityTamedBroadcaster.accept(entity);
        }
    }

    public static void sendTamedSyncToPlayer(ServerPlayer player, Entity entity) {
        if (player != null && entity != null) {
            entityTamedPlayerSender.accept(player, entity);
        }
    }

    public static void installCreativeEggSender(Consumer<OddEggData> sender) {
        if (sender != null) creativeEggSender = sender;
    }

    public static void installBossRideSender(BiConsumer<Integer, com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState> sender) {
        if (sender != null) bossRideSender = sender;
    }

    public static void sendBossRideInput(int entityId, com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState state) {
        if (state != null) bossRideSender.accept(entityId, state);
    }

    public static void sendCreativeEggConfig(OddEggData data) {
        creativeEggSender.accept(data);
    }

    public static void installModNameResolver(Function<String, String> resolver) {
        if (resolver != null) modNameResolver = resolver;
    }

    public static String getModDisplayName(String modId) {
        if (modId == null || modId.isBlank()) return "";
        String resolved = modNameResolver.apply(modId);
        return (resolved == null || resolved.isBlank()) ? modId : resolved;
    }

    public static Path getConfigDir() { return configDir; }
    public static Path getGameDir() { return gameDir; }
    public static String getLoaderName() { return loaderName; }
    public static NetworkBridge getNetworkBridge() { return networkBridge; }
}
