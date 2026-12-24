package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.*;

import com.frozendawn.defense.TurretTargeting.Candidate;
import java.util.HashMap;
import java.util.List;
import org.junit.jupiter.api.Test;

class TurretTargetingTest {
    private static final Candidate NEAR = new Candidate(1, 4, 40, 20, false), OLD = new Candidate(2, 9, 10, 20, false),
            BIG = new Candidate(3, 12, 30, 100, false), HELD = new Candidate(4, 14, 20, 40, true);
    private static final List<Candidate> ALL = List.of(HELD, BIG, OLD, NEAR);

    @Test
    void eachModePicksItsOwn() {
        assertEquals(NEAR, TurretTargeting.CLOSEST.pick(ALL).orElseThrow());
        assertEquals(OLD, TurretTargeting.FIRST_SEEN.pick(ALL).orElseThrow());
        assertEquals(BIG, TurretTargeting.BIGGEST.pick(ALL).orElseThrow());
        assertEquals(HELD, TurretTargeting.STUNNED_FIRST.pick(ALL).orElseThrow());
        var far = new Candidate(5, 8, 10, 20, false);
        var near = new Candidate(6, 7, 10, 20, false);
        for (var mode : TurretTargeting.values()) {
            assertEquals(near, mode.pick(List.of(far, near)).orElseThrow(), mode + " breaks a tie by distance");
            assertTrue(mode.pick(List.of()).isEmpty());
        }
    }

    @Test
    void everyOtherShotGoesToThePick() {
        var shots = new HashMap<Integer, Integer>();
        for (int shot = 0; shot < 12; shot++)
            shots.merge(TurretTargeting.CLOSEST.shot(ALL, shot).orElseThrow().id(), 1, Integer::sum);
        assertEquals(java.util.Map.of(1, 6, 2, 2, 3, 2, 4, 2), shots);
        assertEquals(NEAR, TurretTargeting.CLOSEST.shot(ALL, 0).orElseThrow(), "The first shot is the pick's");
        for (int shot = 0; shot < 12; shot++)
            assertEquals(BIG, TurretTargeting.CLOSEST.shot(List.of(BIG), shot).orElseThrow());
        assertTrue(TurretTargeting.CLOSEST.shot(List.of(), 3).isEmpty());
    }
}
