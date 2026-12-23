package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerMode;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerTrails;
import com.frozendawn.defense.TrackerWave;
import com.frozendawn.init.ModItems;
import com.frozendawn.init.ModSounds;
import com.frozendawn.item.ProximityTrackerItem;
import com.frozendawn.network.TrackerPingPayload;
import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.player.PlayerModelPart;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * The handheld tracker's live screen, drawn on the glass of the tracker itself (owner, 2026-12-16): in first person,
 * third person, the hotbar and item frames. In first person the holder's own arm holds it (owner pass 2). Each player holding a live tracker gets the same scan the server runs,
 * on the same ping; the local holder also hears the ping and, when the wave reaches the nearest dot, the return beep.
 * A tracker with no holder (an item frame, the ground) shows the fan and the wave with no dots.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID, value = Dist.CLIENT)
public final class ProximityTrackerScreen extends BlockEntityWithoutLevelRenderer {
    /**
     * The tracker's geometry off, on with no charge and on: its item model is builtin/entity, so this renderer draws the
     * body for the stack's state, the glass over it and, in first person, the holder's arm.
     */
    private static final ModelResourceLocation OFF = body("off"), DEAD = body("dead"), ON = body("on");
    public static final List<ModelResourceLocation> BODIES = List.of(OFF, DEAD, ON);
    /** The arm holds the grip, its forearm running back under the tracker and off the bottom of the view. */
    private static final float GRIP_X = 8 / 16f, GRIP_Y = 2 / 16f, GRIP_Z = 10.5f / 16, FOREARM_TILT = -60, FIST_Y = 8;
    /** Other holders' screens are scanned within this distance of the local player. */
    private static final double REMOTE_RANGE = 64;
    /** The glass on the model's top face, in model units: texels u1..6, v1..9 of the screen face at x 4, z 4. */
    private static final float X0 = 5 / 16f, X1 = 11 / 16f, Z0 = 5 / 16f, Z1 = 14 / 16f, Y = 9.01f / 16;

    private static final Map<Integer, Screen> SCREENS = new HashMap<>();
    private static final Map<ItemStack, Screen> BY_STACK = new IdentityHashMap<>();
    private static Screen idle;
    private static int nextTexture;

    /** The client extension registered for the item; the renderer itself is made once the game can supply it. */
    public static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            private final Supplier<ProximityTrackerScreen> renderer = Suppliers.memoize(ProximityTrackerScreen::new);
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return renderer.get(); }
        };
    }

    private static ModelResourceLocation body(String state) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "item/proximity_tracker_" + state + "_body"));
    }

    private ProximityTrackerScreen() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** One holder's screen: the last ping's dots, where its movers stood, and the canvas it is painted on. */
    private static final class Screen {
        TrackerMode mode = TrackerMode.SCAN;
        List<TrackerDot> dots = List.of();
        Map<Long, Vec3> last = Map.of();
        ProximityTrackerItem.Ping ping;
        List<TrackerDot> trails = List.of();
        Set<Integer> friends = Set.of();
        /** Whether the base feed's Wall Tracker answered; taken as yes until the server says no. */
        boolean signal = true;
        long pingIndex, pingTime, returnAt = -1;
        float returnPitch;
        boolean glitch;
        final int[] pixels = new int[TrackerScreenPainter.W * TrackerScreenPainter.H];
        DynamicTexture texture;
        ResourceLocation location;
        double paintedAge = Double.NaN;
        int paintedShake;

        /** A screen first shown partway through a ping waits for the next one, as the server does. */
        Screen(long time) {
            pingIndex = Math.floorDiv(time, TrackerScan.PING_TICKS);
            pingTime = pingIndex * TrackerScan.PING_TICKS;
        }

        /** The last ping's dots over the trails of the one before. */
        void compose() {
            var all = new ArrayList<>(ping.dots(e -> friends.contains(e.getId())));
            all.addAll(trails);
            dots = all;
            paintedAge = Double.NaN;
        }

        /** Sounds the return when the wave started at this time reaches the nearest dot. */
        void listen(long time) {
            var beep = TrackerWave.beepTick(dots, mode.range());
            returnAt = beep.isPresent() ? time + beep.getAsInt() : -1;
            if (beep.isPresent()) returnPitch = returnPitch(dots.get(0).distance() / mode.range());
        }

        ResourceLocation paint(double age, int shake) {
            var mc = Minecraft.getInstance();
            if (texture == null) {
                texture = new DynamicTexture(TrackerScreenPainter.W, TrackerScreenPainter.H, false);
                location = ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "proximity_tracker_screen/" + nextTexture++);
                mc.getTextureManager().register(location, texture);
            }
            if (age != paintedAge || shake != paintedShake) {
                paintedAge = age;
                paintedShake = shake;
                TrackerScreenPainter.paint(pixels, dots, age, mode.arcDegrees(), mode.range(), signal, shake % 3 - 1, shake / 3 - 1);
                var image = texture.getPixels();
                for (int y = 0; y < TrackerScreenPainter.H; y++)
                    for (int x = 0; x < TrackerScreenPainter.W; x++) {
                        int argb = pixels[y * TrackerScreenPainter.W + x];
                        // NativeImage holds ABGR.
                        image.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | (argb >> 16) & 0xFF);
                    }
                texture.upload();
            }
            return location;
        }

        void release() {
            if (location != null) Minecraft.getInstance().getTextureManager().release(location);
        }
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        BY_STACK.clear();
        if (mc.player == null || mc.level == null) {
            SCREENS.values().forEach(Screen::release);
            SCREENS.clear();
            return;
        }
        long time = mc.level.getGameTime();
        var seen = new HashSet<Integer>();
        for (var player : mc.level.players()) {
            var stack = ProximityTrackerItem.live(player);
            if (stack.isEmpty() || player != mc.player && player.distanceToSqr(mc.player) > REMOTE_RANGE * REMOTE_RANGE) continue;
            var screen = SCREENS.computeIfAbsent(player.getId(), id -> new Screen(time));
            seen.add(player.getId());
            // Both hands show the one scan, should both hold a live tracker.
            for (var held : List.of(player.getMainHandItem(), player.getOffhandItem()))
                if (held.is(ModItems.PROXIMITY_TRACKER.get())) BY_STACK.put(held, screen);
            show(screen, ProximityTrackerItem.mode(stack));
            ping(mc, player, screen, time);
        }
        SCREENS.entrySet().removeIf(e -> {
            if (seen.contains(e.getKey())) return false;
            e.getValue().release();
            return true;
        });
    }

    /** A changed mode starts with an empty glass; the last positions stay, for trails. */
    private static void show(Screen screen, TrackerMode mode) {
        if (screen.mode == mode) return;
        screen.mode = mode;
        screen.dots = List.of();
        screen.ping = null;
        screen.signal = true;
        screen.returnAt = -1;
        screen.paintedAge = Double.NaN;
    }

    /** The server's part of the local holder's ping. The last friends stand until the next, so a dot never flashes solid. */
    public static void receive(TrackerPingPayload payload) {
        var mc = Minecraft.getInstance();
        var screen = mc.player == null || mc.level == null ? null : SCREENS.get(mc.player.getId());
        if (screen == null) return;
        if (!payload.feed()) {
            screen.friends = Set.copyOf(payload.friends());
            if (screen.ping != null) screen.compose();
        } else if (screen.mode == TrackerMode.FEED) {
            screen.signal = payload.signal();
            screen.dots = payload.dots();
            screen.paintedAge = Double.NaN;
            screen.listen(mc.level.getGameTime());
        }
    }

    /** Ping once per 40-tick window, and only as the window rises, so a corrected client clock can neither skip a ping nor ring one twice. */
    private static void ping(Minecraft mc, Player player, Screen screen, long time) {
        long index = Math.floorDiv(time, TrackerScan.PING_TICKS);
        boolean local = player == mc.player;
        if (index > screen.pingIndex) {
            screen.pingIndex = index;
            screen.pingTime = time;
            if (screen.mode == TrackerMode.FEED) {
                // Only the server knows what the base sees, and it tells the holder alone: see receive.
                screen.last = Map.of();
                screen.glitch = false;
            } else {
                screen.ping = ProximityTrackerItem.ping(mc.level, player, screen.mode);
                screen.trails = TrackerTrails.dots(screen.last, player.position(), ProximityTrackerItem.facing(player),
                        screen.mode.arcDegrees(), screen.mode.range());
                screen.last = screen.ping.positions();
                screen.glitch = screen.ping.glitch();
                screen.compose();
                screen.listen(time);
            }
            if (local && screen.signal) mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(),
                    ModSounds.PROXIMITY_TRACKER_PING.get(), SoundSource.PLAYERS, 0.6f, 1f, false);
        }
        // The return sounds on the tick the wave reaches the nearest dot.
        if (screen.returnAt >= 0 && time >= screen.returnAt) {
            screen.returnAt = -1;
            if (local) mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(),
                    ModSounds.PROXIMITY_TRACKER_RETURN.get(), SoundSource.PLAYERS, 0.5f, screen.returnPitch, false);
        }
    }

    /** 0.8 at the edge of range, rising to 1.6 at point blank. */
    static float returnPitch(double share) {
        return (float) (0.8 + 0.8 * (1 - Mth.clamp(share, 0, 1)));
    }

    /** The holder's own arm, skin and sleeve, slim or wide, its fist round the grip. */
    private static void arm(Minecraft mc, AbstractClientPlayer holder, boolean left, PoseStack pose, MultiBufferSource buffers,
                            int light) {
        if (!(mc.getEntityRenderDispatcher().getRenderer(holder) instanceof PlayerRenderer renderer)) return;
        var model = renderer.getModel();
        var arm = left ? model.leftArm : model.rightArm;
        var sleeve = left ? model.leftSleeve : model.rightSleeve;
        boolean slim = holder.getSkin().model() == PlayerSkin.Model.SLIM;
        // The arm's box runs from the shoulder (y -2) to the fist (y 10), centred here across.
        float centre = (slim ? 0.5f : 1f) * (left ? 1 : -1);
        var armPose = arm.storePose();
        var sleevePose = sleeve.storePose();
        arm.loadPose(PartPose.ZERO);
        sleeve.loadPose(PartPose.ZERO);
        boolean armVisible = arm.visible, sleeveVisible = sleeve.visible;
        arm.visible = true;
        sleeve.visible = holder.isModelPartShown(left ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE);
        pose.pushPose();
        pose.translate(GRIP_X, GRIP_Y, GRIP_Z);
        pose.mulPose(Axis.XP.rotationDegrees(FOREARM_TILT));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(-centre / 16, -FIST_Y / 16, 0);
        var skin = holder.getSkin().texture();
        arm.render(pose, buffers.getBuffer(RenderType.entitySolid(skin)), light, OverlayTexture.NO_OVERLAY);
        sleeve.render(pose, buffers.getBuffer(RenderType.entityTranslucent(skin)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        arm.loadPose(armPose);
        sleeve.loadPose(sleevePose);
        arm.visible = armVisible;
        sleeve.visible = sleeveVisible;
    }

    @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                                       int light, int overlay) {
        var mc = Minecraft.getInstance();
        boolean lit = ProximityTrackerItem.on(stack) && ProximityTrackerItem.powered(stack);
        var model = mc.getModelManager().getModel(lit ? ON : ProximityTrackerItem.on(stack) ? DEAD : OFF);
        for (var type : model.getRenderTypes(stack, true))
            mc.getItemRenderer().renderModelLists(model, stack, light, overlay, pose,
                    ItemRenderer.getFoilBufferDirect(buffers, type, true, stack.hasFoil()));
        if (context.firstPerson() && mc.getCameraEntity() instanceof AbstractClientPlayer holder && !holder.isInvisible())
            arm(mc, holder, context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND, pose, buffers, light);
        if (!lit || mc.level == null) return;
        long time = mc.level.getGameTime();
        var screen = BY_STACK.get(stack);
        if (screen == null) {
            if (idle == null) idle = new Screen(time);
            show(idle, ProximityTrackerItem.mode(stack));
            idle.pingTime = time - Math.floorMod(time, TrackerScan.PING_TICKS);
            screen = idle;
        }
        double age = Mth.clamp(time - screen.pingTime + mc.getTimer().getGameTimeDeltaPartialTick(false), 0, TrackerScan.PING_TICKS - 1e-3);
        // The glitch shakes the picture a pixel a tick: one of nine offsets, 4 being still.
        int shake = screen.glitch ? (int) Math.floorMod(time * 0x9E3779B97F4A7C15L >>> 33, 9L) : 4;
        var location = screen.paint(age, shake);
        var vc = buffers.getBuffer(RenderType.text(location));
        var m = pose.last().pose();
        int full = LightTexture.FULL_BRIGHT;
        vc.addVertex(m, X0, Y, Z0).setColor(-1).setUv(0, 0).setLight(full);
        vc.addVertex(m, X0, Y, Z1).setColor(-1).setUv(0, 1).setLight(full);
        vc.addVertex(m, X1, Y, Z1).setColor(-1).setUv(1, 1).setLight(full);
        vc.addVertex(m, X1, Y, Z0).setColor(-1).setUv(1, 0).setLight(full);
    }
}
