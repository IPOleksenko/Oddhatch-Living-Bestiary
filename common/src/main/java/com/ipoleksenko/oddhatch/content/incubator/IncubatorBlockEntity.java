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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.UUID;

/**
 * Persistent BlockEntity for {@code oddhatch:incubator} with 1 egg slot GUI &amp; habitat evaluation.
 */
public class IncubatorBlockEntity extends IncubatorBlockEntityCompat implements Container, MenuProvider {
    private OddEggData eggData;
    private UUID ownerUuid;
    private double fractionalProgress = 0.0;
    private int scanCooldown = 0;
    private IncubationConditionResult.Rating conditionRating = IncubationConditionResult.Rating.GOOD;
    private double speedMultiplier = 1.0;
    private String conditionHintKey = "oddhatch.condition.neutral";
    private int clientTickCounter = 0;
    private boolean storedAsCreative = false;

    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> eggData == null ? 0 : Math.round(eggData.progressFraction() * 100.0f);
                case 1 -> (int) Math.round(speedMultiplier * 10.0);
                case 2 -> conditionRating.ordinal();
                case 3 -> eggData != null ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public IncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public boolean hasEgg() { return eggData != null; }
    public OddEggData getEggData() { return eggData; }
    public UUID getOwnerUuid() { return ownerUuid; }
    public IncubationConditionResult.Rating getConditionRating() { return conditionRating; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public String getConditionHintKey() { return conditionHintKey; }
    public int getClientTickCounter() { return clientTickCounter; }
    public void advanceClientTick() { clientTickCounter++; }

    public void insertEgg(OddEggData data, UUID owner) {
        insertEgg(data, owner, false);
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
        this.speedMultiplier = res.speedMultiplier();
        this.conditionHintKey = res.hintKey();
    }

    private void syncAndMarkDirty() {
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IncubatorBlockEntity be) {
        if (!(level instanceof ServerLevel sl) || be.eggData == null) {
            return;
        }
        if (!OddhatchApi.isTameable(be.eggData.resolvedEntity())) {
            return;
        }
        if (--be.scanCooldown <= 0) {
            be.scanCooldown = 20;
            be.refreshCondition(sl);
            be.syncAndMarkDirty();
        }

        be.fractionalProgress += be.speedMultiplier;
        int whole = (int) Math.floor(be.fractionalProgress);
        if (whole >= 1) {
            be.fractionalProgress -= whole;
            be.eggData = be.eggData.withProgress(be.eggData.hatchProgress() + whole);
        }

        if (sl.getGameTime() % 18 == 0) {
            var particle = switch (be.conditionRating) {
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
            be.syncAndMarkDirty();
            EggHatchService.tryHatchFromIncubator(sl, pos.above(), toHatch, owner);
        }
    }

    // --- Container (1 slot: egg) ---
    @Override
    public int getContainerSize() { return 1; }

    @Override
    public boolean isEmpty() { return eggData == null; }

    @Override
    public ItemStack getItem(int slot) {
        return slot == 0 ? createEggItemStack() : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot != 0 || eggData == null || amount <= 0) return ItemStack.EMPTY;
        ItemStack out = createEggItemStack();
        extractEgg();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0 || eggData == null) return ItemStack.EMPTY;
        ItemStack out = createEggItemStack();
        this.eggData = null;
        this.storedAsCreative = false;
        this.fractionalProgress = 0.0;
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot != 0) return;
        if (stack.isEmpty()) {
            extractEgg();
        } else if (stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM)) {
            insertEgg(OddEggItem.getEggData(stack), this.ownerUuid, stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM));
        }
    }

    @Override
    public int getMaxStackSize() { return 1; }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && (stack.is(OddhatchRegistry.ODD_EGG_ITEM) || stack.is(OddhatchRegistry.CREATIVE_ODD_EGG_ITEM));
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
            && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        extractEgg();
    }

    // --- MenuProvider ---
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.oddhatch.incubator");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
        if (this.ownerUuid == null && player != null) {
            this.ownerUuid = player.getUUID();
        }
        return new IncubatorMenu(containerId, playerInv, this, this.menuData);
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
        out.putDouble("frac_progress", fractionalProgress);
        out.putString("rating", conditionRating.getSerialized());
        out.putDouble("speed_mult", speedMultiplier);
        out.putString("hint_key", conditionHintKey);
        if (ownerUuid != null) out.putString("owner_uuid", ownerUuid.toString());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.storedAsCreative = in.getBooleanOr("is_creative_egg", false);
        if (in.getBooleanOr("has_egg", false)) {
            this.eggData = StrangeEggBlockEntity.loadEggDataFields(in, OddhatchApi.getConfig().normalHatchTicks);
        } else {
            this.eggData = null;
        }
        this.fractionalProgress = in.getDoubleOr("frac_progress", 0.0);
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
        if (this.level != null && !this.level.isClientSide() && eggData != null) {
            net.minecraft.world.Containers.dropItemStack(
                this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, createEggItemStack()
            );
            this.eggData = null;
            this.storedAsCreative = false;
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
        tag.putString("rating", conditionRating.getSerialized());
        tag.putDouble("speed_mult", speedMultiplier);
        tag.putString("hint_key", conditionHintKey);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
