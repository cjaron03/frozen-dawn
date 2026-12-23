package com.frozendawn.client;

import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerWave;
import java.util.List;

/**
 * Paints the handheld tracker's glass, as drawn in {@code docs/art/proximity-tracker/make_mockups_in_hand.py} and
 * approved on 2026-12-16: a 48 x 72 canvas (the 6 x 9 texel glass at 8 pixels a texel), the fan stretched up the tall
 * glass, the ping wave, the dots it lights, amber height chevrons and the readout top right. The focus fan and the
 * base's round dial follow {@code make_mockups_modes.py}, approved on 2026-12-22. Pixels are ARGB.
 */
final class TrackerScreenPainter {
    static final int W = 48, H = 72;
    private static final int SCREEN = 0xFF07141C, RING = 0xFF153843, CYAN = 0xFF2DD4D2, CYAN2 = 0xFF1C7584,
            CYAN3 = 0xFF0F3F48, GLINT = 0xFFE8FFFD, AMBER = 0xFFE5A064, AMBER2 = 0xFF8A5A2E;
    /** 3 x 5 glyphs, row by row. */
    private static final String[] DIGITS = {"111101101101111", "010110010010111", "111001111100111", "111001111001111",
            "101101111001001", "111100111001111", "111100111101111", "111001010010010", "111101111101111", "111101111001111"};
    private static final String DASH = "000000111000000";
    private static final String[] NORTH = {"1001", "1101", "1011", "1001", "1001"},
            NO = {"1001 111", "1101 101", "1011 101", "1001 101", "1001 111"},
            SIGNAL = {"111 1 111 1001 010 100", "100 1 100 1101 101 100", "111 1 101 1011 111 100",
                    "001 1 101 1001 101 100", "111 1 111 1001 101 111"};
    private static final String[] UP = {"010", "111"}, DOWN = {"111", "010"};

    /**
     * What a reading is drawn on: a fan from the foot of the glass, stretched {@code tall} to fill it and, when focused,
     * {@code wide} so it is not a sliver; or, for the base's feed, a round dial below the readout.
     */
    private record Dial(int x, int y, double radius, double tall, double wide, double half, int rings) {
        private static final Dial SCAN = new Dial(W / 2, H - 4, 25, 2.3, 1, 60, 4), FEED = new Dial(W / 2, 44, 22, 1, 1, 180, 3);

        static Dial of(double arcDegrees) {
            if (arcDegrees >= 360) return FEED;
            return new Dial(SCAN.x, SCAN.y, SCAN.radius, SCAN.tall, arcDegrees < 2 * SCAN.half ? 2 : 1, arcDegrees / 2, SCAN.rings);
        }

        boolean round() { return this == FEED; }

        int x(double bearing, double r) { return (int) Math.round(x + wide * r * Math.sin(Math.toRadians(bearing))); }

        int y(double bearing, double r) { return (int) Math.round(y - tall * r * Math.cos(Math.toRadians(bearing))); }

        /** An arc across the dial, in steps short enough to leave no gaps. */
        void arc(int[] px, double r, int dx, int dy, int colour) {
            for (double t = -half; t <= half; t += .5) set(px, x(t, r) + dx, y(t, r) + dy, colour);
        }
    }

    private TrackerScreenPainter() {}

    /**
     * Paints one frame. {@code age} is ticks since the ping, partial ticks included; {@code dx, dy} shift the contents
     * while the glitch shakes them. Trails go under the dots; a dot is 2 x 2, a big one 3 x 3, a friend a hollow 4 x 4.
     * With no {@code signal} from the base there is only the empty dial and the words.
     */
    static void paint(int[] px, List<TrackerDot> dots, double age, double arcDegrees, double range, boolean signal, int dx, int dy) {
        var dial = Dial.of(arcDegrees);
        java.util.Arrays.fill(px, SCREEN);
        for (int i = 1; i <= dial.rings; i++) dial.arc(px, dial.radius * i / dial.rings, dx, dy, RING);
        if (dial.round()) {
            for (int t = 0; t < 360; t += 90)
                for (double r = dial.radius - 1; r <= dial.radius; r++) set(px, dial.x(t, r) + dx, dial.y(t, r) + dy, CYAN2);
            word(px, dial.x - 2 + dx, dial.y - (int) dial.radius - 7 + dy, NORTH, 1, CYAN);
        } else
            for (double t : new double[]{-dial.half, dial.half})
                for (double r = 0; r <= dial.radius; r += 1 / 3.0) set(px, dial.x(t, r) + dx, dial.y(t, r) + dy, CYAN3);
        if (!signal) {
            word(px, 16 + dx, 32 + dy, NO, 2, AMBER);
            word(px, 2 + dx, 46 + dy, SIGNAL, 2, AMBER);
            return;
        }
        double front = TrackerWave.front(age);
        if (front >= 0) {
            int[] wake = {CYAN, CYAN2, CYAN3};
            for (int w = 2; w >= 0; w--) {
                double r = dial.radius * front - w;
                if (r > 0) dial.arc(px, r, dx, dy, wake[w]);
            }
        }
        int mark = dial.round() ? 2 : 1;  // the Wall Tracker itself, or the holder
        for (int i = 0; i < mark; i++)
            for (int j = 0; j < mark; j++) set(px, dial.x - i + dx, dial.y - j + dy, age < 2 ? GLINT : CYAN);
        for (var dot : dots)
            if (dot.trail()) {
                var tone = TrackerWave.dot(age, dot.distance(), range);
                int colour = tone == TrackerWave.Tone.DIM || tone == TrackerWave.Tone.FAINT ? CYAN3 : CYAN2;
                if (tone != TrackerWave.Tone.DARK) square(px, dial, dot, range, 2, dx, dy, colour);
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
            square(px, dial, dot, range, size, dx, dy, colour);
            if (dot.friend()) square(px, dial, dot, range, 2, dx, dy, SCREEN);
            if (dot.height() != TrackerScan.Height.LEVEL) {
                double r = dot.distance() * dial.radius / range;
                int x = dial.x(dot.bearingDegrees(), r) + dx - size / 2 + size, y = dial.y(dot.bearingDegrees(), r) + dy - size / 2;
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
    private static void square(int[] px, Dial dial, TrackerDot dot, double range, int size, int dx, int dy, int colour) {
        double r = dot.distance() * dial.radius / range;
        int x0 = dial.x(dot.bearingDegrees(), r) + dx - size / 2, y0 = dial.y(dot.bearingDegrees(), r) + dy - size / 2;
        for (int i = 0; i < size; i++)
            for (int j = 0; j < size; j++) set(px, x0 + i, y0 + j, colour);
    }

    /** Rows of a bitmap, each bit {@code scale} pixels square. */
    private static void word(int[] px, int x0, int y0, String[] rows, int scale, int colour) {
        for (int row = 0; row < rows.length * scale; row++)
            for (int col = 0; col < rows[0].length() * scale; col++)
                if (rows[row / scale].charAt(col / scale) == '1') set(px, x0 + col, y0 + row, colour);
    }

    private static void glyph(int[] px, int x0, int y0, String bits, int colour) {
        for (int i = 0; i < 15; i++)
            if (bits.charAt(i) == '1')
                for (int a = 0; a < 2; a++)
                    for (int b = 0; b < 2; b++) set(px, x0 + i % 3 * 2 + a, y0 + i / 3 * 2 + b, colour);
    }

    private static void set(int[] px, int x, int y, int colour) {
        if (x >= 0 && x < W && y >= 0 && y < H) px[y * W + x] = colour;
    }
}
