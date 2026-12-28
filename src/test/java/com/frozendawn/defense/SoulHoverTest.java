package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class SoulHoverTest {
    /** Settled two blocks out, with a clear shot from there. */
    private static final SoulHover AT_TWO = run(SoulHover.HOME, 10, true, 4, 0b00100);

    private static SoulHover run(SoulHover hover, int ticks, boolean able, int reach, int clearSpots) {
        for (int i = 0; i < ticks; i++) hover = hover.tick(able, reach, clearSpots);
        return hover;
    }

    @Test
    void itTakesTheNearestSpot() {
        assertEquals(OptionalInt.of(2), SoulHover.wanted(0, 0b11100));
        assertEquals(OptionalInt.of(1), SoulHover.wanted(4, 0b01010), "Nearest its box, not nearest the gun");
        assertEquals(OptionalInt.empty(), SoulHover.wanted(0, 0));
    }

    @Test
    void itKeepsASpotThatStillWorks() {
        assertEquals(OptionalInt.of(3), SoulHover.wanted(3, 0b01010));
    }

    @Test
    void itMovesFourBlocksASecond() {
        var hover = run(SoulHover.HOME, 19, true, 4, 0b10000);
        assertTrue(hover.moving());
        hover = hover.tick(true, 4, 0b10000);
        assertEquals(4.0, hover.out());
        assertFalse(hover.moving());
    }

    @Test
    void itSettlesAfterThreeSeconds() {
        var hover = run(AT_TWO, 59, true, 4, 0);
        assertEquals(2.0, hover.out());
        assertEquals(0, run(hover, 11, true, 4, 0).out());
    }

    @Test
    void aGlimpseStartsTheThreeSecondsAgain() {
        var hover = run(run(AT_TWO, 59, true, 4, 0), 1, true, 4, 0b00100);
        assertEquals(2.0, run(hover, 59, true, 4, 0).out());
    }

    @Test
    void itComesHomeAtOnceAndWaits() {
        var hover = AT_TWO.tick(false, 4, 0b00100);
        assertEquals(1.8, hover.out(), 1e-9);
        for (int i = 0; i < 60; i++) {
            double before = hover.out();
            hover = hover.tick(true, 4, 0b00100);
            assertTrue(hover.out() <= before, "Still waiting on tick " + i);
        }
        assertEquals(0, hover.out());
        assertEquals(0.2, hover.tick(true, 4, 0b00100).out(), 1e-9);
        assertEquals(0.2, SoulHover.HOME.tick(false, 4, 0b00100).tick(true, 4, 0b00100).out(), 1e-9, "No wait for a gun that was home");
    }

    @Test
    void itNeverPassesWhatIsInTheWay() {
        var hover = run(SoulHover.HOME, 20, true, 4, 0b10000);
        assertEquals(1.0, run(hover, 15, true, 1, 0b10000).out());
        assertEquals(0, run(SoulHover.HOME, 20, true, 1, 0b10000).out(), "A spot behind it is no spot");
    }
}
