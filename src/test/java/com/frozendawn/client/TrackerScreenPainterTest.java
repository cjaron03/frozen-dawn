package com.frozendawn.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerWave;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class TrackerScreenPainterTest {
    private static final int GLINT = 0xFFE8FFFD, AMBER = 0xFFE5A064, CYAN = 0xFF2DD4D2;

    private static int[] paint(double arc, double range, boolean signal, double age, TrackerDot... dots) {
        var px = new int[TrackerScreenPainter.W * TrackerScreenPainter.H];
        TrackerScreenPainter.paint(px, List.of(dots), age, arc, range, signal, 3, 0, 0);
        return px;
    }

    private static long count(int[] px, int colour, int x0, int y0, int x1, int y1) {
        long n = 0;
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) if (at(px, x, y) == colour) n++;
        return n;
    }

    private static int at(int[] px, int x, int y) {
        return px[y * TrackerScreenPainter.W + x];
    }

    private static TrackerDot dot(double bearing, double distance) {
        return new TrackerDot(distance, bearing, TrackerScan.Height.LEVEL, 0);
    }

    @Test void theFeedIsARoundDialWithNorthUp() {
        // 12 of 24 blocks is half the dial's radius of 22, from its centre at (24, 44).
        assertEquals(GLINT, at(paint(360, 24, true, reach(12, 24), dot(0, 12)), 24, 33));
        assertEquals(GLINT, at(paint(360, 24, true, reach(12, 24), dot(90, 12)), 35, 44));
        assertEquals(GLINT, at(paint(360, 24, true, reach(12, 24), dot(180, 12)), 24, 55));
        assertEquals(GLINT, at(paint(360, 24, true, reach(12, 24), dot(270, 12)), 13, 44));
    }

    @Test void theFocusFanIsDrawnTwiceAsWideAsItIs() {
        // 20 degrees at the full 64 blocks: 25 sin 20 = 8.55 texels across, doubled; 2.3 x 25 cos 20 = 54.0 up.
        assertEquals(GLINT, at(paint(40, 64, true, reach(64, 64), dot(20, 64)), 41, 14));
    }

    @Test void noSignalReplacesThePictureWithWords() {
        var px = paint(360, 24, false, reach(12, 24), dot(180, 12));
        assertTrue(Arrays.stream(px).filter(p -> p == AMBER).count() > 100, "NO SIGNAL is written in amber");
        assertFalse(Arrays.stream(px).anyMatch(p -> p == GLINT), "No dot shows");
        assertEquals(0, Arrays.stream(px, 0, 14 * TrackerScreenPainter.W).filter(p -> p == CYAN).count(), "No readout shows");
        assertFalse(Arrays.stream(paint(360, 24, true, 0)).anyMatch(p -> p == AMBER));
    }

    @Test void theDistanceReadsTheSameInEveryLocale() {
        var expected = paint(120, 32, true, reach(16, 32), dot(0, 16));
        var was = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"));   // its own digits, which the glass has no letters for
            assertArrayEquals(expected, paint(120, 32, true, reach(16, 32), dot(0, 16)));
        } finally {
            Locale.setDefault(was);
        }
    }

    @Test void theNearestDistanceReadsTopLeft() {
        var none = paint(120, 32, true, reach(16, 32));
        var seen = paint(120, 32, true, reach(16, 32), dot(0, 16));
        assertEquals(0, count(none, CYAN, 0, 0, 16, 12), "Dashes are dim");
        assertTrue(count(seen, CYAN, 0, 0, 16, 12) > 30, "Two large digits");
    }

    @Test void theChargeShowsTopRightAndOnlyToTheOneCarryingIt() {
        var px = new int[4][TrackerScreenPainter.W * TrackerScreenPainter.H];
        for (int cells = -1; cells < 3; cells++)
            TrackerScreenPainter.paint(px[cells + 1], List.of(), 0, 120, 32, true, cells, 0, 0);
        int x0 = 32, x1 = TrackerScreenPainter.W;
        assertEquals(0, count(px[0], CYAN, x0, 0, x1, 12), "An unknown charge is not drawn");
        for (int i = 1; i < 4; i++)
            assertTrue(count(px[i], CYAN, x0, 0, x1, 12) > count(px[i - 1], CYAN, x0, 0, x1, 12), "Another bar for " + (i - 1));
    }

    @Test void theLastBarStaysUntilTheLastCellIsEmpty() {
        assertEquals(0, TrackerScreenPainter.bars(0, 300));
        assertEquals(1, TrackerScreenPainter.bars(1, 300));
        assertEquals(1, TrackerScreenPainter.bars(100, 300));
        assertEquals(2, TrackerScreenPainter.bars(101, 300));
        assertEquals(3, TrackerScreenPainter.bars(900, 300), "Spare cells keep it full");
    }

    @Test void theBootEndsWithTheFanGrowingFromTheFoot() {
        var part = new int[TrackerScreenPainter.W * TrackerScreenPainter.H];
        TrackerScreenPainter.grow(part, 120, .4);
        // 40% of the 57.5 pixel fan ends 23 pixels above its foot at 68.
        int blank = at(part, 0, 0);
        assertEquals(44L * TrackerScreenPainter.W, count(part, blank, 0, 0, TrackerScreenPainter.W, 44));
        assertTrue(Arrays.stream(part).filter(p -> p != blank).count() > 200);
    }

    /** Just after the wave gets to a distance, while its dot still glints. */
    private static double reach(double distance, double range) {
        return TrackerWave.reach(distance, range) + .5;
    }
}
