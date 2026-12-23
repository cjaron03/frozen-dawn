package com.frozendawn.block;

import com.frozendawn.defense.ArcFenceFault;
import com.frozendawn.defense.ArcFenceGrid;
import com.frozendawn.defense.ArcFenceSpans;
import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.power.PoweredMachine;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An Arc Fence Post on the grid. It wants 500 W while any span it bounds is intact, and looks at its spans again on
 * the tick after each grid allocation, when its own payment changes, and when a block beside it changes.
 */
public final class ArcFencePostBlockEntity extends BlockEntity implements PoweredMachine {
    public static final int WATTS = 500, PULSE_WATTS = 1000, ALARM_TICKS = 100;
    private boolean paid, intact, dirty = true, paying;
    /** Shocks this post pays for, counted by grid window: a shock at tick t falls in window (t - 1) / 20. */
    private long shockWindow = Long.MIN_VALUE;
    private int shocksInWindow, shocksInWindowBefore;
    /** Ticks the alarm has left. */
    private int alarm;
    /** The worst fault among its spans, and the first wet or iced wire if that is what it is. */
    private ArcFenceFault fault = ArcFenceFault.NONE;
    private Optional<BlockPos> faultAt = Optional.empty();

    public ArcFencePostBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.ARC_FENCE_POST.get(), pos, state); }

    @Override public boolean wantsPower() { return intact; }
    /**
     * 500 W, and 1 kW more for each shock of the window being billed. The grid's allocation at the end of a window asks
     * for that window's shocks; the ticks after it pay for them.
     */
    @Override public int demandWatts() {
        if (level == null) return WATTS;
        long window = Math.floorDiv(level.getGameTime() - 1, 20) - (paying ? 1 : 0);
        return WATTS + PULSE_WATTS * shocksIn(window);
    }

    private int shocksIn(long window) {
        return window == shockWindow ? shocksInWindow : window == shockWindow - 1 ? shocksInWindowBefore : 0;
    }

    /** A shock on a span this post pays for, which raises its alarm. */
    public void shocked() {
        if (level == null) return;
        long window = Math.floorDiv(level.getGameTime() - 1, 20);
        if (window != shockWindow) {
            shocksInWindowBefore = window == shockWindow + 1 ? shocksInWindow : 0;
            shockWindow = window;
            shocksInWindow = 0;
        }
        shocksInWindow++;
        alarm();
    }

    /** Paid for this tick by the grid. */
    public boolean paid() { return paid; }

    /** Sounding its alarm. */
    public boolean alarmed() { return alarm > 0; }

    /** Raises the alarm, or starts its five seconds again: redstone 15, and a call to the Sentinel lights in reach. */
    public void alarm() {
        boolean quiet = alarm == 0;
        alarm = ALARM_TICKS;
        setChanged();
        if (quiet && level instanceof ServerLevel l) alarmChanged(l);
    }

    private void alarmChanged(ServerLevel l) {
        l.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        FloodlightBlock.callerChanged(l, worldPosition);
    }

    /** What an empty hand reads off the post: the fault its insulators show, and where to look for it. */
    public Component reading() {
        String key = "message.frozendawn.arc_fence_post.";
        return switch (fault) {
            case NONE -> Component.translatable(key + (getBlockState().getValue(ArcFencePostBlock.LIT) ? "live" : "no_wire"));
            case TOO_LONG -> Component.translatable(key + "too_long", ArcFenceSpans.MAX_WIRES);
            default -> faultAt.map(at -> Component.translatable(key + fault.getSerializedName(), at.getX(), at.getY(), at.getZ()))
                    .orElseGet(() -> Component.translatable(key + fault.getSerializedName()));
        };
    }

    /** Something in or beside a span of this post changed: look at the spans again on the next tick. */
    public void lookAgain() { dirty = true; }

    public void serverTick() {
        if (!(level instanceof ServerLevel l)) return;
        if (alarm > 0 && --alarm == 0) alarmChanged(l);
        boolean was = paid;
        paying = true;
        try {
            paid = intact && PowerNetworks.consumeMachineTick(l, worldPosition);
        } finally {
            paying = false;
        }
        if (dirty || paid != was || l.getGameTime() % 20 == 1) refresh(l);
    }

    private void refresh(ServerLevel l) {
        dirty = false;
        boolean anyIntact = false, anyLive = false;
        fault = ArcFenceFault.NONE;
        faultAt = Optional.empty();
        Set<BlockPos> seen = new HashSet<>();
        for (Direction d : Direction.values()) {
            BlockPos next = worldPosition.relative(d);
            if (seen.contains(next) || !ArcFenceGrid.isWire(l, next)) continue;
            var result = ArcFenceGrid.refreshSpan(l, next);
            seen.addAll(result.span().wires());
            anyIntact |= result.intact();
            anyLive |= result.live();
            var worst = fault.or(result.fault());
            if (worst != fault) faultAt = result.at();
            fault = worst;
        }
        dirty = false;  // this post's own refresh changed the wire it looked at; that needs no second look
        intact = anyIntact;
        ArcFenceGrid.setQuietly(l, worldPosition, getBlockState().setValue(ArcFencePostBlock.LIT, anyLive)
                .setValue(ArcFencePostBlock.FAULT, fault));
    }

    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel l) PowerNetworks.machineLoaded(l, worldPosition); }
    @Override public void setRemoved() { if (level instanceof ServerLevel l) PowerNetworks.machineRemoved(l, worldPosition); super.setRemoved(); }

    @Override public void onChunkUnloaded() {
        if (level instanceof ServerLevel l) ArcFenceGrid.forget(l, worldPosition);
        super.onChunkUnloaded();
    }

    /** An alarm caught by a save goes on after it, so whatever its redstone powers is let go when it ends. */
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (alarm > 0) tag.putInt("alarm", alarm);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        alarm = tag.getInt("alarm");
    }
}
