package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerWave;
import com.frozendawn.init.ModItems;
import com.frozendawn.init.ModSounds;
import com.frozendawn.item.ProximityTrackerItem;
import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * The handheld tracker's live screen, drawn on the glass of the tracker itself (owner, 2026-12-16): in first person,
 * third person, the hotbar and item frames. Each player holding a live tracker gets the same scan the server runs,
 * on the same ping; the local holder also hears the ping and, when the wave reaches the nearest dot, the return beep.
 * A tracker with no holder (an item frame, the ground) shows the fan and the wave with no dots.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID, value = Dist.CLIENT)
public final class ProximityTrackerScreen extends BlockEntityWithoutLevelRenderer {
    /** The lit tracker's geometry; its item model is builtin/entity so this renderer can draw the glass over it. */
    public static final ModelResourceLocation BODY =
            ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "item/proximity_tracker_on_body"));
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

    private ProximityTrackerScreen() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** One holder's screen: the last ping's blips, and the canvas it is painted on. */
    private static final class Screen {
        List<TrackerScan.Blip> blips = List.of();
        long pingIndex = Long.MIN_VALUE, pingTime, returnAt = -1;
        float returnPitch;
        boolean glitch;
        final int[] pixels = new int[TrackerScreenPainter.W * TrackerScreenPainter.H];
        DynamicTexture texture;
        ResourceLocation location;
        double paintedAge = Double.NaN;
        int paintedShake;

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
                TrackerScreenPainter.paint(pixels, blips, age, ProximityTrackerItem.RANGE, shake % 3 - 1, shake / 3 - 1);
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

    /** The tracker a player holds, switched on and paid for, or empty. Main hand first. */
    static ItemStack live(Player player) {
        for (var stack : List.of(player.getMainHandItem(), player.getOffhandItem()))
            if (stack.is(ModItems.PROXIMITY_TRACKER.get()) && ProximityTrackerItem.on(stack) && ProximityTrackerItem.powered(stack))
                return stack;
        return ItemStack.EMPTY;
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
            var stack = live(player);
            if (stack.isEmpty() || player != mc.player && player.distanceToSqr(mc.player) > REMOTE_RANGE * REMOTE_RANGE) continue;
            var screen = SCREENS.computeIfAbsent(player.getId(), id -> new Screen());
            seen.add(player.getId());
            // Both hands show the one scan, should both hold a live tracker.
            for (var held : List.of(player.getMainHandItem(), player.getOffhandItem()))
                if (held.is(ModItems.PROXIMITY_TRACKER.get())) BY_STACK.put(held, screen);
            ping(mc, player, screen, time);
        }
        SCREENS.entrySet().removeIf(e -> {
            if (seen.contains(e.getKey())) return false;
            e.getValue().release();
            return true;
        });
    }

    /** Ping once per 40-tick window, so a corrected client clock can neither skip a ping nor ring one twice. */
    private static void ping(Minecraft mc, Player player, Screen screen, long time) {
        long index = Math.floorDiv(time, TrackerScan.PING_TICKS);
        boolean local = player == mc.player;
        if (index != screen.pingIndex) {
            screen.pingIndex = index;
            screen.pingTime = time;
            var ping = ProximityTrackerItem.ping(mc.level, player);
            screen.blips = ping.shown();
            screen.glitch = ping.glitch();
            var beep = TrackerWave.beepTick(screen.blips, ProximityTrackerItem.RANGE);
            screen.returnAt = beep.isPresent() ? time + beep.getAsInt() : -1;
            if (!screen.blips.isEmpty()) screen.returnPitch = returnPitch(screen.blips.get(0).distance());
            if (local) mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(),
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
    static float returnPitch(double distance) {
        return (float) (0.8 + 0.8 * (1 - Mth.clamp(distance / ProximityTrackerItem.RANGE, 0, 1)));
    }

    @Override public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                                       int light, int overlay) {
        var mc = Minecraft.getInstance();
        var model = mc.getModelManager().getModel(BODY);
        for (var type : model.getRenderTypes(stack, true))
            mc.getItemRenderer().renderModelLists(model, stack, light, overlay, pose,
                    ItemRenderer.getFoilBufferDirect(buffers, type, true, stack.hasFoil()));
        if (mc.level == null) return;
        long time = mc.level.getGameTime();
        var screen = BY_STACK.get(stack);
        if (screen == null) {
            if (idle == null) idle = new Screen();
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
