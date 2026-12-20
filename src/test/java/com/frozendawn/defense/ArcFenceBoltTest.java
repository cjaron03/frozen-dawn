package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The zap's bolt (owner's style A, 2026-12-17): where it leaves the wire, and its jagged path to the body. */
class ArcFenceBoltTest {
    /** An east-west wire in the block at the origin: its strands in the middle two texels. */
    private static final List<AABB> EAST_WEST = List.of(new AABB(0, 0, 7 / 16.0, 1, 1, 9 / 16.0));

    @Test void itLeavesTheStrandNearestTheBody() {
        var origin = ArcFenceBolt.origin(EAST_WEST, new Vec3(0.3, 0.45, 2.0));
        assertEquals(0.3, origin.x, 1e-9, "level with the body along the wire");
        assertEquals(7.5 / 16, origin.y, 1e-9, "from the middle strand, nearest the body's centre");
        assertEquals(9 / 16.0, origin.z, 1e-9, "on the wire's face toward the body");
    }

    @Test void aBodyAboveTheWireDrawsFromTheTopStrand() {
        var origin = ArcFenceBolt.origin(EAST_WEST, new Vec3(1.7, 1.6, 0.5));
        assertEquals(1.0, origin.x, 1e-9, "the wire's end nearest the body");
        assertEquals(12.5 / 16, origin.y, 1e-9, "the top strand");
    }

    @Test void itPicksTheNearerOfTheWiresBoxes() {
        var corner = List.of(new AABB(0, 0, 7 / 16.0, 9 / 16.0, 1, 9 / 16.0), new AABB(7 / 16.0, 0, 7 / 16.0, 9 / 16.0, 1, 1));
        var origin = ArcFenceBolt.origin(corner, new Vec3(0.5, 0.1, 1.4));
        assertEquals(1.0, origin.z, 1e-9, "from the south arm, the one the body stands by");
        assertEquals(2.5 / 16, origin.y, 1e-9, "the bottom strand");
    }

    @Test void theBoltRunsFromTheWireToTheBody() {
        var from = new Vec3(0, 0.5, 0);
        var to = new Vec3(0.4, 1.1, 1.3);
        var points = ArcFenceBolt.points(from, to, 7);
        assertEquals(ArcFenceBolt.KINKS + 1, points.size());
        assertEquals(from, points.getFirst());
        assertEquals(to, points.getLast());
    }

    @Test void itIsJaggedButStaysNearTheLine() {
        var from = new Vec3(0, 0, 0);
        var to = new Vec3(0, 0, 2);
        var points = ArcFenceBolt.points(from, to, 11);
        boolean bent = false;
        for (var p : points) {
            double off = Math.hypot(p.x, p.y);
            assertTrue(off <= ArcFenceBolt.JAG + 1e-9, "within the jag of the straight line: " + p);
            bent |= off > 1e-3;
        }
        assertTrue(bent, "and not straight");
    }

    @Test void eachTickRedrawsIt() {
        var from = new Vec3(0, 0, 0);
        var to = new Vec3(0, 0, 2);
        assertEquals(ArcFenceBolt.points(from, to, 3), ArcFenceBolt.points(from, to, 3), "the same seed draws the same bolt");
        assertNotEquals(ArcFenceBolt.points(from, to, 3), ArcFenceBolt.points(from, to, 4), "the next tick's seed another");
    }
}
