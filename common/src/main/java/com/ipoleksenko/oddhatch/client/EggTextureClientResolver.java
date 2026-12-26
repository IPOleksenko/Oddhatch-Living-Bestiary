package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.core.egg.EggTextureResolver;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves custom third-party {@code egg_texture} keys cleanly across BOTH {@code textures/item/}
 * and {@code textures/block/} so a mod only needs to provide one texture for world block and GUI icons.
 */
public final class EggTextureClientResolver {
    private static final Map<String, Identifier> ICON_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Identifier> BLOCK_CACHE = new ConcurrentHashMap<>();

    private EggTextureClientResolver() {
    }

    public static void clearCache() {
        ICON_CACHE.clear();
        BLOCK_CACHE.clear();
    }

    public static Identifier resolveIconTexture(String textureKey) {
        String key = textureKey == null ? "" : textureKey;
        return ICON_CACHE.computeIfAbsent(key, k -> {
            if (k.contains(":") && !k.startsWith("oddhatch:")) {
                String ns = k.substring(0, k.indexOf(':'));
                String p = k.substring(k.indexOf(':') + 1).replace('/', '_');
                Identifier itemPath = Identifier.fromNamespaceAndPath(ns, "textures/item/" + p + ".png");
                Identifier blockPath = Identifier.fromNamespaceAndPath(ns, "textures/block/" + p + ".png");
                if (resourceExists(itemPath)) return itemPath;
                if (resourceExists(blockPath)) return blockPath;
                return Identifier.fromNamespaceAndPath("oddhatch", "textures/item/odd_egg_default.png");
            }
            String variant = EggTextureResolver.toItemModelVariant(k);
            return Identifier.fromNamespaceAndPath("oddhatch", "textures/item/odd_egg_" + variant + ".png");
        });
    }

    public static Identifier resolveBlockTexture(String textureKey) {
        String key = textureKey == null ? "" : textureKey;
        return BLOCK_CACHE.computeIfAbsent(key, k -> {
            if (k.contains(":") && !k.startsWith("oddhatch:")) {
                String ns = k.substring(0, k.indexOf(':'));
                String p = k.substring(k.indexOf(':') + 1).replace('/', '_');
                Identifier blockPath = Identifier.fromNamespaceAndPath(ns, "textures/block/" + p + ".png");
                Identifier itemPath = Identifier.fromNamespaceAndPath(ns, "textures/item/" + p + ".png");
                if (resourceExists(blockPath)) return blockPath;
                if (resourceExists(itemPath)) return itemPath;
                return Identifier.fromNamespaceAndPath("oddhatch", "textures/block/odd_egg_default.png");
            }
            String texPath = EggTextureResolver.toBlockTextureResourcePath(k);
            return Identifier.parse(texPath.replace(":block/", ":textures/block/") + ".png");
        });
    }

    private static boolean resourceExists(Identifier id) {
        try {
            return Minecraft.getInstance().getResourceManager().getResource(id).isPresent();
        } catch (Throwable ignored) {
            return false;
        }
    }
}
