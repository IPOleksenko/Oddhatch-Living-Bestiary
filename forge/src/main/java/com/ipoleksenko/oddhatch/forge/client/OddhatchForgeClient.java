package com.ipoleksenko.oddhatch.forge.client;

import com.ipoleksenko.oddhatch.book.BestiaryPlayerStats;
import com.ipoleksenko.oddhatch.client.BestiaryClientState;
import com.ipoleksenko.oddhatch.client.LivingBestiaryScreen;
import com.ipoleksenko.oddhatch.core.tamed.TamedEntityAccess;
import net.minecraft.client.Minecraft;
import net.minecraftforge.eventbus.api.bus.BusGroup;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Forge client setup handling Bestiary and entity tamed-state sync callbacks.
 * (The unified {@code StrangeEggBlockEntityRenderer} is registered via shared {@code BlockEntityRenderersMixin}.)
 */
public final class OddhatchForgeClient {
    private OddhatchForgeClient() {
    }

    public static void register(BusGroup modBus) {
        com.ipoleksenko.oddhatch.platform.PlatformServices.installCreativeEggSender(
            com.ipoleksenko.oddhatch.forge.OddhatchForgeNetworking::sendCreativeEggConfig
        );
        com.ipoleksenko.oddhatch.platform.PlatformServices.installBossRideSender(
            com.ipoleksenko.oddhatch.forge.OddhatchForgeNetworking::sendBossRideInput
        );
    }

    public static void onBestiarySync(Map<String, BestiaryPlayerStats> stats, boolean openScreen) {
        BestiaryClientState.applySync(stats);
        if (openScreen) {
            LivingBestiaryScreen.openScreen();
        }
    }

    public static void onConfigSync(String json) {
        com.ipoleksenko.oddhatch.data.ConfigSyncCodec.applyOnClient(json);
    }

    public static void onEntityTamedSync(
        int entityId, boolean tamed, boolean hatchedFromEgg, boolean juvenile, boolean sitting,
        boolean tameExpired, String origin, String variant, Optional<UUID> ownerUuid
    ) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var entity = level.getEntity(entityId);
        if (entity instanceof TamedEntityAccess access) {
            var data = access.oddhatch$getTamedData();
            data.setTamed(tamed);
            data.setHatchedFromEgg(hatchedFromEgg);
            data.setJuvenile(juvenile);
            data.setSitting(sitting);
            data.setTameExpired(tameExpired);
            data.setOrigin(origin);
            data.setVariant(variant);
            data.setOwnerUuid(ownerUuid.orElse(null));
        }
    }
}
