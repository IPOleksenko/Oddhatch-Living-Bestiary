package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.OddhatchCommon;
import com.ipoleksenko.oddhatch.core.tamed.DynamicVariantApplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * Renders live 3D entity models (and darkened shadow silhouettes) dynamically inside the Living Bestiary
 * and Creative Odd Egg screens for vanilla and modded entities in {@link BuiltInRegistries#ENTITY_TYPE}.
 * Every mesh comes from Minecraft's {@link EntityRenderDispatcher}.
 */
public final class BestiaryEntityPreview {
    private static final Map<String, Entity> CACHE = new HashMap<>();
    private static final Map<String, Boolean> FAILED = new HashMap<>();
    private static ClientLevel cachedLevel = null;
    private static int loggedFailures = 0;
    private static int nextPreviewId = -10000;

    private BestiaryEntityPreview() {
    }

    /** Allows third-party mods to apply custom coat/variant state to both GUI previews and hatched entities. */
    public static void registerVariantApplier(Identifier entityId, BiConsumer<LivingEntity, String> applier) {
        DynamicVariantApplier.registerCustomApplier(entityId, applier);
    }

    public static void clearCache() {
        CACHE.clear();
        FAILED.clear();
        cachedLevel = null;
    }

    /** Exposes a cached preview entity so {@code CreativeOddEggScreen} can inspect its live attributes dynamically. */
    public static Entity getPreviewEntity(String entityId, String variantKey) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        if (cachedLevel != mc.level) {
            clearCache();
            cachedLevel = mc.level;
        }
        return getOrCreatePreviewEntity(mc.level, entityId, variantKey);
    }

    public static boolean renderEntityInBox(
        GuiGraphicsExtractor g,
        String entityId,
        String variantKey,
        int x0, int y0, int x1, int y1,
        float yawDeg,
        float pitchDeg,
        boolean silhouette
    ) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || x1 <= x0 || y1 <= y0) {
            return false;
        }
        if (cachedLevel != level) {
            clearCache();
            cachedLevel = level;
        }

        Entity entity = getOrCreatePreviewEntity(level, entityId, variantKey);
        if (entity == null) {
            return false;
        }

        try {
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            EntityRenderState state = dispatcher.extractEntity(entity, 0.0f);
            if (state == null) {
                return false;
            }

            state.nameTag = null;
            state.nameTagAttachment = null;
            state.shadowRadius = 0.0f;
            state.shadowPieces.clear();
            state.displayFireAnimation = false;
            state.lightCoords = silhouette ? 0 : 0xF000F0;

            if (state instanceof SilhouetteStateAccess access) {
                access.oddhatch$setSilhouette(silhouette);
            }

            float boxW = x1 - x0;
            float boxH = y1 - y0;
            float bbW = Math.max(0.55f, state.boundingBoxWidth);
            float bbH = Math.max(0.55f, state.boundingBoxHeight);

            // Account for 3/4 rotation diagonal width + visual head/ears/wings overhang above physics hitbox
            float effectiveW = bbW * 1.45f;
            float effectiveH = (bbW > 3.5f ? Math.max(bbH * 1.35f, bbW * 0.65f) : bbH * 1.35f) + 0.15f;
            float scale = Math.min((boxW * 0.84f) / effectiveW, (boxH * 0.84f) / effectiveH);
            scale = Math.max(1.0f, Math.min(scale, 42.0f));

            float pitchRad = pitchDeg * ((float) Math.PI / 180.0f);
            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
            Quaternionf cameraAngle = new Quaternionf().rotateX(pitchRad);
            pose.mul(cameraAngle);

            if (state instanceof LivingEntityRenderState ls) {
                ls.bodyRot = 180.0f + yawDeg;
                ls.yRot = 0.0f;
                ls.xRot = 0.0f;
                ls.walkAnimationPos = 0.0f;
                ls.walkAnimationSpeed = 0.0f;
                ls.ageInTicks = 0.0f;
            }

            Vector3f translation = new Vector3f(0.0f, state.boundingBoxHeight * 0.56f, 0.0f);
            g.entity(state, scale, translation, pose, cameraAngle, x0, y0, x1, y1);
            return true;
        } catch (Throwable t) {
            if (loggedFailures < 5) {
                loggedFailures++;
                OddhatchCommon.LOGGER.warn("[BestiaryPreview] Render failed for {}|{}: {}", entityId, variantKey, t.toString(), t);
            }
            return false;
        }
    }

    private static Entity getOrCreatePreviewEntity(ClientLevel level, String entityId, String variantKey) {
        String safeVariant = (variantKey == null || variantKey.isBlank()) ? "default" : variantKey;
        String resolvedId = (entityId.equals("minecraft:zombie") && safeVariant.equals("giant_variant"))
            ? "minecraft:giant" : entityId;

        String cacheKey = resolvedId + "|" + safeVariant;
        if (FAILED.containsKey(cacheKey)) {
            return null;
        }
        Entity existing = CACHE.get(cacheKey);
        if (existing != null) {
            return existing;
        }

        try {
            Identifier id = Identifier.parse(resolvedId);
            Optional<EntityType<?>> optType = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
            if (optType.isEmpty()) {
                FAILED.put(cacheKey, Boolean.TRUE);
                return null;
            }
            Entity created = optType.get().create(level, EntitySpawnReason.COMMAND);
            if (!(created instanceof LivingEntity living)) {
                FAILED.put(cacheKey, Boolean.TRUE);
                return null;
            }
            living.setId(--nextPreviewId);
            living.setSilent(true);
            living.setNoGravity(true);
            DynamicVariantApplier.apply(level, living, resolvedId, safeVariant);
            CACHE.put(cacheKey, living);
            return living;
        } catch (Throwable t) {
            FAILED.put(cacheKey, Boolean.TRUE);
            if (loggedFailures < 5) {
                loggedFailures++;
                OddhatchCommon.LOGGER.warn("[BestiaryPreview] Entity creation failed for {}: {}", cacheKey, t.toString(), t);
            }
            return null;
        }
    }
}
