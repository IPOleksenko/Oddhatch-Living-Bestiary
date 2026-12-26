package com.ipoleksenko.oddhatch.forge;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.book.BestiaryPlayerStats;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.forge.client.OddhatchForgeClient;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Forge {@link SimpleChannel} networking syncing Living Bestiary stats to client.
 */
public final class OddhatchForgeNetworking {
    private static final int PROTOCOL = 1;
    public static final SimpleChannel CHANNEL = ChannelBuilder.named(
        Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "main")
    ).networkProtocolVersion(PROTOCOL).simpleChannel();
    private static boolean registered = false;

    private OddhatchForgeNetworking() {
    }

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(BestiarySyncPacket.class)
            .encoder((pkt, buf) -> {
                buf.writeBoolean(pkt.openScreen);
                buf.writeVarInt(pkt.stats.size());
                pkt.stats.forEach((id, st) -> {
                    buf.writeUtf(id);
                    buf.writeBoolean(st.isDiscovered());
                    buf.writeVarInt(st.getHatchedCount());
                    buf.writeVarInt(st.getBredCount());
                    buf.writeVarInt(st.getUnlockedVariants().size());
                    for (String v : st.getUnlockedVariants()) {
                        buf.writeUtf(v);
                    }
                });
            })
            .decoder(buf -> {
                boolean open = buf.readBoolean();
                int count = buf.readVarInt();
                Map<String, BestiaryPlayerStats> map = new LinkedHashMap<>();
                for (int i = 0; i < count; i++) {
                    String id = buf.readUtf();
                    boolean disc = buf.readBoolean();
                    int hatched = buf.readVarInt();
                    int bred = buf.readVarInt();
                    int vCount = buf.readVarInt();
                    List<String> vars = new ArrayList<>(vCount);
                    for (int j = 0; j < vCount; j++) {
                        vars.add(buf.readUtf());
                    }
                    map.put(id, new BestiaryPlayerStats(disc, hatched, bred, new LinkedHashSet<>(vars)));
                }
                return new BestiarySyncPacket(open, map);
            })
            .consumerMainThread((pkt, ctx) -> OddhatchForgeClient.onBestiarySync(pkt.stats, pkt.openScreen))
            .add();

        CHANNEL.messageBuilder(CreativeEggConfigurePacket.class)
            .encoder((pkt, buf) -> {
                byte[] jsonBytes = com.ipoleksenko.oddhatch.core.egg.OddEggData.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, pkt.data)
                    .getOrThrow().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                buf.writeByteArray(jsonBytes);
            })
            .decoder(buf -> {
                String json = new String(buf.readByteArray(), java.nio.charset.StandardCharsets.UTF_8);
                var el = com.google.gson.JsonParser.parseString(json);
                var data = com.ipoleksenko.oddhatch.core.egg.OddEggData.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, el).getOrThrow();
                return new CreativeEggConfigurePacket(data);
            })
            .consumerMainThread((pkt, ctx) -> {
                ServerPlayer player = ctx.getSender();
                if (player == null || !player.getAbilities().instabuild) return;
                var main = player.getMainHandItem();
                var off = player.getOffhandItem();
                var target = main.is(com.ipoleksenko.oddhatch.content.OddhatchRegistry.CREATIVE_ODD_EGG_ITEM) ? main
                    : (off.is(com.ipoleksenko.oddhatch.content.OddhatchRegistry.CREATIVE_ODD_EGG_ITEM) ? off : null);
                if (target != null) {
                    target.set(com.ipoleksenko.oddhatch.content.OddhatchRegistry.EGG_DATA_COMPONENT, pkt.data);
                    com.ipoleksenko.oddhatch.core.egg.OddEggItem.applyModelVariant(target, pkt.data.textureKey());
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.oddhatch.creative_saved"));
                }
            })
            .add();

        CHANNEL.messageBuilder(ConfigSyncPacket.class)
            .encoder((pkt, buf) -> buf.writeUtf(pkt.json, 262144))
            .decoder(buf -> new ConfigSyncPacket(buf.readUtf(262144)))
            .consumerMainThread((pkt, ctx) -> OddhatchForgeClient.onConfigSync(pkt.json))
            .add();

        CHANNEL.messageBuilder(EntityTamedSyncPacket.class)
            .encoder((pkt, buf) -> {
                buf.writeVarInt(pkt.entityId);
                buf.writeBoolean(pkt.tamed);
                buf.writeBoolean(pkt.hatchedFromEgg);
                buf.writeBoolean(pkt.juvenile);
                buf.writeBoolean(pkt.sitting);
                buf.writeBoolean(pkt.tameExpired);
                buf.writeUtf(pkt.origin == null ? "natural" : pkt.origin);
                buf.writeUtf(pkt.variant == null ? "default" : pkt.variant);
                buf.writeBoolean(pkt.ownerUuid.isPresent());
                pkt.ownerUuid.ifPresent(uuid -> buf.writeUtf(uuid.toString()));
            })
            .decoder(buf -> {
                int id = buf.readVarInt();
                boolean tamed = buf.readBoolean();
                boolean hatched = buf.readBoolean();
                boolean juvenile = buf.readBoolean();
                boolean sitting = buf.readBoolean();
                boolean tameExpired = buf.readBoolean();
                String origin = buf.readUtf();
                String variant = buf.readUtf();
                Optional<UUID> owner = Optional.empty();
                if (buf.readBoolean()) {
                    try {
                        owner = Optional.of(UUID.fromString(buf.readUtf()));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                return new EntityTamedSyncPacket(id, tamed, hatched, juvenile, sitting, tameExpired, origin, variant, owner);
            })
            .consumerMainThread((pkt, ctx) -> OddhatchForgeClient.onEntityTamedSync(
                pkt.entityId, pkt.tamed, pkt.hatchedFromEgg, pkt.juvenile, pkt.sitting, pkt.tameExpired, pkt.origin, pkt.variant, pkt.ownerUuid
            ))
            .add();

        CHANNEL.messageBuilder(BossRideInputPacket.class)
            .encoder((pkt, buf) -> {
                buf.writeVarInt(pkt.entityId);
                buf.writeFloat(pkt.forward);
                buf.writeFloat(pkt.strafe);
                buf.writeBoolean(pkt.ascend);
                buf.writeBoolean(pkt.descend);
                buf.writeBoolean(pkt.sprint);
                buf.writeFloat(pkt.yaw);
                buf.writeFloat(pkt.pitch);
            })
            .decoder(buf -> new BossRideInputPacket(
                buf.readVarInt(), buf.readFloat(), buf.readFloat(),
                buf.readBoolean(), buf.readBoolean(), buf.readBoolean(),
                buf.readFloat(), buf.readFloat()
            ))
            .consumerMainThread((pkt, ctx) -> {
                ServerPlayer player = ctx.getSender();
                if (player == null) return;
                var st = new com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState(
                    pkt.forward, pkt.strafe, pkt.ascend, pkt.descend, pkt.sprint, pkt.yaw, pkt.pitch
                );
                com.ipoleksenko.oddhatch.core.tamed.BossRideInput.updateServerInput(player.getUUID(), st);
                Entity vehicle = player.getVehicle();
                if (vehicle != null && vehicle.getId() == pkt.entityId
                    && vehicle instanceof com.ipoleksenko.oddhatch.core.tamed.WardenRideAccess wr
                    && pkt.descend) {
                    wr.oddhatch$setBurrowed(true);
                    vehicle.noPhysics = true;
                }
            })
            .add();
    }

    public static void sendBossRideInput(int entityId, com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState st) {
        CHANNEL.send(
            new BossRideInputPacket(entityId, st.forward(), st.strafe(), st.ascend(), st.descend(), st.sprint(), st.yaw(), st.pitch()),
            PacketDistributor.SERVER.noArg()
        );
    }

    public static final class BossRideInputPacket {
        public final int entityId;
        public final float forward, strafe, yaw, pitch;
        public final boolean ascend, descend, sprint;

        public BossRideInputPacket(
            int entityId, float forward, float strafe, boolean ascend, boolean descend, boolean sprint, float yaw, float pitch
        ) {
            this.entityId = entityId;
            this.forward = forward;
            this.strafe = strafe;
            this.ascend = ascend;
            this.descend = descend;
            this.sprint = sprint;
            this.yaw = yaw;
            this.pitch = pitch;
        }
    }

    public static void sendConfigSyncToPlayer(ServerPlayer player) {
        if (player == null) return;
        CHANNEL.send(
            new ConfigSyncPacket(com.ipoleksenko.oddhatch.data.ConfigSyncCodec.encodeCurrentServerState()),
            PacketDistributor.PLAYER.with(player)
        );
    }

    public static void broadcastConfigSync() {
        try {
            CHANNEL.send(
                new ConfigSyncPacket(com.ipoleksenko.oddhatch.data.ConfigSyncCodec.encodeCurrentServerState()),
                PacketDistributor.ALL.noArg()
            );
        } catch (Throwable ignored) {
        }
    }

    public static final class ConfigSyncPacket {
        public final String json;
        public ConfigSyncPacket(String json) { this.json = json; }
    }

    public static void sendEntityTamedSyncToPlayer(ServerPlayer player, Entity entity) {
        var data = TamedMobController.getData(entity);
        if (data == null || (!data.isManaged() && !data.isTameExpired())) return;
        CHANNEL.send(
            new EntityTamedSyncPacket(
                entity.getId(), data.isTamed(), data.isHatchedFromEgg(),
                data.isJuvenile(), data.isSitting(), data.isTameExpired(),
                data.getOrigin(), data.getVariant(), Optional.ofNullable(data.getOwnerUuid())
            ),
            PacketDistributor.PLAYER.with(player)
        );
    }

    public static void broadcastEntityTamedSync(Entity entity) {
        var data = TamedMobController.getData(entity);
        if (data == null || (!data.isManaged() && !data.isTameExpired())) return;
        CHANNEL.send(
            new EntityTamedSyncPacket(
                entity.getId(), data.isTamed(), data.isHatchedFromEgg(),
                data.isJuvenile(), data.isSitting(), data.isTameExpired(),
                data.getOrigin(), data.getVariant(), Optional.ofNullable(data.getOwnerUuid())
            ),
            PacketDistributor.TRACKING_ENTITY.with(entity)
        );
    }

    public static final class EntityTamedSyncPacket {
        public final int entityId;
        public final boolean tamed;
        public final boolean hatchedFromEgg;
        public final boolean juvenile;
        public final boolean sitting;
        public final boolean tameExpired;
        public final String origin;
        public final String variant;
        public final Optional<UUID> ownerUuid;

        public EntityTamedSyncPacket(
            int entityId, boolean tamed, boolean hatchedFromEgg, boolean juvenile, boolean sitting,
            boolean tameExpired, String origin, String variant, Optional<UUID> ownerUuid
        ) {
            this.entityId = entityId;
            this.tamed = tamed;
            this.hatchedFromEgg = hatchedFromEgg;
            this.juvenile = juvenile;
            this.sitting = sitting;
            this.tameExpired = tameExpired;
            this.origin = origin;
            this.variant = variant;
            this.ownerUuid = ownerUuid;
        }
    }

    public static void sendCreativeEggConfig(com.ipoleksenko.oddhatch.core.egg.OddEggData data) {
        CHANNEL.send(new CreativeEggConfigurePacket(data), PacketDistributor.SERVER.noArg());
    }

    public static final class CreativeEggConfigurePacket {
        public final com.ipoleksenko.oddhatch.core.egg.OddEggData data;
        public CreativeEggConfigurePacket(com.ipoleksenko.oddhatch.core.egg.OddEggData data) {
            this.data = data;
        }
    }

    public static void sendBestiarySync(ServerPlayer player, Map<String, BestiaryPlayerStats> stats, boolean openScreen) {
        CHANNEL.send(new BestiarySyncPacket(openScreen, stats), PacketDistributor.PLAYER.with(player));
    }

    public static final class BestiarySyncPacket {
        public final boolean openScreen;
        public final Map<String, BestiaryPlayerStats> stats;

        public BestiarySyncPacket(boolean openScreen, Map<String, BestiaryPlayerStats> stats) {
            this.openScreen = openScreen;
            this.stats = stats;
        }
    }
}
