package com.frozendawn.client;

import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerWave;
import java.util.List;

/**
 * Paints the handheld tracker's glass, as drawn in {@code docs/art/proximity-tracker/make_mockups_in_hand.py} and
 * approved on 2026-12-16: a 48 x 72 canvas (the 6 x 9 texel glass at 8 pixels a texel), the fan stretched up the tall
 * glass, the ping wave, the dots it lights, amber height chevrons and the readout top right. Pixels are ARGB.
 */
final class TrackerScreenPainter {
    static final int W = 48, H = 72, APEX_X = W / 2, APEX_Y = H - 4, RADIUS = 25;
    /** The fan is this many times as deep as it is wide, to fill the tall glass. */
    static final double TALL = 2.3;
    private static final int SCREEN = 0xFF07141C, RING = 0xFF153843, CYAN = 0xFF2DD4D2, CYAN2 = 0xFF1C7584,
            CYAN3 = 0xFF0F3F48, GLINT = 0xFFE8FFFD, AMBER = 0xFFE5A064, AMBER2 = 0xFF8A5A2E;
    /** 3 x 5 glyphs, row by row. */
    private static final String[] DIGITS = {"111101101101111", "010110010010111", "111001111100111", "111001111001111",
            "101101111001001", "111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111"};
    private static final String DASH = "000000111000000";
    private static final String[] UP = {"010", "111"}, DOWN = {"111", "010"};

    private TrackerScreenPainter() {}

    /**
     * Paints one frame. {@code age} is ticks since the ping, partial ticks included; {@code dx, dy} shift the contents
     * while the glitch shakes them. Trails go under the dots; a dot is 2 x 2, a big one 3 x 3, a friend a hollow 4 x 4.
     */
    static void paint(int[] px, List<TrackerDot> dots, double age, double arcDegrees, double range, int dx, int dy) {
        double half = arcDegrees / 2;
        java.util.Arrays.fill(px, SCREEN);
        for (double r : new double[]{RADIUS / 4.0, RADIUS / 2.0, RADIUS * 3 / 4.0, RADIUS})  // each quarter of the range
            for (double t = -half; t <= half; t++) put(px, t, r, dx, dy, RING);
        for (double t : new double[]{-half, half})
            for (int r = 0; r <= RADIUS; r++) put(px, t, r, dx, dy, CYAN3);
        double front = TrackerWave.front(age);
        if (front >= 0) {
            int[] wake = {CYAN, CYAN2, CYAN3};
            for (int w = 2; w >= 0; w--) {
                double r = RADIUS * front - w;
                if (r > 0)
                    for (double t = -half; t <= half; t++) put(px, t, r, dx, dy, wake[w]);
            }
        }
        put(px, 0, 0, dx, dy, age < 2 ? GLINT : CYAN);
        for (var dot : dots)
            if (dot.trail()) {
                var tone = TrackerWave.dot(age, dot.distance(), range);
                int colour = tone == TrackerWave.Tone.DIM || tone == TrackerWave.Tone.FAINT ? CYAN3 : CYAN2;
                if (tone != TrackerWave.Tone.DARK) square(px, dot, range, 2, dx, dy, colour);
            }
        for (var dot : dots) {
            var tone = TrackerWave.dot(age, dot.distance(), range);
            if (dot.trail() || tone == TrackerWave.Tone.DARK) continue;
            int colour = switch (tone) {
                case GLINT -> GLINT;
                case BRIGHT -> CYAN;
                case DIM -> CYAN2;
                default -> CYAN3;
            };
            int size = dot.friend() ? 4 : dot.big() ? 3 : 2;
            square(px, dot, range, size, dx, dy, colour);
            if (dot.friend()) square(px, dot, range, 2, dx, dy, SCREEN);
            if (dot.height() != TrackerScan.Height.LEVEL) {
                double r = dot.distance() * RADIUS / range;
                int x = x(dot.bearingDegrees(), r) + dx - size / 2 + size, y = y(dot.bearingDegrees(), r) + dy - size / 2;
                int amber = tone == TrackerWave.Tone.GLINT || tone == TrackerWave.Tone.BRIGHT ? AMBER : AMBER2;
                var rows = dot.height() == TrackerScan.Height.ABOVE ? UP : DOWN;
                for (int row = 0; row < 2; row++)
                    for (int col = 0; col < 3; col++)
                        if (rows[row].charAt(col) == '1') set(px, x + 1 + col, y - 1 + row, amber);
            }
        }
        var nearest = TrackerWave.nearestReached(dots, age, range);
        String text = nearest.isEmpty() ? "--" : String.format("%02d", Math.min(99, (int) nearest.getAsDouble()));
        int colour = nearest.isEmpty() ? CYAN2 : CYAN;
        for (int c = 0; c < text.length(); c++) {
            char ch = text.charAt(c);
            glyph(px, W - 18 + dx + c * 8, 3 + dy, ch == '-' ? DASH : DIGITS[ch - '0'], colour);
        }
    }

    /** A filled square centred on a dot's place. */
    private static void square(int[] px, TrackerDot dot, double range, int size, int dx, int dy, int colour) {
        double r = dot.distance() * RADIUS / range;
        int x0 = x(dot.bearingDegrees(), r) + dx - size / 2, y0 = y(dot.bearingDegrees(), r) + dy - size / 2;
        for (int i = 0; i < size; i++)
            for (int j = 0; j < size; j++) set(px, x0 + i, y0 + j, colour);
    }

    private static void glyph(int[] px, int x0, int y0, String bits, int colour) {
        for (int i = 0; i < 15; i++)
            if (bits.charAt(i) == '1')
                for (int a = 0; a < 2; a++)
                    for (int b = 0; b < 2; b++) set(px, x0 + i % 3 * 2 + a, y0 + i / 3 * 2 + b, colour);
    }

    private static int x(double bearing, double r) {
        return (int) Math.round(APEX_X + r * Math.sin(Math.toRadians(bearing)));
    }

    private static int y(double bearing, double r) {
        return (int) Math.round(APEX_Y - TALL * r * Math.cos(Math.toRadians(bearing)));
    }

    private static void put(int[] px, double bearing, double r, int dx, int dy, int colour) {
        set(px, x(bearing, r) + dx, y(bearing, r) + dy, colour);
    }

    private static void set(int[] px, int x, int y, int colour) {
        if (x >= 0 && x < W && y >= 0 && y < H) px[y * W + x] = colour;
    }
}
