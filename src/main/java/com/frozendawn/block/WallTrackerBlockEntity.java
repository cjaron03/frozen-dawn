package com.frozendawn.block;

import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerGlitch;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerTrails;
import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.item.OrsaIdBadgeItem;
import com.frozendawn.item.ProximityTrackerItem;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.power.PoweredMachine;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Wall Tracker's ping: paid tick by tick as a grid machine, it keeps the last ping's nearest blip and count. */
public final class WallTrackerBlockEntity extends BlockEntity implements PoweredMachine {
    public static final int WATTS = 1000, RANGE = 24;
    /** Ticks the lens flashes after a ping that found a blip. */
    public static final int BLINK_TICKS = 4;
    private boolean powered;
    private double nearest = -1;
    private int count;
    /** Of the last paid ping, never saved: who it saw, how the base feed draws them, and where they stood. */
    private List<Entity> seen = List.of();
    private List<TrackerDot> dots = List.of();
    private Map<Long, Vec3> last = Map.of();
    private long pingedAt = Long.MIN_VALUE;

    public WallTrackerBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.WALL_TRACKER.get(), pos, state); }

    @Override public boolean wantsPower() { return true; }
    @Override public int demandWatts() { return WATTS; }

    public boolean powered() { return powered; }
    public OptionalDouble nearest() { return nearest < 0 ? OptionalDouble.empty() : OptionalDouble.of(nearest); }
    public int count() { return count; }

    /** Who the last paid ping saw, nearest first, less any since dead, unloaded or in another dimension. */
    public List<Entity> seen() { return seen.stream().filter(e -> e.isAlive() && e.level() == level).toList(); }

    /** The last paid ping as the base feed draws it, bearings from north: live dots, then trails, each nearest first. */
    public List<TrackerDot> dots() { return dots; }

    /** The game time of the last paid ping, or {@code Long.MIN_VALUE} before one. */
    public long pingedAt() { return pingedAt; }

    /** Whether it is paid for and still pinging: a loaded tracker in a chunk that does not tick has nothing new to say. */
    public boolean reporting() { return powered && level != null && level.getGameTime() - pingedAt <= TrackerScan.PING_TICKS; }

    /** 15 at point blank, falling to 0 at the edge of range; 0 with no blip. */
    public int signal() {
        return nearest < 0 ? 0 : Math.clamp(15 - (int) Math.floor(nearest * 15 / RANGE), 0, 15);
    }

    public void serverTick() {
        if (!(level instanceof ServerLevel l)) return;
        long time = l.getGameTime();
        powered = PowerNetworks.consumeMachineTick(l, worldPosition);
        if (TrackerScan.isPing(time)) ping(l);
        var next = getBlockState().setValue(WallTrackerBlock.POWERED, powered);
        if (next.getValue(WallTrackerBlock.BLINK) && time % TrackerScan.PING_TICKS >= BLINK_TICKS)
            next = next.setValue(WallTrackerBlock.BLINK, false);
        if (next != getBlockState()) l.setBlock(worldPosition, next, 3);
    }

    private void ping(ServerLevel l) {
        int before = signal();
        List<TrackerScan.Blip> blips = powered ? scan(l) : forget();
        nearest = blips.isEmpty() ? -1 : blips.get(0).distance();
        count = blips.size();
        var state = getBlockState().setValue(WallTrackerBlock.ACTIVE, count > 0).setValue(WallTrackerBlock.BLINK, count > 0);
        boolean wasActive = getBlockState().getValue(WallTrackerBlock.ACTIVE);
        if (state != getBlockState()) l.setBlock(worldPosition, state, 3);
        if (wasActive != count > 0) FloodlightBlock.callerChanged(l, worldPosition);
        if (signal() != before) l.updateNeighborsAt(worldPosition, state.getBlock());
        setChanged();
    }

    private List<TrackerScan.Blip> forget() {
        seen = List.of();
        dots = List.of();
        last = Map.of();
        pingedAt = Long.MIN_VALUE;
        return List.of();
    }

    private List<TrackerScan.Blip> scan(ServerLevel l) {
        var centre = worldPosition.getCenter();
        List<Entity> nearby = l.getEntities((Entity) null, new AABB(worldPosition).inflate(RANGE), e -> !e.isSpectator());
        var blips = TrackerScan.blips(ProximityTrackerItem.movers(nearby), centre, null, 360, RANGE);
        if (TrackerGlitch.near(l, centre)) {
            long index = Math.floorDiv(l.getGameTime(), TrackerScan.PING_TICKS);
            blips = blips.stream().filter(b -> !TrackerScan.dropped(index, ProximityTrackerItem.key(nearby.get(b.mover())))).toList();
        }
        var ping = new ProximityTrackerItem.Ping(blips, List.of(), false, nearby);
        var drawn = new ArrayList<>(ping.dots(e -> e instanceof Player player && OrsaIdBadgeItem.carriedBy(player)));
        drawn.addAll(TrackerTrails.dots(last, centre, null, 360, RANGE));
        seen = blips.stream().map(ping::entity).toList();
        dots = List.copyOf(drawn);
        last = ping.positions();
        pingedAt = l.getGameTime();
        return blips;
    }

    @Override public void onLoad() { super.onLoad(); if (level instanceof ServerLevel l) PowerNetworks.machineLoaded(l, worldPosition); }
    @Override public void setRemoved() { if (level instanceof ServerLevel l) PowerNetworks.machineRemoved(l, worldPosition); super.setRemoved(); }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putDouble("nearest", nearest);
        tag.putInt("count", count);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        nearest = tag.contains("nearest") ? tag.getDouble("nearest") : -1;
        count = tag.getInt("count");
    }
}
