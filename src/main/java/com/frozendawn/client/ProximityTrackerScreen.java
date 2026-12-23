package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerMode;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerTrails;
import com.frozendawn.defense.TrackerWave;
import com.frozendawn.init.ModItems;
import com.frozendawn.init.ModSounds;
import com.frozendawn.item.PowerCellItem;
import com.frozendawn.item.ProximityTrackerItem;
import com.frozendawn.network.TrackerPingPayload;
import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.InteractionHand;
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
 * The handheld tracker: its body, the live screen on its glass (owner, 2026-12-16) and, in first person, the holder's
 * own hand round the handle. Switched on, the screen slides up out of its sleeve and boots; switched off, it snaps shut
 * (owner, 2026-12-22). Each player holding a live tracker gets the same scan the server runs, on the same ping; the
 * local holder also hears the ping and, when the wave reaches the nearest dot, the return beep. A tracker with no holder
 * (an item frame, the ground) shows the fan and the wave with no dots.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID, value = Dist.CLIENT)
public final class ProximityTrackerScreen extends BlockEntityWithoutLevelRenderer {
    /** The body's parts, drawn fully open: its item model is builtin/entity, so this renderer places them. */
    private static final ModelResourceLocation SLEEVE_OFF = part("sleeve_off"), SLEEVE_ON = part("sleeve_on"),
            SLEEVE_DEAD = part("sleeve_dead"), CASE = part("case"), AERIAL_OFF = part("aerial_off"), AERIAL_ON = part("aerial_on");
    public static final List<ModelResourceLocation> PARTS = List.of(SLEEVE_OFF, SLEEVE_ON, SLEEVE_DEAD, CASE, AERIAL_OFF, AERIAL_ON);
    /** How far the case and the aerial slide down into the sleeve, in blocks. */
    private static final float CASE_TRAVEL = 8.4f / 16, AERIAL_TRAVEL = 7.9f / 16;
    /** Where the right fist closes on the handle, how the forearm runs from there, and the fist's place along the arm. */
    private static final float GRIP_X = 8.3f / 16, GRIP_Y = 5.2f / 16, GRIP_Z = 21.5f / 16, FOREARM_TURN = 20, FOREARM_TILT = -60,
            ARM_SCALE = 1.5f, FIST_Y = 8.5f;
    /** Other holders' screens are scanned within this distance of the local player. */
    private static final double REMOTE_RANGE = 64;
    /** The glass on the open case, 48 x 72 pixels over 6 x 9 texels. */
    private static final float X0 = 5 / 16f, X1 = 11 / 16f, Z0 = -1.2f / 16, Z1 = 7.8f / 16, Y = 6.74f / 16;
    /** The drawn frames: the ORSA boot, a frame a tick, then NO POWER with its empty cell shown and blinked out. */
    private static final ResourceLocation FRAMES = ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "textures/gui/proximity_tracker_boot.png");
    private static final int BOOT_FRAMES = 20, ALL_FRAMES = 22, BLINK_TICKS = 10;

    /** Every held tracker in range, by its holder and hand: see {@link #key}. */
    private static final Map<Integer, TrackerSlide> SLIDES = new HashMap<>();
    private static final Map<Integer, Screen> SCREENS = new HashMap<>();
    private static final Map<ItemStack, Integer> BY_STACK = new IdentityHashMap<>();
    private static Screen idle;
    private static int nextTexture;

    /** The client extension registered for the item; the renderer itself is made once the game can supply it. */
    public static IClientItemExtensions extensions() {
        return new IClientItemExtensions() {
            private final Supplier<ProximityTrackerScreen> renderer = Suppliers.memoize(ProximityTrackerScreen::new);
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return renderer.get(); }
        };
    }

    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "item/proximity_tracker_" + name));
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
        /** The holder's charge in bars; only the local player's cells are known here. */
        int cells = -1;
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

        /** The scan at this age, shaken by one of nine offsets, 4 being still. */
        ResourceLocation scan(double age, int shake) {
            return paint(age, shake, () -> TrackerScreenPainter.paint(pixels, dots, age, mode.arcDegrees(), mode.range(), signal,
                    cells, shake % 3 - 1, shake / 3 - 1));
        }

        /** The end of the boot: the empty fan at this share of its size. */
        ResourceLocation grow(double grown) {
            return paint(-grown, 4, () -> TrackerScreenPainter.grow(pixels, mode.arcDegrees(), grown));
        }

        private ResourceLocation paint(double age, int shake, Runnable painter) {
            var mc = Minecraft.getInstance();
            if (texture == null) {
                texture = new DynamicTexture(TrackerScreenPainter.W, TrackerScreenPainter.H, false);
                location = ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "proximity_tracker_screen/" + nextTexture++);
                mc.getTextureManager().register(location, texture);
            }
            if (age != paintedAge || shake != paintedShake) {
                paintedAge = age;
                paintedShake = shake;
                painter.run();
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
            SLIDES.clear();
            return;
        }
        long time = mc.level.getGameTime();
        Set<Integer> live = new HashSet<>(), held = new HashSet<>();
        for (var player : mc.level.players()) {
            if (player != mc.player && player.distanceToSqr(mc.player) > REMOTE_RANGE * REMOTE_RANGE) continue;
            for (var hand : InteractionHand.values()) {
                var stack = player.getItemInHand(hand);
                if (!stack.is(ModItems.PROXIMITY_TRACKER.get())) continue;
                int key = key(player, hand);
                boolean on = ProximityTrackerItem.on(stack), powered = ProximityTrackerItem.powered(stack);
                held.add(key);
                BY_STACK.put(stack, key);
                SLIDES.computeIfAbsent(key, k -> new TrackerSlide(time, on, powered)).update(time, on, powered);
            }
            var stack = ProximityTrackerItem.live(player);
            if (stack.isEmpty()) continue;
            live.add(player.getId());
            // Both hands show the one scan, should both hold a live tracker.
            var screen = SCREENS.computeIfAbsent(player.getId(), id -> new Screen(time));
            if (player == mc.player) charge(screen, player);
            show(screen, ProximityTrackerItem.mode(stack));
            ping(mc, player, screen, time, SLIDES.get(BY_STACK.get(stack)).face(time) == TrackerSlide.Face.LIVE);
        }
        SLIDES.keySet().retainAll(held);
        SCREENS.entrySet().removeIf(e -> {
            if (live.contains(e.getKey())) return false;
            e.getValue().release();
            return true;
        });
    }

    private static int key(Player player, InteractionHand hand) { return player.getId() * 2 + hand.ordinal(); }

    /** The key of the hand holding this stack, or null. A stack replaced since the last tick is found in its hand. */
    private static Integer key(Minecraft mc, ItemStack stack) {
        var key = BY_STACK.get(stack);
        if (key != null || mc.level == null) return key;
        for (var player : mc.level.players())
            for (var hand : InteractionHand.values())
                if (player.getItemInHand(hand) == stack) return key(player, hand);
        return null;
    }

    /** Reads the cells {@link PowerCellItem#pay} draws on. */
    private static void charge(Screen screen, Player player) {
        long joules = PowerCellItem.energy(player.getOffhandItem());
        for (var stack : player.getInventory().items) joules += PowerCellItem.energy(stack);
        int cells = TrackerScreenPainter.bars(joules, PowerCellItem.CAPACITY_JOULES);
        if (cells != screen.cells) screen.paintedAge = Double.NaN;
        screen.cells = cells;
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

    /**
     * Ping once per 40-tick window, and only as the window rises, so a corrected client clock can neither skip a ping nor
     * ring one twice. It is silent until the tracker is {@code up}, its boot over.
     */
    private static void ping(Minecraft mc, Player player, Screen screen, long time, boolean up) {
        long index = Math.floorDiv(time, TrackerScan.PING_TICKS);
        boolean heard = up && player == mc.player;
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
            if (heard && screen.signal) mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(),
                    ModSounds.PROXIMITY_TRACKER_PING.get(), SoundSource.PLAYERS, 0.6f, 1f, false);
        }
        // The return sounds on the tick the wave reaches the nearest dot.
        if (screen.returnAt >= 0 && time >= screen.returnAt) {
            screen.returnAt = -1;
            if (heard) mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(),
                    ModSounds.PROXIMITY_TRACKER_RETURN.get(), SoundSource.PLAYERS, 0.5f, screen.returnPitch, false);
        }
    }

    /** 0.8 at the edge of range, rising to 1.6 at point blank. */
    static float returnPitch(double share) {
        return (float) (0.8 + 0.8 * (1 - Mth.clamp(share, 0, 1)));
    }

    /** The holder's own arm, skin and sleeve, slim or wide, its fist round the handle and its thumb over the front. */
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
        // The body is not mirrored for the left hand, so the grip is.
        pose.translate(left ? 1 - GRIP_X : GRIP_X, GRIP_Y, GRIP_Z);
        pose.mulPose(Axis.YP.rotationDegrees(left ? -FOREARM_TURN : FOREARM_TURN));
        pose.mulPose(Axis.XP.rotationDegrees(FOREARM_TILT));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(ARM_SCALE, ARM_SCALE, ARM_SCALE);
        pose.translate(-centre / 16, -FIST_Y / 16, 0);
        var skin = holder.getSkin().texture();
        arm.render(pose, buffers.getBuffer(RenderType.entitySolid(skin)), light, OverlayTexture.NO_OVERLAY);
        sleeve.render(pose, buffers.getBuffer(RenderType.entityTranslucent(skin)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        // The end of the arm's front face on the skin, and of the layer over it.
        thumb(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), left, 0, left ? 36 : 44, left ? 60 : 28, light);
        if (sleeve.visible)
            thumb(pose.last(), buffers.getBuffer(RenderType.entityTranslucent(skin)), left, 0.3f, left ? 52 : 44, left ? 60 : 44, light);
        arm.loadPose(armPose);
        sleeve.loadPose(sleevePose);
        arm.visible = armVisible;
        sleeve.visible = sleeveVisible;
    }

    /** A thumb lying up the front of the sleeve, every side of it the 2 x 4 texels of skin at {@code u, v}. */
    private static void thumb(PoseStack.Pose pose, VertexConsumer vc, boolean left, float grow, int u, int v, int light) {
        float x0 = (left ? 8.5f : 5.6f) - grow, x1 = (left ? 10.4f : 7.5f) + grow, y0 = 6.4f - grow, y1 = 8.4f + grow, z0 = 16 - grow, z1 = 21 + grow;
        float[][] top = {{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}}, west = {{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}},
                east = {{x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}}, tip = {{x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}},
                heel = {{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
        side(pose, vc, top, 0, 1, 0, u, v, light);
        side(pose, vc, west, -1, 0, 0, u, v, light);
        side(pose, vc, east, 1, 0, 0, u, v, light);
        side(pose, vc, tip, 0, 0, -1, u, v, light);
        side(pose, vc, heel, 0, 0, 1, u, v, light);
    }

    private static void side(PoseStack.Pose pose, VertexConsumer vc, float[][] corners, int nx, int ny, int nz, int u, int v, int light) {
        for (int i = 0; i < 4; i++)
            vc.addVertex(pose, corners[i][0] / 16, corners[i][1] / 16, corners[i][2] / 16).setColor(-1)
                    .setUv((i < 2 ? u : u + 2) / 64f, (i == 0 || i == 3 ? v + 4 : v) / 64f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private static void draw(Minecraft mc, ModelResourceLocation part, float slid, ItemStack stack, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay) {
        var model = mc.getModelManager().getModel(part);
        pose.pushPose();
        pose.translate(0, 0, slid);
        for (var type : model.getRenderTypes(stack, true))
            mc.getItemRenderer().renderModelLists(model, stack, light, overlay, pose,
                    ItemRenderer.getFoilBufferDirect(buffers, type, true, stack.hasFoil()));
        pose.popPose();
    }

    @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                                       int light, int overlay) {
        var mc = Minecraft.getInstance();
        boolean on = ProximityTrackerItem.on(stack), powered = ProximityTrackerItem.powered(stack);
        long time = mc.level == null ? 0 : mc.level.getGameTime();
        double now = time + mc.getTimer().getGameTimeDeltaPartialTick(false);
        var key = key(mc, stack);
        // An icon, or a tracker nobody holds, is simply open or shut.
        var slide = key == null || context == ItemDisplayContext.GUI ? null : SLIDES.get(key);
        var face = slide != null ? slide.face(now)
                : !on ? TrackerSlide.Face.DARK : powered ? TrackerSlide.Face.LIVE : TrackerSlide.Face.NO_POWER;
        float shut = (float) (1 - (slide != null ? slide.open(now) : on ? 1 : 0)), caseSlid = shut * CASE_TRAVEL;
        boolean lit = face == TrackerSlide.Face.BOOT || face == TrackerSlide.Face.LIVE;
        draw(mc, lit ? SLEEVE_ON : face == TrackerSlide.Face.NO_POWER ? SLEEVE_DEAD : SLEEVE_OFF, 0, stack, pose, buffers, light, overlay);
        draw(mc, CASE, caseSlid, stack, pose, buffers, light, overlay);
        draw(mc, lit ? AERIAL_ON : AERIAL_OFF, Math.min(caseSlid, AERIAL_TRAVEL), stack, pose, buffers, light, overlay);
        if (context.firstPerson() && mc.getCameraEntity() instanceof AbstractClientPlayer holder && !holder.isInvisible())
            arm(mc, holder, context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND, pose, buffers, light);
        if (mc.level == null) return;
        switch (face) {
            case DARK -> { }
            case NO_POWER -> frame(pose, buffers, caseSlid, Math.floorMod(time / BLINK_TICKS, 2) == 0 ? BOOT_FRAMES : BOOT_FRAMES + 1);
            case BOOT -> {
                int tick = (int) slide.bootTick(now);
                if (tick < BOOT_FRAMES) frame(pose, buffers, caseSlid, tick);
                else glass(pose, buffers, caseSlid, screen(key, stack, time).grow((tick - BOOT_FRAMES + 1) / 5.0), 0, 1);
            }
            case LIVE -> {
                var screen = screen(key, stack, time);
                double age = Mth.clamp(now - screen.pingTime, 0, TrackerScan.PING_TICKS - 1e-3);
                // The glitch shakes the picture a pixel a tick.
                int shake = screen.glitch ? (int) Math.floorMod(time * 0x9E3779B97F4A7C15L >>> 33, 9L) : 4;
                glass(pose, buffers, caseSlid, screen.scan(age, shake), 0, 1);
            }
        }
    }

    /** The holder's screen, or the empty one every tracker without a holder shows. */
    private static Screen screen(Integer key, ItemStack stack, long time) {
        var screen = key == null ? null : SCREENS.get(key / 2);
        if (screen != null) return screen;
        if (idle == null) idle = new Screen(time);
        show(idle, ProximityTrackerItem.mode(stack));
        idle.pingTime = time - Math.floorMod(time, TrackerScan.PING_TICKS);
        return idle;
    }

    private static void frame(PoseStack pose, MultiBufferSource buffers, float slid, int frame) {
        glass(pose, buffers, slid, FRAMES, frame / (float) ALL_FRAMES, (frame + 1) / (float) ALL_FRAMES);
    }

    private static void glass(PoseStack pose, MultiBufferSource buffers, float slid, ResourceLocation picture, float u0, float u1) {
        var vc = buffers.getBuffer(RenderType.text(picture));
        var m = pose.last().pose();
        int full = LightTexture.FULL_BRIGHT;
        vc.addVertex(m, X0, Y, Z0 + slid).setColor(-1).setUv(u0, 0).setLight(full);
        vc.addVertex(m, X0, Y, Z1 + slid).setColor(-1).setUv(u0, 1).setLight(full);
        vc.addVertex(m, X1, Y, Z1 + slid).setColor(-1).setUv(u1, 1).setLight(full);
        vc.addVertex(m, X1, Y, Z0 + slid).setColor(-1).setUv(u1, 0).setLight(full);
    }
}
