package com.ipoleksenko.oddhatch.content.items;

import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobData;
import com.ipoleksenko.oddhatch.platform.PlatformServices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Reusable Pet Cage ({@code oddhatch:pet_cage}) that stores any owned tamed mob,
 * including bosses, juveniles, variants, and modded mobs, using full entity NBT.
 */
public class PetCageItem extends Item {
    private static final String KEY_HAS_MOB = "has_mob";
    private static final String KEY_ENTITY_ID = "entity_id";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_IS_JUVENILE = "is_juvenile";
    private static final String KEY_VARIANT = "variant";
    private static final String KEY_HP = "health";
    private static final String KEY_MAX_HP = "max_health";
    private static final String KEY_ENTITY_NBT = "entity_nbt";

    public PetCageItem(Properties properties) {
        super(properties);
    }

    public static boolean hasStoredMob(ItemStack stack) {
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        return cd != null && cd.copyTag().getBooleanOr(KEY_HAS_MOB, false);
    }

    private static void setModelState(ItemStack stack, boolean filled) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
            List.of(), List.of(), List.of(filled ? "filled" : "empty"), List.of()
        ));
    }

    /** Captures {@code mob} into {@code cageStack} if empty and owned by {@code player}. */
    public static InteractionResult tryCapture(Player player, Mob mob, ItemStack cageStack) {
        if (!mob.isAlive() || mob.isDeadOrDying()) {
            return InteractionResult.PASS;
        }
        TamedMobData data = TamedMobController.getData(mob);
        if (data == null || !data.isTamed()) {
            return InteractionResult.SUCCESS;
        }
        if (data.getOwnerUuid() != null && !data.getOwnerUuid().equals(player.getUUID())) {
            return InteractionResult.SUCCESS;
        }
        if (hasStoredMob(cageStack)) {
            return InteractionResult.SUCCESS;
        }
        if (!(mob.level() instanceof ServerLevel sl)) {
            return InteractionResult.SUCCESS;
        }

        // Dismount riders before saving and removing the mob.
        mob.ejectPassengers();
        mob.stopRiding();

        Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
        mob.saveWithoutId(out);
        CompoundTag fullEntityTag = out.buildResult();
        // Strip transient world position/motion so releasing places the mob cleanly at the clicked block
        fullEntityTag.remove("Pos");
        fullEntityTag.remove("Motion");
        fullEntityTag.remove("Passengers");
        fullEntityTag.remove("UUID");

        CompoundTag wrapper = new CompoundTag();
        wrapper.putBoolean(KEY_HAS_MOB, true);
        wrapper.putString(KEY_ENTITY_ID, entityId.toString());
        wrapper.putString(KEY_DISPLAY_NAME, mob.getDisplayName().getString());
        wrapper.putBoolean(KEY_IS_JUVENILE, data.isJuvenile());
        wrapper.putString(KEY_VARIANT, data.getVariant());
        wrapper.putFloat(KEY_HP, mob.getHealth());
        wrapper.putFloat(KEY_MAX_HP, mob.getMaxHealth());
        wrapper.put(KEY_ENTITY_NBT, fullEntityTag);

        cageStack.set(DataComponents.CUSTOM_DATA, CustomData.of(wrapper));
        setModelState(cageStack, true);

        sl.playSound(null, mob.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.85f, 1.15f);
        sl.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 10, 0.3, 0.3, 0.3, 0.02);

        mob.discard();
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        ItemStack stack = ctx.getItemInHand();
        if (!hasStoredMob(stack)) {
            return InteractionResult.PASS;
        }
        if (!(ctx.getLevel() instanceof ServerLevel sl)) {
            return InteractionResult.SUCCESS;
        }
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return InteractionResult.PASS;
        }
        CompoundTag wrapper = cd.copyTag();
        String entityIdStr = wrapper.getStringOr(KEY_ENTITY_ID, "");
        if (entityIdStr.isBlank()) {
            return InteractionResult.FAIL;
        }

        Identifier entityId = Identifier.parse(entityIdStr);
        var optType = BuiltInRegistries.ENTITY_TYPE.getOptional(entityId);
        if (optType.isEmpty()) {
            return InteractionResult.FAIL;
        }
        var created = optType.get().create(sl, EntitySpawnReason.SPAWN_ITEM_USE);
        if (!(created instanceof Mob mob)) {
            if (created != null) created.discard();
            return InteractionResult.FAIL;
        }

        Direction face = ctx.getClickedFace();
        BlockPos target = ctx.getClickedPos().relative(face);
        double sx = target.getX() + 0.5;
        double sy = target.getY() + 0.05;
        double sz = target.getZ() + 0.5;

        wrapper.getCompound(KEY_ENTITY_NBT).ifPresent(entityTag -> {
            var in = TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), entityTag);
            mob.load(in);
        });

        mob.setUUID(UUID.randomUUID());
        net.minecraft.world.phys.AABB testBox = mob.getDimensions(mob.getPose()).makeBoundingBox(sx, sy, sz);
        if (!sl.noCollision(mob, testBox)) {
            boolean foundSpace = false;
            for (int dy = 0; dy <= 2 && !foundSpace; dy++) {
                for (int dx = -1; dx <= 1 && !foundSpace; dx++) {
                    for (int dz = -1; dz <= 1 && !foundSpace; dz++) {
                        double cx = target.getX() + 0.5 + dx;
                        double cy = target.getY() + 0.05 + dy;
                        double cz = target.getZ() + 0.5 + dz;
                        if (sl.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(cx, cy, cz))) {
                            sx = cx;
                            sy = cy;
                            sz = cz;
                            foundSpace = true;
                        }
                    }
                }
            }
            if (!foundSpace) {
                mob.discard();
                return InteractionResult.FAIL;
            }
        }
        mob.setPos(sx, sy, sz);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
        TamedMobController.applyDespawnProtections(mob);

        sl.addFreshEntity(mob);
        PlatformServices.broadcastTamedSync(mob);

        // Clear the cage so it can be reused.
        stack.remove(DataComponents.CUSTOM_DATA);
        setModelState(stack, false);

        sl.playSound(null, target, SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 0.85f, 1.05f);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, sx, sy + 0.6, sz, 10, 0.3, 0.3, 0.3, 0.02);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getName(ItemStack stack) {
        if (hasStoredMob(stack)) {
            CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
            if (cd != null) {
                String name = cd.copyTag().getStringOr(KEY_DISPLAY_NAME, "");
                if (!name.isBlank()) {
                    return Component.literal(super.getName(stack).getString() + " (" + name + ")");
                }
            }
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (!hasStoredMob(stack)) {
            tooltip.accept(Component.translatable("tooltip.oddhatch.cage_empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return;
        CompoundTag tag = cd.copyTag();
        String variant = tag.getStringOr(KEY_VARIANT, "default");
        boolean juvenile = tag.getBooleanOr(KEY_IS_JUVENILE, false);
        tooltip.accept(Component.translatable(juvenile ? "tooltip.oddhatch.cage_baby" : "tooltip.oddhatch.cage_adult").withStyle(ChatFormatting.GRAY));
        if (!"default".equals(variant)) {
            tooltip.accept(Component.translatable("tooltip.oddhatch.cage_variant", variant).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
