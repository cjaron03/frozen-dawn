package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretBlock.Status;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.defense.BarrelWear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;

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
    private static final int NO_TINT = 0xffffff;

    /** Where each box lies in the atlas, as laid out by tools/build_sweep_turret_models.py. */
    private enum Part {
        LID_LEFT(0, 0, 7, 1, 14), LID_RIGHT(42, 0, 7, 1, 14), STRIP(84, 0, 1, 1, 14), RAM(0, 15, 4, 10, 4), BODY(16, 15, 6, 5, 8),
        BARREL(44, 15, 4, 4, 5), MUZZLE(62, 15, 4, 4, 2), COIL_BACK(74, 15, 6, 6, 1), COIL_FRONT(88, 15, 6, 6, 1),
        SENSOR(102, 15, 2, 3, 4), BACK(114, 15, 4, 4, 1), FIN(62, 22, 3, 1, 1), EYE(74, 23, 2, 3, 1), WHITE(84, 23, 1, 1, 1);
        final int u, v, w, h, d;
        Part(int u, int v, int w, int h, int d) { this.u = u; this.v = v; this.w = w; this.h = h; this.d = d; }
    }

    public SweepTurretRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public AABB getRenderBoundingBox(SweepTurretBlockEntity turret) { return new AABB(turret.getBlockPos()).inflate(1); }

    @Override
    public void render(SweepTurretBlockEntity turret, float partial, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var gun = SweepBoltClient.gun(turret);
        var state = turret.getBlockState();
        var status = state.getValue(SweepTurretBlock.STATUS);
        boolean wall = state.getValue(SweepTurretBlock.FACE) == AttachFace.WALL;
        var facing = state.getValue(SweepTurretBlock.FACING);
        int stage = BarrelWear.stage(turret.wear());
        float open = stage == 3 ? 0.8F : gun.open(partial);
        float slide = Math.min(1, open * 2) * 5, lift = SweepBoltClient.lift(open), top = 3 + 10 * lift;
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
        poses.popPose();
        if (open > 0.02F) {
            if (wall) poses.translate(8 + facing.getStepX() * (top - 8), 8, 8 + facing.getStepZ() * (top - 8));
            else poses.translate(8, top, 8);
            poses.mulPose(Axis.YP.rotationDegrees(-gun.yaw(partial)));
            poses.mulPose(Axis.XP.rotationDegrees(gun.pitch(partial) + (wall ? 90 * (1 - lift) : 0) + (stage == 3 ? 32 : 0)));
            head(new Painter(poses.last(), out, light, stage), gun, status, lift, partial);
        }
        poses.popPose();
    }

    private static void head(Painter p, SweepBoltClient.Gun gun, Status status, float lift, float partial) {
        int stage = p.stage;
        float heat = gun.heat(partial);
        float z0 = 3 - 5 * (1 - lift) - 2 * gun.kick(partial), end = z0 + 7;
        p.worn(Part.BODY, -3, -2, -5, 3, 3, 3);
        p.worn(Part.BACK, -2, -1, -6, 2, 2, -5);
        p.worn(Part.BARREL, -2, -2, z0, 2, 2, end - 2);
        if (stage == 2 || stage < 2 && heat > 0.25F) p.hot(Part.MUZZLE, Math.max(heat, stage == 2 ? 0.45F : 0) - 0.1F, -2, -2, end - 2, 2, 2, end);
        else p.worn(Part.MUZZLE, -2, -2, end - 2, 2, 2, end);
        if (z0 + 1 >= 3) p.worn(Part.COIL_BACK, -3, -3, z0 + 1, 3, 3, z0 + 2);
        if (z0 + 3 >= 3 && stage < 2) p.worn(Part.COIL_FRONT, -3, -3, z0 + 3, 3, 3, z0 + 4);
        if (stage < 3) {
            boolean dark = status == Status.OFF || status == Status.NO_POWER;
            p.flat(dark ? LENS_DARK : status == Status.FIRING ? HEAT[5] : heat > 0.6F ? LENS_WARM : LENS, !dark, -1, -1, end, 1, 1, end + 1);
            int up = status == Status.OVERHEATED ? 1 : 0;
            for (int i = 0; i < 3; i++)
                if (stage == 0 || i != 1) p.hot(Part.FIN, heat - 0.08F * i, -2, 3, 2 * i - 4, 1, 4 + up, 2 * i - 3);
        }
        p.worn(Part.SENSOR, 3, 0, -1, 5, 3, 3);
        p.box(Part.EYE, 3, 0, 3, 5, 3, 4);
        boolean sees = status == Status.WATCHING || status == Status.FIRING;
        p.flat(sees ? PUPIL : PUPIL_DARK, sees, 3, 1, 3.5F, 5, 2, 4.02F);
        lamp(p, status, -4, 0, -2, -3, 2, 1);
        if (gun.flash()) {
            p.flat(RED, true, -3, -1, 11, 3, 1, 13);
            p.flat(RED, true, -1, -3, 11.2F, 1, 3, 12.8F);
            p.flat(WHITE_HOT, true, -1.5F, -1.5F, 10.8F, 1.5F, 1.5F, 15);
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

        private void draw(Part part, int rgb, boolean lit, int across, float x0, float y0, float z0, float x1, float y1, float z1) {
            int u = part.u + across, v = part.v + stage * 32, w = part.w, h = part.h, d = part.d;
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
            face(rgb, lit, u + d, v, w, d, x0, y1, z0, dx, 0, 0, 0, 0, dz, 0, 1, 0);
            face(rgb, lit, u + d + w, v, w, d, x0, y0, z1, dx, 0, 0, 0, 0, -dz, 0, -1, 0);
            face(rgb, lit, u, v + d, d, h, x1, y1, z1, 0, 0, -dz, 0, -dy, 0, 1, 0, 0);
            face(rgb, lit, u + d, v + d, w, h, x0, y1, z1, dx, 0, 0, 0, -dy, 0, 0, 0, 1);
            face(rgb, lit, u + d + w, v + d, d, h, x0, y1, z0, 0, 0, dz, 0, -dy, 0, -1, 0, 0);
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
            var vertex = out.addVertex(pose, x, y, z).setColor(0xff000000 | rgb).setUv(u / 256F, v / 128F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit ? LightTexture.FULL_BRIGHT : light);
            // What shines by itself takes no shading: a normal straight up is lit in full.
            if (lit) vertex.setNormal(0, 1, 0);
            else vertex.setNormal(pose, nx, ny, nz);
        }
    }
}
