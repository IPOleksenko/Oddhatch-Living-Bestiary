package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;
import java.util.UUID;

/**
 * BlockEntity storing incubation state for a placed Odd Egg.
 * Uses Minecraft 26.x {@link ValueInput}/{@link ValueOutput} serialization.
 */
public class StrangeEggBlockEntity extends StrangeEggBlockEntityCompat {
    private static final String KEY_DIMENSION = "dimension";
    private static final String KEY_BIOME = "biome";
    private static final String KEY_ENTITY = "resolved_entity";
    private static final String KEY_ORIGIN = "origin_type";
    private static final String KEY_PROGRESS = "hatch_progress";
    private static final String KEY_DURATION = "hatch_duration";
    private static final String KEY_TEXTURE = "texture_key";
    private static final String KEY_VARIANT = "variant_hint";
    private static final String KEY_OWNER = "owner_uuid";

    private OddEggData eggData = OddEggData.DEFAULT;
    private UUID ownerUuid;
    private boolean isCreativeEgg = false;
    private int clientTickCounter = 0;
    private double fractionalProgress = 0.0;
    private int conditionScanCooldown = 0;
    private IncubationConditionResult.Rating conditionRating = IncubationConditionResult.Rating.GOOD;
    private double speedMultiplier = 1.0;
    private String conditionHintKey = "oddhatch.condition.neutral";

    public IncubationConditionResult.Rating getConditionRating() { return conditionRating; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public String getConditionHintKey() { return conditionHintKey; }

    public StrangeEggBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public OddEggData getEggData() {
        return eggData;
    }

    public void setEggData(OddEggData data) {
        this.eggData = data == null ? OddEggData.DEFAULT : data;
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
        setChanged();
    }

    public boolean isCreativeEgg() {
        return isCreativeEgg;
    }

    public void setCreativeEgg(boolean creative) {
        this.isCreativeEgg = creative;
        setChanged();
    }

    public int getClientTickCounter() {
        return clientTickCounter;
    }

    public void advanceClientTick() {
        clientTickCounter++;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StrangeEggBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        OddEggData current = be.eggData;

        // Safety: if entity was opted-out after egg creation, halt incubation cleanly.
        if (!OddhatchApi.isTameable(current.resolvedEntity())) {
            return;
        }

        if (--be.conditionScanCooldown <= 0) {
            be.conditionScanCooldown = 40;
            IncubationConditionResult res = IncubationEnvironmentSampler.evaluateAt(serverLevel, pos, current, false);
            be.conditionRating = res.rating();
            be.speedMultiplier = res.speedMultiplier();
            be.conditionHintKey = res.hintKey();
        }

        be.fractionalProgress += be.speedMultiplier;
        int whole = (int) Math.floor(be.fractionalProgress);
        if (whole >= 1) {
            be.fractionalProgress -= whole;
            be.eggData = current.withProgress(current.hatchProgress() + whole);
        }

        int next = be.eggData.hatchProgress();
        if (serverLevel.getGameTime() % 100 == 0) {
            be.setChanged();
            serverLevel.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            if (be.conditionRating == IncubationConditionResult.Rating.POOR) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.01);
            } else if (next >= current.hatchDuration() * 0.75f || be.conditionRating == IncubationConditionResult.Rating.OPTIMAL) {
                serverLevel.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.02);
            }
        }

        if (be.eggData.isReadyToHatch()) {
            EggHatchService.tryHatch(serverLevel, pos, be);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        saveEggDataFields(out, eggData);
        out.putBoolean("is_creative_egg", isCreativeEgg);
        if (ownerUuid != null) {
            out.putString(KEY_OWNER, ownerUuid.toString());
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.eggData = loadEggDataFields(in, OddhatchApi.getConfig().normalHatchTicks);
        this.isCreativeEgg = in.getBooleanOr("is_creative_egg", false);
        in.getString(KEY_OWNER).ifPresent(raw -> {
            try {
                this.ownerUuid = UUID.fromString(raw);
            } catch (IllegalArgumentException ignored) {
                this.ownerUuid = null;
            }
        });
    }

    /** Writes every {@link OddEggData} field, including creative egg overrides. */
    public static void saveEggDataFields(ValueOutput out, OddEggData data) {
        saveEggDataFields(out, "", data);
    }

    public static void saveEggDataFields(ValueOutput out, String prefix, OddEggData data) {
        out.putString(prefix + KEY_DIMENSION, data.dimension().toString());
        out.putString(prefix + KEY_BIOME, data.biome().toString());
        out.putString(prefix + KEY_ENTITY, data.resolvedEntity().toString());
        out.putString(prefix + KEY_ORIGIN, data.originType().getSerializedName());
        out.putInt(prefix + KEY_PROGRESS, data.hatchProgress());
        out.putInt(prefix + KEY_DURATION, data.hatchDuration());
        out.putString(prefix + KEY_TEXTURE, data.textureKey());
        data.variantHint().ifPresent(v -> out.putString(prefix + KEY_VARIANT, v));
        out.putBoolean(prefix + "start_tamed", data.startTamed());
        data.startingScaleOverride().ifPresent(s -> out.putFloat(prefix + "starting_scale_override", s));
        if (!data.attributeOverrides().isEmpty()) {
            com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
            data.attributeOverrides().forEach(obj::addProperty);
            out.putString(prefix + "attribute_overrides", obj.toString());
        }
    }

    /** Shared deserializer matching {@link #saveEggDataFields(ValueOutput, String, OddEggData)}. */
    public static OddEggData loadEggDataFields(ValueInput in, int defaultDuration) {
        return loadEggDataFields(in, "", defaultDuration);
    }

    public static OddEggData loadEggDataFields(ValueInput in, String prefix, int defaultDuration) {
        Identifier dim = Identifier.parse(in.getStringOr(prefix + KEY_DIMENSION, OddEggData.DEFAULT_DIM.toString()));
        Identifier biome = Identifier.parse(in.getStringOr(prefix + KEY_BIOME, OddEggData.DEFAULT_BIOME.toString()));
        Identifier entity = Identifier.parse(in.getStringOr(prefix + KEY_ENTITY, OddEggData.DEFAULT_ENTITY.toString()));
        EggOriginType origin = EggOriginType.fromSerialized(in.getStringOr(prefix + KEY_ORIGIN, "natural"));
        int progress = in.getIntOr(prefix + KEY_PROGRESS, 0);
        int duration = in.getIntOr(prefix + KEY_DURATION, defaultDuration);
        String tex = in.getStringOr(prefix + KEY_TEXTURE, EggTextureResolver.resolveKey(entity.toString(), OddhatchApi.getMergedRuleData(entity.toString())));
        Optional<String> variant = in.getString(prefix + KEY_VARIANT).filter(s -> !s.isBlank());
        boolean startTamed = in.getBooleanOr(prefix + "start_tamed", false);
        float sc = in.getFloatOr(prefix + "starting_scale_override", -1.0f);
        Optional<Float> startScale = sc > 0.0f ? Optional.of(sc) : Optional.empty();
        java.util.Map<String, Double> overrides = new java.util.LinkedHashMap<>();
        in.getString(prefix + "attribute_overrides").ifPresent(raw -> {
            try {
                var obj = com.google.gson.JsonParser.parseString(raw).getAsJsonObject();
                obj.entrySet().forEach(e -> overrides.put(e.getKey(), e.getValue().getAsDouble()));
            } catch (Throwable ignored) {
            }
        });
        return new OddEggData(dim, biome, entity, origin, progress, duration, tex, variant, overrides, startTamed, startScale);
    }

    @Override
    protected void fillUpdateTag(CompoundTag tag) {
        fillEggUpdateTagFields(tag, eggData, isCreativeEgg);
    }

    public static void fillEggUpdateTagFields(CompoundTag tag, OddEggData data, boolean creative) {
        tag.putString(KEY_DIMENSION, data.dimension().toString());
        tag.putString(KEY_BIOME, data.biome().toString());
        tag.putString(KEY_ENTITY, data.resolvedEntity().toString());
        tag.putString(KEY_ORIGIN, data.originType().getSerializedName());
        tag.putInt(KEY_PROGRESS, data.hatchProgress());
        tag.putInt(KEY_DURATION, data.hatchDuration());
        tag.putString(KEY_TEXTURE, data.textureKey());
        data.variantHint().ifPresent(v -> tag.putString(KEY_VARIANT, v));
        tag.putBoolean("start_tamed", data.startTamed());
        tag.putBoolean("is_creative_egg", creative);
        data.startingScaleOverride().ifPresent(s -> tag.putFloat("starting_scale_override", s));
        if (!data.attributeOverrides().isEmpty()) {
            com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
            data.attributeOverrides().forEach(obj::addProperty);
            tag.putString("attribute_overrides", obj.toString());
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
