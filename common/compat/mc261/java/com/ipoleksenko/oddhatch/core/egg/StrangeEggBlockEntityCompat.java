package com.ipoleksenko.oddhatch.core.egg;

import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;
import java.util.UUID;

/** MC 26.1-26.3 compat subclass providing {@code getUpdateTag(HolderLookup.Provider)}. */
public class StrangeEggBlockEntityCompat extends BlockEntity {
    public StrangeEggBlockEntityCompat(BlockPos pos, BlockState state) {
        super(OddhatchRegistry.STRANGE_EGG_BE_TYPE, pos, state);
    }

    protected void fillUpdateTag(CompoundTag tag) {}

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        fillUpdateTag(tag);
        return tag;
    }
}
