package com.frozendawn.block;

import com.frozendawn.block.SweepTurretBlock.Status;
import com.frozendawn.defense.BarrelWear;
import com.frozendawn.defense.SweepAim;
import com.frozendawn.defense.TurretHeat;
import com.frozendawn.defense.TurretSight;
import com.frozendawn.defense.TurretTargeting;
import com.frozendawn.entity.ArchitectEntity;
import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.init.ModDataComponents;
import com.frozendawn.item.OrsaIdBadgeItem;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.power.PoweredMachine;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds the turret's targets, pays for them, and keeps its settings. */
public final class SweepTurretBlockEntity extends BlockEntity implements PoweredMachine {
    public static final int WATCH_WATTS = 2_000, FIRE_WATTS = 40_000;
    /** Degrees a turn moves the arc, and how many turns a wall leaves room for each way. */
    private static final int STEP = 15, WALL_STEPS = 45 / STEP, FULL_CIRCLE = 360 / STEP;

    private boolean armed, cutoff = true;
    private TurretTargeting mode = TurretTargeting.CLOSEST;
    private int turns, wear, kills;
    private TurretHeat heat = TurretHeat.COOL;
    private Optional<GameProfile> placer = Optional.empty();

    /** What it asks of the next one-second allocation, and what this second was allocated at. */
    private int asking = WATCH_WATTS, rate = WATCH_WATTS;
    private boolean paying, paid, fixedAim = true, firing;
    private List<LivingEntity> targets = List.of();

    public SweepTurretBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.SWEEP_TURRET.get(), pos, state); }

    // ---------------------------------------------------------------- settings

    public boolean armed() { return armed; }

    public void setArmed(boolean on) {
        if (on == armed) return;
        armed = on;
        if (!on) rest();
        changed();
    }

    public boolean cutoff() { return cutoff; }
    public void setCutoff(boolean on) { cutoff = on; changed(); }
    public TurretTargeting mode() { return mode; }
    public void setMode(TurretTargeting next) { mode = next; changed(); }
    public TurretHeat heat() { return heat; }
    public int wear() { return wear; }
    public boolean wrecked() { return wear >= BarrelWear.WRECKED; }
    public int kills() { return kills; }
    public Optional<GameProfile> placer() { return placer; }
    public void placedBy(GameProfile profile) { placer = Optional.of(new GameProfile(profile.getId(), profile.getName())); changed(); }

    /** The middle of the arc, as a Minecraft yaw: 0 south, 90 west. */
    public float facingYaw() { return Mth.wrapDegrees(getBlockState().getValue(SweepTurretBlock.FACING).toYRot() + turns * STEP); }

    /** Turns the arc this many 15-degree steps, clockwise from above. False when a wall is in the way. */
    public boolean turn(int steps) {
        int next = turns + steps;
        if (getBlockState().getValue(SweepTurretBlock.FACE) == AttachFace.WALL) {
            if (Math.abs(next) > WALL_STEPS) return false;
        } else next = Math.floorMod(next, FULL_CIRCLE);
        turns = next;
        changed();
        return true;
    }

    /** One piece of coil scrap on the barrel. False when it would do nothing. */
    boolean repair() {
        if (wear == 0 || wrecked()) return false;
        wear = BarrelWear.repair(wear);
        changed();
        return true;
    }

    private void changed() {
        setChanged();
        if (level instanceof ServerLevel l) show(l);
    }

    // ---------------------------------------------------------------- aim

    /** The point the gun turns about, 13 pixels out from the floor or wall. */
    public Vec3 muzzle() {
        var state = getBlockState();
        double out = 13 / 16.0;
        if (state.getValue(SweepTurretBlock.FACE) == AttachFace.FLOOR) return Vec3.atBottomCenterOf(worldPosition).add(0, out, 0);
        return Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(state.getValue(SweepTurretBlock.FACING).getNormal()).scale(out - 0.5));
    }

    /** What it has in its sights, nearest first. */
    public List<LivingEntity> targets() { return targets; }
    /** No paid tracker on its network: it watches one line, straight ahead. */
    public boolean fixedAim() { return fixedAim; }
    public boolean isFiring() { return firing; }

    /** The wall trackers among these blocks that are near enough to follow. Unloaded ones are left alone. */
    public static List<WallTrackerBlockEntity> trackers(ServerLevel level, BlockPos turret, Collection<BlockPos> nodes) {
        var out = new ArrayList<WallTrackerBlockEntity>();
        for (var node : nodes)
            if (node.distSqr(turret) <= SweepAim.RANGE * SweepAim.RANGE && level.isLoaded(node)
                    && level.getBlockEntity(node) instanceof WallTrackerBlockEntity tracker) out.add(tracker);
        return out;
    }

    /** Where to aim to reach this body: its middle, or its head when only that shows. */
    public Optional<Vec3> aimAt(LivingEntity body) {
        var muzzle = muzzle();
        for (var point : List.of(body.getBoundingBox().getCenter(), body.getEyePosition()))
            if (SweepAim.inArc(muzzle, facingYaw(), point, SweepAim.RANGE, SweepAim.HALF_ARC)
                    && TurretSight.clear(level, worldPosition, muzzle, point)) return Optional.of(point);
        return Optional.empty();
    }

    private List<LivingEntity> seen(List<WallTrackerBlockEntity> trackers) {
        var out = new LinkedHashSet<LivingEntity>();
        for (var tracker : trackers) for (var entity : tracker.seen())
            if (entity instanceof LivingEntity body && trips(body) && !spared(body) && aimAt(body).isPresent()) out.add(body);
        return List.copyOf(out);
    }

    /** Everyone standing on the line straight ahead. */
    private List<LivingEntity> onTheLine(ServerLevel l) {
        var from = muzzle();
        var end = TurretSight.end(l, worldPosition, from, from.add(Vec3.directionFromRotation(0, facingYaw()).scale(SweepAim.RANGE)));
        return l.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(0.1), body -> trips(body)
                && (body.getBoundingBox().contains(from) || body.getBoundingBox().clip(from, end).isPresent()));
    }

    private boolean trips(LivingEntity body) {
        return body.isAlive() && body.level() == level && !(body instanceof ArmorStand)
                && !(body instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    /** Whom it will not aim at when a tracker tells it who is there. */
    private static boolean spared(LivingEntity body) {
        return body instanceof Player player && OrsaIdBadgeItem.carriedBy(player)
                || body instanceof ArchitectEntity architect && !architect.isStunnable();
    }

    // ---------------------------------------------------------------- power

    @Override public boolean wantsPower() { return armed && !wrecked() && !heat.overheated(); }

    /** The grid asks at the end of a second for the next one, and each tick of that second is then charged at that rate. */
    @Override public int demandWatts() { return !wantsPower() ? 0 : paying ? rate : asking; }

    public void serverTick() {
        if (!(level instanceof ServerLevel l)) return;
        if (l.getGameTime() % 20 == 1) rate = asking;
        paying = true;
        try {
            paid = PowerNetworks.consumeMachineTick(l, worldPosition);
        } finally {
            paying = false;
        }
        Set<BlockPos> network = PowerNetworks.component(l, worldPosition);
        var trackers = trackers(l, worldPosition, network);
        trackers.removeIf(tracker -> !tracker.powered());
        fixedAim = trackers.isEmpty();
        // A turret refused its 40 kW keeps its aim and keeps asking; one refused even its 2 kW sees nothing.
        if (wantsPower() && network.size() > 1 && (paid || asking == FIRE_WATTS)) {
            var found = new ArrayList<>(fixedAim ? onTheLine(l) : seen(trackers));
            var muzzle = muzzle();
            found.sort(Comparator.comparingDouble((Entity body) -> body.getBoundingBox().getCenter().distanceToSqr(muzzle)));
            targets = List.copyOf(found);
            asking = targets.isEmpty() ? WATCH_WATTS : FIRE_WATTS;
            firing = paid && rate == FIRE_WATTS && !targets.isEmpty();
        } else rest();
        show(l);
    }

    private void rest() {
        targets = List.of();
        asking = WATCH_WATTS;
        firing = false;
    }

    private void show(ServerLevel l) {
        var status = wrecked() ? Status.WRECKED : !armed ? Status.OFF : heat.overheated() ? Status.OVERHEATED
                : firing ? Status.FIRING : paid ? Status.WATCHING : Status.NO_POWER;
        if (getBlockState().getValue(SweepTurretBlock.STATUS) != status)
            l.setBlock(worldPosition, getBlockState().setValue(SweepTurretBlock.STATUS, status), 3);
    }

    // ---------------------------------------------------------------- saving

    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel l) PowerNetworks.machineLoaded(l, worldPosition);
    }

    @Override public void setRemoved() {
        if (level instanceof ServerLevel l) PowerNetworks.machineRemoved(l, worldPosition);
        super.setRemoved();
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("armed", armed);
        tag.putBoolean("cutoff", cutoff);
        tag.putInt("mode", mode.ordinal());
        tag.putInt("turns", turns);
        tag.putDouble("heat", heat.heat());
        tag.putInt("lockout", heat.lockout());
        tag.putInt("wear", wear);
        tag.putInt("kills", kills);
        placer.ifPresent(profile -> {
            tag.putUUID("placer", profile.getId());
            tag.putString("placer_name", profile.getName());
        });
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        armed = tag.getBoolean("armed");
        cutoff = !tag.contains("cutoff") || tag.getBoolean("cutoff");
        mode = TurretTargeting.values()[Math.clamp(tag.getInt("mode"), 0, TurretTargeting.values().length - 1)];
        turns = tag.getInt("turns");
        heat = new TurretHeat(Math.max(0, tag.getDouble("heat")), Math.max(0, tag.getInt("lockout")));
        wear = Math.clamp(tag.getInt("wear"), 0, BarrelWear.WRECKED);
        kills = tag.getInt("kills");
        placer = tag.hasUUID("placer") ? Optional.of(new GameProfile(tag.getUUID("placer"), tag.getString("placer_name"))) : Optional.empty();
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (wear > 0) components.set(ModDataComponents.BARREL_WEAR.get(), wear);
    }

    @Override protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        wear = Math.clamp(input.getOrDefault(ModDataComponents.BARREL_WEAR.get(), 0), 0, BarrelWear.WRECKED);
    }
}
