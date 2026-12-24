package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SweepAimTest {
    private static final Vec3 MUZZLE = new Vec3(100.5, 65.2, -40.5);

    /** A point at this bearing from north-up yaw 0 (south) and this pitch above level, distance blocks away. */
    private static Vec3 at(double yaw, double up, double distance) {
        double y = Math.toRadians(yaw), p = Math.toRadians(up);
        return MUZZLE.add(-Math.sin(y) * Math.cos(p) * distance, Math.sin(p) * distance, Math.cos(y) * Math.cos(p) * distance);
    }

    private static boolean in(float facing, Vec3 point) {
        return SweepAim.inArc(MUZZLE, facing, point, SweepAim.RANGE, SweepAim.HALF_ARC);
    }

    @Test
    void theArcEndsAtFortyFiveDegrees() {
        for (float facing : new float[] {0, 90, 180, -180, -90}) for (int side : new int[] {-1, 1}) {
            assertTrue(in(facing, at(facing + 44 * side, 0, 10)), facing + " sideways " + 44 * side);
            assertFalse(in(facing, at(facing + 46 * side, 0, 10)), facing + " sideways " + 46 * side);
            assertTrue(in(facing, at(facing, 44 * side, 10)), facing + " up " + 44 * side);
            assertFalse(in(facing, at(facing, 46 * side, 10)), facing + " up " + 46 * side);
        }
    }

    @Test
    void aFullCircleHasNoEdge() {
        for (int bearing = -180; bearing <= 180; bearing += 15) {
            assertTrue(SweepAim.inArc(MUZZLE, 30, at(bearing, 0, 10), SweepAim.RANGE, 180), "bearing " + bearing);
            assertFalse(SweepAim.inArc(MUZZLE, 30, at(bearing, 46, 10), SweepAim.RANGE, 180), "46 up at " + bearing);
        }
    }

    @Test
    void rangeEndsAtSixteen() {
        assertTrue(in(0, at(0, 0, 15.9)));
        assertFalse(in(0, at(0, 0, 16.1)));
    }

    @Test
    void theLeadMeetsARunner() {
        var start = at(0, 0, 15);
        var step = new Vec3(0.25, 0, 0);
        var aim = SweepAim.lead(MUZZLE, start, step);
        var flight = aim.subtract(MUZZLE).normalize().scale(SweepAim.BOLT_SPEED / 20);
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i <= 20 * 12; i++)
            nearest = Math.min(nearest, MUZZLE.add(flight.scale(i)).distanceTo(start.add(step.scale(i / 20.0))));
        assertTrue(nearest < 0.3, "The bolt missed by " + nearest);
        assertEquals(start, SweepAim.lead(MUZZLE, start, Vec3.ZERO));
    }

    @Test
    void aBodyThatOutrunsTheBoltGetsNoLead() {
        var start = at(0, 0, 10);
        assertEquals(start, SweepAim.lead(MUZZLE, start, new Vec3(0, 0, 3)));
    }
}
