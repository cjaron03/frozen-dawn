package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.defense.ArcFenceBolt;
import com.frozendawn.network.ArcFenceZapPayload;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Draws each Arc Fence zap, the owner's style A (docs/art/arc-fence/mockup-zap.png): a jagged bolt with a white core in
 * a pale cyan glow, from the strand to the body's chest. It follows the body as it is thrown, is redrawn each tick,
 * lasts 3 ticks and ends in a puff of sparks. It is drawn unlit, so it glows at night, and casts no light.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID, value = Dist.CLIENT)
public final class ArcFenceZapClient {
    private static final int TICKS = 3, FORKS = 2;
    private static final float CORE = 0.035F, GLOW = 0.09F;
    private static final List<Zap> ZAPS = new ArrayList<>();

    private static final class Zap {
        final Vec3 from; final int entity; int age; Vec3 to;
        Zap(Vec3 from, int entity) { this.from = from; this.entity = entity; }
    }

    private ArcFenceZapClient() {}

    public static void receive(ArcFenceZapPayload payload) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var zap = new Zap(new Vec3(payload.from()), payload.entity());
        var body = mc.level.getEntity(payload.entity());
        zap.to = body != null ? chest(body, 1F) : zap.from;
        ZAPS.add(zap);
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || ZAPS.isEmpty()) return;
        var random = mc.level.getRandom();
        ZAPS.removeIf(zap -> {
            if (++zap.age < TICKS) return false;
            var at = zap.from.add(zap.to).scale(0.5);
            for (int i = 0; i < 8; i++) {
                mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z,
                        (random.nextDouble() - 0.5) * 0.3, random.nextDouble() * 0.15, (random.nextDouble() - 0.5) * 0.3);
            }
            return true;
        });
    }

    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut event) { ZAPS.clear(); }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        var mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || ZAPS.isEmpty()) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var camera = event.getCamera().getPosition();
        var poses = event.getPoseStack();
        poses.pushPose();
        poses.translate(-camera.x, -camera.y, -camera.z);
        var matrix = poses.last().pose();
        var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (var zap : ZAPS) {
            var body = mc.level.getEntity(zap.entity);
            if (body != null) zap.to = chest(body, partial);
            long seed = zap.entity * 31L + zap.age * 7919L + (long) (zap.from.x * 1000) * 13 + (long) (zap.from.z * 1000);
            var points = ArcFenceBolt.points(zap.from, zap.to, seed);
            float fade = zap.age == TICKS - 1 ? 0.55F : 1F;
            ribbon(buffer, matrix, camera, points, GLOW, 0.62F, 0.9F, 1F, 0.5F * fade);
            ribbon(buffer, matrix, camera, points, CORE, 1F, 1F, 1F, fade);
            for (int f = 0; f < FORKS && zap.age == 0; f++) {
                var at = points.get(1 + (int) Math.floorMod(seed >> (f * 5), (long) ArcFenceBolt.KINKS - 1));
                var off = new Vec3(((seed >> (f * 3 + 1)) & 7) - 3.5, ((seed >> (f * 3 + 9)) & 7) - 3.5, ((seed >> (f * 3 + 17)) & 7) - 3.5)
                        .normalize().scale(0.22);
                ribbon(buffer, matrix, camera, ArcFenceBolt.points(at, at.add(off), seed + f + 1), CORE * 0.8F, 0.75F, 0.93F, 1F, 0.8F);
            }
        }
        var mesh = buffer.build();
        if (mesh != null) {
            RenderSystem.enableBlend();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            BufferUploader.drawWithShader(mesh);
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
        poses.popPose();
    }

    /** A little above the middle of the body, where the mockup's bolt lands. */
    private static Vec3 chest(Entity body, float partial) {
        return body.getPosition(partial).add(0, body.getBbHeight() * 0.6, 0);
    }

    /** A flat strip of the given half-width along the points, turned to face the camera. */
    private static void ribbon(BufferBuilder buffer, Matrix4f m, Vec3 camera, List<Vec3> points, float half,
            float r, float g, float b, float a) {
        for (int i = 1; i < points.size(); i++) {
            var p0 = points.get(i - 1);
            var p1 = points.get(i);
            var side = p1.subtract(p0).cross(p0.add(p1).scale(0.5).subtract(camera));
            if (side.lengthSqr() < 1e-12) continue;
            var s = side.normalize().scale(half);
            vertex(buffer, m, p0.subtract(s), r, g, b, a);
            vertex(buffer, m, p0.add(s), r, g, b, a);
            vertex(buffer, m, p1.add(s), r, g, b, a);
            vertex(buffer, m, p1.subtract(s), r, g, b, a);
        }
    }

    private static void vertex(BufferBuilder buffer, Matrix4f m, Vec3 p, float r, float g, float b, float a) {
        buffer.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }
}
