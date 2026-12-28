package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.defense.TurretModules;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.init.ModItems;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The ground a Sweep Turret covers, drawn over the ground itself at one texel to a sixteenth of a block: where one
 * would stand while its item is held, and for ten seconds after its screen's Show Range or a turn.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID, value = Dist.CLIENT)
public final class TurretRangeOverlay {
    private static final int SHOWN = 200, REFRESH = 10;
    /** The texture reaches a block past the longest arc on every side. */
    private static final int REACH = (int) new TurretModules(0, TurretModules.MAX_TIER, 0).range() + 1, SIZE = REACH * 32;
    private static final int LINE = 0x128fa6, EDGE = 0x0a4a5a;
    private static final int CLIMB = 8;

    private record Tile(int x, int z, float y) {}
    /** The ground a turret covers, as its modules leave it. */
    private record Arc(float yaw, double range, double half) {
        Arc(float yaw, TurretModules modules) { this(yaw, modules.range(), modules.halfArc()); }
    }

    private static BlockPos asked, drawn;
    private static int left, age;
    private static Arc arc;
    private static BlockState preview;
    private static List<Tile> tiles = List.of();
    private static DynamicTexture texture;
    private static Arc painted;

    private TurretRangeOverlay() {}

    /** Shows a standing turret's arc for ten seconds. */
    public static void show(BlockPos turret) {
        asked = turret.immutable();
        left = SHOWN;
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        asked = drawn = null;
        preview = null;
        tiles = List.of();
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (asked != null && --left < 0) asked = null;
        var was = drawn;
        var wide = arc;
        preview = null;
        var held = held(mc);
        if (held != null) {
            drawn = held.getClickedPos();
            preview = ModBlocks.SWEEP_TURRET.get().getStateForPlacement(held);
            arc = new Arc(preview.getValue(SweepTurretBlock.FACING).toYRot(), TurretModules.NONE);
        } else if (asked != null && mc.level.getBlockEntity(asked) instanceof SweepTurretBlockEntity turret) {
            drawn = asked;
            arc = new Arc(turret.facingYaw(), turret.modules());
        } else {
            drawn = null;
            tiles = List.of();
            return;
        }
        if (!drawn.equals(was) || !arc.equals(wide) || age++ % REFRESH == 0) tiles = ground(mc.level, drawn, (int) arc.range + 1);
    }

    /** Where the turret in the player's hand would go, or null when it could not go there. */
    private static BlockPlaceContext held(Minecraft mc) {
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        for (var hand : InteractionHand.values()) {
            var stack = mc.player.getItemInHand(hand);
            if (!stack.is(ModItems.SWEEP_TURRET.get())) continue;
            var context = new BlockPlaceContext(mc.player, hand, stack, hit);
            return context.canPlace() && ModBlocks.SWEEP_TURRET.get().getStateForPlacement(context) != null ? context : null;
        }
        return null;
    }

    private static List<Tile> ground(ClientLevel level, BlockPos turret, int reach) {
        var found = new ArrayList<Tile>();
        for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
            if (dx * dx + dz * dz > reach * reach) continue;
            float y = surface(level, turret.offset(dx, 0, dz));
            if (!Float.isNaN(y)) found.add(new Tile(dx, dz, y));
        }
        return found;
    }

    /** The top of the ground nearest a height: something solid with room above it. */
    private static float surface(ClientLevel level, BlockPos at) {
        if (!level.isLoaded(at)) return Float.NaN;
        for (int step = 0; step <= 2 * CLIMB; step++) {
            var above = at.above(step % 2 == 0 ? step / 2 : -(step + 1) / 2);
            var room = level.getBlockState(above).getCollisionShape(level, above);
            // A slab or a drift is ground in its own block.
            if (!room.isEmpty() && room.max(Direction.Axis.Y) < 1) return above.getY() + (float) room.max(Direction.Axis.Y);
            var floor = level.getBlockState(above.below()).getCollisionShape(level, above.below());
            if (room.isEmpty() && !floor.isEmpty() && floor.max(Direction.Axis.Y) == 1) return above.getY();
        }
        return Float.NaN;
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        var mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null || drawn == null || tiles.isEmpty()) return;
        if (texture == null) texture = new DynamicTexture(SIZE, SIZE, true);
        if (!arc.equals(painted)) {
            paint(texture.getPixels(), arc);
            texture.upload();
            painted = arc;
        }
        var camera = event.getCamera().getPosition();
        var poses = event.getPoseStack();
        poses.pushPose();
        poses.translate(drawn.getX() - camera.x, -camera.y, drawn.getZ() - camera.z);
        var matrix = poses.last().pose();
        var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (var tile : tiles) {
            // The turret stands at the texture's centre, so a block's corner falls on half a block of texels.
            float u0 = (tile.x + REACH - 0.5F) / (2 * REACH), v0 = (tile.z + REACH - 0.5F) / (2 * REACH), one = 1F / (2 * REACH);
            float y = tile.y + 0.3F / 16;
            buffer.addVertex(matrix, tile.x, y, tile.z).setUv(u0, v0);
            buffer.addVertex(matrix, tile.x, y, tile.z + 1).setUv(u0, v0 + one);
            buffer.addVertex(matrix, tile.x + 1, y, tile.z + 1).setUv(u0 + one, v0 + one);
            buffer.addVertex(matrix, tile.x + 1, y, tile.z).setUv(u0 + one, v0);
        }
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture.getId());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1, -10);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.polygonOffset(0, 0);
        RenderSystem.disablePolygonOffset();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        if (preview != null) {
            var box = preview.getShape(mc.level, drawn).bounds();
            var buffers = mc.renderBuffers().bufferSource();
            LevelRenderer.renderLineBox(poses, buffers.getBuffer(RenderType.lines()), box.move(0, drawn.getY(), 0), 0, 0, 0, 1);
            buffers.endBatch(RenderType.lines());
        }
        poses.popPose();
    }

    /** The approved arc: a pale wedge with a bright rim, ticks every 15 degrees, and broken rings every four blocks. */
    private static void paint(NativeImage image, Arc arc) {
        double r = arc.range * 16, middle = SIZE / 2.0;
        for (int py = 0; py < SIZE; py++) for (int px = 0; px < SIZE; px++) {
            double x = px + 0.5 - middle, z = py + 0.5 - middle, d = Math.sqrt(x * x + z * z);
            int colour = 0;
            if (d <= r + 1 && d >= 11) {
                double off = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-x, z)) - arc.yaw);
                // A full circle has no sides to draw.
                double side = arc.half >= 180 ? r : Math.toRadians(arc.half - Math.abs(off)) * d, rim = r - d, near = Math.min(side, rim);
                if (side >= -1) {
                    boolean tick = rim < 8 && Math.abs(Math.toRadians(Mth.positiveModulo(off + 7.5, 15) - 7.5) * d) < 1;
                    boolean ring = Math.abs((d + 32) % 64 - 32) < 1 && (int) (Math.toRadians(off + 180) * d / 6) % 2 == 0;
                    colour = near < 2 || tick || ring ? shade(LINE, 0.95) : near < 3 ? shade(EDGE, 0.95) : shade(LINE, 0.2);
                }
            }
            image.setPixelRGBA(px, py, colour);
        }
    }

    /** NativeImage holds its colours as alpha, blue, green, red. */
    private static int shade(int rgb, double alpha) {
        return (int) (alpha * 255) << 24 | (rgb & 0xff) << 16 | rgb & 0xff00 | rgb >> 16 & 0xff;
    }
}
