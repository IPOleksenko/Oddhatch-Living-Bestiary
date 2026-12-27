package com.ipoleksenko.oddhatch.core.tamed;

import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.book.BestiarySavedData;
import com.ipoleksenko.oddhatch.config.OddhatchConfig;
import com.ipoleksenko.oddhatch.platform.PlatformServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PlayerRideable;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Manages hatched and tamed mobs: untamed egg babies that need food to tame,
 * bestiary unlocks on tame, sit/follow toggle, juvenile lock, scaling,
 * owner/pet protection, and anti-griefing.
 */
public final class TamedMobController {
    private TamedMobController() {
    }

    public static TamedMobData getData(Entity entity) {
        if (entity instanceof TamedEntityAccess access) {
            return access.oddhatch$getTamedData();
        }
        return null;
    }

    public static boolean isTamed(Entity entity) {
        TamedMobData data = getData(entity);
        return data != null && data.isTamed();
    }

    public static boolean isTameExpired(Entity entity) {
        TamedMobData data = getData(entity);
        return data != null && data.isTameExpired() && !data.isTamed();
    }

    public static boolean isJuvenile(Entity entity) {
        TamedMobData data = getData(entity);
        return data != null && data.isManaged() && data.isJuvenile();
    }

    public static boolean isSitting(Entity entity) {
        TamedMobData data = getData(entity);
        return data != null && data.isTamed() && data.isSitting();
    }

    public static UUID getOwnerUuid(Entity entity) {
        TamedMobData data = getData(entity);
        return data == null ? null : data.getOwnerUuid();
    }

    /**
     * Spawns a freshly hatched egg mob as an untamed passive juvenile.
     * It has to be fed kinberries or its API tame items before it joins the bestiary.
     */
    public static void markNewlyHatchedUntamed(
        Mob mob,
        int growthDurationTicks,
        float startScale,
        String origin,
        String variant,
        int tameRequired
    ) {
        TamedMobData data = getData(mob);
        if (data == null) {
            return;
        }
        data.setTamed(false);
        data.setHatchedFromEgg(true);
        data.setSitting(false);
        data.setTameProgress(0);
        data.setTameRequired(Math.max(1, tameRequired));
        data.setOwnerUuid(null);
        data.setJuvenile(true);
        data.setGrowthTicks(0);
        data.setGrowthDuration(Math.max(20, growthDurationTicks));
        data.setStartScale(startScale);
        data.setOrigin(origin);
        data.setVariant(variant);

        mob.setPersistenceRequired();
        applyDespawnProtections(mob);

        boolean nativeBaby = applyNativeBabyState(mob, data.getGrowthDuration());
        data.setUsesNativeBaby(nativeBaby);
        applyScaleAttribute(mob, nativeBaby ? 1.0f : data.getStartScale());

        JuvenileLock.enforcePassiveState(mob);
        PlatformServices.broadcastTamedSync(mob);
    }

    /**
     * Initializes an already-tamed juvenile (e.g. offspring bred by two tamed adult parents via Kinberries,
     * or a Creative Odd Egg with {@code start_tamed = true}).
     */
    public static void markNewlyHatched(
        Mob mob,
        UUID ownerUuid,
        int growthDurationTicks,
        float startScale,
        String origin,
        String variant
    ) {
        TamedMobData data = getData(mob);
        if (data == null) {
            return;
        }
        data.setTamed(true);
        data.setHatchedFromEgg(true);
        data.setSitting(false);
        data.setTameProgress(0);
        data.setOwnerUuid(ownerUuid);
        data.setJuvenile(true);
        data.setGrowthTicks(0);
        data.setGrowthDuration(Math.max(20, growthDurationTicks));
        data.setStartScale(startScale);
        data.setOrigin(origin);
        data.setVariant(variant);

        mob.setPersistenceRequired();
        applyDespawnProtections(mob);
        applyNativeOwnership(mob, ownerUuid);

        boolean nativeBaby = applyNativeBabyState(mob, data.getGrowthDuration());
        data.setUsesNativeBaby(nativeBaby);
        applyScaleAttribute(mob, nativeBaby ? 1.0f : data.getStartScale());

        JuvenileLock.enforcePassiveState(mob);
        PlatformServices.broadcastTamedSync(mob);
    }

    private static boolean applyNativeBabyState(Mob mob, int durationTicks) {
        if (mob instanceof AgeableMob ageable) {
            ageable.setBaby(true);
            ageable.setAge(-Math.max(20, durationTicks));
            return true;
        }
        if (mob instanceof Zombie zombie) {
            zombie.setBaby(true);
            return true;
        }
        return false;
    }

    public static void applyScaleAttribute(LivingEntity entity, float scale) {
        AttributeInstance attr = entity.getAttribute(Attributes.SCALE);
        if (attr != null) {
            attr.setBaseValue(Math.max(0.15, Math.min(1.0, scale)));
        }
        entity.refreshDimensions();
    }

    /**
     * Handles right-click on Oddhatch-managed mobs: feeding untamed babies,
     * pet cage capture, growing tamed babies, saddleless mounting, and sit/follow
     * with an empty main hand. Returns null to let vanilla or other mods handle it.
     */
    public static InteractionResult handleMobInteract(Mob mob, Player player, InteractionHand hand) {
        TamedMobData data = getData(mob);
        if (data == null || (!data.isManaged() && !data.isTameExpired())) {
            return null;
        }
        ItemStack stack = player.getItemInHand(hand);
        Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());

        // Untamed baby that grew into a wild adult can no longer be tamed.
        if (data.isTameExpired() && !data.isTamed()) {
            if (!stack.isEmpty() && stack.is(com.ipoleksenko.oddhatch.content.OddhatchRegistry.PET_CAGE_ITEM)) {
                return InteractionResult.SUCCESS;
            }
            if (!stack.isEmpty() && (OddhatchApi.isTameItemFor(entityId, stack) || isKinberry(stack))) {
                return InteractionResult.SUCCESS;
            }
            return null;
        }

        // Untamed egg baby: only intercept cage and tame food so vanilla interactions still work.
        if (data.isHatchedFromEgg() && !data.isTamed()) {
            if (!stack.isEmpty() && stack.is(com.ipoleksenko.oddhatch.content.OddhatchRegistry.PET_CAGE_ITEM)) {
                return InteractionResult.SUCCESS;
            }
            if (!stack.isEmpty() && OddhatchApi.isTameItemFor(entityId, stack)) {
                if (mob.level() instanceof ServerLevel sl) {
                    int req = Math.max(1, data.getTameRequired());
                    int remaining = Math.max(1, req - data.getTameProgress());
                    int toFeed = player.isShiftKeyDown() ? Math.min(stack.getCount(), remaining) : 1;
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(toFeed);
                    }
                    int next = Math.min(req, data.getTameProgress() + toFeed);
                    data.setTameProgress(next);

                    if (next >= req) {
                        tameHatchedMob(sl, mob, data, entityId, player);
                    } else {
                        sl.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.8f, 1.25f);
                        sl.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() + 0.25, mob.getZ(), 5, 0.2, 0.15, 0.2, 0.01);
                    }
                }
                return InteractionResult.SUCCESS;
            }
            return null;
        }

        // Tamed mob: cage capture, feeding to grow, saddleless riding, and empty-hand sit/follow.
        if (data.isTamed()) {
            if (data.getOwnerUuid() != null && !data.getOwnerUuid().equals(player.getUUID())) {
                if (!stack.isEmpty() && stack.is(com.ipoleksenko.oddhatch.content.OddhatchRegistry.PET_CAGE_ITEM)) {
                    return InteractionResult.SUCCESS;
                }
                return null;
            }
            // Capture owned tamed mob (including bosses and dragon parts) with full entity NBT.
            if (!stack.isEmpty() && stack.is(com.ipoleksenko.oddhatch.content.OddhatchRegistry.PET_CAGE_ITEM)) {
                return com.ipoleksenko.oddhatch.content.items.PetCageItem.tryCapture(player, mob, stack);
            }
            // Feed berries or tame items to speed up growth for any tamed juvenile.
            if (data.isJuvenile() && !stack.isEmpty() && (isKinberry(stack) || OddhatchApi.isTameItemFor(entityId, stack))) {
                if (mob.level() instanceof ServerLevel sl) {
                    int duration = Math.max(20, data.getGrowthDuration());
                    int step = Math.max(2400, duration / 10); // +10% per berry (min 2 min)
                    int remaining = Math.max(1, duration - data.getGrowthTicks());
                    int needed = (remaining + step - 1) / step;
                    int toFeed = player.isShiftKeyDown() ? Math.min(stack.getCount(), needed) : 1;
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(toFeed);
                    }
                    int next = Math.min(duration, data.getGrowthTicks() + toFeed * step);
                    data.setGrowthTicks(next);

                    sl.playSound(null, mob.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.8f, 1.2f);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight() + 0.25, mob.getZ(), 8, 0.25, 0.2, 0.25, 0.02);

                    if (next >= duration) {
                        promoteToAdult(mob, data);
                    } else {
                        if (data.isUsesNativeBaby() && mob instanceof AgeableMob ageable) {
                            ageable.setAge(-(duration - next));
                        } else if (!data.isUsesNativeBaby()) {
                            float scale = JuvenileGrowthCalculator.computeCurrentScale(data.getStartScale(), next, duration);
                            applyScaleAttribute(mob, scale);
                        }
                    }
                }
                return InteractionResult.SUCCESS;
            }
            // Let Kinberry breeding run cleanly on adult tamed mobs when not shifting
            if (!data.isJuvenile() && !stack.isEmpty() && !player.isShiftKeyDown() && isKinberry(stack)) {
                return null;
            }
            // Only allow saddleless mounting on mobs that don't use a saddle or harness.
            // Horses, pigs, striders, camels, nautilus, and happy ghasts keep vanilla rules.
            if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && !player.isShiftKeyDown()
                && !data.isJuvenile()
                && isRideableMob(mob)
                && !requiresSaddleOrHarness(mob)
                && mob.getFirstPassenger() == null
                && !player.isPassenger()) {
                if (mob.level() instanceof ServerLevel) {
                    if (data.isSitting()) {
                        setSitting(mob, false);
                    }
                    player.startRiding(mob, true, true);
                }
                return InteractionResult.SUCCESS;
            }
            // Saddle/harness-based tamed adults pass regular empty-hand right-click through to vanilla
            // Let vanilla handle saddle/harness mounts, just clear sitting so they can move.
            if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && !player.isShiftKeyDown()
                && !data.isJuvenile()
                && requiresSaddleOrHarness(mob)) {
                if (data.isSitting() && mob.level() instanceof ServerLevel) {
                    setSitting(mob, false);
                }
                return null;
            }
            // Villagers and wandering traders follow vanilla rules (adults trade, babies don't).
            if (mob instanceof AbstractVillager && !player.isShiftKeyDown() && stack.isEmpty()) {
                return null;
            }
            // Only toggle sit/follow with an empty main hand so shift-right-clicking with items still works.
            if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
                if (mob.level() instanceof ServerLevel sl) {
                    boolean nowSitting = !data.isSitting();
                    setSitting(mob, nowSitting);
                    sl.playSound(
                        null, mob.blockPosition(),
                        nowSitting ? SoundEvents.WOODEN_BUTTON_CLICK_OFF : SoundEvents.WOODEN_BUTTON_CLICK_ON,
                        SoundSource.NEUTRAL, 0.6f, nowSitting ? 0.9f : 1.15f
                    );
                    sl.sendParticles(
                        nowSitting ? ParticleTypes.CLOUD : ParticleTypes.HAPPY_VILLAGER,
                        mob.getX(), mob.getY() + mob.getBbHeight() + 0.25, mob.getZ(),
                        nowSitting ? 4 : 6, 0.2, 0.15, 0.2, 0.01
                    );
                    player.sendOverlayMessage(Component.translatable(
                        nowSitting ? "message.oddhatch.mob_sitting" : "message.oddhatch.mob_following",
                        mob.getType().getDescription()
                    ));
                }
                return InteractionResult.SUCCESS;
            }
        }
        return null;
    }

    public static void tameHatchedMob(ServerLevel level, Mob mob, TamedMobData data, Identifier entityId, Player player) {
        data.setTamed(true);
        data.setOwnerUuid(player.getUUID());
        data.setSitting(false);

        if (mob instanceof TamableAnimal tamable) {
            tamable.tame(player);
        }
        if (mob instanceof AbstractHorse horse) {
            horse.tameWithName(player);
        }

        level.playSound(null, mob.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.9f, 1.2f);
        level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + mob.getBbHeight() + 0.35, mob.getZ(), 12, 0.35, 0.3, 0.35, 0.02);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 10, 0.3, 0.25, 0.3, 0.02);

        // Only record the mob in the bestiary once it is actually tamed.
        BestiarySavedData.get(level).recordHatched(player.getUUID(), entityId.toString(), data.getVariant());
        if (player instanceof ServerPlayer sp) {
            BestiarySavedData.syncToPlayer(sp, level, false);
        }
        PlatformServices.broadcastTamedSync(mob);
    }

    public static void setSitting(Mob mob, boolean sitting) {
        TamedMobData data = getData(mob);
        if (data == null) return;
        data.setSitting(sitting);
        if (mob instanceof TamableAnimal tamable) {
            tamable.setOrderedToSit(sitting);
            tamable.setInSittingPose(sitting);
        }
        if (sitting) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            Vec3 v = mob.getDeltaMovement();
            mob.setDeltaMovement(0.0, Math.min(0.0, v.y), 0.0);
        }
        PlatformServices.broadcastTamedSync(mob);
    }

    /**
     * Called once per server tick at the start of {@code Mob.serverAiStep} via {@code MobMixin}.
     */
    public static void tickMob(Mob mob) {
        TamedMobData data = getData(mob);
        if (data == null || !data.isManaged()) {
            return;
        }

        if (data.getKinberryLoveTicks() > 0) {
            data.setKinberryLoveTicks(data.getKinberryLoveTicks() - 1);
        }
        if (data.getBreedingCooldownTicks() > 0) {
            data.setBreedingCooldownTicks(data.getBreedingCooldownTicks() - 1);
        }

        if (mob.tickCount % 40 == 0) {
            applyDespawnProtections(mob);
            // Lazily sync native ownership after conversions that happened while the owner was offline
            if (data.isTamed() && data.getOwnerUuid() != null) {
                if (mob instanceof TamableAnimal tam && !tam.isTame()) {
                    applyNativeOwnership(mob, data.getOwnerUuid());
                } else if (mob instanceof AbstractHorse horse && !horse.isTamed()) {
                    applyNativeOwnership(mob, data.getOwnerUuid());
                }
            }
        }

        if (data.isJuvenile()) {
            JuvenileLock.enforcePassiveState(mob);

            int next = data.getGrowthTicks() + 1;
            data.setGrowthTicks(next);

            if (!data.isUsesNativeBaby()) {
                if (next % 20 == 0 || next >= data.getGrowthDuration()) {
                    float scale = JuvenileGrowthCalculator.computeCurrentScale(data.getStartScale(), next, data.getGrowthDuration());
                    applyScaleAttribute(mob, scale);
                }
            } else if (mob instanceof AgeableMob ageable && next < data.getGrowthDuration()) {
                int remaining = -(data.getGrowthDuration() - next);
                if (ageable.getAge() > remaining + 40) {
                    // Keep external growth speedups instead of pushing age back down.
                    int accelerated = ageable.getAge() >= 0
                        ? data.getGrowthDuration()
                        : Math.max(next, data.getGrowthDuration() + ageable.getAge());
                    data.setGrowthTicks(accelerated);
                    next = accelerated;
                } else if (ageable.getAge() < remaining - 40) {
                    ageable.setAge(remaining);
                }
            }

            if (data.isTamed() && next >= data.getGrowthDuration()) {
                promoteToAdult(mob, data);
            } else if (TamedPolicy.shouldExpireUntamedBaby(
                data.isTamed(), data.isHatchedFromEgg(), data.isJuvenile(), next, data.getGrowthDuration()
            )) {
                expireUntamedBaby(mob, data);
                return;
            }
        } else if (data.isTamed()) {
            LivingEntity target = mob.getTarget();
            if (target != null && shouldBlockTargetOrAttack(mob, target)) {
                mob.setTarget(null);
                mob.setAggressive(false);
            }
            LivingEntity lastHurt = mob.getLastHurtByMob();
            if (lastHurt != null && shouldBlockTargetOrAttack(mob, lastHurt)) {
                mob.setLastHurtByMob(null);
            }
            clearBlockedBrainTargets(mob);
            if (!data.isSitting() && !mob.isNoAi() && !mob.isVehicle() && !mob.isPassenger() && mob.tickCount % 5 == 0) {
                tickOwnerDefense(mob, data);
            }
        }

        if (data.isTamed() && !data.isSitting() && !mob.isNoAi() && !mob.isVehicle() && !mob.isPassenger() && !mob.isLeashed()
            && mob.tickCount % 10 == 0 && data.getOwnerUuid() != null && mob.level() instanceof ServerLevel sl) {
            Player owner = sl.getServer().getPlayerList().getPlayer(data.getOwnerUuid());
            if (owner != null && owner.level() == sl) {
                double distSq = mob.distanceToSqr(owner);
                if (!isRideableMob(mob) && distSq > 144.0) {
                    // Non-rideable pets teleport to follow their owner, like vanilla wolves and cats.
                    tryTeleportNearOwner(sl, mob, owner);
                } else if (distSq > 49.0 && distSq < 1600.0 && mob.getTarget() == null) {
                    mob.getNavigation().moveTo(owner, 1.15);
                }
            }
        }
    }

    /**
     * Called at the end of {@code Mob.serverAiStep} so sitting mobs stay planted cleanly in place.
     */
    public static void enforceSitting(Mob mob) {
        TamedMobData data = getData(mob);
        if (data == null || !data.isTamed() || !data.isSitting()) {
            return;
        }
        mob.getNavigation().stop();
        mob.setTarget(null);
        mob.zza = 0.0f;
        mob.xxa = 0.0f;
        Vec3 v = mob.getDeltaMovement();
        mob.setDeltaMovement(0.0, Math.min(0.0, v.y), 0.0);
        if (mob instanceof TamableAnimal tamable) {
            tamable.setOrderedToSit(true);
            tamable.setInSittingPose(true);
        }
    }

    public static void promoteToAdult(Mob mob, TamedMobData data) {
        data.setJuvenile(false);
        data.setGrowthTicks(data.getGrowthDuration());
        if (mob instanceof AgeableMob ageable) {
            ageable.setBaby(false);
            ageable.setAge(0);
        } else if (mob instanceof Zombie zombie) {
            zombie.setBaby(false);
        }
        applyScaleAttribute(mob, 1.0f);
        PlatformServices.broadcastTamedSync(mob);
    }

    /**
     * Converts an untamed egg baby that reached adulthood into a normal wild, permanently untameable mob.
     */
    public static void expireUntamedBaby(Mob mob, TamedMobData data) {
        data.setJuvenile(false);
        data.setGrowthTicks(data.getGrowthDuration());
        data.setTamed(false);
        data.setHatchedFromEgg(false);
        data.setTameExpired(true);
        data.setSitting(false);
        data.setOwnerUuid(null);
        if (mob instanceof AgeableMob ageable) {
            ageable.setBaby(false);
            ageable.setAge(0);
        } else if (mob instanceof Zombie zombie) {
            zombie.setBaby(false);
        }
        applyScaleAttribute(mob, 1.0f);
        if (mob instanceof MobPersistenceAccess persist) {
            persist.oddhatch$setPersistenceRequired(false);
        }
        if (mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
            piglin.setImmuneToZombification(false);
        }
        if (mob instanceof net.minecraft.world.entity.monster.hoglin.Hoglin hoglin) {
            hoglin.setImmuneToZombification(false);
        }
        if (mob instanceof Warden warden) {
            try {
                warden.getBrain().eraseMemory(MemoryModuleType.DIG_COOLDOWN);
            } catch (Throwable ignored) {
            }
        }
        PlatformServices.broadcastTamedSync(mob);
    }

    /**
     * Clears combat/anger brain memories pointing at a blocked target (owner or tamed pets).
     * Runs on both tamed and wild brain-driven mobs so neither aggros onto protected pets.
     */
    public static void clearBlockedBrainTargets(Mob mob) {
        var brain = mob.getBrain();
        if (brain == null) {
            return;
        }
        clearBlockedEntityMemory(mob, brain, MemoryModuleType.ATTACK_TARGET);
        clearBlockedEntityMemory(mob, brain, MemoryModuleType.ROAR_TARGET);
        try {
            if (brain.hasMemoryValue(MemoryModuleType.ANGRY_AT) && mob.level() instanceof ServerLevel sl) {
                var optUuid = brain.getMemory(MemoryModuleType.ANGRY_AT);
                if (optUuid.isPresent()) {
                    Entity candidate = sl.getEntity(optUuid.get());
                    if (candidate != null && shouldBlockTargetOrAttack(mob, candidate)) {
                        brain.eraseMemory(MemoryModuleType.ANGRY_AT);
                        mob.setAggressive(false);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static <T extends LivingEntity> void clearBlockedEntityMemory(
        Mob mob, net.minecraft.world.entity.ai.Brain<?> brain, MemoryModuleType<T> type
    ) {
        try {
            if (brain.hasMemoryValue(type)) {
                var opt = brain.getMemory(type);
                if (opt.isPresent() && shouldBlockTargetOrAttack(mob, opt.get())) {
                    brain.eraseMemory(type);
                    mob.setAggressive(false);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Copies ownership, taming, growth, sitting state, and metadata across mob conversions
     * (zombie villager cure, zombie to drowned, mooshroom to cow, tadpole to frog, etc.).
     */
    public static void copyTamedDataOnConversion(Mob source, Mob converted) {
        TamedMobData srcData = getData(source);
        TamedMobData dstData = getData(converted);
        if (srcData == null || !srcData.isManaged() || dstData == null) {
            return;
        }
        dstData.copyFrom(srcData);
        applyDespawnProtections(converted);

        if (dstData.isTamed()) {
            applyNativeOwnership(converted, dstData.getOwnerUuid());
            if (dstData.getOwnerUuid() != null && converted.level() instanceof ServerLevel sl) {
                Identifier newId = BuiltInRegistries.ENTITY_TYPE.getKey(converted.getType());
                if (OddhatchApi.isTameable(newId)) {
                    BestiarySavedData.get(sl).recordTamed(dstData.getOwnerUuid(), newId.toString(), dstData.getVariant());
                    ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(dstData.getOwnerUuid());
                    if (owner != null) {
                        BestiarySavedData.syncToPlayer(owner, sl, false);
                    }
                }
            }
        }

        if (dstData.isJuvenile()) {
            int remaining = Math.max(20, dstData.getGrowthDuration() - dstData.getGrowthTicks());
            boolean nativeBaby = applyNativeBabyState(converted, remaining);
            dstData.setUsesNativeBaby(nativeBaby);
            float scale = nativeBaby
                ? 1.0f
                : JuvenileGrowthCalculator.computeCurrentScale(dstData.getStartScale(), dstData.getGrowthTicks(), dstData.getGrowthDuration());
            applyScaleAttribute(converted, scale);
            JuvenileLock.enforcePassiveState(converted);
        }

        if (dstData.isTamed() && dstData.isSitting()) {
            setSitting(converted, true);
        } else {
            PlatformServices.broadcastTamedSync(converted);
        }
    }

    /**
     * Returns {@code true} for mobs designed to be ridden by players or other mobs (plus Ender Dragon),
     * including saddleable modded mobs. Non-rideable pets teleport to follow their owner.
     */
    public static boolean isRideableMob(Mob mob) {
        if (mob instanceof AbstractHorse
            || mob instanceof Pig
            || mob instanceof Strider
            || mob instanceof HappyGhast
            || mob instanceof AbstractNautilus
            || mob instanceof PlayerRideable
            || mob instanceof Spider
            || mob instanceof Ravager
            || mob instanceof Chicken
            || mob instanceof Hoglin
            || mob instanceof Zoglin
            || mob instanceof EnderDragon
            || mob instanceof WitherBoss
            || mob instanceof Warden
            || mob instanceof Guardian) {
            return true;
        }
        try {
            return mob.isEquippableInSlot(new ItemStack(Items.SADDLE), EquipmentSlot.SADDLE);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isKinberry(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("oddhatch:kinberry");
    }

    private static void applyNativeOwnership(Mob mob, UUID ownerUuid) {
        if (ownerUuid == null || !(mob.level() instanceof ServerLevel sl)) {
            return;
        }
        ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(ownerUuid);
        if (owner == null) {
            return;
        }
        if (mob instanceof TamableAnimal tamable) {
            tamable.tame(owner);
        }
        if (mob instanceof AbstractHorse horse) {
            horse.tameWithName(owner);
        }
    }

    private static void tryTeleportNearOwner(ServerLevel sl, Mob mob, Player owner) {
        BlockPos base = owner.blockPosition();
        for (int attempt = 0; attempt < 12; attempt++) {
            int dx = mob.getRandom().nextInt(7) - 3;
            int dz = mob.getRandom().nextInt(7) - 3;
            int dy = mob.getRandom().nextInt(3) - 1;
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                continue;
            }
            BlockPos candidate = base.offset(dx, dy, dz);
            BlockPos below = candidate.below();
            BlockState belowState = sl.getBlockState(below);
            if (belowState.getCollisionShape(sl, below).isEmpty()) {
                continue;
            }
            if (belowState.is(Blocks.LAVA) || belowState.is(Blocks.MAGMA_BLOCK) || belowState.is(Blocks.FIRE) || belowState.is(Blocks.CAMPFIRE)) {
                continue;
            }
            double tx = candidate.getX() + 0.5;
            double ty = candidate.getY();
            double tz = candidate.getZ() + 0.5;
            AABB box = mob.getDimensions(mob.getPose()).makeBoundingBox(tx, ty, tz);
            if (sl.noCollision(mob, box) && !sl.containsAnyLiquid(box)) {
                mob.teleportTo(tx, ty, tz);
                mob.getNavigation().stop();
                mob.setDeltaMovement(Vec3.ZERO);
                mob.resetFallDistance();
                return;
            }
        }
    }

    /**
     * Resolves the effective owner UUID for an Oddhatch-tamed mob or a vanilla/modded
     * {@link OwnableEntity} (wolves, cats, parrots, horses, etc.).
     */
    public static UUID getEffectiveOwnerUuid(Entity entity) {
        if (entity == null) {
            return null;
        }
        if (entity instanceof EnderDragonPart part) {
            entity = part.parentMob;
        }
        TamedMobData data = getData(entity);
        if (data != null && data.isTamed() && data.getOwnerUuid() != null) {
            return data.getOwnerUuid();
        }
        if (entity instanceof OwnableEntity ownable) {
            var ref = ownable.getOwnerReference();
            if (ref != null) {
                Entity owner = ownable.getOwner();
                if (owner == null || owner instanceof Player) {
                    return ref.getUUID();
                }
            }
        }
        return null;
    }

    public static boolean isEffectivelyTamed(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity instanceof EnderDragonPart part) {
            entity = part.parentMob;
        }
        TamedMobData data = getData(entity);
        if (data != null && data.isTamed()) {
            return true;
        }
        return entity instanceof OwnableEntity && getEffectiveOwnerUuid(entity) != null;
    }

    /**
     * Points combat-capable adult tamed mobs at the living entity that recently hit their owner.
     * Passive mobs (cows, sheep, pigs, villagers, etc.) are excluded dynamically.
     */
    private static void tickOwnerDefense(Mob mob, TamedMobData data) {
        if (data.getOwnerUuid() == null || !(mob.level() instanceof ServerLevel sl)) {
            return;
        }
        if (!canDefendOwner(mob)) {
            return;
        }
        LivingEntity current = mob.getTarget();
        if (current != null && current.isAlive() && !shouldBlockTargetOrAttack(mob, current)) {
            return;
        }
        ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(data.getOwnerUuid());
        if (owner == null || owner.level() != sl) {
            return;
        }
        LivingEntity attacker = owner.getLastHurtByMob();
        int hurtAge = owner.tickCount - owner.getLastHurtByMobTimestamp();
        if (attacker == null || !attacker.isAlive() || attacker.level() != sl
            || attacker == mob || attacker == owner
            || hurtAge < 0 || hurtAge > 200
            || mob.distanceToSqr(attacker) > 576.0
            || shouldBlockTargetOrAttack(mob, attacker)
            || !mob.canAttack(attacker)) {
            return;
        }
        mob.setTarget(attacker);
        mob.setAggressive(true);
        try {
            if (mob instanceof Warden
                || mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin
                || mob instanceof Hoglin
                || mob instanceof Zoglin) {
                mob.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, attacker, 200L);
                mob.getBrain().setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, attacker.getUUID(), 200L);
            }
        } catch (Throwable ignored) {
        }
    }

    public static boolean canDefendOwner(Mob mob) {
        if (mob == null || mob instanceof TamableAnimal) {
            return false;
        }
        if (mob instanceof net.minecraft.world.entity.monster.Enemy
            || mob instanceof net.minecraft.world.entity.monster.RangedAttackMob) {
            return !(mob instanceof AbstractHorse);
        }
        AttributeInstance attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        return attack != null && attack.getBaseValue() > 0.0;
    }

    public static boolean shouldBlockTargetOrAttack(Entity attacker, Entity target) {
        if (attacker == null) {
            return false;
        }
        if (target instanceof EnderDragonPart part) {
            target = part.parentMob;
        }
        Entity resolvedAttacker = attacker;
        if (attacker instanceof Projectile proj && proj.getOwner() != null) {
            resolvedAttacker = proj.getOwner();
        }

        TamedMobData aData = getData(resolvedAttacker);
        boolean attackerManaged = aData != null && aData.isManaged();
        boolean attackerJuvenile = attackerManaged && aData.isJuvenile();
        boolean attackerTamed = isEffectivelyTamed(resolvedAttacker);
        UUID attackerOwner = attackerTamed ? getEffectiveOwnerUuid(resolvedAttacker) : null;
        boolean attackerIsMob = resolvedAttacker instanceof Mob;

        // Untamed hatched babies stay passive until they grow up.
        if (attackerJuvenile) {
            return true;
        }

        UUID targetUuid = target == null ? null : target.getUUID();
        boolean targetTamed = isEffectivelyTamed(target);
        UUID targetOwner = targetTamed ? getEffectiveOwnerUuid(target) : null;

        return TamedPolicy.shouldBlockTargetOrAttack(
            attackerTamed,
            false,
            attackerOwner,
            attackerIsMob,
            targetUuid,
            targetTamed,
            targetOwner,
            OddhatchApi.getConfig()
        );
    }

    public static boolean shouldBlockGriefing(Entity entity) {
        TamedMobData data = getData(entity);
        OddhatchConfig cfg = OddhatchApi.getConfig();
        return data != null && (data.isJuvenile() && data.isHatchedFromEgg() || TamedPolicy.shouldBlockGriefing(data.isTamed(), cfg));
    }

    public static void recordNativeTaming(Entity entity, UUID ownerUuid, String variant) {
        if (ownerUuid == null || !(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (!OddhatchApi.isTameable(entityId)) {
            return;
        }
        BestiarySavedData.get(serverLevel).recordTamed(ownerUuid, entityId.toString(), variant);
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(ownerUuid);
        if (player != null) {
            BestiarySavedData.syncToPlayer(player, serverLevel, false);
        }
    }

    /**
     * Returns {@code true} if {@code mob} is designed to be ridden with a saddle or harness
     * (Horse, Donkey, Mule, Skeleton Horse, Zombie Horse, Camel, Camel Husk, Pig, Strider,
     * Nautilus, Zombie Nautilus, Happy Ghast, or modded saddle-equippable mobs).
     */
    public static boolean requiresSaddleOrHarness(Mob mob) {
        if (mob instanceof HappyGhast
            || mob instanceof AbstractHorse
            || mob instanceof Pig
            || mob instanceof Strider
            || mob instanceof AbstractNautilus) {
            return true;
        }
        try {
            if (mob.getType().builtInRegistryHolder().is(EntityTypeTags.CAN_EQUIP_SADDLE)
                || mob.getType().builtInRegistryHolder().is(EntityTypeTags.CAN_EQUIP_HARNESS)) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            return mob.isEquippableInSlot(new ItemStack(Items.SADDLE), EquipmentSlot.SADDLE);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Returns the player actively steering this tamed entity when ridden by its owner AND the mob
     * is NOT designed to use a saddle/harness. Saddle-based mounts use vanilla saddle checks.
     */
    public static Player getOddhatchRider(Entity entity) {
        TamedMobData data = getData(entity);
        if (data == null || !data.isTamed() || data.isJuvenile()) {
            return null;
        }
        if (entity instanceof Mob mob && requiresSaddleOrHarness(mob)) {
            return null;
        }
        if (!(entity.getFirstPassenger() instanceof Player rider)) {
            return null;
        }
        if (data.getOwnerUuid() != null && !data.getOwnerUuid().equals(rider.getUUID())) {
            return null;
        }
        return rider;
    }

    /**
     * Computes the world-space facing yaw (0=+Z, +90=-X) matching a mount's rendered body orientation.
     * Accounts for {@link EnderDragon}'s reversed {@code flightHistory} yaw convention.
     */
    public static float getMountFacingYaw(LivingEntity mount) {
        if (mount instanceof EnderDragon dragon) {
            return Mth.wrapDegrees(dragon.flightHistory.get(7).yRot() - 180.0f);
        }
        return Mth.wrapDegrees(mount.yBodyRot);
    }

    /**
     * Keeps the rider's logical torso yaw aligned with the mount's facing direction on both sides
     * (paired with {@code LivingEntityRendererMixin} for exact frame-interpolated client rendering).
     */
    public static void syncPassengerBodyYaw(LivingEntity mount, Player rider) {
        float facing = getMountFacingYaw(mount);
        rider.yBodyRotO = rider.yBodyRot;
        rider.setYBodyRot(facing);
    }

    /**
     * Smoothly updates a mount's pitch (positive = nose up, negative = nose down) and banking roll
     * (negative = lean right) while keeping {@code prev -> O} intact for frame interpolation.
     */
    public static void updateMountTilt(LivingEntity mount, float targetPitch, float targetRoll, float alpha) {
        if (!(mount instanceof MountMotionAccess ma)) {
            return;
        }
        float curP = ma.oddhatch$getMountPitch();
        float curR = ma.oddhatch$getMountRoll();
        float nextP = Mth.lerp(alpha, curP, targetPitch);
        float nextR = Mth.lerp(alpha, curR, targetRoll);
        if (Math.abs(nextP) < 0.05f && Math.abs(targetPitch) < 0.05f) nextP = 0.0f;
        if (Math.abs(nextR) < 0.05f && Math.abs(targetRoll) < 0.05f) nextR = 0.0f;
        ma.oddhatch$setMountMotion(nextP, nextR);
    }

    /**
     * Blocks burrowing Wardens from passing through Bedrock or Barrier (including Overworld bottom bedrock,
     * Nether floor/ceiling bedrock, and custom bedrock walls/structures).
     */
    public static boolean isImpassableForBurrow(BlockState state) {
        return state.is(Blocks.BEDROCK) || state.is(Blocks.BARRIER);
    }

    public static boolean intersectsBedrock(LevelReader level, AABB box) {
        AABB shrunk = box.deflate(1.0E-4);
        int minX = Mth.floor(shrunk.minX);
        int maxX = Mth.floor(shrunk.maxX);
        int minY = Mth.floor(shrunk.minY);
        int maxY = Mth.floor(shrunk.maxY);
        int minZ = Mth.floor(shrunk.minZ);
        int maxZ = Mth.floor(shrunk.maxZ);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    cursor.set(x, y, z);
                    if (isImpassableForBurrow(level.getBlockState(cursor))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Per-axis bedrock/barrier clipping with 6-step bisection so a burrowed Warden slides smoothly
     * along bedrock floors, ceilings, and walls without ever penetrating even slightly.
     */
    public static Vec3 clampBurrowMovement(LevelReader level, AABB currentBox, Vec3 delta) {
        double dx = clipAxisForBedrock(level, currentBox, delta.x, 0);
        AABB boxX = currentBox.move(dx, 0.0, 0.0);
        double dy = clipAxisForBedrock(level, boxX, delta.y, 1);
        AABB boxXY = boxX.move(0.0, dy, 0.0);
        double dz = clipAxisForBedrock(level, boxXY, delta.z, 2);
        return new Vec3(dx, dy, dz);
    }

    private static double clipAxisForBedrock(LevelReader level, AABB box, double amount, int axis) {
        if (Math.abs(amount) < 1.0E-6) {
            return amount;
        }
        if (!intersectsBedrock(level, moveAxis(box, amount, axis))) {
            return amount;
        }
        double lo = 0.0;
        double hi = amount;
        for (int i = 0; i < 6; i++) {
            double mid = (lo + hi) * 0.5;
            if (intersectsBedrock(level, moveAxis(box, mid, axis))) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return lo;
    }

    private static AABB moveAxis(AABB box, double amount, int axis) {
        return switch (axis) {
            case 0 -> box.move(amount, 0.0, 0.0);
            case 1 -> box.move(0.0, amount, 0.0);
            default -> box.move(0.0, 0.0, amount);
        };
    }

    public static void applyDespawnProtections(Mob mob) {
        mob.setPersistenceRequired();
        if (mob instanceof net.minecraft.world.entity.monster.warden.Warden warden) {
            try {
                warden.getBrain().setMemoryWithExpiry(
                    net.minecraft.world.entity.ai.memory.MemoryModuleType.DIG_COOLDOWN,
                    net.minecraft.util.Unit.INSTANCE,
                    12000L
                );
            } catch (Throwable ignored) {
            }
        }
        if (mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) {
            piglin.setImmuneToZombification(true);
        }
        if (mob instanceof net.minecraft.world.entity.monster.hoglin.Hoglin hoglin) {
            hoglin.setImmuneToZombification(true);
        }
        if (mob instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader trader) {
            trader.setDespawnDelay(48000);
        }
    }
}
