package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretBlock.Status;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.defense.BarrelWear;
import com.frozendawn.defense.SweepAim;
import com.frozendawn.defense.TurretSight;
import com.frozendawn.init.ModParticles;
import com.frozendawn.init.ModSounds;
import com.frozendawn.network.SweepAimPayload;
import com.frozendawn.network.SweepBoltPayload;
import com.frozendawn.network.SweepHoverPayload;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What a client shows of Sweep Turrets beyond the block: how each gun moves, its sounds, its laser, and the bolts in
 * the air. The server says only where a gun points and that a bolt left; the damage is the server's own flight.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID, value = Dist.CLIENT)
public final class SweepBoltClient {
    private static final float PX = 1 / 16F;
    /** From the gun's pivot to its lens, and what each Beam tier adds. */
    private static final float LENS = 11 * PX, LONGER = 2 * PX;
    private static final float BAR = 20 * PX;
    /** Ticks without word from the server before a gun has lost its target. */
    private static final int QUIET = 5;
    private static final float RETURN = 6;
    private static final int LOOP_GRACE = 5;
    /** How fast the barrel comes back from a shot, by Beam tier. Beam II has no recoil, only its coils' pulse. */
    private static final float[] RECOVER = {0.5F, 0.28F, 1};
    /** Degrees a tick the Sensors I aerial turns; how far the Sensors II panel swings, and the ticks it takes there and back. */
    private static final float WHIRL = 13.5F, SWING = 55, SWING_TICKS = 32;
    /** Blocks a tick a drawn gun follows the real one out and home, a little faster than it goes, so it catches up. */
    private static final float GLIDE = 0.3F;
    private static final float[] SMOKE = {0, 0.05F, 0.14F, 0.22F};

    private static final Map<BlockPos, Gun> GUNS = new HashMap<>();
    private static final List<Bolt> BOLTS = new ArrayList<>();

    private SweepBoltClient() {}

    /** How far the gun has risen when its doors are this far open: they part first. */
    static float lift(float open) { return Mth.clamp((open - 0.45F) / 0.55F, 0, 1); }

    static Gun gun(SweepTurretBlockEntity turret) {
        var gun = GUNS.get(turret.getBlockPos());
        if (gun == null || gun.turret != turret) {
            if (gun != null) gun.silence();
            GUNS.put(turret.getBlockPos(), gun = new Gun(turret));
        }
        return gun;
    }

    private static Gun gun(BlockPos pos) {
        var level = Minecraft.getInstance().level;
        return level != null && level.getBlockEntity(pos) instanceof SweepTurretBlockEntity turret ? gun(turret) : null;
    }

    public static void aim(SweepAimPayload payload) {
        var gun = gun(payload.turret());
        if (gun == null) return;
        gun.aim = payload;
        gun.quiet = 0;
    }

    public static void hover(SweepHoverPayload payload) {
        var gun = gun(payload.turret());
        if (gun != null) gun.turret.showHover(payload.steps());
    }

    public static void bolt(SweepBoltPayload payload) {
        var level = Minecraft.getInstance().level;
        var gun = gun(payload.turret());
        if (gun == null) return;
        gun.fired(payload.direction());
        var far = payload.from().add(payload.direction().scale(payload.range()));
        var end = TurretSight.end(level, payload.turret(), payload.from(), far, gun.turret.modules().meltsPackedIce());
        BOLTS.add(new Bolt(payload.from(), payload.direction(), payload.from().distanceTo(end), end != far, gun.turret.vacuum(), gun.lens()));
        play(level, payload.from(), ModSounds.SWEEP_TURRET_FIRE.get(), 0.97F + level.random.nextFloat() * 0.06F);
    }

    private static void play(ClientLevel level, Vec3 at, SoundEvent sound, float pitch) {
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, 1, pitch, false);
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        GUNS.values().removeIf(gun -> {
            boolean gone = mc.level.getBlockEntity(gun.turret.getBlockPos()) != gun.turret;
            if (gone) gun.silence();
            else gun.tick(mc.level);
            return gone;
        });
        BOLTS.removeIf(bolt -> bolt.tick(mc.level));
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        GUNS.values().forEach(Gun::silence);
        GUNS.clear();
        BOLTS.clear();
    }

    /** One turret's gun as drawn, which chases what the server says at its own pace. */
    static final class Gun {
        private final SweepTurretBlockEntity turret;
        private SweepAimPayload aim;
        private int quiet = QUIET + 1, flash;
        private float yaw, yawOld, pitch, pitchOld, open, openOld, heat, heatOld, kick, kickOld, scan, scanOld, hover, hoverOld;
        private int age, searching;
        private boolean laser, firing;
        private Status status;
        /** How far the laser shows, or 0 for none. */
        private double line;
        private Loop servo, warning, soul;

        private Gun(SweepTurretBlockEntity turret) {
            this.turret = turret;
            status = turret.getBlockState().getValue(SweepTurretBlock.STATUS);
            yaw = yawOld = turret.facingYaw();
            hover = hoverOld = (float) turret.hover();
            open = openOld = status == Status.OFF && hover == 0 ? 0 : 1;
            heat = heatOld = (float) turret.heat().heat();
        }

        float yaw(float partial) { return Mth.rotLerp(partial, yawOld, yaw); }
        float pitch(float partial) { return Mth.lerp(partial, pitchOld, pitch); }
        float open(float partial) { return Mth.lerp(partial, openOld, open); }
        float heat(float partial) { return Mth.lerp(partial, heatOld, heat); }
        float kick(float partial) { return Mth.lerp(partial, kickOld, kick); }
        /** Blocks the gun is out of its box. */
        float hover(float partial) { return Mth.lerp(partial, hoverOld, hover); }
        /** Whether the soul is at work: it sees, and there is power. */
        boolean awake() { return turret.modules().awake() && status != Status.OFF && status != Status.NO_POWER && status != Status.WRECKED; }
        /** Degrees the soul's shards have turned: a full turn takes 120 ticks. */
        float spin(float partial) { return (age % 120 + partial) * 3; }
        /** Degrees the search aerial or panel is turned from straight ahead. */
        float scan(float partial) { return Mth.lerp(partial, scanOld, scan); }
        boolean flash() { return flash > 0; }

        /** From the pivot to the lens, in blocks. */
        private float lens() { return LENS + LONGER * turret.modules().beam(); }

        /** Which Beam II coil glows: they light in turn toward the muzzle, faster in fire. -1 for none. */
        int pulse(float partial) {
            float seconds = (age + partial) / 20;
            return switch (status) {
                case FIRING -> (int) (seconds * 20) % 4;
                case OFF, NO_POWER, WRECKED -> -1;
                default -> (int) (seconds * 6) % 7;
            };
        }

        /** Sensors look about only while the gun watches with nothing to follow; a gun on a fixed line has nothing to look for. */
        private void search(boolean search) {
            scanOld = scan;
            searching = search ? searching + 1 : 0;
            int tier = turret.modules().sensors();
            if (tier == 1 && search) {
                scan += WHIRL;
                if (scan >= 360) { scan -= 360; scanOld -= 360; }
            } else if (tier != 1) scan = tier == 2 && search ? SWING * Mth.sin(Mth.TWO_PI * searching / SWING_TICKS) : Math.abs(scan) < 0.5F ? 0 : scan * 0.6F;
        }

        /** A bolt left: the gun is on its line at once, whatever it was doing. */
        private void fired(Vec3 direction) {
            yaw = yawOld = SweepAim.yaw(Vec3.ZERO, direction);
            pitch = pitchOld = -SweepAim.up(Vec3.ZERO, direction);
            kick = kickOld = turret.modules().beam() == 2 ? 0 : 1;
            flash = 2;
        }

        private void tick(ClientLevel level) {
            yawOld = yaw; pitchOld = pitch; openOld = open; heatOld = heat; kickOld = kick; hoverOld = hover;
            if (flash > 0) flash--;
            kick = Math.max(0, kick - RECOVER[turret.modules().beam()]);
            age++;
            var was = status;
            status = turret.getBlockState().getValue(SweepTurretBlock.STATUS);
            boolean wrecked = status == Status.WRECKED;
            hover = Mth.approach(hover, (float) turret.hover(), GLIDE);
            // The doors stay open for a gun that is still out.
            open = status == Status.OFF && hover == 0 ? Math.max(0, open - 1 / 12F) : Math.min(1, open + 1 / 18F);
            boolean aimed = ++quiet <= QUIET && !wrecked;
            heat += ((aimed ? aim.heat() : turret.heat().heat()) - heat) * 0.3F;
            if (aimed) {
                yaw += Mth.degreesDifference(yaw, aim.yaw()) * 0.6F;
                pitch += (aim.pitch() - pitch) * 0.6F;
            } else if (!wrecked) {
                yaw += Mth.clamp(Mth.degreesDifference(yaw, turret.facingYaw()), -RETURN, RETURN);
                pitch += Mth.clamp(-pitch, -RETURN, RETURN);
            }

            search(status == Status.WATCHING && !aimed && !turret.fixedAim() && open == 1);

            var pivot = turret.muzzle(hover);
            boolean wasLit = laser || firing, wasFiring = firing;
            laser = aimed && aim.has(SweepAimPayload.LASER);
            firing = aimed && aim.has(SweepAimPayload.FIRING);
            if (laser && !wasLit) play(level, pivot, ModSounds.SWEEP_TURRET_LOCK.get(), 1);
            if (wasFiring && !firing && status != Status.OVERHEATED) play(level, pivot, ModSounds.SWEEP_TURRET_FIRE_STOP.get(), 1);
            if (status == Status.OVERHEATED && was != Status.OVERHEATED) play(level, pivot, ModSounds.SWEEP_TURRET_OVERHEAT.get(), 1);

            line = 0;
            if (laser) line = aim.length();
            else if (!aimed && turret.fixedAim() && status == Status.WATCHING && open == 1) {
                var far = pivot.add(Vec3.directionFromRotation(pitch, yaw).scale(turret.modules().range()));
                line = pivot.distanceTo(TurretSight.end(level, turret.getBlockPos(), pivot, far, turret.modules().meltsPackedIce()));
            }

            float turned = Math.abs(Mth.degreesDifference(yawOld, yaw)) + Math.abs(pitch - pitchOld);
            servo = loop(servo, pivot, ModSounds.SWEEP_TURRET_SERVO.get(), open != openOld ? 0.7F : turned < 0.3F ? 0 : Math.min(1, 0.3F + turned / 10));
            warning = loop(warning, pivot, ModSounds.SWEEP_TURRET_WARNING.get(), aimed && aim.has(SweepAimPayload.PAST_LIMIT) ? 1 : 0);
            soul = loop(soul, pivot, ModSounds.SWEEP_TURRET_SOUL.get(), awake() ? 0.6F : 0);

            if (open > 0.5F && !turret.vacuum() && level.random.nextFloat() < SMOKE[BarrelWear.stage(turret.wear())])
                level.addParticle(ParticleTypes.SMOKE, pivot.x + (level.random.nextDouble() - 0.5) * 0.3, pivot.y + 0.2,
                        pivot.z + (level.random.nextDouble() - 0.5) * 0.3, 0, 0.03, 0);
        }

        /** Keeps a loop at a place and a volume, starting it when it is first wanted. */
        private Loop loop(Loop loop, Vec3 at, SoundEvent sound, float volume) {
            // A loop counts as playing while the engine still ticks it; SoundMuffler wraps it, so it can't be looked up.
            if (loop != null && (loop.isStopped() || loop.idle++ > LOOP_GRACE)) {
                loop.wanted = 0;
                loop = null;
            }
            if (loop == null) {
                if (volume == 0) return null;
                loop = new Loop(sound, at);
                Minecraft.getInstance().getSoundManager().play(loop);
            }
            loop.move(at);
            loop.wanted = volume;
            return loop;
        }

        private void silence() {
            if (servo != null) servo.wanted = 0;
            if (warning != null) warning.wanted = 0;
            if (soul != null) soul.wanted = 0;
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private float wanted;
        private int idle;

        private Loop(SoundEvent sound, Vec3 at) {
            super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.01F;
            move(at);
        }

        private void move(Vec3 at) { x = at.x; y = at.y; z = at.z; }

        @Override public boolean canStartSilent() { return true; }

        @Override public void tick() {
            idle = 0;
            volume = Mth.approach(volume, wanted, 0.2F);
            if (volume == 0 && wanted == 0) stop();
        }
    }

    /** One bolt in the air. It ends at the first body or solid block. */
    private static final class Bolt {
        private final Vec3 from, direction;
        private final boolean wall, vacuum;
        private double end;
        private final double lens;
        private double head, headOld;

        private Bolt(Vec3 from, Vec3 direction, double end, boolean wall, boolean vacuum, double lens) {
            this.from = from; this.direction = direction; this.end = end; this.wall = wall; this.vacuum = vacuum; this.lens = lens;
            head = headOld = lens;
        }

        private Vec3 at(double distance) { return from.add(direction.scale(distance)); }

        /** Flies on, and says whether it is spent. */
        private boolean tick(ClientLevel level) {
            headOld = head;
            head += SweepAim.BOLT_SPEED;
            if (headOld < end) {
                var a = at(headOld);
                var b = at(Math.min(head, end));
                boolean met = false;
                // The server lets it through a creative player, whom it can't hurt.
                for (var body : level.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(1),
                        e -> e.isAlive() && !e.isSpectator() && !(e instanceof Player player && player.isCreative()))) {
                    var box = body.getBoundingBox();
                    var struck = box.contains(a) ? Optional.of(a) : box.clip(a, b);
                    if (struck.isEmpty() || from.distanceTo(struck.get()) >= end) continue;
                    end = from.distanceTo(struck.get());
                    met = true;
                }
                if (met) sparks(level, at(end));
                else if (wall && head >= end) sparks(level, b.subtract(direction.scale(0.05)));
            }
            return headOld - BAR >= end;
        }

        private static void sparks(ClientLevel level, Vec3 at) {
            var r = level.random;
            for (int i = 0; i < 9; i++)
                level.addParticle(ModParticles.SEAR_EMBER.get(), at.x, at.y, at.z,
                        (r.nextDouble() - 0.5) * 0.25, r.nextDouble() * 0.15, (r.nextDouble() - 0.5) * 0.25);
            play(level, at, ModSounds.SWEEP_TURRET_HIT.get(), 0.95F + r.nextFloat() * 0.1F);
        }
    }

    // ---------------------------------------------------------------- drawing

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        var mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || GUNS.isEmpty()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var camera = event.getCamera().getPosition();
        var poses = event.getPoseStack();
        poses.pushPose();
        poses.translate(-camera.x, -camera.y, -camera.z);
        var matrix = poses.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.defaultBlendFunc();
        var solid = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (var bolt : BOLTS) {
            double head = Math.min(bolt.end, Mth.lerp(partial, bolt.headOld, bolt.head));
            double tail = Math.max(bolt.lens, Mth.lerp(partial, bolt.headOld, bolt.head) - BAR);
            if (tail < head) bar(solid, matrix, bolt.at(tail), bolt.at(head), bolt.direction);
        }
        draw(solid);
        RenderSystem.depthMask(false);
        var light = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (var gun : GUNS.values()) {
            if (gun.line <= gun.lens()) continue;
            var direction = Vec3.directionFromRotation(gun.pitch(partial), gun.yaw(partial));
            var pivot = gun.turret.muzzle(gun.hover(partial));
            var a = pivot.add(direction.scale(gun.lens()));
            var b = pivot.add(direction.scale(gun.line));
            ribbon(light, matrix, camera, a, b, 0.55F * PX, 0xff2a22, 0.8F);
            var near = b.add(camera.subtract(b).normalize().scale(0.03));
            var up = new Vec3(0, 0.8 * PX, 0);
            ribbon(light, matrix, camera, near.subtract(up), near.add(up), 0.8F * PX, 0xff8a78, 1);
        }
        draw(light);
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        var halo = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (var bolt : BOLTS) {
            if (bolt.vacuum) continue;
            double head = Math.min(bolt.end, Mth.lerp(partial, bolt.headOld, bolt.head));
            double tail = Math.max(bolt.lens, Mth.lerp(partial, bolt.headOld, bolt.head) - BAR);
            if (tail < head) for (float out : new float[]{1, 2.5F, 4})
                ribbon(halo, matrix, camera, bolt.at(tail - out * PX), bolt.at(head + out * PX), (1 + 0.8F * out) * PX, 0xff4030, 0.3F);
        }
        draw(halo);
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poses.popPose();
    }

    private static void draw(BufferBuilder buffer) {
        var mesh = buffer.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }

    /** A bolt: a square red bar with a white-hot strip down the middle of each side and in each end. */
    private static void bar(BufferBuilder out, Matrix4f matrix, Vec3 a, Vec3 b, Vec3 along) {
        var side = Math.abs(along.y) > 0.99 ? new Vec3(1, 0, 0) : along.cross(new Vec3(0, 1, 0)).normalize();
        var up = side.cross(along).normalize();
        double rim = 1.05 * PX, core = 0.35 * PX, over = 0.03 * PX;
        box(out, matrix, a, b, side.scale(rim), up.scale(rim), 0xff241c);
        box(out, matrix, a, b, side.scale(core), up.scale(rim + over), 0xfff6e8);
        box(out, matrix, a, b, side.scale(rim + over), up.scale(core), 0xfff6e8);
        var past = along.scale(over);
        box(out, matrix, a.subtract(past), b.add(past), side.scale(core), up.scale(core), 0xfff6e8);
    }

    private static void box(BufferBuilder out, Matrix4f matrix, Vec3 a, Vec3 b, Vec3 s, Vec3 u, int rgb) {
        Vec3[] ring = {s.add(u), s.subtract(u), s.add(u).reverse(), u.subtract(s)};
        for (int i = 0; i < 4; i++) quad(out, matrix, a.add(ring[i]), b.add(ring[i]), b.add(ring[(i + 1) % 4]), a.add(ring[(i + 1) % 4]), rgb, 1);
        for (var end : new Vec3[]{a, b}) quad(out, matrix, end.add(ring[0]), end.add(ring[1]), end.add(ring[2]), end.add(ring[3]), rgb, 1);
    }

    private static void ribbon(BufferBuilder out, Matrix4f matrix, Vec3 camera, Vec3 a, Vec3 b, float half, int rgb, float alpha) {
        var side = b.subtract(a).cross(a.add(b).scale(0.5).subtract(camera)).normalize().scale(half);
        quad(out, matrix, a.add(side), b.add(side), b.subtract(side), a.subtract(side), rgb, alpha);
    }

    private static void quad(BufferBuilder out, Matrix4f matrix, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, float alpha) {
        int argb = (int) (alpha * 255) << 24 | rgb;
        for (var p : new Vec3[]{a, b, c, d}) out.addVertex(matrix, (float) p.x, (float) p.y, (float) p.z).setColor(argb);
    }
}
