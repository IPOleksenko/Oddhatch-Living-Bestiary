package com.ipoleksenko.oddhatch.core.tamed;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Shared dynamic variant/coat applier used by BOTH {@code BestiaryEntityPreview} (client)
 * and {@code EggHatchService} (server) so any configured vanilla or modded variant applies identically.
 */
public final class DynamicVariantApplier {
    private static final Map<String, BiConsumer<LivingEntity, String>> CUSTOM_APPLIERS = new ConcurrentHashMap<>();

    private DynamicVariantApplier() {
    }

    public static void registerCustomApplier(Identifier entityId, BiConsumer<LivingEntity, String> applier) {
        if (entityId != null && applier != null) {
            CUSTOM_APPLIERS.put(entityId.toString(), applier);
        }
    }

    public static void apply(Level level, LivingEntity entity, String entityId, String variantKey) {
        if (entity == null || variantKey == null || variantKey.isBlank() || variantKey.equals("default")) {
            return;
        }
        BiConsumer<LivingEntity, String> custom = CUSTOM_APPLIERS.get(entityId);
        if (custom != null) {
            try {
                custom.accept(entity, variantKey);
                return;
            } catch (Throwable ignored) {
            }
        }
        if (variantKey.equals("end_boss") || variantKey.equals("crafted_boss")
            || variantKey.equals("deep_dark_boss") || variantKey.equals("monument")
            || variantKey.equals("monument_boss") || variantKey.equals("giant_rare")
            || variantKey.equals("giant_variant")) {
            return;
        }

        try {
            String lower = variantKey.toLowerCase(Locale.ROOT);
            switch (entityId) {
                case "minecraft:sheep" -> {
                    DyeColor color = DyeColor.byName(lower, DyeColor.WHITE);
                    if (entity instanceof Sheep sheep) {
                        sheep.setSheared(false);
                        sheep.setColor(color);
                    }
                    entity.setComponent(DataComponents.SHEEP_COLOR, color);
                }
                case "minecraft:horse" -> {
                    for (var v : net.minecraft.world.entity.animal.equine.Variant.values()) {
                        if (v.getSerializedName().equalsIgnoreCase(lower)) {
                            entity.setComponent(DataComponents.HORSE_VARIANT, v);
                            break;
                        }
                    }
                }
                case "minecraft:llama", "minecraft:trader_llama" -> {
                    for (var v : Llama.Variant.values()) {
                        if (v.name().equalsIgnoreCase(lower)) {
                            entity.setComponent(DataComponents.LLAMA_VARIANT, v);
                            break;
                        }
                    }
                }
                case "minecraft:rabbit" -> {
                    for (var v : Rabbit.Variant.values()) {
                        if (v.name().equalsIgnoreCase(lower)) {
                            entity.setComponent(DataComponents.RABBIT_VARIANT, v);
                            break;
                        }
                    }
                }
                case "minecraft:axolotl" -> {
                    for (var v : Axolotl.Variant.values()) {
                        if (v.name().equalsIgnoreCase(lower)) {
                            entity.setComponent(DataComponents.AXOLOTL_VARIANT, v);
                            break;
                        }
                    }
                }
                case "minecraft:parrot" -> {
                    for (var v : Parrot.Variant.values()) {
                        if (v.name().equalsIgnoreCase(lower)) {
                            entity.setComponent(DataComponents.PARROT_VARIANT, v);
                            break;
                        }
                    }
                }
                case "minecraft:fox" -> {
                    for (var v : Fox.Variant.values()) {
                        if (v.name().equalsIgnoreCase(lower)) {
                            entity.setComponent(DataComponents.FOX_VARIANT, v);
                            break;
                        }
                    }
                }
                case "minecraft:mooshroom" -> {
                    for (var v : MushroomCow.Variant.values()) {
                        if (v.name().equalsIgnoreCase(lower)) {
                            entity.setComponent(DataComponents.MOOSHROOM_VARIANT, v);
                            break;
                        }
                    }
                }
                case "minecraft:panda" -> {
                    if (entity instanceof Panda panda) {
                        for (var g : Panda.Gene.values()) {
                            if (g.name().equalsIgnoreCase(lower)) {
                                panda.setMainGene(g);
                                panda.setHiddenGene(g);
                                break;
                            }
                        }
                    }
                }
                case "minecraft:wolf" -> applyRegistryVariant(level, entity, Registries.WOLF_VARIANT, DataComponents.WOLF_VARIANT, lower);
                case "minecraft:cat" -> applyRegistryVariant(level, entity, Registries.CAT_VARIANT, DataComponents.CAT_VARIANT, lower);
                case "minecraft:frog" -> applyRegistryVariant(level, entity, Registries.FROG_VARIANT, DataComponents.FROG_VARIANT, lower);
                case "minecraft:pig" -> applyRegistryVariant(level, entity, Registries.PIG_VARIANT, DataComponents.PIG_VARIANT, lower);
                case "minecraft:cow" -> applyRegistryVariant(level, entity, Registries.COW_VARIANT, DataComponents.COW_VARIANT, lower);
                case "minecraft:chicken" -> applyRegistryVariant(level, entity, Registries.CHICKEN_VARIANT, DataComponents.CHICKEN_VARIANT, lower);
                default -> { }
            }
        } catch (Throwable ignored) {
        }
    }

    private static <T> void applyRegistryVariant(
        Level level,
        LivingEntity entity,
        ResourceKey<? extends Registry<T>> registryKey,
        DataComponentType<Holder<T>> componentType,
        String variantPath
    ) {
        var optReg = level.registryAccess().lookup(registryKey);
        if (optReg.isEmpty()) return;
        ResourceKey<T> targetKey = ResourceKey.create(registryKey, Identifier.fromNamespaceAndPath("minecraft", variantPath));
        optReg.get().get(targetKey).ifPresent(holder -> entity.setComponent(componentType, holder));
    }
}
