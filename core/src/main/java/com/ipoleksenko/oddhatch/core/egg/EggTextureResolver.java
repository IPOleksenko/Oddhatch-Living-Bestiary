package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EntityTameRuleData;
import com.ipoleksenko.oddhatch.api.TexturePrioritySource;

import java.util.Map;
import java.util.Optional;

/**
 * Picks the egg texture key in priority order: custom API/datapack texture,
 * built-in boss texture, then the default {@code oddhatch:default} texture.
 */
public final class EggTextureResolver {
    public record ResolvedTexture(String textureKey, TexturePrioritySource source) {
    }

    private static final Map<String, String> VANILLA_BOSS_TEXTURES = Map.of(
        OddhatchConstants.ENTITY_ENDER_DRAGON, OddhatchConstants.TEXTURE_BOSS_ENDER_DRAGON,
        OddhatchConstants.ENTITY_WITHER, OddhatchConstants.TEXTURE_BOSS_WITHER,
        OddhatchConstants.ENTITY_WARDEN, OddhatchConstants.TEXTURE_BOSS_WARDEN,
        OddhatchConstants.ENTITY_GUARDIAN, OddhatchConstants.TEXTURE_BOSS_GUARDIAN,
        OddhatchConstants.ENTITY_ELDER_GUARDIAN, OddhatchConstants.TEXTURE_BOSS_ELDER_GUARDIAN
    );

    private EggTextureResolver() {
    }

    public static ResolvedTexture resolve(String entityId, EntityTameRuleData rule) {
        if (rule != null) {
            Optional<String> custom = rule.eggTexture();
            if (custom.isPresent() && !custom.get().isBlank()) {
                return new ResolvedTexture(custom.get().trim(), TexturePrioritySource.CUSTOM_API_OR_DATAPACK);
            }
        }
        String norm = OddhatchConstants.normalizeEntityId(entityId);
        String bossTex = VANILLA_BOSS_TEXTURES.get(norm);
        if (bossTex != null) {
            return new ResolvedTexture(bossTex, TexturePrioritySource.VANILLA_BOSS_BUILTIN);
        }
        return new ResolvedTexture(OddhatchConstants.TEXTURE_DEFAULT, TexturePrioritySource.DEFAULT_BASE);
    }

    public static String resolveKey(String entityId, EntityTameRuleData rule) {
        return resolve(entityId, rule).textureKey();
    }

    /**
     * Maps a logical texture key (e.g. {@code oddhatch:boss/wither} or {@code modid:custom_egg})
     * to a concrete texture asset path suffix used in models and the Bestiary renderer.
     */
    public static String toBlockTextureResourcePath(String textureKey) {
        String key = (textureKey == null || textureKey.isBlank()) ? OddhatchConstants.TEXTURE_DEFAULT : textureKey.trim();
        return switch (key) {
            case OddhatchConstants.TEXTURE_DEFAULT -> "oddhatch:block/odd_egg_default";
            case OddhatchConstants.TEXTURE_BOSS_ENDER_DRAGON -> "oddhatch:block/odd_egg_ender_dragon";
            case OddhatchConstants.TEXTURE_BOSS_WITHER -> "oddhatch:block/odd_egg_wither";
            case OddhatchConstants.TEXTURE_BOSS_WARDEN -> "oddhatch:block/odd_egg_warden";
            case OddhatchConstants.TEXTURE_BOSS_GUARDIAN -> "oddhatch:block/odd_egg_guardian";
            case OddhatchConstants.TEXTURE_BOSS_ELDER_GUARDIAN -> "oddhatch:block/odd_egg_elder_guardian";
            default -> {
                String ns = OddhatchConstants.namespaceOf(key);
                String path = OddhatchConstants.pathOf(key);
                yield path.startsWith("block/") ? ns + ":" + path : ns + ":block/" + path;
            }
        };
    }

    /**
     * Maps a logical texture key to the item sprite/model variant key used in {@code items/odd_egg.json}.
     */
    public static String toItemModelVariant(String textureKey) {
        String key = (textureKey == null || textureKey.isBlank()) ? OddhatchConstants.TEXTURE_DEFAULT : textureKey.trim();
        return switch (key) {
            case OddhatchConstants.TEXTURE_BOSS_ENDER_DRAGON -> "ender_dragon";
            case OddhatchConstants.TEXTURE_BOSS_WITHER -> "wither";
            case OddhatchConstants.TEXTURE_BOSS_WARDEN -> "warden";
            case OddhatchConstants.TEXTURE_BOSS_GUARDIAN -> "guardian";
            case OddhatchConstants.TEXTURE_BOSS_ELDER_GUARDIAN -> "elder_guardian";
            default -> "default";
        };
    }

    public static Map<String, String> getVanillaBossTextures() {
        return VANILLA_BOSS_TEXTURES;
    }
}
