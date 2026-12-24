package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TurretHeatTest {
    private static TurretHeat fired(int ticks, int fireTicks, boolean cutoff) {
        var heat = TurretHeat.COOL;
        for (int i = 0; i < ticks; i++) heat = heat.fire(fireTicks, cutoff);
        return heat;
    }

    @Test
    void coldAirBuysTime() {
        assertEquals(160, TurretHeat.fireTicks(10, false, 0));
        assertEquals(160, TurretHeat.fireTicks(30, false, 0));
        assertEquals(280, TurretHeat.fireTicks(-95, false, 0));
        assertEquals(400, TurretHeat.fireTicks(-200, false, 0));
        assertEquals(400, TurretHeat.fireTicks(-270, false, 0));
    }

    @Test
    void vacuumIsTheWorstAir() {
        for (int celsius : new int[] {30, 10, -95, -270}) assertEquals(160, TurretHeat.fireTicks(celsius, true, 0));
    }

    @Test
    void radiatorsMultiply() {
        for (boolean vacuum : new boolean[] {false, true}) {
            int plain = TurretHeat.fireTicks(-95, vacuum, 0);
            assertEquals(plain * 2, TurretHeat.fireTicks(-95, vacuum, 1));
            assertEquals(plain * 3, TurretHeat.fireTicks(-95, vacuum, 2));
            assertEquals(plain * 3, TurretHeat.fireTicks(-95, vacuum, 3));
        }
    }

    @Test
    void theCutoffLocksItOut() {
        assertFalse(fired(159, 160, true).overheated());
        for (boolean vacuum : new boolean[] {false, true}) {
            var heat = fired(160, 160, true);
            assertTrue(heat.overheated());
            int ticks = 0;
            while (heat.overheated()) {
                assertTrue(ticks++ < 1000, "The lockout never ends");
                heat = heat.rest(vacuum, true);
            }
            assertEquals(vacuum ? 240 : 120, ticks);
            assertEquals(TurretHeat.COOL, heat);
        }
    }

    @Test
    void withoutTheCutoffItClimbs() {
        var atLimit = fired(160, 160, false);
        assertTrue(atLimit.pastLimit());
        assertFalse(fired(159, 160, false).pastLimit());
        var past = fired(256, 160, false);
        assertEquals(1.6, past.heat(), 1e-6);
        assertFalse(past.overheated());
        assertTrue(past.rest(false, true).overheated(), "The cutoff back on locks a resting gun out");
        assertTrue(past.fire(160, true).overheated(), "and a firing one");
    }

    @Test
    void itCoolsInEightSecondsOfAirOrSixteenOfVacuum() {
        for (boolean vacuum : new boolean[] {false, true}) {
            int whole = vacuum ? 320 : 160;
            var heat = fired(160, 160, false);
            for (int i = 0; i < whole / 2; i++) heat = heat.rest(vacuum, false);
            assertEquals(0.5, heat.heat(), 1e-6);
            for (int i = 0; i < whole / 2 + 5; i++) heat = heat.rest(vacuum, false);
            assertEquals(0, heat.heat(), 1e-9);
        }
    }
}
