package com.frozendawn.client;

import static com.frozendawn.client.SweepTurretScreen.*;

import com.frozendawn.init.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;

/** The turret's start-up: closed doors print its checks, then part on the panel. */
final class SweepTurretBoot {
    /** Ticks: the stencil lands, the doors part, the panel is up. */
    private static final int STAMP = 52, OPEN = 60, DONE = 72;
    private static final int SECOND_SEAM = 0x24291C;
    private static final String[] CHECKS = {"breech", "coil", "fire_control", "ring", "badge"};

    private final Font font;
    private final boolean tracker, armed;
    private final SimpleSoundInstance sound = SimpleSoundInstance.forUI(ModSounds.TERMINAL_BOOT_ORSA.get(), 1);
    private int tick;

    SweepTurretBoot(Font font, boolean tracker, boolean armed) {
        this.font = font;
        this.tracker = tracker;
        this.armed = armed;
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    boolean running() { return tick < DONE; }
    void tick() { tick++; }

    void stop() {
        tick = DONE;
        Minecraft.getInstance().getSoundManager().stop(sound);
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    void render(GuiGraphics g, int left, int top, float partial) {
        float now = tick + partial;
        int half = W / 2, slide = Math.round(half * ease((now - OPEN) / (DONE - OPEN)));
        if (slide == 0) door(g, left, top, 0, 0, W, now);
        else if (slide < half) {
            door(g, left, top, -slide, 0, half - slide, now);
            door(g, left, top, slide, half + slide, W, now);
            g.enableScissor(left, top, left + W, top + H);
            for (int x : new int[] {left + half - slide - 4, left + half + slide}) {
                fill(g, x, top, 4, H, HULL);
                for (int y = 0; y < H; y += 12) fill(g, x, top + y, 4, 6, YELLOW);
            }
            g.disableScissor();
        }
        // The tube catching.
        if (tick < 3) g.fill(left, top, left + W, top + H, new int[] {0xBF, 0x4D, 0x8C}[tick] << 24 | EDGE);
    }

    /** The doors moved sideways, showing only what lies between these two columns of the panel. */
    private void door(GuiGraphics g, int left, int top, int moved, int from, int to, float now) {
        g.enableScissor(left + from, top, left + to, top + H);
        g.pose().pushPose();
        g.pose().translate(left + moved, top, 0);
        g.drawManaged(() -> plates(g, now));
        float size = 48 * ease((now - 1) / 8);
        if (size > 0) OrsaLogoRenderer.drawBoot(g, W / 2F, 44, size, now / 22, 1, false);
        words(g, now);
        g.pose().popPose();
        g.disableScissor();
    }

    /** The door plates' colour on one row, so a stencil's bridges show the seams behind them. */
    private static int plate(int row) {
        int past = row < 12 || row >= H - 8 ? 2 : (row - 12) % 18;
        return past == 0 ? SEAM : past == 1 ? SECOND_SEAM : PLATE;
    }

    private void plates(GuiGraphics g, float now) {
        fill(g, 0, 0, W, H, EDGE);
        SweepTurretScreen.plate(g, 1, 1, W - 2, H - 2, PLATE, false);
        for (int y = 12; y < H - 8; y++) if (plate(y) != PLATE) fill(g, 3, y, W - 6, 1, plate(y));
        hazard(g, 2, 2, W - 2, 10, YELLOW, 6);
        hazard(g, 2, H - 10, W - 2, H - 2, YELLOW, 6);
        fill(g, 14, 78, 272, 103, WELL);
        box(g, 14, 78, 272, 103, LIP);

        // A sight closing on the logo.
        int rgb = tick < 16 ? YELLOW : armed ? RED : GREEN, out = 46 - Math.round(18 * ease((now - 2) / 14));
        if (tick >= 2) for (int sx : new int[] {-1, 1}) for (int sy : new int[] {-1, 1}) {
            int x = W / 2 + sx * out, y = 44 + sy * out;
            if (y > 11) fill(g, sx < 0 ? x : x - 6, y, 7, 1, rgb);
            for (int i = 0; i < 7; i++) if (y - sy * i > 11) dot(g, x, y - sy * i, rgb);
        }
        if (tick >= 16) {
            fill(g, W / 2 - 60, 44, 27, 1, rgb);
            fill(g, W / 2 + 34, 44, 27, 1, rgb);
        }

        for (int i = 0; i < 7; i++) if (tick == 5 + i * 6) fill(g, 18, 82 + i * 11, 264, 10, shade(line(i).rgb, 3, 0));
        int charged = Math.round(20 * Mth.clamp((now - 4) / 46, 0, 1));
        for (int i = 0; i < 20; i++) fill(g, 22 + i * 13, 166, 10, 9, i >= charged ? UNLIT : i > 16 ? RED : YELLOW);
    }

    private record Line(String tag, int rgb, String text) {}

    private Line line(int i) {
        if (i < CHECKS.length) return new Line("pass", GREEN, "boot." + CHECKS[i]);
        if (i == CHECKS.length) return tracker ? new Line("pass", GREEN, "boot.tracker") : new Line("warn", AMBER, "boot.no_tracker");
        return armed ? new Line("armed", RED, "boot.live") : new Line("safe", GREEN, "boot.unarmed");
    }

    private void words(GuiGraphics g, float now) {
        left(g, 24, say("boot.orsa"), INK, 2);
        left(g, 42, say("boot.civilian"), YELLOW, 1);
        left(g, 52, say("boot.control"), YELLOW, 1);
        right(g, 24, say("model"), INK, 2);
        right(g, 42, say("boot.sweep"), YELLOW, 1);
        right(g, 52, say("boot.turret"), YELLOW, 1);
        for (int i = 0; i < 7; i++) {
            int since = tick - 5 - i * 6, y = 83 + i * 11;
            if (since < 0) break;
            var line = line(i);
            String tag = say("boot." + line.tag), text = say(line.text);
            plain(g, 22, y, "[", MUTED);
            plain(g, 45 - width(font, tag, 1) / 2, y, tag, line.rgb);
            plain(g, 66, y, "]", MUTED);
            plain(g, 76, y, text.substring(0, Math.min(text.length(), (since + 1) * 14)), line.tag.equals("pass") ? INK : line.rgb);
        }
        if (tick < STAMP) return;
        int big = tick == STAMP ? 4 : 3;
        String word = say("boot." + (armed ? "armed" : "safe"));
        stencil(g, font, W / 2 - width(font, word, big) / 2, 189 - (big - 3) * 4, word, armed ? RED : GREEN, big, SweepTurretBoot::plate);
    }

    private void plain(GuiGraphics g, int x, int y, String text, int rgb) { g.drawString(font, text, x, y, 0xFF000000 | rgb, false); }
    private void left(GuiGraphics g, int y, String text, int rgb, int big) {
        if (big > 1) stencil(g, font, 14, y, text, rgb, big, SweepTurretBoot::plate);
        else plain(g, 14, y, text, rgb);
    }
    private void right(GuiGraphics g, int y, String text, int rgb, int big) {
        int x = 286 - width(font, text, big);
        if (big > 1) stencil(g, font, x, y, text, rgb, big, SweepTurretBoot::plate);
        else plain(g, x, y, text, rgb);
    }
}
