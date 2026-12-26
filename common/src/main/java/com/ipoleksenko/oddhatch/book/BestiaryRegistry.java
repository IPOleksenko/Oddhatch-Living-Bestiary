package com.ipoleksenko.oddhatch.book;

import com.ipoleksenko.oddhatch.api.OddhatchApi;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the live deduplicated Bestiary tabs from Minecraft's {@link BuiltInRegistries#ENTITY_TYPE}
 * across vanilla and loaded mods. Mods with no tameable mobs don't get a tab.
 */
public final class BestiaryRegistry {
    private BestiaryRegistry() {
    }

    public static List<BestiaryTabData> buildLiveTabs() {
        List<BestiaryRegistryCore.EntityCandidate> candidates = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (type.getCategory() == MobCategory.MISC) {
                // Allow vanilla bosses and giant even if misc-flagged in some versions
                Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                String idStr = key.toString();
                boolean isSpecial = com.ipoleksenko.oddhatch.OddhatchConstants.VANILLA_BOSSES.contains(idStr)
                    || com.ipoleksenko.oddhatch.OddhatchConstants.ENTITY_GIANT.equals(idStr)
                    || com.ipoleksenko.oddhatch.OddhatchConstants.SPECIAL_MISC_ENTITIES.contains(idStr)
                    || OddhatchApi.getMergedRule(idStr).isPresent();
                if (!isSpecial) {
                    continue;
                }
            }
            Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            boolean nativeTame = OddhatchApi.isNativeTameable(key);
            candidates.add(new BestiaryRegistryCore.EntityCandidate(key.toString(), nativeTame));
        }

        return BestiaryRegistryCore.buildTabs(
            candidates,
            OddhatchApi.getConfig(),
            OddhatchApi::getMergedRuleData
        );
    }
}
