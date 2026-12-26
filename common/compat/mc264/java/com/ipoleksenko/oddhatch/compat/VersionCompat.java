package com.ipoleksenko.oddhatch.compat;

import com.ipoleksenko.oddhatch.client.LivingBestiaryScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Era compatibility helper for Minecraft 26.4+.
 */
public final class VersionCompat {
    private VersionCompat() {
    }

    public static BlockBehaviour.Properties eggBlockProps(BlockBehaviour.Properties p) {
        return p.sound(BlockSoundSets.BONE_BLOCK).pushReaction(PushReaction.POPPED);
    }

    public static BlockBehaviour.Properties bushBlockProps(BlockBehaviour.Properties p) {
        return p.sound(BlockSoundSets.SWEET_BERRY_BUSH).pushReaction(PushReaction.POPPED);
    }

    public static List<com.ipoleksenko.oddhatch.config.MobSpawnWeight> extractSpawns(Biome biome) {
        List<com.ipoleksenko.oddhatch.config.MobSpawnWeight> weights = new ArrayList<>();
        MobSpawnSettings settings = biome.getAttributes()
            .applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
        for (MobCategory category : MobCategory.values()) {
            if (category == MobCategory.MISC) continue;
            WeightedList<MobSpawnSettings.SpawnerData> list = settings.getMobsToSpawn(category);
            for (Weighted<MobSpawnSettings.SpawnerData> entry : list.unwrap()) {
                MobSpawnSettings.SpawnerData sd = entry.value();
                Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(sd.type());
                Set<String> tags = sd.type().builtInRegistryHolder().tags()
                    .map(t -> "#" + t.location())
                    .collect(Collectors.toSet());
                weights.add(new com.ipoleksenko.oddhatch.config.MobSpawnWeight(entityId.toString(), entry.weight(), tags));
            }
        }
        return weights;
    }

    public static void openBestiaryScreen() {
        Minecraft.getInstance().gui.setScreen(new LivingBestiaryScreen());
    }

    public static void openCreativeEggScreen(com.ipoleksenko.oddhatch.core.egg.OddEggData currentData) {
        Minecraft.getInstance().gui.setScreen(new com.ipoleksenko.oddhatch.client.CreativeOddEggScreen(currentData));
    }

    public static void rotatePoseX(PoseStack poseStack, float radians) {
        poseStack.rotate(com.mojang.math.Axis.XP.rotation(radians));
    }

    public static void rotatePoseZ(PoseStack poseStack, float radians) {
        poseStack.rotate(com.mojang.math.Axis.ZP.rotation(radians));
    }

    public static com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState sampleLocalBossRideInput() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState.EMPTY;
        }
        boolean noScreen = mc.gui.screen() == null;
        var keys = mc.player.input.keyPresses;
        float fwd = (noScreen ? (keys.forward() ? 1.0f : 0.0f) - (keys.backward() ? 1.0f : 0.0f) : 0.0f);
        float str = (noScreen ? (keys.left() ? 1.0f : 0.0f) - (keys.right() ? 1.0f : 0.0f) : 0.0f);
        boolean ascend = noScreen && keys.jump();
        boolean descend = noScreen && com.mojang.blaze3d.platform.InputConstants.isKeyDown(
            com.mojang.blaze3d.platform.InputConstants.KEY_C
        );
        boolean sprint = noScreen && keys.sprint();
        return new com.ipoleksenko.oddhatch.core.tamed.BossRideInput.InputState(
            fwd, str, ascend, descend, sprint, mc.player.getYRot(), mc.player.getXRot()
        );
    }

    public static void setLocalSmartCull(boolean enabled) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.smartCull != enabled) {
            mc.smartCull = enabled;
        }
    }

    public static boolean isFuel(net.minecraft.world.level.Level level, net.minecraft.world.item.ItemStack stack) {
        return !stack.isEmpty() && stack.has(net.minecraft.core.component.DataComponents.COOKING_FUEL);
    }

    public static int getFuelBurnDuration(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty() || !stack.has(net.minecraft.core.component.DataComponents.COOKING_FUEL)) {
            return 0;
        }
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY);
        var ctx = new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(java.util.Optional.empty());
        return net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.getFromItem(
            stack,
            net.minecraft.core.component.DataComponents.COOKING_FUEL,
            net.minecraft.world.item.component.CookingFuel::burnTime,
            ctx,
            0
        );
    }
}
