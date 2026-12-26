package com.ipoleksenko.oddhatch.content.incubator;

import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import com.ipoleksenko.oddhatch.core.egg.EggHatchService;
import com.ipoleksenko.oddhatch.core.egg.IncubationConditionResult;
import com.ipoleksenko.oddhatch.core.egg.IncubationEnvironmentSampler;
import com.ipoleksenko.oddhatch.core.egg.OddEggData;
import com.ipoleksenko.oddhatch.core.egg.OddEggItem;
import com.ipoleksenko.oddhatch.core.egg.StrangeEggBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

/**
 * Coal- and furnace-fuel-accelerated Incubator ({@code oddhatch:advanced_incubator}).
 * Slot 0 takes eggs (hopper input from top) and slot 1 takes any furnace fuel
 * (hopper input from sides; non-fuel remainders like empty buckets pull from bottom).
 * Speeds up viable habitats by 1.5x and adds burn-time progress (coal adds +1s / +20 ticks).
 */
public class AdvancedIncubatorBlockEntity extends AdvancedIncubatorBlockEntityCompat implements WorldlyContainer, MenuProvider {
    private static final int[] TOP_SLOTS = {0};
    private static final int[] SIDE_SLOTS = {1};
    public static final int COAL_BOOST_TICKS = 20; // +1 second per coal!
    public static final int COAL_CONSUME_INTERVAL = 20; // burns 1 coal per second real time while conditions are viable

    private OddEggData eggData;
    private UUID ownerUuid;
    private boolean storedAsCreative = false;
    private ItemStack coalStack = ItemStack.EMPTY;

    private double fractionalProgress = 0.0;
    private int scanCooldown = 0;
    private int coalBurnCooldown = 0;
    private int coalChargeTicks = 0;
    private boolean burningActive = false;

    private IncubationConditionResult.Rating conditionRating = IncubationConditionResult.Rating.GOOD;
    private double speedMultiplier = 1.0;
    private String conditionHintKey = "oddhatch.condition.neutral";
    private int clientTickCounter = 0;

    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> eggData == null ? 0 : Math.round(eggData.progressFraction() * 100.0f);
                case 1 -> (int) Math.round(speedMultiplier * 10.0);
                case 2 -> conditionRating.ordinal();
                case 3 -> eggData != null ? 1 : 0;
                case 4 -> coalStack.getCount();
                case 5 -> burningActive ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    public AdvancedIncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public boolean hasEgg() { return eggData != null; }
    public OddEggData getEggData() { return eggData; }
    public ItemStack getCoalStack() { return coalStack; }
    public IncubationConditionResult.Rating getConditionRating() { return conditionRating; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public String getConditionHintKey() { return conditionHintKey; }
    public boolean isBurningActive() { return burningActive; }
    public int getClientTickCounter() { return clientTickCounter; }
    public void advanceClientTick() { clientTickCounter++; }

    public static boolean isCoalFuel(ItemStack stack) {
        return isFuel(null, stack);
    }

    public static boolean isFuel(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (level != null && com.ipoleksenko.oddhatch.compat.VersionCompat.isFuel(level, stack)) {
            return true;
        }
        return stack.is(ItemTags.COALS) || stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(Items.COAL_BLOCK);
    }

    private static int fuelTicksFor(ServerLevel level, BlockPos pos, ItemStack stack) {
        int burn = com.ipoleksenko.oddhatch.compat.VersionCompat.getFuelBurnDuration(level, pos, stack);
        if (burn > 0) {
            // Coal (1600 burn ticks) gives +20 incubation ticks (+1s); other fuels scale proportionally.
            return Math.max(1, (int) Math.round(burn / 80.0));
        }
        if (stack.is(Items.COAL_BLOCK)) {
            return COAL_BOOST_TICKS * 10;
        }
        return COAL_BOOST_TICKS;
    }

    public void insertEgg(OddEggData data, UUID owner, boolean creative) {
        this.eggData = data == null ? OddEggData.DEFAULT : data;
        this.ownerUuid = owner;
        this.storedAsCreative = creative;
        this.fractionalProgress = 0.0;
        this.scanCooldown = 0;
        if (this.level instanceof ServerLevel sl) {
            refreshCondition(sl);
        }
        syncAndMarkDirty();
    }

    public OddEggData extractEgg() {
        OddEggData out = this.eggData;
        this.eggData = null;
        this.storedAsCreative = false;
        this.fractionalProgress = 0.0;
        this.burningActive = false;
        syncAndMarkDirty();
        return out;
    }

    public ItemStack createEggItemStack() {
        if (eggData == null) return ItemStack.EMPTY;
        return storedAsCreative
            ? com.ipoleksenko.oddhatch.core.egg.CreativeOddEggItem.createCreativeStack(eggData)
            : OddEggItem.createStack(eggData);
    }

    public void refreshCondition(ServerLevel level) {
        if (eggData == null) return;
        IncubationConditionResult res = IncubationEnvironmentSampler.evaluateAt(level, this.worldPosition, eggData, true);
        this.conditionRating = res.rating();
        // Advanced Incubator boosts non-poor habitat speeds by 1.5x (e.g. Optimal 2.0x -> 3.0x!)
        this.speedMultiplier = res.rating() == IncubationConditionResult.Rating.POOR
            ? res.speedMultiplier()
            : Math.round(res.speedMultiplier() * 1.5 * 10.0) / 10.0;
        this.conditionHintKey = res.hintKey();
    }

    private void syncAndMarkDirty() {
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AdvancedIncubatorBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) {
            return;
        }
        if (be.eggData == null || !OddhatchApi.isTameable(be.eggData.resolvedEntity())) {
            be.burningActive = false;
            return;
        }
        if (--be.scanCooldown <= 0) {
            be.scanCooldown = 20;
            be.refreshCondition(sl);
            be.syncAndMarkDirty();
        }

        // Base habitat incubation step (identical to regular Incubator)
        be.fractionalProgress += be.speedMultiplier;
        int whole = (int) Math.floor(be.fractionalProgress);
        if (whole >= 1) {
            be.fractionalProgress -= whole;
            be.eggData = be.eggData.withProgress(be.eggData.hatchProgress() + whole);
        }

        // Uses any furnace fuel (burnDuration / 80 incubation ticks; container remainders stay or pop out).
        // Skip burning once ready or in poor habitat conditions.
        if (!be.eggData.isReadyToHatch() && be.conditionRating != IncubationConditionResult.Rating.POOR
            && (be.coalChargeTicks > 0 || (!be.coalStack.isEmpty() && isFuel(sl, be.coalStack)))) {
            be.burningActive = true;
            if (--be.coalBurnCooldown <= 0) {
                be.coalBurnCooldown = COAL_CONSUME_INTERVAL;
                if (be.coalChargeTicks <= 0 && !be.coalStack.isEmpty()) {
                    be.coalChargeTicks += fuelTicksFor(sl, pos, be.coalStack);
                    var remainderTmpl = be.coalStack.getItem().getCraftingRemainder();
                    ItemStack remainder = remainderTmpl == null ? ItemStack.EMPTY : remainderTmpl.create();
                    be.coalStack.shrink(1);
                    if (!remainder.isEmpty()) {
                        if (be.coalStack.isEmpty()) {
                            be.coalStack = remainder;
                        } else {
                            net.minecraft.world.level.block.Block.popResource(sl, pos.above(), remainder);
                        }
                    } else if (be.coalStack.isEmpty()) {
                        be.coalStack = ItemStack.EMPTY;
                    }
                }
                int boost = Math.min(COAL_BOOST_TICKS, be.coalChargeTicks);
                if (boost > 0) {
                    be.coalChargeTicks -= boost;
                    int remaining = Math.max(0, be.eggData.hatchDuration() - be.eggData.hatchProgress());
                    int applied = Math.min(remaining, boost);
                    if (applied > 0) {
                        be.eggData = be.eggData.withProgress(be.eggData.hatchProgress() + applied);
                    }
                    be.syncAndMarkDirty();
                    sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.5, 4, 0.22, 0.1, 0.22, 0.01);
                }
            }
        } else {
            be.burningActive = false;
            be.coalBurnCooldown = 0;
        }

        if (sl.getGameTime() % 18 == 0) {
            var particle = be.burningActive ? ParticleTypes.FLAME
                : switch (be.conditionRating) {
                    case OPTIMAL -> ParticleTypes.HAPPY_VILLAGER;
                    case GOOD -> ParticleTypes.ENCHANT;
                    case POOR -> ParticleTypes.SMOKE;
                };
            sl.sendParticles(particle, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 2, 0.2, 0.15, 0.2, 0.01);
        }

        if (be.eggData.isReadyToHatch()) {
            OddEggData toHatch = be.eggData;
            UUID owner = be.ownerUuid;
            be.eggData = null;
            be.storedAsCreative = false;
            be.fractionalProgress = 0.0;
            be.burningActive = false;
            be.syncAndMarkDirty();
            EggHatchService.tryHatchFromIncubator(sl, pos.above(), toHatch, owner);
        }
    }

    // --- WorldlyContainer (Slot 0: Egg, Slot 1: Coal) ---
    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.UP ? TOP_SLOTS : SIDE_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return direction == Direction.DOWN && slot == 1 && !isFuel(this.level, stack);
    }

    @Override
    public int getContainerSize() { return 2; }

    @Override
    public boolean isEmpty() { return eggData == null && coalStack.isEmpty(); }

    @Override
    public ItemStack getItem(int slot) {
        if (slot == 0) return createEggItemStack();
        if (slot == 1) return coalStack;
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (amount <= 0) return ItemStack.EMPTY;
        if (slot == 0 && eggData != null) {
            ItemStack out = createEggItemStack();
            extractEgg();
            return out;
        }
        if (slot == 1 && !coalStack.isEmpty()) {
            ItemStack taken = coalStack.split(amount);
            if (coalStack.isEmpty()) coalStack = ItemStack.EMPTY;
            syncAndMarkDirty();
            return taken;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot == 0 && eggData != null) {
            ItemStack out = createEggItemStack();
            this.eggData = null;
            this.storedAsCreative = false;
            this.fractionalProgress = 0.0;
            return out;
        }
        if (slot == 1) {
            ItemStack out = coalStack;
            coalStack = ItemStack.EMPTY;
            return out;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0) {
            if (stack.isEmpty()) {
                extractEgg();
            } else if (stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM)) {
                insertEgg(OddEggItem.getEggData(stack), this.ownerUuid, stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM));
            }
        } else if (slot == 1) {
            this.coalStack = stack.isEmpty() ? ItemStack.EMPTY : stack;
            syncAndMarkDirty();
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == 0) return stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM);
        if (slot == 1) return isFuel(this.level, stack);
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
            && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        extractEgg();
        coalStack = ItemStack.EMPTY;
        syncAndMarkDirty();
    }

    // --- MenuProvider ---
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.oddhatch.advanced_incubator");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
        if (this.ownerUuid == null && player != null) {
            this.ownerUuid = player.getUUID();
        }
        return new AdvancedIncubatorMenu(containerId, playerInv, this, this.menuData);
    }

    // --- NBT Persistence ---
    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("has_egg", eggData != null);
        out.putBoolean("is_creative_egg", storedAsCreative);
        if (eggData != null) {
            StrangeEggBlockEntity.saveEggDataFields(out, eggData);
        }
        if (!coalStack.isEmpty()) {
            out.putString("coal_item", BuiltInRegistries.ITEM.getKey(coalStack.getItem()).toString());
            out.putInt("coal_count", coalStack.getCount());
        }
        out.putDouble("frac_progress", fractionalProgress);
        out.putInt("coal_cooldown", coalBurnCooldown);
        out.putInt("coal_charge", coalChargeTicks);
        out.putBoolean("burning_active", burningActive);
        out.putString("rating", conditionRating.getSerialized());
        out.putDouble("speed_mult", speedMultiplier);
        out.putString("hint_key", conditionHintKey);
        if (ownerUuid != null) out.putString("owner_uuid", ownerUuid.toString());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.storedAsCreative = in.getBooleanOr("is_creative_egg", false);
        this.eggData = in.getBooleanOr("has_egg", false) ? StrangeEggBlockEntity.loadEggDataFields(in, OddhatchApi.getConfig().normalHatchTicks) : null;
        int coalCount = in.getIntOr("coal_count", 0);
        if (coalCount > 0) {
            String itemId = in.getStringOr("coal_item", "minecraft:coal");
            Item item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(itemId)).orElse(Items.COAL);
            this.coalStack = new ItemStack(item, Math.min(64, coalCount));
        } else {
            this.coalStack = ItemStack.EMPTY;
        }
        this.fractionalProgress = in.getDoubleOr("frac_progress", 0.0);
        this.coalBurnCooldown = in.getIntOr("coal_cooldown", 0);
        this.coalChargeTicks = in.getIntOr("coal_charge", 0);
        this.burningActive = in.getBooleanOr("burning_active", false);
        String r = in.getStringOr("rating", "good");
        this.conditionRating = switch (r) {
            case "optimal" -> IncubationConditionResult.Rating.OPTIMAL;
            case "poor" -> IncubationConditionResult.Rating.POOR;
            default -> IncubationConditionResult.Rating.GOOD;
        };
        this.speedMultiplier = in.getDoubleOr("speed_mult", 1.0);
        this.conditionHintKey = in.getStringOr("hint_key", "oddhatch.condition.neutral");
        in.getString("owner_uuid").ifPresent(s -> {
            try { this.ownerUuid = UUID.fromString(s); } catch (IllegalArgumentException ignored) { this.ownerUuid = null; }
        });
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null && !this.level.isClientSide()) {
            if (eggData != null) {
                net.minecraft.world.Containers.dropItemStack(
                    this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, createEggItemStack()
                );
                this.eggData = null;
                this.storedAsCreative = false;
            }
            if (!coalStack.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(
                    this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, coalStack.copy()
                );
                this.coalStack = ItemStack.EMPTY;
            }
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void fillUpdateTag(CompoundTag tag) {
        tag.putBoolean("has_egg", eggData != null);
        tag.putBoolean("is_creative_egg", storedAsCreative);
        if (eggData != null) {
            StrangeEggBlockEntity.fillEggUpdateTagFields(tag, eggData, storedAsCreative);
        }
        tag.putBoolean("burning_active", burningActive);
        tag.putString("rating", conditionRating.getSerialized());
        tag.putDouble("speed_mult", speedMultiplier);
        tag.putString("hint_key", conditionHintKey);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
