package com.ipoleksenko.oddhatch.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Dynamically detects which attributes actually vary across spawned individuals of an {@link EntityType}
 * (e.g., Horse/Donkey/Mule/Skeleton Horse/Zombie Horse health, speed, jump strength, or modded equivalents),
 * without hardcoded entity lists or world side effects.
 */
public final class VariableAttributeDetector {
    public record VariableAttr(String id, String label, double defaultValue, double minValue, double maxValue) {}

    private static final Map<String, List<VariableAttr>> CACHE = new HashMap<>();
    private static ClientLevel cachedLevel = null;

    private VariableAttributeDetector() {
    }

    public static void clearCache() {
        CACHE.clear();
        cachedLevel = null;
    }

    public static List<VariableAttr> detect(String entityId) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || entityId == null || entityId.isBlank()) {
            return List.of();
        }
        if (cachedLevel != level) {
            clearCache();
            cachedLevel = level;
        }
        return CACHE.computeIfAbsent(entityId, id -> computeFor(level, id));
    }

    private static List<VariableAttr> computeFor(ClientLevel level, String entityId) {
        Optional<EntityType<?>> optType = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(entityId));
        if (optType.isEmpty()) {
            return List.of();
        }
        EntityType<?> type = optType.get();

        Map<String, double[]> minMax = new HashMap<>(); // [min, max, first]
        Map<String, String> labels = new HashMap<>();
        Map<String, Attribute> attrObjs = new HashMap<>();

        try {
            // 1) Sample 6 fresh unadded instances to catch constructor-randomized stats
            LivingEntity sample = null;
            for (int i = 0; i < 6; i++) {
                Entity created = type.create(level, EntitySpawnReason.COMMAND);
                if (!(created instanceof LivingEntity living)) {
                    if (created != null) created.discard();
                    return List.of();
                }
                recordSnapshot(living, minMax, labels, attrObjs);
                if (sample == null) {
                    sample = living;
                } else {
                    living.discard();
                }
            }

            // 2) If this entity hierarchy defines randomizeAttributes(RandomSource)
            //    (e.g. AbstractHorse subclasses or modded equivalents), sample it safely 24 times!
            Method randomize = findRandomizeAttributes(sample.getClass());
            if (randomize != null) {
                randomize.setAccessible(true);
                for (int i = 0; i < 24; i++) {
                    try {
                        randomize.invoke(sample, RandomSource.create(1000L + i * 7919L));
                        recordSnapshot(sample, minMax, labels, attrObjs);
                    } catch (Throwable ignored) {
                    }
                }
            }
            sample.discard();
        } catch (Throwable ignored) {
            return List.of();
        }

        List<VariableAttr> result = new ArrayList<>();
        for (Map.Entry<String, double[]> entry : minMax.entrySet()) {
            double[] mm = entry.getValue();
            if (Math.abs(mm[1] - mm[0]) > 1e-6) {
                Attribute attr = attrObjs.get(entry.getKey());
                double safeMin = attr.sanitizeValue(Math.max(0.0, mm[0] * 0.5));
                double safeMax = attr.sanitizeValue(Math.max(mm[1] * 2.5, mm[1] + 1.0));
                double mid = Math.round(((mm[0] + mm[1]) * 0.5) * 1000.0) / 1000.0;
                result.add(new VariableAttr(entry.getKey(), labels.get(entry.getKey()), mid, safeMin, safeMax));
            }
        }
        result.sort(Comparator.comparing(VariableAttr::id));
        return result;
    }

    private static void recordSnapshot(
        LivingEntity living,
        Map<String, double[]> minMax,
        Map<String, String> labels,
        Map<String, Attribute> attrObjs
    ) {
        var map = living.getAttributes();
        for (var entry : BuiltInRegistries.ATTRIBUTE.entrySet()) {
            Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.wrapAsHolder(entry.getValue());
            if (!map.hasAttribute(holder)) continue;
            AttributeInstance inst = map.getInstance(holder);
            if (inst == null) continue;
            double v = inst.getBaseValue();
            if (!Double.isFinite(v)) continue;
            String id = entry.getKey().identifier().toString();
            double[] mm = minMax.get(id);
            if (mm == null) {
                minMax.put(id, new double[]{v, v});
                labels.put(id, Component.translatable(entry.getValue().getDescriptionId()).getString());
                attrObjs.put(id, entry.getValue());
            } else {
                if (v < mm[0]) mm[0] = v;
                if (v > mm[1]) mm[1] = v;
            }
        }
    }

    private static Method findRandomizeAttributes(Class<?> cls) {
        Class<?> cur = cls;
        while (cur != null && cur != LivingEntity.class && cur != Object.class) {
            try {
                return cur.getDeclaredMethod("randomizeAttributes", RandomSource.class);
            } catch (NoSuchMethodException ignored) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }
}
