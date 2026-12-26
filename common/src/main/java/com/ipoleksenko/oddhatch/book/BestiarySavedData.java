package com.ipoleksenko.oddhatch.book;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.platform.PlatformServices;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent server-side Bestiary storage keyed by player UUID and canonical {@code entity_id}.
 */
public final class BestiarySavedData extends SavedData {
    public record EntryDto(boolean discovered, int hatched, int bred, List<String> variants) {
        public static final Codec<EntryDto> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.BOOL.optionalFieldOf("discovered", false).forGetter(EntryDto::discovered),
            Codec.INT.optionalFieldOf("hatched", 0).forGetter(EntryDto::hatched),
            Codec.INT.optionalFieldOf("bred", 0).forGetter(EntryDto::bred),
            Codec.STRING.listOf().optionalFieldOf("variants", List.of()).forGetter(EntryDto::variants)
        ).apply(inst, EntryDto::new));
    }

    public static final Codec<BestiarySavedData> CODEC = Codec.unboundedMap(
        Codec.STRING,
        Codec.unboundedMap(Codec.STRING, EntryDto.CODEC)
    ).xmap(BestiarySavedData::fromDtoMap, BestiarySavedData::toDtoMap);

    public static final SavedDataType<BestiarySavedData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath(OddhatchConstants.MOD_ID, "bestiary"),
        BestiarySavedData::new,
        CODEC,
        null
    );

    private final Map<UUID, Map<String, BestiaryPlayerStats>> byPlayer = new HashMap<>();

    public BestiarySavedData() {
    }

    private static BestiarySavedData fromDtoMap(Map<String, Map<String, EntryDto>> raw) {
        BestiarySavedData data = new BestiarySavedData();
        if (raw == null) return data;
        for (Map.Entry<String, Map<String, EntryDto>> pe : raw.entrySet()) {
            try {
                UUID uuid = UUID.fromString(pe.getKey());
                Map<String, BestiaryPlayerStats> entries = new LinkedHashMap<>();
                for (Map.Entry<String, EntryDto> ee : pe.getValue().entrySet()) {
                    EntryDto dto = ee.getValue();
                    entries.put(
                        OddhatchConstants.normalizeEntityId(ee.getKey()),
                        new BestiaryPlayerStats(dto.discovered(), dto.hatched(), dto.bred(), new LinkedHashSet<>(dto.variants()))
                    );
                }
                data.byPlayer.put(uuid, entries);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }

    private Map<String, Map<String, EntryDto>> toDtoMap() {
        Map<String, Map<String, EntryDto>> out = new LinkedHashMap<>();
        for (Map.Entry<UUID, Map<String, BestiaryPlayerStats>> pe : byPlayer.entrySet()) {
            Map<String, EntryDto> inner = new LinkedHashMap<>();
            for (Map.Entry<String, BestiaryPlayerStats> ee : pe.getValue().entrySet()) {
                BestiaryPlayerStats st = ee.getValue();
                inner.put(ee.getKey(), new EntryDto(st.isDiscovered(), st.getHatchedCount(), st.getBredCount(), List.copyOf(st.getUnlockedVariants())));
            }
            out.put(pe.getKey().toString(), inner);
        }
        return out;
    }

    public static BestiarySavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public Map<String, BestiaryPlayerStats> getPlayerStats(UUID playerUuid) {
        return byPlayer.computeIfAbsent(playerUuid, k -> new LinkedHashMap<>());
    }

    public void recordHatched(UUID playerUuid, String entityId, String variant) {
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        getPlayerStats(playerUuid).computeIfAbsent(norm, k -> new BestiaryPlayerStats()).recordHatched(variant);
        setDirty();
    }

    public void recordBred(UUID playerUuid, String entityId, String variant) {
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        getPlayerStats(playerUuid).computeIfAbsent(norm, k -> new BestiaryPlayerStats()).recordBred(variant);
        setDirty();
    }

    public void recordTamed(UUID playerUuid, String entityId, String variant) {
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        getPlayerStats(playerUuid).computeIfAbsent(norm, k -> new BestiaryPlayerStats()).recordTamed(variant);
        setDirty();
    }

    public static void syncToPlayer(ServerPlayer player, ServerLevel level, boolean openScreen) {
        Map<String, BestiaryPlayerStats> stats = get(level).getPlayerStats(player.getUUID());
        Map<String, BestiaryPlayerStats> copy = new LinkedHashMap<>();
        stats.forEach((k, v) -> copy.put(k, v.copy()));
        PlatformServices.getNetworkBridge().sendBestiarySync(player, copy, openScreen);
    }
}
