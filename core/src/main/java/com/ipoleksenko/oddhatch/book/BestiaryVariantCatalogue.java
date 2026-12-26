package com.ipoleksenko.oddhatch.book;

import com.ipoleksenko.oddhatch.OddhatchConstants;

import java.util.List;
import java.util.Map;

/**
 * Built-in catalog of known coat/color/type variants for vanilla mobs,
 * extensible via API/datapack {@code variants}.
 */
public final class BestiaryVariantCatalogue {
    private static final Map<String, List<String>> VANILLA_VARIANTS = Map.ofEntries(
        Map.entry("minecraft:wolf", List.of("pale", "spotted", "snowy", "black", "ashen", "rusty", "woods", "chestnut", "striped")),
        Map.entry("minecraft:cat", List.of("tabby", "black", "red", "siamese", "british_shorthair", "calico", "persian", "ragdoll", "white", "jellie", "all_black")),
        Map.entry("minecraft:horse", List.of("white", "creamy", "chestnut", "brown", "black", "gray", "dark_brown")),
        Map.entry("minecraft:sheep", List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")),
        Map.entry("minecraft:rabbit", List.of("brown", "white", "black", "white_splotched", "gold", "salt", "evil")),
        Map.entry("minecraft:axolotl", List.of("lucy", "wild", "gold", "cyan", "blue")),
        Map.entry("minecraft:frog", List.of("temperate", "warm", "cold")),
        Map.entry("minecraft:llama", List.of("creamy", "white", "brown", "gray")),
        Map.entry("minecraft:trader_llama", List.of("creamy", "white", "brown", "gray")),
        Map.entry("minecraft:parrot", List.of("red_blue", "blue", "green", "yellow_blue", "gray")),
        Map.entry("minecraft:fox", List.of("red", "snow")),
        Map.entry("minecraft:mooshroom", List.of("red", "brown")),
        Map.entry("minecraft:panda", List.of("normal", "lazy", "worried", "playful", "brown", "weak", "aggressive")),
        Map.entry("minecraft:pig", List.of("temperate", "warm", "cold")),
        Map.entry("minecraft:cow", List.of("temperate", "warm", "cold")),
        Map.entry("minecraft:chicken", List.of("temperate", "warm", "cold")),
        Map.entry("minecraft:zombie", List.of("default")),
        Map.entry("minecraft:giant", List.of("giant_rare")),
        Map.entry("minecraft:ender_dragon", List.of("end_boss")),
        Map.entry("minecraft:wither", List.of("crafted_boss")),
        Map.entry("minecraft:warden", List.of("deep_dark_boss")),
        Map.entry("minecraft:guardian", List.of("monument")),
        Map.entry("minecraft:elder_guardian", List.of("monument_boss"))
    );

    private BestiaryVariantCatalogue() {
    }

    public static List<String> getDefaultVariants(String entityId) {
        return VANILLA_VARIANTS.getOrDefault(OddhatchConstants.normalizeEntityId(entityId), List.of("default"));
    }
}
