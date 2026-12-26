package com.ipoleksenko.oddhatch.fabric.client;

import com.ipoleksenko.oddhatch.client.BestiaryClientState;
import com.ipoleksenko.oddhatch.client.LivingBestiaryScreen;
import com.ipoleksenko.oddhatch.core.tamed.TamedEntityAccess;
import com.ipoleksenko.oddhatch.fabric.OddhatchFabricNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Fabric client initializer wiring the Bestiary and entity tamed-state sync receivers.
 * (The unified {@code StrangeEggBlockEntityRenderer} is registered via shared {@code BlockEntityRenderersMixin}.)
 */
public final class OddhatchFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(OddhatchFabricNetworking.BestiarySyncPayload.TYPE, (payload, ctx) -> {
            var map = payload.toStatsMap();
            boolean open = payload.openScreen();
            ctx.client().execute(() -> {
                BestiaryClientState.applySync(map);
                if (open) {
                    LivingBestiaryScreen.openScreen();
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(OddhatchFabricNetworking.ConfigSyncPayload.TYPE, (payload, ctx) -> {
            String json = payload.json();
            ctx.client().execute(() -> com.ipoleksenko.oddhatch.data.ConfigSyncCodec.applyOnClient(json));
        });

        ClientPlayNetworking.registerGlobalReceiver(OddhatchFabricNetworking.EntityTamedSyncPayload.TYPE, (payload, ctx) -> {
            ctx.client().execute(() -> {
                var level = ctx.client().level;
                if (level == null) return;
                var entity = level.getEntity(payload.entityId());
                if (entity instanceof TamedEntityAccess access) {
                    var data = access.oddhatch$getTamedData();
                    data.setTamed(payload.tamed());
                    data.setHatchedFromEgg(payload.hatchedFromEgg());
                    data.setJuvenile(payload.juvenile());
                    data.setSitting(payload.sitting());
                    data.setTameExpired(payload.tameExpired());
                    data.setOrigin(payload.origin());
                    data.setVariant(payload.variant());
                    data.setOwnerUuid(payload.ownerUuid().orElse(null));
                }
            });
        });

        com.ipoleksenko.oddhatch.platform.PlatformServices.installCreativeEggSender(data -> {
            var payload = new OddhatchFabricNetworking.CreativeEggConfigurePayload(data);
            if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(OddhatchFabricNetworking.CreativeEggConfigurePayload.TYPE)) {
                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(payload);
            }
        });

        com.ipoleksenko.oddhatch.platform.PlatformServices.installBossRideSender((entityId, st) -> {
            if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(OddhatchFabricNetworking.BossRideInputPayload.TYPE)) {
                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                    new OddhatchFabricNetworking.BossRideInputPayload(
                        entityId, st.forward(), st.strafe(), st.ascend(), st.descend(), st.sprint(), st.yaw(), st.pitch()
                    )
                );
            }
        });
    }
}
