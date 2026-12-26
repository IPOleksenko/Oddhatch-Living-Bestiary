package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddEggSpec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable Minecraft {@code DataComponent} payload ({@code oddhatch:egg_data})
 * transferred verbatim between {@link OddEggItem}, {@link CreativeOddEggItem}, and {@link StrangeEggBlockEntity}.
 */
public record OddEggData(
    Identifier dimension,
    Identifier biome,
    Identifier resolvedEntity,
    EggOriginType originType,
    int hatchProgress,
    int hatchDuration,
    String textureKey,
    Optional<String> variantHint,
    Map<String, Double> attributeOverrides,
    boolean startTamed,
    Optional<Float> startingScaleOverride
) {
    public static final Identifier DEFAULT_DIM = Identifier.fromNamespaceAndPath("minecraft", "overworld");
    public static final Identifier DEFAULT_BIOME = Identifier.fromNamespaceAndPath("minecraft", "plains");
    public static final Identifier DEFAULT_ENTITY = Identifier.fromNamespaceAndPath("minecraft", "pig");

    public static final OddEggData DEFAULT = new OddEggData(
        DEFAULT_DIM,
        DEFAULT_BIOME,
        DEFAULT_ENTITY,
        EggOriginType.NATURAL,
        0,
        24000,
        OddhatchConstants.TEXTURE_DEFAULT,
        Optional.empty(),
        Map.of(),
        false,
        Optional.empty()
    );

    /** Backwards-compatible 8-arg constructor for existing callers. */
    public OddEggData(
        Identifier dimension,
        Identifier biome,
        Identifier resolvedEntity,
        EggOriginType originType,
        int hatchProgress,
        int hatchDuration,
        String textureKey,
        Optional<String> variantHint
    ) {
        this(dimension, biome, resolvedEntity, originType, hatchProgress, hatchDuration, textureKey, variantHint, Map.of(), false, Optional.empty());
    }

    public static final Codec<OddEggData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Identifier.CODEC.optionalFieldOf("dimension", DEFAULT_DIM).forGetter(OddEggData::dimension),
        Identifier.CODEC.optionalFieldOf("biome", DEFAULT_BIOME).forGetter(OddEggData::biome),
        Identifier.CODEC.optionalFieldOf("resolved_entity", DEFAULT_ENTITY).forGetter(OddEggData::resolvedEntity),
        Codec.STRING.xmap(EggOriginType::fromSerialized, EggOriginType::getSerializedName)
            .optionalFieldOf("origin_type", EggOriginType.NATURAL).forGetter(OddEggData::originType),
        Codec.INT.optionalFieldOf("hatch_progress", 0).forGetter(OddEggData::hatchProgress),
        Codec.INT.optionalFieldOf("hatch_duration", 24000).forGetter(OddEggData::hatchDuration),
        Codec.STRING.optionalFieldOf("texture_key", OddhatchConstants.TEXTURE_DEFAULT).forGetter(OddEggData::textureKey),
        Codec.STRING.optionalFieldOf("variant_hint").forGetter(OddEggData::variantHint),
        Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("attribute_overrides", Map.of()).forGetter(OddEggData::attributeOverrides),
        Codec.BOOL.optionalFieldOf("start_tamed", false).forGetter(OddEggData::startTamed),
        Codec.FLOAT.optionalFieldOf("starting_scale_override").forGetter(OddEggData::startingScaleOverride)
    ).apply(instance, OddEggData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, OddEggData> STREAM_CODEC = StreamCodec.of(
        (buf, data) -> {
            Identifier.STREAM_CODEC.encode(buf, data.dimension);
            Identifier.STREAM_CODEC.encode(buf, data.biome);
            Identifier.STREAM_CODEC.encode(buf, data.resolvedEntity);
            ByteBufCodecs.STRING_UTF8.encode(buf, data.originType.getSerializedName());
            ByteBufCodecs.VAR_INT.encode(buf, data.hatchProgress);
            ByteBufCodecs.VAR_INT.encode(buf, data.hatchDuration);
            ByteBufCodecs.STRING_UTF8.encode(buf, data.textureKey);
            ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).encode(buf, data.variantHint);
            ByteBufCodecs.VAR_INT.encode(buf, data.attributeOverrides.size());
            data.attributeOverrides.forEach((k, v) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, k);
                ByteBufCodecs.DOUBLE.encode(buf, v);
            });
            ByteBufCodecs.BOOL.encode(buf, data.startTamed);
            ByteBufCodecs.optional(ByteBufCodecs.FLOAT).encode(buf, data.startingScaleOverride);
        },
        buf -> {
            Identifier dim = Identifier.STREAM_CODEC.decode(buf);
            Identifier biome = Identifier.STREAM_CODEC.decode(buf);
            Identifier ent = Identifier.STREAM_CODEC.decode(buf);
            EggOriginType orig = EggOriginType.fromSerialized(ByteBufCodecs.STRING_UTF8.decode(buf));
            int prog = ByteBufCodecs.VAR_INT.decode(buf);
            int dur = ByteBufCodecs.VAR_INT.decode(buf);
            String tex = ByteBufCodecs.STRING_UTF8.decode(buf);
            Optional<String> var = ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF8).decode(buf);
            int count = ByteBufCodecs.VAR_INT.decode(buf);
            Map<String, Double> attrs = new LinkedHashMap<>();
            for (int i = 0; i < count; i++) {
                attrs.put(ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.DOUBLE.decode(buf));
            }
            boolean tamed = ByteBufCodecs.BOOL.decode(buf);
            Optional<Float> scale = ByteBufCodecs.optional(ByteBufCodecs.FLOAT).decode(buf);
            return new OddEggData(dim, biome, ent, orig, prog, dur, tex, var, attrs, tamed, scale);
        }
    );

    public OddEggData {
        dimension = dimension == null ? DEFAULT_DIM : dimension;
        biome = biome == null ? DEFAULT_BIOME : biome;
        resolvedEntity = resolvedEntity == null ? DEFAULT_ENTITY : resolvedEntity;
        originType = originType == null ? EggOriginType.NATURAL : originType;
        hatchDuration = Math.max(1, hatchDuration);
        hatchProgress = Math.max(0, Math.min(hatchProgress, hatchDuration));
        textureKey = (textureKey == null || textureKey.isBlank()) ? OddhatchConstants.TEXTURE_DEFAULT : textureKey;
        variantHint = variantHint == null ? Optional.empty() : variantHint.filter(s -> !s.isBlank());
        attributeOverrides = attributeOverrides == null || attributeOverrides.isEmpty()
            ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(attributeOverrides));
        startingScaleOverride = startingScaleOverride == null ? Optional.empty()
            : startingScaleOverride.map(s -> Math.max(0.15f, Math.min(1.0f, s)));
    }

    public OddEggData withProgress(int progress) {
        return new OddEggData(dimension, biome, resolvedEntity, originType, progress, hatchDuration, textureKey, variantHint, attributeOverrides, startTamed, startingScaleOverride);
    }

    public OddEggData withResolvedEntity(Identifier entityId, String newTextureKey, int newDuration) {
        return new OddEggData(dimension, biome, entityId, originType, hatchProgress, newDuration, newTextureKey, variantHint, attributeOverrides, startTamed, startingScaleOverride);
    }

    public boolean isReadyToHatch() {
        return hatchProgress >= hatchDuration;
    }

    public float progressFraction() {
        return Math.min(1.0f, (float) hatchProgress / (float) hatchDuration);
    }

    public OddEggSpec toSpec() {
        return new OddEggSpec(
            dimension.toString(),
            biome.toString(),
            resolvedEntity.toString(),
            originType,
            hatchProgress,
            hatchDuration,
            textureKey,
            variantHint.orElse(null)
        );
    }

    public static OddEggData fromSpec(OddEggSpec spec) {
        return new OddEggData(
            Identifier.parse(spec.dimension()),
            Identifier.parse(spec.biome()),
            Identifier.parse(spec.resolvedEntity()),
            spec.originType(),
            spec.hatchProgress(),
            spec.hatchDuration(),
            spec.textureKey(),
            Optional.ofNullable(spec.variantHint())
        );
    }

    public static OddEggData forBoss(Identifier entityId, EggOriginType origin, Identifier dim, Identifier biome, String textureKey, int hatchTicks) {
        return new OddEggData(dim, biome, entityId, origin, 0, Math.max(20, hatchTicks), textureKey, Optional.empty());
    }
}
