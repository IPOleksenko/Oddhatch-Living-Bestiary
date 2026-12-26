package com.ipoleksenko.oddhatch.book;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Giant;

import java.util.Locale;

/**
 * Best-effort variant/coat extractor for vanilla entities (with graceful fallback to {@code "default"}).
 */
public final class VariantExtractor {
    private VariantExtractor() {
    }

    public static String extractVariantKey(Entity entity) {
        if (entity == null) {
            return "default";
        }
        try {
            if (entity instanceof Giant) {
                return "giant_rare";
            }
            if (entity instanceof Sheep sheep) {
                return sheep.getColor().getSerializedName();
            }
            if (entity instanceof Horse horse) {
                return horse.getVariant().getSerializedName();
            }
            if (entity instanceof Llama llama) {
                return llama.getVariant().getSerializedName();
            }
            if (entity instanceof Rabbit rabbit) {
                return rabbit.getVariant().getSerializedName();
            }
            if (entity instanceof Axolotl axolotl) {
                return axolotl.getVariant().getSerializedName();
            }
            if (entity instanceof Parrot parrot) {
                return parrot.getVariant().getSerializedName();
            }
            if (entity instanceof Fox fox) {
                return fox.getVariant().getSerializedName();
            }
            if (entity instanceof Panda panda) {
                return panda.getVariant().getSerializedName();
            }
            if (entity instanceof Wolf wolf) {
                var wolfVar = wolf.get(DataComponents.WOLF_VARIANT);
                return wolfVar == null ? "pale" : wolfVar.unwrapKey().map(k -> k.identifier().getPath()).orElse("pale");
            }
            if (entity instanceof Cat cat) {
                return cat.getVariant().unwrapKey().map(k -> k.identifier().getPath()).orElse("tabby");
            }
            if (entity instanceof Frog frog) {
                return frog.getVariant().unwrapKey().map(k -> k.identifier().getPath()).orElse("temperate");
            }
            if (entity instanceof MushroomCow mooshroom) {
                return mooshroom.getVariant().getSerializedName();
            }
            if (entity instanceof Pig pig) {
                return pig.getVariant().unwrapKey().map(k -> k.identifier().getPath()).orElse("temperate");
            }
            if (entity instanceof Cow cow) {
                return cow.getVariant().unwrapKey().map(k -> k.identifier().getPath()).orElse("temperate");
            }
            if (entity instanceof Chicken chicken) {
                return chicken.getVariant().unwrapKey().map(k -> k.identifier().getPath()).orElse("temperate");
            }
        } catch (Throwable ignored) {
            // Version/mod variant differences safely fall back to "default"
        }
        return "default";
    }

    public static String formatVariantLabel(String variantKey) {
        if (variantKey == null || variantKey.isBlank()) return "Default";
        String spaced = variantKey.replace('_', ' ');
        return spaced.substring(0, 1).toUpperCase(Locale.ROOT) + spaced.substring(1);
    }
}
