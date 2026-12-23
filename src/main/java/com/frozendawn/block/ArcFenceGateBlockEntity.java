package com.frozendawn.block;

import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.item.OrsaIdBadgeItem;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.power.PoweredMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** An Arc Fence Gate's badge reader, in its lower half: a 500 W grid load of its own. */
public final class ArcFenceGateBlockEntity extends BlockEntity implements PoweredMachine {
    public static final int WATTS = 500;
    /** It opens for a badge this many blocks from its doorway, and shuts this long after the last one has left. */
    public static final double RANGE = 3;
    public static final int LOOK_TICKS = 5, SHUT_TICKS = 20;
    /** When a look first found no badge near, or -1 while one is. */
    private long clearSince = -1;

    public ArcFenceGateBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.ARC_FENCE_GATE.get(), pos, state); }

    @Override public boolean wantsPower() { return true; }
    @Override public int demandWatts() { return WATTS; }

    public void serverTick() {
        if (!(level instanceof ServerLevel l)) return;
        boolean paid = PowerNetworks.consumeMachineTick(l, worldPosition);
        if (paid != getBlockState().getValue(ArcFenceGateBlock.POWERED)) {
            ArcFenceGateBlock.setBoth(l, worldPosition, state -> state.setValue(ArcFenceGateBlock.POWERED, paid));
        }
        if (!paid) {
            clearSince = -1;   // it stays as it is, and a badge gets its full second once power is back
            return;
        }
        long now = l.getGameTime();
        if (now % LOOK_TICKS != 0) return;
        if (badgeNear(l)) {
            clearSince = -1;
            ArcFenceGateBlock.swing(l, worldPosition, true);
        } else if (clearSince < 0 || now < clearSince) {
            clearSince = now;
        } else if (now - clearSince >= SHUT_TICKS) {
            ArcFenceGateBlock.swing(l, worldPosition, false);
        }
    }

    private boolean badgeNear(ServerLevel l) {
        var reach = ArcFenceGateBlock.doorway(worldPosition).inflate(RANGE);
        return l.players().stream().anyMatch(player -> player.isAlive() && !player.isSpectator()
                && reach.intersects(player.getBoundingBox()) && OrsaIdBadgeItem.carriedBy(player));
    }

    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel l) PowerNetworks.machineLoaded(l, worldPosition); }
    @Override public void setRemoved() { if (level instanceof ServerLevel l) PowerNetworks.machineRemoved(l, worldPosition); super.setRemoved(); }
}
