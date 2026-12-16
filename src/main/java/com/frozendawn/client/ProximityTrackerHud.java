package com.frozendawn.client;

import com.frozendawn.FrozenDawn;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.init.ModItems;
import com.frozendawn.init.ModSounds;
import com.frozendawn.item.ProximityTrackerItem;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The handheld tracker's screen, low left (owner ruling, 2026-12-15), and its beep. The client runs the same scan as
 * the server on the same ping, from the entities it already knows. Both sounds are local: only the holder hears them.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID, value = Dist.CLIENT)
public final class ProximityTrackerHud {
    static final int W = 80, H = 54, APEX_X = 40, APEX_Y = 50, RADIUS = 40, MARGIN = 6, ABOVE_HOTBAR = 30;
    /** Ticks from the ping to its return beep: the return lands as the ping's ring fades. */
    static final int RETURN_DELAY = 5;
    private static final int BEZEL = 0xE60B0F12, FRAME = 0xFF2F373F, GLASS = 0xEB07141C, RING = 0xFF153843,
            EDGE = 0xFF0F3F48, CYAN = 0x2DD4D2, CYAN2 = 0x1C7584, GLINT = 0xE8FFFD, AMBER = 0xE5A064,
            READOUT = 0xFF0B0F12;

    private static List<TrackerScan.Blip> blips = List.of();
    private static long pingIndex = Long.MIN_VALUE, pingTime, returnAt = -1;
    private static float returnPitch;
    private static boolean shown, glitch;
    /** The glitch shakes the screen: a fresh offset every frame. */
    private static final RandomSource JITTER = RandomSource.create();

    private ProximityTrackerHud() {}

    /** The tracker the local player holds, switched on and paid for, or empty. Main hand first. */
    static ItemStack live(Player player) {
        for (var stack : List.of(player.getMainHandItem(), player.getOffhandItem()))
            if (stack.is(ModItems.PROXIMITY_TRACKER.get()) && ProximityTrackerItem.on(stack) && ProximityTrackerItem.powered(stack))
                return stack;
        return ItemStack.EMPTY;
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.level == null) { shown = false; return; }
        long time = mc.level.getGameTime();
        shown = !live(player).isEmpty();
        if (!shown) { blips = List.of(); glitch = false; returnAt = -1; return; }
        // Ping once per 40-tick window, so a corrected client clock can neither skip a ping nor ring one twice.
        long index = Math.floorDiv(time, TrackerScan.PING_TICKS);
        if (index != pingIndex) {
            pingIndex = index;
            pingTime = time;
            var ping = ProximityTrackerItem.ping(mc.level, player);
            blips = ping.shown();
            glitch = ping.glitch();
            mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), ModSounds.PROXIMITY_TRACKER_PING.get(),
                    SoundSource.PLAYERS, 0.6f, 1f, false);
            if (!blips.isEmpty()) {
                returnAt = time + RETURN_DELAY;
                returnPitch = returnPitch(blips.get(0).distance());
            } else {
                returnAt = -1;
            }
        }
        if (returnAt >= 0 && time >= returnAt) {
            returnAt = -1;
            mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), ModSounds.PROXIMITY_TRACKER_RETURN.get(),
                    SoundSource.PLAYERS, 0.5f, returnPitch, false);
        }
    }

    /** 0.8 at the edge of range, rising to 1.6 at point blank. */
    static float returnPitch(double distance) {
        return (float) (0.8 + 0.8 * (1 - Mth.clamp(distance / ProximityTrackerItem.RANGE, 0, 1)));
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        var mc = Minecraft.getInstance();
        if (!shown || mc.player == null || mc.level == null || mc.options.hideGui) return;
        int x0 = MARGIN + shake(), y0 = g.guiHeight() - H - ABOVE_HOTBAR + shake();
        g.fill(x0, y0, x0 + W, y0 + H, BEZEL);
        g.renderOutline(x0 + 1, y0 + 1, W - 2, H - 2, FRAME);
        g.fill(x0 + 2, y0 + 2, x0 + W - 2, y0 + H - 2, GLASS);
        int ax = x0 + APEX_X, ay = y0 + APEX_Y;
        for (int r = 10; r <= RADIUS; r += 10)  // rings at 8, 16, 24 and 32 blocks
            for (int t = -60; t <= 60; t += 2) dot(g, ax, ay, r, t, 1, RING);
        for (int t : new int[]{-60, 60})
            for (int r = 0; r <= RADIUS; r++) dot(g, ax, ay, r, t, 1, EDGE);
        g.fill(ax, ay, ax + 1, ay + 1, 0xFF000000 | CYAN);

        float age = Mth.clamp(mc.level.getGameTime() - pingTime + delta.getGameTimeDeltaPartialTick(false), 0, 40);
        int rgb = age < 4 ? GLINT : age < 20 ? CYAN : CYAN2;
        int alpha = (int) (255 * (0.35f + 0.65f * (1 - age / 40)));
        int colour = alpha << 24 | rgb;
        var font = mc.font;
        for (var blip : blips) {
            double a = Math.toRadians(blip.bearingDegrees()), r = blip.distance() * RADIUS / ProximityTrackerItem.RANGE;
            int bx = ax + (int) Math.round(r * Math.sin(a)) + shake(), by = ay - (int) Math.round(r * Math.cos(a)) + shake();
            g.fill(bx, by, bx + 2, by + 2, colour);
            if (blip.height() != TrackerScan.Height.LEVEL) {
                var label = Component.translatable(blip.height() == TrackerScan.Height.ABOVE
                        ? "item.frozendawn.proximity_tracker.above" : "item.frozendawn.proximity_tracker.below");
                g.pose().pushPose();
                g.pose().translate(bx + 3, by - 1, 0);
                g.pose().scale(0.5f, 0.5f, 1);
                g.drawString(font, label, 0, 0, alpha << 24 | AMBER, false);
                g.pose().popPose();
            }
        }
        String readout = blips.isEmpty() ? "--" : String.format("%02d", Math.min(99, (int) blips.get(0).distance()));
        g.fill(x0 + 4, y0 + 4, x0 + 6 + font.width(readout), y0 + 13, READOUT);
        g.drawString(font, readout, x0 + 5, y0 + 5, 0xFF000000 | CYAN, false);
    }

    /** -1, 0 or 1 pixel while this ping is glitched, else 0. */
    private static int shake() {
        return glitch ? JITTER.nextInt(3) - 1 : 0;
    }

    private static void dot(GuiGraphics g, int ax, int ay, int r, int degrees, int size, int colour) {
        double a = Math.toRadians(degrees);
        int x = ax + (int) Math.round(r * Math.sin(a)), y = ay - (int) Math.round(r * Math.cos(a));
        g.fill(x, y, x + size, y + size, colour);
    }
}
