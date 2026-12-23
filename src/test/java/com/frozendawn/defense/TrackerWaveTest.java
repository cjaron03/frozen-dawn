package com.frozendawn.defense;

import com.frozendawn.defense.TrackerScan.Height;
import com.frozendawn.defense.TrackerWave.Tone;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrackerWaveTest {
    private static final double RANGE = 32;

    private static TrackerDot at(double distance) {
        return new TrackerDot(distance, 0, Height.LEVEL, 0);
    }

    @Test
    void theWaveCrossesThirtyTwoBlocksInSixteenTicks() {
        assertEquals(0, TrackerWave.reach(0, RANGE), 1e-9);
        assertEquals(4, TrackerWave.reach(8, RANGE), 1e-9);
        assertEquals(16, TrackerWave.reach(32, RANGE), 1e-9);
        assertEquals(0.5, TrackerWave.front(8), 1e-9);
        assertEquals(1, TrackerWave.front(16), 1e-9);
        assertTrue(TrackerWave.front(16.01) < 0, "the wave is gone once it passes the rim");
    }

    @Test
    void aDotLightsAsTheWaveReachesItThenFades() {
        // 7 blocks: reached 3.5 ticks after the ping.
        assertEquals(Tone.DARK, TrackerWave.dot(3.49, 7, RANGE));
        assertEquals(Tone.GLINT, TrackerWave.dot(3.5, 7, RANGE));
        assertEquals(Tone.GLINT, TrackerWave.dot(3.5 + 2.99, 7, RANGE));
        assertEquals(Tone.BRIGHT, TrackerWave.dot(3.5 + 3, 7, RANGE));
        assertEquals(Tone.DIM, TrackerWave.dot(3.5 + 16, 7, RANGE));
        assertEquals(Tone.FAINT, TrackerWave.dot(3.5 + 28, 7, RANGE));
        assertEquals(Tone.FAINT, TrackerWave.dot(39.9, 7, RANGE));
    }

    @Test
    void theReturnBeepSoundsOnTheTickTheWaveReachesTheNearestDot() {
        assertEquals(4, TrackerWave.beepTick(List.of(at(19), at(7)), RANGE).getAsInt());
        assertEquals(4, TrackerWave.beepTick(List.of(at(8)), RANGE).getAsInt());
        assertEquals(0, TrackerWave.beepTick(List.of(at(0)), RANGE).getAsInt());
        assertEquals(16, TrackerWave.beepTick(List.of(at(32)), RANGE).getAsInt());
        assertTrue(TrackerWave.beepTick(List.of(), RANGE).isEmpty());
    }

    @Test
    void theBeepAndTheNearestDotLandTogether() {
        for (double d = 0; d <= RANGE; d += 0.37) {
            int tick = TrackerWave.beepTick(List.of(at(d)), RANGE).getAsInt();
            assertNotEquals(Tone.DARK, TrackerWave.dot(tick, d, RANGE), "lit on the beep tick at " + d);
            assertEquals(Tone.DARK, TrackerWave.dot(tick - 1, d, RANGE), "dark the tick before at " + d);
        }
    }

    @Test
    void theReadoutFillsInAsTheWavePasses() {
        var blips = List.of(at(7.6), at(19));
        assertTrue(TrackerWave.nearestReached(blips, 3, RANGE).isEmpty());
        assertEquals(7.6, TrackerWave.nearestReached(blips, 4, RANGE).getAsDouble(), 1e-9);
        assertEquals(7.6, TrackerWave.nearestReached(blips, 39, RANGE).getAsDouble(), 1e-9);
        assertTrue(TrackerWave.nearestReached(List.of(), 39, RANGE).isEmpty());
    }

    @Test
    void aTrailNeitherBeepsNorReads() {
        var dots = List.of(new TrackerDot(3, 0, Height.LEVEL, TrackerDot.TRAIL), at(8));
        assertEquals(4, TrackerWave.beepTick(dots, RANGE).getAsInt());
        assertEquals(8, TrackerWave.nearestReached(dots, 39, RANGE).getAsDouble(), 1e-9);
        assertTrue(TrackerWave.beepTick(dots.subList(0, 1), RANGE).isEmpty());
    }
}
