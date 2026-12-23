package com.frozendawn.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerScan;
import com.frozendawn.defense.TrackerWave;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrackerScreenPainterTest {
    private static final int GLINT = 0xFFE8FFFD, AMBER = 0xFFE5A064, CYAN = 0xFF2DD4D2;

    private static int[] paint(double arc, double range, boolean signal, double age, TrackerDot... dots) {
        var px = new int[TrackerScreenPainter.W * TrackerScreenPainter.H];
        TrackerScreenPainter.paint(px, List.of(dots), age, arc, range, signal, 0, 0);
        return px;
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

    /** Just after the wave gets to a distance, while its dot still glints. */
    private static double reach(double distance, double range) {
        return TrackerWave.reach(distance, range) + .5;
    }
}
