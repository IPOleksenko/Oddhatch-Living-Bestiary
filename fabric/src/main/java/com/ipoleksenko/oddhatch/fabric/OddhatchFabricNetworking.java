package com.ipoleksenko.oddhatch.fabric;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.book.BestiaryPlayerStats;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Fabric networking payload syncing Living Bestiary stats from server to client.
 */
public final class OddhatchFabricNetworking {
    private static boolean registered = false;
    private static volatile net.minecraft.server.MinecraftServer activeServer = null;

    public static void setActiveServer(net.minecraft.server.MinecraftServer server) {
        activeServer = server;
    }

    public record ConfigSyncPayload(String json) implements CustomPacketPayload {
        public static final Type<ConfigSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "config_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSyncPayload> CODEC = StreamCodec.of(
            (buf, p) -> ByteBufCodecs.STRING_UTF8.encode(buf, p.json),
            buf -> new ConfigSyncPayload(ByteBufCodecs.STRING_UTF8.decode(buf))
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BestiaryEntryPayload(String entityId, boolean discovered, int hatched, int bred, List<String> variants) {
        public static final StreamCodec<RegistryFriendlyByteBuf, BestiaryEntryPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, p.entityId);
                ByteBufCodecs.BOOL.encode(buf, p.discovered);
                ByteBufCodecs.VAR_INT.encode(buf, p.hatched);
                ByteBufCodecs.VAR_INT.encode(buf, p.bred);
                ByteBufCodecs.VAR_INT.encode(buf, p.variants.size());
                for (String v : p.variants) {
                    ByteBufCodecs.STRING_UTF8.encode(buf, v);
                }
            },
            buf -> {
                String id = ByteBufCodecs.STRING_UTF8.decode(buf);
                boolean disc = ByteBufCodecs.BOOL.decode(buf);
                int h = ByteBufCodecs.VAR_INT.decode(buf);
                int b = ByteBufCodecs.VAR_INT.decode(buf);
                int n = ByteBufCodecs.VAR_INT.decode(buf);
                List<String> vars = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    vars.add(ByteBufCodecs.STRING_UTF8.decode(buf));
                }
                return new BestiaryEntryPayload(id, disc, h, b, vars);
            }
        );
    }

    public record BestiarySyncPayload(boolean openScreen, List<BestiaryEntryPayload> entries) implements CustomPacketPayload {
        public static final Type<BestiarySyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "bestiary_sync"));

        public static final StreamCodec<RegistryFriendlyByteBuf, BestiarySyncPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                ByteBufCodecs.BOOL.encode(buf, p.openScreen);
                ByteBufCodecs.VAR_INT.encode(buf, p.entries.size());
                for (BestiaryEntryPayload e : p.entries) {
                    BestiaryEntryPayload.CODEC.encode(buf, e);
                }
            },
            buf -> {
                boolean open = ByteBufCodecs.BOOL.decode(buf);
                int n = ByteBufCodecs.VAR_INT.decode(buf);
                List<BestiaryEntryPayload> list = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    list.add(BestiaryEntryPayload.CODEC.decode(buf));
                }
                return new BestiarySyncPayload(open, list);
            }
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public Map<String, BestiaryPlayerStats> toStatsMap() {
            Map<String, BestiaryPlayerStats> map = new LinkedHashMap<>();
            for (BestiaryEntryPayload e : entries) {
                map.put(e.entityId, new BestiaryPlayerStats(e.discovered, e.hatched, e.bred, new LinkedHashSet<>(e.variants)));
            }
            return map;
        }
    }

    public record CreativeEggConfigurePayload(com.ipoleksenko.oddhatch.core.egg.OddEggData data) implements CustomPacketPayload {
        public static final Type<CreativeEggConfigurePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "creative_egg_configure"));

        public static final StreamCodec<RegistryFriendlyByteBuf, CreativeEggConfigurePayload> CODEC = StreamCodec.of(
            (buf, p) -> com.ipoleksenko.oddhatch.core.egg.OddEggData.STREAM_CODEC.encode(buf, p.data),
            buf -> new CreativeEggConfigurePayload(com.ipoleksenko.oddhatch.core.egg.OddEggData.STREAM_CODEC.decode(buf))
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record EntityTamedSyncPayload(
        int entityId, boolean tamed, boolean hatchedFromEgg, boolean juvenile, boolean sitting,
        boolean tameExpired, String origin, String variant, Optional<UUID> ownerUuid
    ) implements CustomPacketPayload {
        public static final Type<EntityTamedSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "entity_tamed_sync"));

        public static final StreamCodec<RegistryFriendlyByteBuf, EntityTamedSyncPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                ByteBufCodecs.VAR_INT.encode(buf, p.entityId);
                ByteBufCodecs.BOOL.encode(buf, p.tamed);
                ByteBufCodecs.BOOL.encode(buf, p.hatchedFromEgg);
                ByteBufCodecs.BOOL.encode(buf, p.juvenile);
                ByteBufCodecs.BOOL.encode(buf, p.sitting);
                ByteBufCodecs.BOOL.encode(buf, p.tameExpired);
                ByteBufCodecs.STRING_UTF8.encode(buf, p.origin == null ? "natural" : p.origin);
                ByteBufCodecs.STRING_UTF8.encode(buf, p.variant == null ? "default" : p.variant);
                ByteBufCodecs.BOOL.encode(buf, p.ownerUuid.isPresent());
                p.ownerUuid.ifPresent(uuid -> ByteBufCodecs.STRING_UTF8.encode(buf, uuid.toString()));
            },
            buf -> {
                int id = ByteBufCodecs.VAR_INT.decode(buf);
                boolean tamed = ByteBufCodecs.BOOL.decode(buf);
                boolean hatched = ByteBufCodecs.BOOL.decode(buf);
                boolean juvenile = ByteBufCodecs.BOOL.decode(buf);
                boolean sitting = ByteBufCodecs.BOOL.decode(buf);
                boolean tameExpired = ByteBufCodecs.BOOL.decode(buf);
                String origin = ByteBufCodecs.STRING_UTF8.decode(buf);
                String variant = ByteBufCodecs.STRING_UTF8.decode(buf);
                Optional<UUID> owner = Optional.empty();
                if (ByteBufCodecs.BOOL.decode(buf)) {
                    try {
                        owner = Optional.of(UUID.fromString(ByteBufCodecs.STRING_UTF8.decode(buf)));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                return new EntityTamedSyncPayload(id, tamed, hatched, juvenile, sitting, tameExpired, origin, variant, owner);
            }
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BossRideInputPayload(
        int entityId, float forward, float strafe, boolean ascend, boolean descend, boolean sprint, float yaw, float pitch
    ) implements CustomPacketPayload {
        public static final Type<BossRideInputPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "boss_ride_input"));

        public static final StreamCodec<RegistryFriendlyByteBuf, BossRideInputPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                ByteBufCodecs.VAR_INT.encode(buf, p.entityId);
                ByteBufCodecs.FLOAT.encode(buf, p.forward);
                ByteBufCodecs.FLOAT.encode(buf, p.strafe);
                ByteBufCodecs.BOOL.encode(buf, p.ascend);
                ByteBufCodecs.BOOL.encode(buf, p.descend);
                ByteBufCodecs.BOOL.encode(buf, p.sprint);
                ByteBufCodecs.FLOAT.encode(buf, p.yaw);
                ByteBufCodecs.FLOAT.encode(buf, p.pitch);
            },
            buf -> new BossRideInputPayload(
                ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.FLOAT.decode(buf),
                ByteBufCodecs.FLOAT.decode(buf),
                ByteBufCodecs.BOOL.decode(buf),
                ByteBufCodecs.BOOL.decode(buf),
                ByteBufCodecs.BOOL.decode(buf),
                ByteBufCodecs.FLOAT.decode(buf),
                ByteBufCodecs.FLOAT.decode(buf)
            )
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerPayloads() {
        if (registered) return;
        registered = true;
        PayloadTypeRegistry.clientboundPlay().register(BestiarySyncPayload.TYPE, BestiarySyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EntityTamedSyncPayload.TYPE, EntityTamedSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ConfigSyncPayload.TYPE, ConfigSyncPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(CreativeEggConfigurePayload.TYPE, CreativeEggConfigurePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BossRideInputPayload.TYPE, BossRideInputPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(BossRideInputPayload.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            ctx.server().execute(() -> {
                var st = new com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState(
                    payload.forward(), payload.strafe(), payload.ascend(), payload.descend(),
                    payload.sprint(), payload.yaw(), payload.pitch()
                );
                com.ipoleksenko.oddhatch.core.tamed.BossRideInput.updateServerInput(player.getUUID(), st);
                Entity vehicle = player.getVehicle();
                if (vehicle != null && vehicle.getId() == payload.entityId()
                    && vehicle instanceof com.ipoleksenko.oddhatch.core.tamed.WardenRideAccess wr
                    && payload.descend()) {
                    wr.oddhatch$setBurrowed(true);
                    vehicle.noPhysics = true;
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(CreativeEggConfigurePayload.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            ctx.server().execute(() -> {
                if (!player.getAbilities().instabuild) {
                    return; // Strictly creative-only!
                }
                var main = player.getMainHandItem();
                var off = player.getOffhandItem();
                var target = main.is(com.ipoleksenko.oddhatch.content.OddhatchRegistry.CREATIVE_ODD_EGG_ITEM) ? main
                    : (off.is(com.ipoleksenko.oddhatch.content.OddhatchRegistry.CREATIVE_ODD_EGG_ITEM) ? off : null);
                if (target != null) {
                    target.set(com.ipoleksenko.oddhatch.content.OddhatchRegistry.EGG_DATA_COMPONENT, payload.data());
                    com.ipoleksenko.oddhatch.core.egg.OddEggItem.applyModelVariant(target, payload.data().textureKey());
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.oddhatch.creative_saved"));
                }
            });
        });
    }

    public static void sendConfigSyncToPlayer(ServerPlayer player) {
        if (player != null && ServerPlayNetworking.canSend(player, ConfigSyncPayload.TYPE)) {
            ServerPlayNetworking.send(player, new ConfigSyncPayload(com.ipoleksenko.oddhatch.data.ConfigSyncCodec.encodeCurrentServerState()));
        }
    }

    public static void broadcastConfigSync() {
        var srv = activeServer;
        if (srv == null) return;
        String json = com.ipoleksenko.oddhatch.data.ConfigSyncCodec.encodeCurrentServerState();
        ConfigSyncPayload payload = new ConfigSyncPayload(json);
        for (ServerPlayer sp : srv.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(sp, ConfigSyncPayload.TYPE)) {
                ServerPlayNetworking.send(sp, payload);
            }
        }
    }

    public static void sendEntityTamedSyncToPlayer(ServerPlayer player, Entity entity) {
        var data = com.ipoleksenko.oddhatch.core.tamed.TamedMobController.getData(entity);
        if (data == null || (!data.isManaged() && !data.isTameExpired()) || !ServerPlayNetworking.canSend(player, EntityTamedSyncPayload.TYPE)) {
            return;
        }
        var payload = new EntityTamedSyncPayload(
            entity.getId(),
            data.isTamed(),
            data.isHatchedFromEgg(),
            data.isJuvenile(),
            data.isSitting(),
            data.isTameExpired(),
            data.getOrigin(),
            data.getVariant(),
            Optional.ofNullable(data.getOwnerUuid())
        );
        ServerPlayNetworking.send(player, payload);
    }

    public static void broadcastEntityTamedSync(Entity entity) {
        var data = com.ipoleksenko.oddhatch.core.tamed.TamedMobController.getData(entity);
        if (data == null || (!data.isManaged() && !data.isTameExpired())) {
            return;
        }
        var payload = new EntityTamedSyncPayload(
            entity.getId(),
            data.isTamed(),
            data.isHatchedFromEgg(),
            data.isJuvenile(),
            data.isSitting(),
            data.isTameExpired(),
            data.getOrigin(),
            data.getVariant(),
            Optional.ofNullable(data.getOwnerUuid())
        );
        for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            if (ServerPlayNetworking.canSend(player, EntityTamedSyncPayload.TYPE)) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }

    public static void sendBestiarySync(ServerPlayer player, Map<String, BestiaryPlayerStats> stats, boolean openScreen) {
        if (!ServerPlayNetworking.canSend(player, BestiarySyncPayload.TYPE)) {
            return;
        }
        List<BestiaryEntryPayload> list = new ArrayList<>(stats.size());
        stats.forEach((id, st) -> list.add(new BestiaryEntryPayload(
            id, st.isDiscovered(), st.getHatchedCount(), st.getBredCount(), List.copyOf(st.getUnlockedVariants())
        )));
        ServerPlayNetworking.send(player, new BestiarySyncPayload(openScreen, list));
    }
}
