package com.frozendawn.descent;

import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.lore.PayoffState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the slot's synced {@code empty} flag in step with the E11 plug ({@link PayoffState#maeveEscaped}): on load
 * and every {@link #CHECK_TICKS} ticks, sending a block update only when the flag changes.
 */
public final class DescentSlotBlockEntity extends BlockEntity {
    public static final int CHECK_TICKS = 100;
    private boolean empty;

    public DescentSlotBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DESCENT_SLOT.get(), pos, state);
    }

    /** True when the slot draws as bare panel. */
    public boolean isEmpty() {
        return empty;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) refresh(server);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, DescentSlotBlockEntity slot) {
        if (level instanceof ServerLevel server && server.getGameTime() % CHECK_TICKS == 0) slot.refresh(server);
    }

    private void refresh(ServerLevel server) {
        boolean now = !DescentSlot.shows(PayoffState.maeveEscaped(server.getServer()));
        if (now == empty) return;
        empty = now;
        setChanged();
        server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("empty", empty);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        empty = tag.getBoolean("empty");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
