package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.content.crops.KinberryBreedingHandler;
import com.ipoleksenko.oddhatch.core.tamed.MountMotionAccess;
import com.ipoleksenko.oddhatch.core.tamed.TamedEntityAccess;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobController;
import com.ipoleksenko.oddhatch.core.tamed.TamedMobData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(Entity.class)
public abstract class EntityMixin implements TamedEntityAccess, MountMotionAccess {
    @Unique
    private final TamedMobData oddhatch$tamedData = new TamedMobData();
    @Unique private float oddhatch$mountPitch = 0.0f;
    @Unique private float oddhatch$mountPitchO = 0.0f;
    @Unique private float oddhatch$mountRoll = 0.0f;
    @Unique private float oddhatch$mountRollO = 0.0f;

    @Override
    public TamedMobData oddhatch$getTamedData() {
        return this.oddhatch$tamedData;
    }

    @Override public float oddhatch$getMountPitch() { return this.oddhatch$mountPitch; }
    @Override public float oddhatch$getMountPitchO() { return this.oddhatch$mountPitchO; }
    @Override public float oddhatch$getMountRoll() { return this.oddhatch$mountRoll; }
    @Override public float oddhatch$getMountRollO() { return this.oddhatch$mountRollO; }
    @Override
    public void oddhatch$setMountMotion(float pitch, float roll) {
        this.oddhatch$mountPitchO = this.oddhatch$mountPitch;
        this.oddhatch$mountRollO = this.oddhatch$mountRoll;
        this.oddhatch$mountPitch = pitch;
        this.oddhatch$mountRoll = roll;
    }

    /**
     * Multi-part hitboxes like {@link EnderDragonPart} extend {@link Entity} instead of {@code Mob},
     * so right-clicks miss {@code Mob.interact}. Forward them to {@code parentMob}.
     */
    @Inject(
        method = "interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/InteractionResult;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oddhatch$forwardPartInteract(Player player, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        if ((Object) this instanceof EnderDragonPart part && part.parentMob != null) {
            InteractionResult result = TamedMobController.handleMobInteract(part.parentMob, player, hand);
            if (result != null) {
                cir.setReturnValue(result);
                return;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("oddhatch:kinberry")) {
                if (KinberryBreedingHandler.tryFeedKinberry(player, part.parentMob, stack)) {
                    cir.setReturnValue(InteractionResult.SUCCESS);
                }
            }
        }
    }

    /** Seats riders on top of rideable bosses. */
    @Inject(
        method = "getPassengerAttachmentPoint(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/EntityDimensions;F)Lnet/minecraft/world/phys/Vec3;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oddhatch$bossRiderSeat(
        Entity passenger, EntityDimensions dimensions, float scale, CallbackInfoReturnable<Vec3> cir
    ) {
        Object self = this;
        if (self instanceof EnderDragon) {
            cir.setReturnValue(new Vec3(0.0, dimensions.height() * 0.34, 0.0));
        } else if (self instanceof WitherBoss) {
            cir.setReturnValue(new Vec3(0.0, dimensions.height() * 0.94, 0.0));
        } else if (self instanceof Warden) {
            cir.setReturnValue(new Vec3(0.0, dimensions.height() * 0.90, 0.0));
        } else if (self instanceof Guardian) {
            cir.setReturnValue(new Vec3(0.0, dimensions.height() * 0.95, 0.0));
        }
    }

    @Inject(method = "saveWithoutId", at = @At("TAIL"))
    private void oddhatch$saveTamedData(ValueOutput out, CallbackInfo ci) {
        if (!oddhatch$tamedData.isManaged() && !oddhatch$tamedData.isTameExpired()) {
            return;
        }
        out.putBoolean("oddhatch_tamed", oddhatch$tamedData.isTamed());
        out.putBoolean("oddhatch_hatched", oddhatch$tamedData.isHatchedFromEgg());
        out.putBoolean("oddhatch_tame_expired", oddhatch$tamedData.isTameExpired());
        if (!oddhatch$tamedData.isManaged()) {
            return;
        }
        out.putBoolean("oddhatch_sitting", oddhatch$tamedData.isSitting());
        out.putInt("oddhatch_tame_progress", oddhatch$tamedData.getTameProgress());
        out.putInt("oddhatch_tame_required", oddhatch$tamedData.getTameRequired());
        if (oddhatch$tamedData.getOwnerUuid() != null) {
            out.putString("oddhatch_owner", oddhatch$tamedData.getOwnerUuid().toString());
        }
        out.putBoolean("oddhatch_juvenile", oddhatch$tamedData.isJuvenile());
        out.putInt("oddhatch_growth_ticks", oddhatch$tamedData.getGrowthTicks());
        out.putInt("oddhatch_growth_duration", oddhatch$tamedData.getGrowthDuration());
        out.putFloat("oddhatch_start_scale", oddhatch$tamedData.getStartScale());
        out.putBoolean("oddhatch_native_baby", oddhatch$tamedData.isUsesNativeBaby());
        out.putString("oddhatch_origin", oddhatch$tamedData.getOrigin());
        out.putString("oddhatch_variant", oddhatch$tamedData.getVariant());
        if (oddhatch$tamedData.getBreedingCooldownTicks() > 0) {
            out.putInt("oddhatch_breed_cooldown", oddhatch$tamedData.getBreedingCooldownTicks());
        }
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void oddhatch$loadTamedData(ValueInput in, CallbackInfo ci) {
        boolean tamed = in.getBooleanOr("oddhatch_tamed", false);
        boolean hatched = in.getBooleanOr("oddhatch_hatched", false);
        boolean expired = in.getBooleanOr("oddhatch_tame_expired", false);
        oddhatch$tamedData.setTamed(tamed);
        oddhatch$tamedData.setHatchedFromEgg(hatched);
        oddhatch$tamedData.setTameExpired(expired);
        if (!tamed && !hatched) {
            return;
        }
        oddhatch$tamedData.setSitting(in.getBooleanOr("oddhatch_sitting", false));
        oddhatch$tamedData.setTameProgress(in.getIntOr("oddhatch_tame_progress", 0));
        oddhatch$tamedData.setTameRequired(in.getIntOr("oddhatch_tame_required", 2));
        in.getString("oddhatch_owner").ifPresent(s -> {
            try {
                oddhatch$tamedData.setOwnerUuid(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {
                oddhatch$tamedData.setOwnerUuid(null);
            }
        });
        oddhatch$tamedData.setJuvenile(in.getBooleanOr("oddhatch_juvenile", false));
        oddhatch$tamedData.setGrowthTicks(in.getIntOr("oddhatch_growth_ticks", 0));
        oddhatch$tamedData.setGrowthDuration(in.getIntOr("oddhatch_growth_duration", 24000));
        oddhatch$tamedData.setStartScale(in.getFloatOr("oddhatch_start_scale", 0.40f));
        oddhatch$tamedData.setUsesNativeBaby(in.getBooleanOr("oddhatch_native_baby", false));
        oddhatch$tamedData.setOrigin(in.getStringOr("oddhatch_origin", "natural"));
        oddhatch$tamedData.setVariant(in.getStringOr("oddhatch_variant", "default"));
        oddhatch$tamedData.setBreedingCooldownTicks(in.getIntOr("oddhatch_breed_cooldown", 0));
    }
}
