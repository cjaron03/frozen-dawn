package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretBlock.Status;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.defense.BarrelWear;
import com.frozendawn.defense.TurretModules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Sweep Turret's moving parts, over the locker its block model draws: lids that part, lamps, and the gun that rises
 * between them and turns. Everything is in pixels, as in the approved body C, whose front and gun face south at rest.
 * On a wall the same body is tipped over, so its lids open away from the wall.
 */
public final class SweepTurretRenderer implements BlockEntityRenderer<SweepTurretBlockEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "textures/entity/sweep_turret.png");
    private static final int[] HEAT = {0xffffff, 0x7a2a1e, 0xc03a26, 0xff8a3a, 0xffb35a, 0xfff3d6};
    private static final int LENS = 0x5ad1e0, LENS_DARK = 0x285e65, LENS_WARM = 0xa8f0f5, PUPIL = 0xff3b2a, PUPIL_DARK = 0x4a1816;
    private static final int RED = 0xff241c, WHITE_HOT = 0xfff6e8;
    private static final int SOUL = 0xe2fff8, SOUL_CYAN = 0x7fe0e8, SOUL_VIOLET = 0x6b45d8;
    private static final int NO_TINT = 0xffffff;
    /** How far a lit mark stands out of the face it lies on. */
    private static final float PROUD = 0.02F;
    private static final Part[] BARRELS = {Part.BARREL, Part.BARREL_1, Part.BARREL_2};
    /** The ring gear's strips from either edge in; the wide middle one is drawn once. */
    private static final Part[] GEAR = {Part.GEAR_4, Part.GEAR_6, Part.GEAR_8};

    /** Where each box lies in the atlas, as laid out by tools/build_sweep_turret_models.py. */
    private enum Part {
        LID_LEFT(0, 0, 7, 1, 14), LID_RIGHT(42, 0, 7, 1, 14), STRIP(84, 0, 1, 1, 14), RAM(0, 15, 4, 10, 4), BODY(16, 15, 6, 5, 8),
        BARREL(44, 15, 4, 4, 5), MUZZLE(62, 15, 4, 4, 2), COIL_BACK(74, 15, 6, 6, 1), COIL_FRONT(88, 15, 6, 6, 1),
        SENSOR(102, 15, 2, 3, 4), BACK(114, 15, 4, 4, 1), FIN(62, 22, 3, 1, 1), EYE(74, 23, 2, 3, 1), WHITE(84, 23, 1, 1, 1),
        BARREL_1(0, 32, 4, 4, 7), BARREL_2(22, 32, 4, 4, 9), DECK(48, 32, 10, 1, 10), PANEL(88, 32, 10, 5, 1), SENSOR_TALL(110, 32, 2, 6, 4),
        AERIAL(122, 32, 1, 6, 1), CHARGE(0, 46, 6, 6, 1), FLARE(14, 46, 6, 6, 1), GEAR_10(28, 46, 10, 2, 4), GEAR_8(56, 46, 8, 2, 1),
        GEAR_6(74, 46, 6, 2, 1), GEAR_4(88, 46, 4, 2, 1), POST(98, 46, 2, 2, 1);
        final int u, v, w, h, d;
        Part(int u, int v, int w, int h, int d) { this.u = u; this.v = v; this.w = w; this.h = h; this.d = d; }
    }

    public SweepTurretRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public AABB getRenderBoundingBox(SweepTurretBlockEntity turret) {
        return new AABB(turret.getBlockPos()).inflate(1).expandTowards(Vec3.atLowerCornerOf(turret.outward().getNormal()).scale(5));
    }

    /** A gun that hovers can be in view while its box is not. */
    @Override
    public boolean shouldRenderOffScreen(SweepTurretBlockEntity turret) { return true; }

    @Override
    public void render(SweepTurretBlockEntity turret, float partial, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var gun = SweepBoltClient.gun(turret);
        var state = turret.getBlockState();
        var status = state.getValue(SweepTurretBlock.STATUS);
        boolean wall = state.getValue(SweepTurretBlock.FACE) == AttachFace.WALL;
        var facing = state.getValue(SweepTurretBlock.FACING);
        int stage = BarrelWear.stage(turret.wear());
        float open = stage == 3 ? 0.8F : gun.open(partial);
        float slide = Math.min(1, open * 2) * 5, lift = SweepBoltClient.lift(open), top = 3 + 10 * lift, hover = 16 * gun.hover(partial);
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

        poses.pushPose();
        poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
        poses.pushPose();
        poses.translate(8, 8, 8);
        poses.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        if (wall) poses.mulPose(Axis.XP.rotationDegrees(90));
        poses.translate(-8, -8, -8);
        var locker = new Painter(poses.last(), out, light, stage);
        locker.worn(Part.LID_LEFT, 1 - slide, 7, 1, 8 - slide, 8, 15);
        locker.worn(Part.LID_RIGHT, 8 + slide, 7, 1, 15 + slide, 8, 15);
        locker.box(Part.STRIP, 7 - slide, 8, 1, 8 - slide, 9, 15);
        locker.box(Part.STRIP, 8 + slide, 8, 1, 9 + slide, 9, 15);
        lamp(locker, status, 6, 4, 15, 10, 6, 16);
        if (open > 0.02F) locker.box(Part.RAM, 6, 1, 6, 10, Math.max(2, top - 2), 10);
        if (lift > 0.35F && turret.modules().mount() > 0)
            mount(poses, out, light, stage, turret.modules().mount(), status, top, Mth.degreesDifference(turret.facingYaw(), gun.yaw(partial)));
        if (gun.awake()) tether(locker, hover);
        poses.popPose();
        if (open > 0.02F) {
            if (wall) poses.translate(8 + facing.getStepX() * (top + hover - 8), 8, 8 + facing.getStepZ() * (top + hover - 8));
            else poses.translate(8, top + hover, 8);
            // Out of its box the gun is lit by where it hovers.
            if (hover > 0) light = LevelRenderer.getLightColor(turret.getLevel(), BlockPos.containing(turret.muzzle(hover / 16)));
            poses.mulPose(Axis.YP.rotationDegrees(-gun.yaw(partial)));
            poses.mulPose(Axis.XP.rotationDegrees(gun.pitch(partial) + (wall ? 90 * (1 - lift) : 0) + (stage == 3 ? 32 : 0)));
            head(new Painter(poses.last(), out, light, stage), gun, status, turret.modules(), lift, partial);
            sensors(poses, out, light, stage, turret.modules().sensors(), gun.scan(partial), status, lens(status, gun.heat(partial)), lift);
            if (gun.awake() && lift > 0) soul(poses, out, light, stage, gun.spin(partial), lift);
        }
        poses.popPose();
    }

    /** Mount I is a deck that turns with the gun; Mount II adds a ring gear under it, running the other way at twice the speed. */
    private static void mount(PoseStack poses, VertexConsumer out, int light, int stage, int tier, Status status, float top, float turned) {
        spin(poses, -turned, 8, 8);
        new Painter(poses.last(), out, light, stage).box(Part.DECK, 3, top - 4, 3, 13, top - 3, 13);
        poses.popPose();
        if (tier < 2) return;
        spin(poses, 2 * turned, 8, 8);
        var p = new Painter(poses.last(), out, light, stage);
        float low = top - 6, high = top - 4;
        for (int i = 0; i < 3; i++) {
            p.box(GEAR[i], 6 - i, low, 3 + i, 10 + i, high, 4 + i);
            p.box(GEAR[i], 6 - i, low, 12 - i, 10 + i, high, 13 - i);
        }
        p.box(Part.GEAR_10, 3, low, 6, 13, high, 10);
        if (status == Status.WATCHING || status == Status.FIRING) {
            p.flat(LENS, true, 7, low + PROUD, 3 - PROUD, 9, high - PROUD, 13 + PROUD);
            p.flat(LENS, true, 3 - PROUD, low + PROUD, 7, 13 + PROUD, high - PROUD, 9);
        }
        poses.popPose();
    }

    private static void spin(PoseStack poses, float degrees, float x, float z) {
        poses.pushPose();
        poses.translate(x, 0, z);
        poses.mulPose(Axis.YP.rotationDegrees(degrees));
        poses.translate(-x, 0, -z);
    }

    /** Short bars of light from the box to a gun that is out of it. */
    private static void tether(Painter p, float hover) {
        for (int k = 6; k < hover - 8; k += 7)
            p.flat(k % 2 == 0 ? SOUL_CYAN : SOUL_VIOLET, true, 7.5F, 12.5F + k, 7.5F, 8.5F, 16 + k, 8.5F);
    }

    /** The Architect Soul: a bright cube tumbling inside four turning shards, just clear of the gun's back. It comes out with the gun. */
    private static void soul(PoseStack poses, VertexConsumer out, int light, int stage, float spin, float lift) {
        poses.pushPose();
        poses.translate(0, 0, -12 * lift);
        poses.scale(lift, lift, lift);
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(spin));
        poses.mulPose(Axis.XP.rotationDegrees(45));
        new Painter(poses.last(), out, light, stage).flat(SOUL, true, -1.5F, -1.5F, -1.5F, 1.5F, 1.5F, 1.5F);
        poses.popPose();
        poses.mulPose(Axis.ZP.rotationDegrees(spin));
        var p = new Painter(poses.last(), out, light, stage);
        for (int side : new int[]{-4, 3}) {
            p.flat(SOUL_CYAN, true, -1, side, -1, 1, side + 1, 1);
            p.flat(SOUL_VIOLET, true, side, -1, -1, side + 1, 1, 1);
        }
        poses.popPose();
    }

    private static int lens(Status status, float heat) {
        return dark(status) ? LENS_DARK : status == Status.FIRING ? HEAT[5] : heat > 0.6F ? LENS_WARM : LENS;
    }

    private static boolean dark(Status status) { return status == Status.OFF || status == Status.NO_POWER; }

    private static void head(Painter p, SweepBoltClient.Gun gun, Status status, TurretModules modules, float lift, float partial) {
        int stage = p.stage, beam = modules.beam(), lens = lens(status, gun.heat(partial));
        boolean lit = !dark(status);
        float heat = gun.heat(partial), length = 7 + 2 * beam;
        float z0 = 3 - (length - 2) * (1 - lift) - 2 * gun.kick(partial), end = z0 + length;
        p.worn(Part.BODY, -3, -2, -5, 3, 3, 3);
        p.worn(Part.BACK, -2, -1, -6, 2, 2, -5);
        p.worn(BARRELS[beam], -2, -2, z0, 2, 2, end - 2);
        boolean glows = stage == 2 || stage < 2 && heat > 0.25F;
        float muzzle = Math.max(heat, stage == 2 ? 0.45F : 0) - 0.1F;
        if (glows) p.hot(Part.MUZZLE, muzzle, -2, -2, end - 2, 2, 2, end);
        else p.worn(Part.MUZZLE, -2, -2, end - 2, 2, 2, end);
        int pulse = beam == 2 ? gun.pulse(partial) : -1;
        for (int i = 0; i < 2 + beam; i++) {
            float z = z0 + 1 + 2 * i;
            if (z < 3 || stage >= 2 && i == 1) continue;
            if (i == pulse) p.flat(status == Status.FIRING ? HEAT[5] : LENS_WARM, true, -3, -3, z, 3, 3, z + 1);
            else if (beam == 2) p.charge(lens, lit, z);
            else p.worn(i == 1 ? Part.COIL_FRONT : Part.COIL_BACK, -3, -3, z, 3, 3, z + 1);
        }
        // The flare stands a hair proud of the muzzle, or their two faces would fight.
        if (beam > 0 && end - 1 >= 3) {
            if (heat > 0.25F) p.hot(Part.FLARE, muzzle, -3, -3, end - 1, 3, 3, end + PROUD);
            else p.box(Part.FLARE, -3, -3, end - 1, 3, 3, end + PROUD);
        }
        if (stage < 3) {
            p.flat(lens, lit, -1, -1, end, 1, 1, end + 1);
            int up = status == Status.OVERHEATED ? 1 : 0;
            for (int i = 0; i < 3; i++)
                if (stage == 0 || i != 1) p.hot(Part.FIN, heat - 0.08F * i, -2, 3, 2 * i - 4, 1, 4 + up, 2 * i - 3);
        }
        lamp(p, status, -4, 0, -2, -3, 2, 1);
        if (gun.flash()) {
            float z = 2 * beam;
            p.flat(RED, true, -3, -1, 11 + z, 3, 1, 13 + z);
            p.flat(RED, true, -1, -3, 11.2F + z, 1, 3, 12.8F + z);
            p.flat(WHITE_HOT, true, -1.5F, -1.5F, 10.8F + z, 1.5F, 1.5F, 15 + z);
        }
    }

    /** One eye with none; Sensors I has a second eye and a whip aerial, Sensors II a search panel behind the fins. */
    private static void sensors(PoseStack poses, VertexConsumer out, int light, int stage, int tier, float scan, Status status, int lens, float lift) {
        var p = new Painter(poses.last(), out, light, stage);
        if (tier == 0) p.worn(Part.SENSOR, 3, 0, -1, 5, 3, 3);
        else p.box(Part.SENSOR_TALL, 3, -2, -1, 5, 4, 3);
        boolean sees = status == Status.WATCHING || status == Status.FIRING;
        for (int y = tier == 0 ? 0 : -2; y < 2; y += 3) {
            p.box(Part.EYE, 3, y, 3, 5, y + 3, 4);
            p.flat(sees ? PUPIL : PUPIL_DARK, sees, 3, y + 1, 3.5F, 5, y + 2, 4.02F);
        }
        if (lift <= 0.2F) return;
        if (tier == 1) {
            float bar = 3 + 6 * lift;
            p.box(Part.AERIAL, 3, 4, -1, 4, bar, 0);
            spin(poses, scan, 3.5F, -0.5F);
            new Painter(poses.last(), out, light, stage).flat(lens, !dark(status), 1, bar, -1, 6, bar + 1, 0);
            poses.popPose();
        } else if (tier == 2) {
            float low = 3 + 2 * lift, tall = lift;
            p.box(Part.POST, -1, 3, -5, 1, low, -4);
            spin(poses, scan, 0, -4.5F);
            var panel = new Painter(poses.last(), out, light, stage);
            panel.box(Part.PANEL, -5, low, -5, 5, low + 5 * tall, -4);
            if (sees || status == Status.OVERHEATED) {
                // The brighter columns are those looking down the scan.
                int looking = scan == 0 ? -9 : Math.round((scan + 55) / 110 * 9);
                for (int x = 1; x < 9; x += 2) for (int y = 1; y < 4; y += 2) {
                    int rgb = Math.abs(x - looking) <= 1 ? HEAT[5] : LENS;
                    panel.flat(rgb, true, x - 5, low + y * tall, -4, x - 4, low + (y + 1) * tall, PROUD - 4);
                    panel.flat(rgb, true, 4 - x, low + y * tall, -5 - PROUD, 5 - x, low + (y + 1) * tall, -5);
                }
            }
            poses.popPose();
        }
    }

    private static void lamp(Painter p, Status status, float x0, float y0, float z0, float x1, float y1, float z1) {
        int colour = switch (status) {
            case NO_POWER -> 0xf0a030;
            case WATCHING -> 0x2dd4d2;
            case FIRING -> 0xfff3d6;
            case OVERHEATED -> 0xe0322b;
            case OFF, WRECKED -> 0x1c2428;
        };
        p.flat(colour, status != Status.OFF && status != Status.WRECKED, x0, y0, z0, x1, y1, z1);
    }

    private record Painter(PoseStack.Pose pose, VertexConsumer out, int light, int stage) {
        void box(Part part, float x0, float y0, float z0, float x1, float y1, float z1) { draw(part, NO_TINT, false, 0, x0, y0, z0, x1, y1, z1); }

        /** A part that shows the barrel's damage, with its cracks alight. */
        void worn(Part part, float x0, float y0, float z0, float x1, float y1, float z1) {
            box(part, x0, y0, z0, x1, y1, z1);
            if (stage >= 2) draw(part, NO_TINT, true, 128, x0, y0, z0, x1, y1, z1);
        }

        void flat(int rgb, boolean lit, float x0, float y0, float z0, float x1, float y1, float z1) { draw(Part.WHITE, rgb, lit, 0, x0, y0, z0, x1, y1, z1); }

        /** Bare metal when cool, then the Lash's heat colours. */
        void hot(Part part, float heat, float x0, float y0, float z0, float x1, float y1, float z1) {
            int step = Math.round(Mth.clamp(heat, 0, 1) * (HEAT.length - 1));
            if (step == 0) box(part, x0, y0, z0, x1, y1, z1);
            else flat(HEAT[step], step > 1, x0, y0, z0, x1, y1, z1);
        }

        /** A Beam II coil: its rim shines in the lens colour, dark between the turns so they read as separate rings. */
        void charge(int rgb, boolean lit, float z) {
            rim(Part.CHARGE, rgb, lit, 0, -3, -3, z, 3, 3, z + 1);
            ends(Part.CHARGE, NO_TINT, false, 0, -3, -3, z, 3, 3, z + 1);
            if (stage >= 2) draw(Part.CHARGE, NO_TINT, true, 128, -3, -3, z, 3, 3, z + 1);
        }

        private void draw(Part part, int rgb, boolean lit, int across, float x0, float y0, float z0, float x1, float y1, float z1) {
            rim(part, rgb, lit, across, x0, y0, z0, x1, y1, z1);
            ends(part, rgb, lit, across, x0, y0, z0, x1, y1, z1);
        }

        private void rim(Part part, int rgb, boolean lit, int across, float x0, float y0, float z0, float x1, float y1, float z1) {
            int u = part.u + across, v = part.v + stage * 64, w = part.w, h = part.h, d = part.d;
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
            face(rgb, lit, u + d, v, w, d, x0, y1, z0, dx, 0, 0, 0, 0, dz, 0, 1, 0);
            face(rgb, lit, u + d + w, v, w, d, x0, y0, z1, dx, 0, 0, 0, 0, -dz, 0, -1, 0);
            face(rgb, lit, u, v + d, d, h, x1, y1, z1, 0, 0, -dz, 0, -dy, 0, 1, 0, 0);
            face(rgb, lit, u + d + w, v + d, d, h, x0, y1, z0, 0, 0, dz, 0, -dy, 0, -1, 0, 0);
        }

        /** The faces along the barrel's line, front and back. */
        private void ends(Part part, int rgb, boolean lit, int across, float x0, float y0, float z0, float x1, float y1, float z1) {
            int u = part.u + across, v = part.v + stage * 64, w = part.w, h = part.h, d = part.d;
            float dx = x1 - x0, dy = y1 - y0;
            face(rgb, lit, u + d, v + d, w, h, x0, y1, z1, dx, 0, 0, 0, -dy, 0, 0, 0, 1);
            face(rgb, lit, u + 2 * d + w, v + d, w, h, x1, y1, z0, -dx, 0, 0, 0, -dy, 0, 0, 0, -1);
        }

        /** One face from its corner, along the texture's row and then down its column. */
        private void face(int rgb, boolean lit, int u, int v, int w, int h, float x, float y, float z,
                          float ax, float ay, float az, float bx, float by, float bz, int nx, int ny, int nz) {
            corner(rgb, lit, u, v, x, y, z, nx, ny, nz);
            corner(rgb, lit, u, v + h, x + bx, y + by, z + bz, nx, ny, nz);
            corner(rgb, lit, u + w, v + h, x + ax + bx, y + ay + by, z + az + bz, nx, ny, nz);
            corner(rgb, lit, u + w, v, x + ax, y + ay, z + az, nx, ny, nz);
        }

        private void corner(int rgb, boolean lit, int u, int v, float x, float y, float z, int nx, int ny, int nz) {
            var vertex = out.addVertex(pose, x, y, z).setColor(0xff000000 | rgb).setUv(u / 256F, v / 256F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit ? LightTexture.FULL_BRIGHT : light);
            // What shines by itself takes no shading: a normal straight up is lit in full.
            if (lit) vertex.setNormal(0, 1, 0);
            else vertex.setNormal(pose, nx, ny, nz);
        }
    }
}
