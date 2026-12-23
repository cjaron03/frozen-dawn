package com.frozendawn.client;

import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerWave;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Paints the handheld tracker's glass, as drawn in {@code docs/art/proximity-tracker/make_mockups_look.py} and approved
 * on 2026-12-22: a 48 x 72 canvas (the 6 x 9 texel glass at 8 pixels a texel), the filled fan stretched up the tall
 * glass, the ping wave, the glowing dots it lights, amber height chevrons, the distance top left, the charge top right
 * and the mode at the foot. The focus fan and the base's round dial follow {@code make_mockups_modes.py}. The boot and
 * NO POWER are drawn frames instead, in {@code textures/gui/proximity_tracker_boot.png}. Pixels are ARGB.
 */
final class TrackerScreenPainter {
    static final int W = 48, H = 72;
    private static final int SCREEN = 0xFF07141C, FILL = 0xFF091E26, WAKE = 0xFF0C2932, RING = 0xFF1C5864,
            CYAN = 0xFF2DD4D2, CYAN2 = 0xFF1C7584, CYAN3 = 0xFF0F3F48, GLINT = 0xFFE8FFFD, AMBER = 0xFFE5A064, AMBER2 = 0xFF8A5A2E;
    /** Five rows a letter. */
    private static final Map<Character, String[]> FONT = Map.ofEntries(
            letter('0', "111 101 101 101 111"), letter('1', "010 110 010 010 111"), letter('2', "111 001 111 100 111"),
            letter('3', "111 001 111 001 111"), letter('4', "101 101 111 001 001"), letter('5', "111 100 111 001 111"),
            letter('6', "111 100 111 101 111"), letter('7', "111 001 010 010 010"), letter('8', "111 101 111 101 111"),
            letter('9', "111 101 111 001 111"), letter('-', "000 000 111 000 000"), letter('A', "010 101 111 101 101"),
            letter('C', "111 100 100 100 111"), letter('D', "110 101 101 101 110"), letter('E', "111 100 110 100 111"),
            letter('F', "111 100 110 100 100"), letter('G', "111 100 101 101 111"), letter('I', "1 1 1 1 1"),
            letter('L', "100 100 100 100 111"), letter('M', "10001 11011 10101 10001 10001"),
            letter('N', "1001 1101 1011 1001 1001"), letter('O', "111 101 101 101 111"), letter('S', "111 100 111 001 111"),
            letter('U', "101 101 101 101 111"));
    private static final String[] UP = {"010", "111"}, DOWN = {"111", "010"};

    private static Map.Entry<Character, String[]> letter(char c, String rows) { return Map.entry(c, rows.split(" ")); }

    /**
     * What a reading is drawn on: a fan from the foot of the glass, stretched {@code tall} to fill it and, when focused,
     * {@code wide} so it is not a sliver; or, for the base's feed, a round dial below the readout.
     */
    private record Dial(int x, int y, double radius, double tall, double wide, double half, int rings, String mode) {
        private static final Dial SCAN = new Dial(W / 2, H - 4, 25, 2.3, 1, 60, 4, "SCAN"),
                FEED = new Dial(W / 2, 44, 22, 1, 1, 180, 3, "FEED");

        static Dial of(double arcDegrees) {
            if (arcDegrees >= 360) return FEED;
            return arcDegrees >= 2 * SCAN.half ? SCAN
                    : new Dial(SCAN.x, SCAN.y, SCAN.radius, SCAN.tall, 2, arcDegrees / 2, SCAN.rings, "FOCUS");
        }

        boolean round() { return this == FEED; }

        int x(double bearing, double r) { return (int) Math.round(x + wide * r * Math.sin(Math.toRadians(bearing))); }

        int y(double bearing, double r) { return (int) Math.round(y - tall * r * Math.cos(Math.toRadians(bearing))); }

        /** The dial out to {@code grown} of its radius, the wave's front at {@code front} on it (negative for none). */
        void draw(int[] px, double grown, double front) {
            double line = round() ? .5 : .33;
            for (int py = 0; py < H; py++)
                for (int qx = 0; qx < W; qx++) {
                    double dx = (qx - x) / wide, dy = (y - py) / tall;
                    double r = Math.hypot(dx, dy), t = Math.abs(Math.toDegrees(Math.atan2(dx, dy)));
                    if (r > radius * grown + (round() ? line : 0) || t > half) continue;
                    int colour = front >= 0 && r > front - 7 && r <= front ? WAKE : FILL;
                    if (!round() && t > half - 60 / (wide * Math.max(r, 1.5))) colour = CYAN2;
                    for (int i = 1; i <= rings; i++)
                        if (Math.abs(r - radius * i / rings) < line) colour = i == rings ? CYAN2 : RING;
                    if (front > 0 && r > front - 1.1 && r <= front) colour = CYAN;
                    set(px, qx, py, colour);
                }
        }
    }

    private TrackerScreenPainter() {}

    /** The charge in bars of one full cell, rounded up: spare cells keep it full, and one bar stays until all are empty. */
    static int bars(long joules, long cell) { return (int) Math.min(3, Math.ceilDiv(3 * joules, cell)); }

    /** The end of the boot: the bare fan or dial, grown to a share of its size. */
    static void grow(int[] px, double arcDegrees, double grown) {
        var dial = Dial.of(arcDegrees);
        Arrays.fill(px, SCREEN);
        dial.draw(px, grown, -1);
        block(px, dial.x, dial.y, 3, CYAN);
    }

    /**
     * Paints one frame. {@code age} is ticks since the ping, partial ticks included; {@code cells} is the charge in
     * bars, 0 to 3, or negative where it is not known; {@code dx, dy} shift the picture while the glitch shakes it.
     * Trails go under the dots; a big mover's dot is larger and a friend's is hollow. With no {@code signal} from the
     * base there is only the empty dial and the words.
     */
    static void paint(int[] px, List<TrackerDot> dots, double age, double arcDegrees, double range, boolean signal, int cells,
                      int dx, int dy) {
        var dial = Dial.of(arcDegrees);
        Arrays.fill(px, SCREEN);
        dial.draw(px, 1, signal ? dial.radius * TrackerWave.front(age) : -1);
        if (dial.round()) word(px, dial.x - 2, dial.y - (int) dial.radius - 7, "N", 1, CYAN);
        word(px, 1, H - 7, dial.mode, 1, CYAN2);
        if (signal) {
            block(px, dial.x, dial.y, 3, age < 2 ? GLINT : CYAN);
            dots(px, dial, dots, age, range);
            readout(px, dots, age, range);
            if (cells >= 0) battery(px, W - 14, 3, cells);
        } else {
            word(px, 17, 32, "NO", 2, AMBER);
            word(px, 2, 46, "SIGNAL", 2, AMBER);
        }
        if (dx != 0 || dy != 0) shift(px, dx, dy);
    }

    private static void dots(int[] px, Dial dial, List<TrackerDot> dots, double age, double range) {
        for (var dot : dots) {
            var tone = TrackerWave.dot(age, dot.distance(), range);
            if (!dot.trail() || tone == TrackerWave.Tone.DARK) continue;
            double r = dot.distance() * dial.radius / range;
            boolean faded = tone == TrackerWave.Tone.DIM || tone == TrackerWave.Tone.FAINT;
            block(px, dial.x(dot.bearingDegrees(), r), dial.y(dot.bearingDegrees(), r), 2, faded ? CYAN3 : CYAN2);
        }
        for (var dot : dots) {
            var tone = TrackerWave.dot(age, dot.distance(), range);
            if (dot.trail() || tone == TrackerWave.Tone.DARK) continue;
            double r = dot.distance() * dial.radius / range;
            int x = dial.x(dot.bearingDegrees(), r), y = dial.y(dot.bearingDegrees(), r);
            int core = switch (tone) {
                case GLINT -> GLINT;
                case BRIGHT -> CYAN;
                case DIM -> CYAN2;
                default -> CYAN3;
            };
            int halo = tone == TrackerWave.Tone.GLINT || tone == TrackerWave.Tone.BRIGHT ? CYAN2 : CYAN3;
            int size = dot.big() ? 5 : 3, out = size / 2 + 1;
            // A friend is a ring in the dot's own colour with nothing in it.
            for (int i = -out; i <= out; i++)
                for (int j = -out; j <= out; j++)
                    if (Math.abs(i) < out || Math.abs(j) < out) set(px, x + i, y + j, dot.friend() ? core : halo);
            block(px, x, y, size, dot.friend() ? SCREEN : core);
            if (dot.height() == TrackerScan.Height.LEVEL) continue;
            var rows = dot.height() == TrackerScan.Height.ABOVE ? UP : DOWN;
            bitmap(px, x + out + 2, y - 1, rows, 1, tone == TrackerWave.Tone.GLINT || tone == TrackerWave.Tone.BRIGHT ? AMBER : AMBER2);
        }
    }

    private static void readout(int[] px, List<TrackerDot> dots, double age, double range) {
        var nearest = TrackerWave.nearestReached(dots, age, range);
        if (nearest.isEmpty()) {
            word(px, 2, 2, "--", 2, CYAN2);
            return;
        }
        word(px, 2, 2, String.format(Locale.ROOT, "%02d", Math.min(99, (int) nearest.getAsDouble())), 2, CYAN);
        word(px, 17, 7, "M", 1, CYAN2);
    }

    /** A cell on its side, 12 x 6, with up to three bars in it. */
    private static void battery(int[] px, int x, int y, int cells) {
        for (int i = 0; i < 12; i++)
            for (int j = 0; j < 6; j++) {
                boolean inner = j == 2 || j == 3;
                boolean outline = i == 0 || i == 10 || j == 0 || j == 5, bar = inner && i >= 2 && i < 3 * cells + 1 && i % 3 != 1;
                if (i == 11 ? inner : outline || bar) set(px, x + i, y + j, CYAN);
            }
    }

    /** A filled square centred on a pixel; an even one sits up and to the left. */
    private static void block(int[] px, int x, int y, int size, int colour) {
        for (int i = 0; i < size; i++)
            for (int j = 0; j < size; j++) set(px, x - size / 2 + i, y - size / 2 + j, colour);
    }

    private static void word(int[] px, int x, int y, String text, int scale, int colour) {
        for (char c : text.toCharArray()) {
            var rows = FONT.get(c);
            bitmap(px, x, y, rows, scale, colour);
            x += (rows[0].length() + 1) * scale;
        }
    }

    /** Rows of a bitmap, each bit {@code scale} pixels square. */
    private static void bitmap(int[] px, int x0, int y0, String[] rows, int scale, int colour) {
        for (int row = 0; row < rows.length * scale; row++)
            for (int col = 0; col < rows[0].length() * scale; col++)
                if (rows[row / scale].charAt(col / scale) == '1') set(px, x0 + col, y0 + row, colour);
    }

    private static void shift(int[] px, int dx, int dy) {
        var still = px.clone();
        Arrays.fill(px, SCREEN);
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) set(px, x + dx, y + dy, still[y * W + x]);
    }

    private static void set(int[] px, int x, int y, int colour) {
        if (x >= 0 && x < W && y >= 0 && y < H) px[y * W + x] = colour;
    }
}
