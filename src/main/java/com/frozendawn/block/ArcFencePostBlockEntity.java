package com.frozendawn.block;

import com.frozendawn.defense.ArcFenceGrid;
import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.power.PoweredMachine;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An Arc Fence Post on the grid. It wants 500 W while any span it bounds is intact, and looks at its spans again on
 * the tick after each grid allocation, when its own payment changes, and when a block beside it changes.
 */
public final class ArcFencePostBlockEntity extends BlockEntity implements PoweredMachine {
    public static final int WATTS = 500, PULSE_WATTS = 1000;
    private boolean paid, intact, dirty = true;

    public ArcFencePostBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.ARC_FENCE_POST.get(), pos, state); }

    @Override public boolean wantsPower() { return intact; }
    @Override public int demandWatts() { return WATTS; }

    /** Paid for this tick by the grid. */
    public boolean paid() { return paid; }

    /** Something in or beside a span of this post changed: look at the spans again on the next tick. */
    public void lookAgain() { dirty = true; }

    public void serverTick() {
        if (!(level instanceof ServerLevel l)) return;
        boolean was = paid;
        paid = intact && PowerNetworks.consumeMachineTick(l, worldPosition);
        if (dirty || paid != was || l.getGameTime() % 20 == 1) refresh(l);
    }

    private void refresh(ServerLevel l) {
        dirty = false;
        boolean anyIntact = false, anyLive = false;
        Set<BlockPos> seen = new HashSet<>();
        for (Direction d : Direction.values()) {
            BlockPos next = worldPosition.relative(d);
            if (seen.contains(next) || !ArcFenceGrid.isWire(l, next)) continue;
            var result = ArcFenceGrid.refreshSpan(l, next);
            seen.addAll(result.span().wires());
            anyIntact |= result.intact();
            anyLive |= result.live();
        }
        dirty = false;  // this post's own refresh changed the wire it looked at; that needs no second look
        intact = anyIntact;
        ArcFenceGrid.setQuietly(l, worldPosition, getBlockState().setValue(ArcFencePostBlock.LIT, anyLive));
    }

    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel l) PowerNetworks.machineLoaded(l, worldPosition); }
    @Override public void setRemoved() { if (level instanceof ServerLevel l) PowerNetworks.machineRemoved(l, worldPosition); super.setRemoved(); }
}
