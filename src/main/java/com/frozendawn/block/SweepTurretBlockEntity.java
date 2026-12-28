package com.frozendawn.block;

import com.frozendawn.block.SweepTurretBlock.Status;
import com.frozendawn.block.SweepTurretMenu.Reason;
import com.frozendawn.data.ApocalypseState;
import com.frozendawn.defense.BarrelWear;
import com.frozendawn.defense.SoulHover;
import com.frozendawn.defense.SweepAim;
import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TurretBolts;
import com.frozendawn.defense.TurretCoolant;
import com.frozendawn.defense.TurretHeat;
import com.frozendawn.defense.TurretModules;
import com.frozendawn.defense.TurretSight;
import com.frozendawn.defense.TurretTargeting;
import com.frozendawn.entity.ArchitectEntity;
import com.frozendawn.entity.HollowEntity;
import com.frozendawn.init.ModBlockEntities;
import com.frozendawn.init.ModDataComponents;
import com.frozendawn.item.OrsaIdBadgeItem;
import com.frozendawn.network.SweepAimPayload;
import com.frozendawn.network.SweepBoltPayload;
import com.frozendawn.network.SweepHoverPayload;
import com.frozendawn.network.SweepTurretViewPayload;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.power.PoweredMachine;
import com.frozendawn.radiation.ReactorAdvancements;
import com.frozendawn.world.CombustionAtmosphere;
import com.frozendawn.world.TemperatureManager;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Finds the turret's targets, pays for them, and keeps its settings. */
public final class SweepTurretBlockEntity extends BlockEntity implements PoweredMachine, MenuProvider {
    public static final int WATCH_WATTS = 25_000;
    /** Half a second of laser before the first bolt. */
    private static final int LASER_TICKS = 10;
    /** Longer without its 25 kW than any wait for a first allocation, so the screen boots again once power is back. */
    private static final int DARK_TICKS = 30;
    /** Ticks between an awake soul's looks from every spot its gun can reach, and at whoever is nearest when idle. */
    private static final int LOOK_EVERY = 5;
    /** Armed turrets of one owner on one network that make a perimeter. */
    private static final int PERIMETER = 4;
    /** Degrees a turn moves the arc, and how many turns a wall leaves room for each way. */
    private static final int STEP = 15, WALL_STEPS = 45 / STEP, FULL_CIRCLE = 360 / STEP;

    private boolean armed, cutoff = true;
    private TurretTargeting mode = TurretTargeting.CLOSEST;
    private int turns, wear, kills;
    private TurretHeat heat = TurretHeat.COOL;
    private Optional<GameProfile> placer = Optional.empty();
    /** Working radiators, looked up once a second, and those now glowing for this turret. */
    private List<BlockPos> radiators = List.of(), hot = List.of();

    /** What it asks of the next one-second allocation, and what this second was allocated at. */
    private int asking = WATCH_WATTS, rate = WATCH_WATTS;
    private boolean paying, paid, linked, fixedAim = true, firing;
    /** The gun rests where it can shoot its targets. */
    private boolean aligned;
    private List<LivingEntity> targets = List.of();
    /** When each target came into its sights, and where each stood a tick ago, by entity id. */
    private Map<Integer, Long> firstSeen = Map.of();
    private Map<Integer, Vec3> stood = Map.of();
    /** When a ping last saw each target move, by entity id. */
    private Map<Integer, Long> moved = Map.of();
    /** Ticks the laser has rested on something, ticks until the next bolt, and bolts fired. */
    private int lased, reload, shots;
    private final TurretBolts bolts = new TurretBolts();
    private Optional<SweepAimPayload> aim = Optional.empty();
    /** Whom an idle soul is looking at. */
    private Optional<LivingEntity> watched = Optional.empty();
    /** Where a soul's gun is, out of its box or in it. Not saved: it starts in its box. */
    private SoulHover hover = SoulHover.HOME;
    /** The monsters an awake soul can reach, and from how many blocks out: bit n for n blocks. */
    private Map<LivingEntity, Integer> known = Map.of();
    /** What the clients were last told to draw. */
    private Look shown;
    /** The air it cools in, read once a second: how long it could fire from cold, and whether there is any. */
    private int fireTicks;
    private float air;
    private boolean vacuum;
    /** The screen's boot plays the next time it opens. */
    private boolean boot = true;
    private int dark;

    private final TurretModuleSlots slots = new TurretModuleSlots();

    public SweepTurretBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SWEEP_TURRET.get(), pos, state);
        slots.addListener(changed -> changed());
    }

    // ---------------------------------------------------------------- settings

    public boolean armed() { return armed; }

    public void setArmed(boolean on) {
        if (on == armed || on && wrecked()) return;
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
    public TurretModuleSlots moduleSlots() { return slots; }
    public TurretModules modules() { return slots.modules(); }
    /** An Architect Soul in it, with the Sensors II it needs: it finds monsters by itself. */
    public boolean awake() { return modules().awake(); }
    public void countKill() { kills++; setChanged(); }
    public Optional<GameProfile> placer() { return placer; }
    public void placedBy(GameProfile profile) { placer = Optional.of(new GameProfile(profile.getId(), profile.getName())); changed(); }

    /** Due after placing and after a power cut, until somebody has seen it. */
    public boolean bootDue() { return boot; }
    public void booted() { boot = false; setChanged(); }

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

    // ---------------------------------------------------------------- screen

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new SweepTurretMenu(id, inventory, this); }

    public Reason reason() {
        return !armed ? Reason.OFF : !linked ? Reason.NO_LINK : heat.overheated() ? Reason.OVERHEATED : !paid ? Reason.NO_POWER
                : !targets.isEmpty() ? Reason.NONE : fixedAim ? Reason.FIXED_AIM : Reason.NO_TARGET;
    }

    public int drawnWatts() { return wantsPower() && paid ? rate : 0; }
    public int neededWatts() { return asking; }
    public float air() { return air; }
    public boolean vacuum() { return vacuum; }
    /** How long it could still fire in this air before the limit. */
    public int fireSeconds() { return (int) Math.round(Math.max(0, 1 - heat.heat()) * fireTicks / 20); }
    public int lockoutSeconds() { return Mth.positiveCeilDiv(heat.lockout(), vacuum ? 20 : 40); }

    /** Everything its trackers follow within range, where it stands now, and which of them the gun is on. */
    public SweepTurretViewPayload view() {
        var followed = new LinkedHashSet<Entity>();
        if (level instanceof ServerLevel l) for (var tracker : trackers(l, worldPosition, PowerNetworks.component(l, worldPosition), modules().range()))
            if (tracker.powered()) followed.addAll(tracker.seen());
        if (!fixedAim) followed.addAll(targets);
        var from = muzzle();
        var shown = new ArrayList<>(followed);
        shown.removeIf(body -> body.position().distanceTo(from) > modules().range());
        shown.sort(Comparator.comparingDouble(body -> body.position().distanceToSqr(from)));
        var ahead = Vec3.directionFromRotation(0, facingYaw());
        var dots = shown.stream().map(body -> new TrackerDot(body.position().distanceTo(from), TrackerScan.bearing(from, ahead, body.position()),
                TrackerScan.height(from, body.position()), 0)).toList();
        int target = fixedAim ? -1 : mode.pick(candidates()).map(pick -> shown.indexOf(level.getEntity(pick.id()))).orElse(-1);
        return SweepTurretViewPayload.of(worldPosition, dots, target);
    }

    // ---------------------------------------------------------------- aim

    /** The point the gun turns about, wherever it is now. */
    public Vec3 muzzle() { return muzzle(hover()); }

    /** The same point with the gun this many blocks out: 13 pixels from the floor or wall when it is in its box. */
    public Vec3 muzzle(double out) {
        return Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(outward().getNormal()).scale(out + 13 / 16.0 - 0.5));
    }

    /** The way the gun leaves its box: up from a floor, straight out from a wall. */
    public Direction outward() {
        return getBlockState().getValue(SweepTurretBlock.FACE) == AttachFace.FLOOR ? Direction.UP : getBlockState().getValue(SweepTurretBlock.FACING);
    }

    /** Free blocks in a row in front of the box, as far as the gun goes. Whatever its bolts melt does not hold it in. */
    private int reach(ServerLevel l) {
        int free = 0;
        while (free < SoulHover.REACH) {
            var pos = worldPosition.relative(outward(), free + 1);
            if (!l.isLoaded(pos)) break;
            var state = l.getBlockState(pos);
            if (!TurretSight.passes(state, modules().meltsPackedIce()) && !state.getCollisionShape(l, pos).isEmpty()) break;
            free++;
        }
        return free;
    }

    /** Blocks the gun is out of its box. */
    public double hover() { return hover.out(); }

    /** What it has in its sights, nearest first. */
    public List<LivingEntity> targets() { return targets; }
    /** No paid tracker on its network and no soul awake in it: it watches one line, straight ahead. */
    public boolean fixedAim() { return fixedAim; }
    public boolean isFiring() { return firing; }
    /** Where the gun points, as last sent to the clients around it. */
    public Optional<SweepAimPayload> aim() { return aim; }

    /** The wall trackers among these blocks that are near enough to follow. Unloaded ones are left alone. */
    public static List<WallTrackerBlockEntity> trackers(ServerLevel level, BlockPos turret, Collection<BlockPos> nodes, double range) {
        var out = new ArrayList<WallTrackerBlockEntity>();
        for (var node : nodes)
            if (node.distSqr(turret) <= range * range && level.isLoaded(node)
                    && level.getBlockEntity(node) instanceof WallTrackerBlockEntity tracker) out.add(tracker);
        return out;
    }

    /** Where to aim to reach this body: its middle, or its head when only that shows. */
    public Optional<Vec3> aimAt(LivingEntity body) { return aimFrom(muzzle(), body); }

    private Optional<Vec3> aimFrom(Vec3 muzzle, LivingEntity body) {
        var modules = modules();
        for (var point : List.of(body.getBoundingBox().getCenter(), body.getEyePosition()))
            if (SweepAim.inArc(muzzle, facingYaw(), point, modules.range(), modules.halfArc())
                    && TurretSight.clear(level, worldPosition, muzzle, point, modules.meltsPackedIce())) return Optional.of(point);
        return Optional.empty();
    }

    /** Whoever its trackers see and it can aim at. Sensors II also keep a target that has stopped moving, for a while. */
    private List<LivingEntity> seen(List<WallTrackerBlockEntity> trackers, long now) {
        var out = new LinkedHashSet<LivingEntity>();
        var last = new HashMap<Integer, Long>();
        for (var tracker : trackers) for (var entity : tracker.seen())
            if (entity instanceof LivingEntity body && mayAim(body)) {
                out.add(body);
                last.merge(body.getId(), tracker.pingedAt(), Math::max);
            }
        for (var body : targets) {
            var since = moved.get(body.getId());
            if (since != null && now - since < modules().holdTicks() && mayAim(body) && out.add(body)) last.put(body.getId(), since);
        }
        moved = last;
        return List.copyOf(out);
    }

    private boolean mayAim(LivingEntity body) { return trips(body) && !spared(body) && aimAt(body).isPresent(); }

    /** Looks for monsters, moving or not: from where the gun rests every tick, and from every spot it can reach now and then. */
    private Map<LivingEntity, Integer> hunted(ServerLevel l, int reach) {
        boolean everywhere = l.getGameTime() % LOOK_EVERY == 0;
        var out = new LinkedHashMap<LivingEntity, Integer>();
        var near = AABB.ofSize(muzzle(0), 0, 0, 0).inflate(modules().range() + SoulHover.REACH);
        for (var body : l.getEntitiesOfClass(LivingEntity.class, near, this::hunts)) {
            int clear = known.getOrDefault(body, 0) & (2 << reach) - 1;
            for (int spot = 0; spot <= reach; spot++) if (everywhere || spot == hover.spot())
                clear = aimFrom(muzzle(spot), body).isPresent() ? clear | 1 << spot : clear & ~(1 << spot);
            if (clear != 0) out.put(body, clear);
        }
        return out;
    }

    /** Whom it can shoot from where its gun rests. While it moves, or with nobody there, everyone it could reach from elsewhere. */
    private List<LivingEntity> hunted() {
        var inView = hover.moving() ? List.<LivingEntity>of() : known.keySet().stream().filter(this::inView).toList();
        return inView.isEmpty() ? List.copyOf(known.keySet()) : inView;
    }

    private boolean inView(LivingEntity body) { return (known.getOrDefault(body, 0) >> hover.spot() & 1) != 0; }

    /** Hollows are monsters in all but type. */
    private boolean hunts(LivingEntity body) { return trips(body) && (body instanceof Enemy || body instanceof HollowEntity) && !spared(body); }

    private List<LivingEntity> around(ServerLevel l, Predicate<LivingEntity> which) {
        return l.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(muzzle(), 0, 0, 0).inflate(modules().range()), which);
    }

    /** Whoever stands nearest an idle soul. It leaves badge carriers alone. */
    private Optional<LivingEntity> nearest(ServerLevel l) {
        var muzzle = muzzle();
        return around(l, body -> body.isAlive() && !(body instanceof ArmorStand) && !body.isSpectator() && !badged(body)).stream()
                .sorted(Comparator.comparingDouble(body -> body.getBoundingBox().getCenter().distanceToSqr(muzzle)))
                .filter(body -> aimAt(body).isPresent()).findFirst();
    }

    /** Everyone standing on the line straight ahead. */
    private List<LivingEntity> onTheLine(ServerLevel l) {
        var from = muzzle();
        var end = TurretSight.end(l, worldPosition, from, from.add(Vec3.directionFromRotation(0, facingYaw()).scale(modules().range())),
                modules().meltsPackedIce());
        return l.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(0.1), body -> trips(body)
                && (body.getBoundingBox().contains(from) || body.getBoundingBox().clip(from, end).isPresent()));
    }

    private boolean trips(LivingEntity body) {
        return body.isAlive() && body.level() == level && !(body instanceof ArmorStand)
                && !(body instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    /** Whom it will not aim at when a tracker tells it who is there. */
    private static boolean spared(LivingEntity body) {
        return badged(body) || body instanceof ArchitectEntity architect && !architect.isStunnable();
    }

    private static boolean badged(LivingEntity body) { return body instanceof Player player && OrsaIdBadgeItem.carriedBy(player); }

    // ---------------------------------------------------------------- power

    @Override public boolean wantsPower() { return armed && !wrecked() && !heat.overheated(); }

    /** The grid asks at the end of a second for the next one, and each tick of that second is then charged at that rate. */
    @Override public int demandWatts() { return !wantsPower() ? 0 : paying ? rate : asking; }

    public void serverTick() {
        if (!(level instanceof ServerLevel l)) return;
        if (l.getGameTime() % 20 == 1) {
            rate = asking;
            fireTicks = 0;
        }
        if (fireTicks == 0) readAir(l);
        bolts.tick(l, this);
        paying = true;
        try {
            paid = PowerNetworks.consumeMachineTick(l, worldPosition);
        } finally {
            paying = false;
        }
        Set<BlockPos> network = PowerNetworks.component(l, worldPosition);
        var trackers = trackers(l, worldPosition, network, modules().range());
        trackers.removeIf(tracker -> !tracker.powered());
        fixedAim = !awake() && trackers.isEmpty();
        linked = network.size() > 1;
        if (!wantsPower()) dark = dark > DARK_TICKS ? dark : 0;
        else if (paid) {
            if (dark > DARK_TICKS) {
                boot = true;
                setChanged();
            }
            dark = 0;
        } else if (rate == WATCH_WATTS) dark++;
        // A turret refused its firing power keeps its aim and keeps asking; one refused even its 25 kW sees nothing.
        boolean looking = wantsPower() && linked && (paid || asking != WATCH_WATTS);
        int reach = awake() || !hover.equals(SoulHover.HOME) ? reach(l) : 0;
        known = looking && awake() ? hunted(l, reach) : Map.of();
        // The gun leaves its box only once the grid has paid for a second at the firing rate.
        boolean ready = hover.out() > 0 || rate != WATCH_WATTS;
        int out = hover.steps();
        hover = hover.tick(awake() && wantsPower() && linked && paid, reach, ready ? known.values().stream().reduce(0, (a, b) -> a | b) : 0);
        if (hover.steps() != out)
            PacketDistributor.sendToPlayersTrackingChunk(l, new ChunkPos(worldPosition), new SweepHoverPayload(worldPosition, hover.steps()));
        if (looking) {
            var found = new ArrayList<>(awake() ? hunted() : fixedAim ? onTheLine(l) : seen(trackers, l.getGameTime()));
            var muzzle = muzzle();
            found.sort(Comparator.comparingDouble((Entity body) -> body.getBoundingBox().getCenter().distanceToSqr(muzzle)));
            targets = List.copyOf(found);
            aligned = !hover.moving() && !targets.isEmpty() && (!awake() || inView(targets.getFirst()));
            lased = !aligned || !paid ? 0 : Math.min(LASER_TICKS, lased + 1);
            asking = targets.isEmpty() ? WATCH_WATTS : modules().fireWatts();
            firing = paid && rate != WATCH_WATTS && lased == LASER_TICKS;
        } else rest();
        var before = heat;
        if (firing) fire(l);
        else {
            reload = Math.max(0, reload - 1);
            if (!heat.equals(TurretHeat.COOL)) heat = heat.rest(vacuum, cutoff);
        }
        glow(l, firing ? radiators : List.of());
        if (!awake() || !wantsPower() || !linked || !paid || !targets.isEmpty()) watched = Optional.empty();
        else if (l.getGameTime() % LOOK_EVERY == 0) watched = nearest(l);
        aim = targets.isEmpty() ? watched.map(this::looking) : aiming();
        aim.ifPresent(payload -> PacketDistributor.sendToPlayersTrackingChunk(l, new ChunkPos(worldPosition), payload));
        track(l);
        if (armed && l.getGameTime() % 20 == 1) perimeter(l, network);
        if (heat != before) l.blockEntityChanged(worldPosition);
        show(l);
    }

    /** Radiators glow while the turret they cool fires. */
    private void glow(ServerLevel l, List<BlockPos> now) {
        var lit = new ArrayList<>(now);
        for (var pos : hot) if (!now.contains(pos)) {
            // One in an unloaded chunk waits until it can be put out.
            if (l.isLoaded(pos)) ReactorRadiatorBlock.publish(l, pos, false);
            else lit.add(pos);
        }
        for (var pos : now) if (l.isLoaded(pos)) ReactorRadiatorBlock.publish(l, pos, true);
        if (!hot.equals(lit)) setChanged();
        hot = lit;
    }

    private void readAir(ServerLevel l) {
        var front = worldPosition.relative(getBlockState().getValue(SweepTurretBlock.FACING));
        var state = ApocalypseState.get(l.getServer());
        vacuum = !CombustionAtmosphere.canBurnAt(l, front);
        radiators = TurretCoolant.radiators(l, worldPosition);
        air = TemperatureManager.getTemperatureAt(l, front, state.getCurrentDay(), state.getTotalDays());
        fireTicks = TurretHeat.fireTicks(air, vacuum, radiators.size());
    }

    /** One tick of fire: a bolt every third, the heat, and the barrel once it is past its limit. */
    private void fire(ServerLevel l) {
        if (reload == 0) {
            shoot(l);
            reload = TurretBolts.EVERY;
        }
        reload--;
        if (heat.pastLimit()) wear = BarrelWear.burn(wear);
        heat = heat.fire(fireTicks, cutoff);
        if (wrecked()) {
            armed = false;
            setChanged();
        }
        if (!wantsPower()) rest();
    }

    private List<TurretTargeting.Candidate> candidates() {
        var muzzle = muzzle();
        return targets.stream().map(body -> new TurretTargeting.Candidate(body.getId(),
                body.getBoundingBox().getCenter().distanceTo(muzzle), firstSeen.getOrDefault(body.getId(), body.level().getGameTime()),
                body.getMaxHealth(), body instanceof ArchitectEntity architect && architect.isStunned())).toList();
    }

    private void shoot(ServerLevel l) {
        var muzzle = muzzle();
        var direction = pointing(next(), true);
        shots++;
        bolts.shoot(muzzle, direction, modules());
        PacketDistributor.sendToPlayersTrackingChunk(l, new ChunkPos(worldPosition),
                new SweepBoltPayload(worldPosition, muzzle, direction, (float) modules().range()));
    }

    /** Whoever the next bolt is for. */
    private LivingEntity next() { return body(mode.shot(candidates(), shots).orElseThrow()); }

    private LivingEntity body(TurretTargeting.Candidate candidate) {
        return targets.stream().filter(target -> target.getId() == candidate.id()).findFirst().orElseThrow();
    }

    /** Which way the gun points to hit this body, ahead of a moving one when it leads. */
    private Vec3 pointing(LivingEntity body, boolean lead) {
        if (fixedAim) return Vec3.directionFromRotation(0, facingYaw());
        var muzzle = muzzle();
        var at = aimAt(body).orElse(body.getBoundingBox().getCenter());
        if (lead) at = SweepAim.lead(muzzle, at, body.position().subtract(stood.getOrDefault(body.getId(), body.position())));
        return at.subtract(muzzle).normalize();
    }

    /** Where the gun points now at its targets, for the clients that draw it. */
    private Optional<SweepAimPayload> aiming() {
        var body = firing ? next() : body(mode.pick(candidates()).orElseThrow());
        var muzzle = muzzle();
        var direction = pointing(body, firing);
        double length = body.getBoundingBox().clip(muzzle, muzzle.add(direction.scale(modules().range() + 1)))
                .orElse(body.getBoundingBox().getCenter()).distanceTo(muzzle);
        int flags = (firing ? SweepAimPayload.FIRING : paid && aligned ? SweepAimPayload.LASER : 0)
                | (heat.pastLimit() ? SweepAimPayload.PAST_LIMIT : 0);
        return Optional.of(pointer(direction, length, flags));
    }

    /** Turned to a body with the laser off. */
    private SweepAimPayload looking(LivingEntity body) { return pointer(pointing(body, false), 0, 0); }

    private SweepAimPayload pointer(Vec3 direction, double length, int flags) {
        return new SweepAimPayload(worldPosition, SweepAim.yaw(Vec3.ZERO, direction), -SweepAim.up(Vec3.ZERO, direction),
                (float) length, (float) Math.min(1, heat.heat()), flags);
    }

    /** Remembers this tick's targets for the next. A player's own speed is not kept on the server, so everyone's is measured. */
    private void track(ServerLevel l) {
        var seen = new HashMap<Integer, Long>();
        var at = new HashMap<Integer, Vec3>();
        for (var body : targets) {
            seen.put(body.getId(), firstSeen.getOrDefault(body.getId(), l.getGameTime()));
            at.put(body.getId(), body.position());
        }
        firstSeen = seen;
        stood = at;
    }

    private void perimeter(ServerLevel l, Set<BlockPos> network) {
        if (network.size() < PERIMETER || placer.isEmpty()) return;
        var owner = placer.get().getId();
        if (!(l.getPlayerByUUID(owner) instanceof ServerPlayer player)) return;
        long count = network.stream().filter(node -> l.isLoaded(node) && l.getBlockEntity(node) instanceof SweepTurretBlockEntity other
                && other.armed && other.placer.filter(profile -> profile.getId().equals(owner)).isPresent()).count();
        if (count >= PERIMETER) ReactorAdvancements.grant(player, "perimeter");
    }

    private void rest() {
        targets = List.of();
        asking = WATCH_WATTS;
        firing = false;
        lased = 0;
    }

    private void show(ServerLevel l) {
        var status = wrecked() ? Status.WRECKED : !armed ? Status.OFF : heat.overheated() ? Status.OVERHEATED
                : firing ? Status.FIRING : paid ? Status.WATCHING : Status.NO_POWER;
        if (getBlockState().getValue(SweepTurretBlock.STATUS) != status)
            l.setBlock(worldPosition, getBlockState().setValue(SweepTurretBlock.STATUS, status), 3);
        var look = new Look(turns, BarrelWear.stage(wear), fixedAim, vacuum, (int) (Math.min(1, heat.heat()) * 16), modules());
        if (!look.equals(shown)) l.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        shown = look;
    }

    /** Puts a client's copy of the gun this many fifths of a block out. */
    public void showHover(int steps) { hover = new SoulHover(Math.clamp(steps, 0, SoulHover.REACH * SoulHover.STEPS), 0, 0, 0); }

    /** What the renderer needs beside the block state. */
    private record Look(int turns, int burnt, boolean fixedAim, boolean vacuum, int heat, TurretModules modules) {}

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = super.getUpdateTag(registries);
        tag.putInt("turns", turns);
        tag.putInt("wear", wear);
        tag.putDouble("heat", heat.heat());
        tag.putBoolean("fixed_aim", fixedAim);
        tag.putBoolean("vacuum", vacuum);
        tag.putInt("hover", hover.steps());
        saveModules(tag, registries);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    // ---------------------------------------------------------------- saving

    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel l) PowerNetworks.machineLoaded(l, worldPosition);
    }

    @Override public void setRemoved() {
        if (level instanceof ServerLevel l) {
            glow(l, List.of());
            PowerNetworks.machineRemoved(l, worldPosition);
        }
        super.setRemoved();
    }

    private void saveModules(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("modules", ContainerHelper.saveAllItems(new CompoundTag(), slots.getItems(), registries));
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
        tag.putBoolean("boot", boot);
        saveModules(tag, registries);
        tag.putLongArray("hot", hot.stream().mapToLong(BlockPos::asLong).toArray());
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
        fixedAim = !tag.contains("fixed_aim") || tag.getBoolean("fixed_aim");
        vacuum = tag.getBoolean("vacuum");
        // Only a client is ever told it. A save never holds it, so a loaded gun starts in its box.
        showHover(tag.getInt("hover"));
        boot = !tag.contains("boot") || tag.getBoolean("boot");
        slots.getItems().clear();
        ContainerHelper.loadAllItems(tag.getCompound("modules"), slots.getItems(), registries);
        hot = Arrays.stream(tag.getLongArray("hot")).mapToObj(BlockPos::of).toList();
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
