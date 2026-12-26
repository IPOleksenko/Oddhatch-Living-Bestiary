package com.ipoleksenko.oddhatch.content.recycler;

import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * Turns any two non-boss Odd Eggs into one random non-boss Odd Egg
 * after {@link #PROCESS_DURATION} ticks.
 */
public class EggRecyclerBlockEntity extends EggRecyclerBlockEntityCompat implements WorldlyContainer, MenuProvider {
    private static final int[] INPUT_SLOTS = {0, 1};
    private static final int[] OUTPUT_SLOTS = {2};
    public static final int PROCESS_DURATION = 100; // 5 seconds
    private static final Random RNG = new Random();
    private static volatile List<Identifier> cachedNonBossPool = null;

    public static void invalidatePoolCache() {
        cachedNonBossPool = null;
    }

    private ItemStack inputA = ItemStack.EMPTY;
    private ItemStack inputB = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private int processTicks = 0;
    private int clientTickCounter = 0;

    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> processTicks;
                case 1 -> PROCESS_DURATION;
                case 2 -> (canRecycle() ? 1 : 0);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public EggRecyclerBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public int getProcessTicks() { return processTicks; }
    public int getClientTickCounter() { return clientTickCounter; }
    public void advanceClientTick() { clientTickCounter++; }
    public ItemStack getInputA() { return inputA; }
    public ItemStack getInputB() { return inputB; }
    public ItemStack getOutput() { return output; }

    /** Rejects creative eggs and boss eggs. */
    public static boolean isValidInputEgg(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(OddhatchRegistry.ODD_EGG_ITEM)) {
            return false;
        }
        OddEggData data = OddEggItem.getEggData(stack);
        return !OddhatchApi.isBossEntity(data.resolvedEntity());
    }

    public static boolean isBossEgg(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(OddhatchRegistry.ODD_EGG_ITEM)) {
            return false;
        }
        return OddhatchApi.isBossEntity(OddEggItem.getEggData(stack).resolvedEntity());
    }

    private boolean canRecycle() {
        return isValidInputEgg(inputA) && isValidInputEgg(inputB) && output.isEmpty();
    }

    private void syncAndMarkDirty() {
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EggRecyclerBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) {
            return;
        }
        if (!be.canRecycle()) {
            if (be.processTicks != 0) {
                be.processTicks = 0;
                be.syncAndMarkDirty();
            }
            return;
        }

        be.processTicks++;
        if (be.processTicks % 10 == 0) {
            sl.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 4, 0.2, 0.15, 0.2, 0.05);
        }

        if (be.processTicks >= PROCESS_DURATION) {
            be.processTicks = 0;
            Identifier rolled = rollRandomNonBossMob(sl);
            if (rolled != null) {
                be.inputA = ItemStack.EMPTY;
                be.inputB = ItemStack.EMPTY;
                Identifier dimId = sl.dimension().identifier();
                Identifier biomeId = sl.getBiome(pos).unwrapKey().map(k -> k.identifier()).orElse(OddEggData.DEFAULT_BIOME);
                OddEggData outData = new OddEggData(
                    dimId, biomeId, rolled, EggOriginType.CRAFTED,
                    0, OddhatchApi.resolveHatchTicks(rolled),
                    OddhatchApi.resolveEggTexture(rolled), Optional.empty()
                );
                be.output = OddEggItem.createStack(outData);
                sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9f, 1.15f);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0.02);
            }
            be.syncAndMarkDirty();
        }
    }

    /** Picks a random tameable non-boss mob from all registered entities. */
    public static Identifier rollRandomNonBossMob(ServerLevel level) {
        List<Identifier> pool = cachedNonBossPool;
        if (pool == null) {
            List<Identifier> built = new ArrayList<>();
            for (Identifier id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
                if (OddhatchApi.isBossEntity(id) || !OddhatchApi.isTameable(id)) {
                    continue;
                }
                var opt = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
                if (opt.isEmpty()) continue;
                try {
                    var test = opt.get().create(level, EntitySpawnReason.COMMAND);
                    if (test != null) {
                        if (test instanceof Mob) {
                            built.add(id);
                        }
                        test.discard();
                    }
                } catch (Throwable ignored) {
                }
            }
            pool = List.copyOf(built);
            cachedNonBossPool = pool;
        }
        if (pool.isEmpty()) {
            return OddEggData.DEFAULT_ENTITY;
        }
        // Re-check opt-out and boss status in case datapacks reloaded.
        for (int attempt = 0; attempt < 24; attempt++) {
            Identifier candidate = pool.get(RNG.nextInt(pool.size()));
            if (!OddhatchApi.isBossEntity(candidate) && OddhatchApi.isTameable(candidate)) {
                return candidate;
            }
        }
        return pool.stream()
            .filter(id -> !OddhatchApi.isBossEntity(id) && OddhatchApi.isTameable(id))
            .findFirst()
            .orElse(OddEggData.DEFAULT_ENTITY);
    }

    // --- WorldlyContainer (0 & 1 inputs top/side, 2 output bottom) ---
    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return (slot == 0 || slot == 1) && isValidInputEgg(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == 2;
    }

    @Override
    public int getContainerSize() { return 3; }

    @Override
    public boolean isEmpty() { return inputA.isEmpty() && inputB.isEmpty() && output.isEmpty(); }

    @Override
    public ItemStack getItem(int slot) {
        return switch (slot) {
            case 0 -> inputA;
            case 1 -> inputB;
            case 2 -> output;
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack stack = getItem(slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack split = stack.split(amount);
        if (stack.isEmpty()) setItem(slot, ItemStack.EMPTY);
        else syncAndMarkDirty();
        return split;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack old = getItem(slot);
        switch (slot) {
            case 0 -> inputA = ItemStack.EMPTY;
            case 1 -> inputB = ItemStack.EMPTY;
            case 2 -> output = ItemStack.EMPTY;
            default -> {}
        }
        return old;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        switch (slot) {
            case 0 -> inputA = stack.isEmpty() ? ItemStack.EMPTY : stack;
            case 1 -> inputB = stack.isEmpty() ? ItemStack.EMPTY : stack;
            case 2 -> output = stack.isEmpty() ? ItemStack.EMPTY : stack;
            default -> { return; }
        }
        syncAndMarkDirty();
    }

    @Override
    public int getMaxStackSize() { return 1; }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return (slot == 0 || slot == 1) && isValidInputEgg(stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
            && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        inputA = ItemStack.EMPTY;
        inputB = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        processTicks = 0;
        syncAndMarkDirty();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null && !this.level.isClientSide()) {
            double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
            if (!inputA.isEmpty()) Containers.dropItemStack(this.level, x, y, z, inputA.copy());
            if (!inputB.isEmpty()) Containers.dropItemStack(this.level, x, y, z, inputB.copy());
            if (!output.isEmpty()) Containers.dropItemStack(this.level, x, y, z, output.copy());
            inputA = ItemStack.EMPTY;
            inputB = ItemStack.EMPTY;
            output = ItemStack.EMPTY;
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.oddhatch.egg_recycler");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInv, Player player) {
        return new EggRecyclerMenu(containerId, playerInv, this, this.menuData);
    }

    // --- NBT Persistence (reusing shared StrangeEggBlockEntity codec helpers) ---
    private static void saveEggSlot(ValueOutput out, String prefix, ItemStack stack) {
        if (stack.isEmpty() || !stack.is(OddhatchRegistry.ODD_EGG_ITEM)) {
            out.putBoolean(prefix + "_has", false);
            return;
        }
        out.putBoolean(prefix + "_has", true);
        StrangeEggBlockEntity.saveEggDataFields(out, prefix + "_", OddEggItem.getEggData(stack));
    }

    private static ItemStack loadEggSlot(ValueInput in, String prefix) {
        if (!in.getBooleanOr(prefix + "_has", false)) {
            return ItemStack.EMPTY;
        }
        return OddEggItem.createStack(
            StrangeEggBlockEntity.loadEggDataFields(in, prefix + "_", OddhatchApi.getConfig().normalHatchTicks)
        );
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        saveEggSlot(out, "slot0", inputA);
        saveEggSlot(out, "slot1", inputB);
        saveEggSlot(out, "slot2", output);
        out.putInt("process_ticks", processTicks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.inputA = loadEggSlot(in, "slot0");
        this.inputB = loadEggSlot(in, "slot1");
        this.output = loadEggSlot(in, "slot2");
        this.processTicks = in.getIntOr("process_ticks", 0);
    }

    @Override
    protected void fillUpdateTag(CompoundTag tag) {
        tag.putBoolean("has_a", !inputA.isEmpty());
        tag.putBoolean("has_b", !inputB.isEmpty());
        tag.putBoolean("has_out", !output.isEmpty());
        tag.putInt("process_ticks", processTicks);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
