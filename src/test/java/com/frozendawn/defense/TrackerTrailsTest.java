package com.frozendawn.defense;

import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrackerTrailsTest {
    private static final Vec3 HERE = new Vec3(100, 64, -40);

    private static Vec3 yaw(float degrees) {
        return Vec3.directionFromRotation(0, degrees);
    }

    @Test
    void aTrailFollowsTheTurn() {
        // Last seen 10 blocks dead ahead at yaw 0; the holder has turned 30 degrees right since.
        var trails = TrackerTrails.dots(Map.of(7L, HERE.add(yaw(0).scale(10))), HERE, yaw(30), 120, 32);
        assertEquals(1, trails.size());
        assertEquals(-30, trails.get(0).bearingDegrees(), 1e-2);
        assertEquals(10, trails.get(0).distance(), 1e-3);
        assertTrue(trails.get(0).trail());
    }

    @Test
    void aTrailFollowsTheWalk() {
        // The holder has walked 4 blocks toward it.
        var trails = TrackerTrails.dots(Map.of(7L, HERE.add(yaw(0).scale(10))), HERE.add(yaw(0).scale(4)), yaw(0), 120, 32);
        assertEquals(6, trails.get(0).distance(), 1e-3);
    }

    @Test
    void aTrailOutsideTheArcIsDropped() {
        var last = Map.of(7L, HERE.add(yaw(0).scale(10)));
        assertEquals(List.of(), TrackerTrails.dots(last, HERE, yaw(61), 120, 32));
        assertEquals(List.of(), TrackerTrails.dots(last, HERE, yaw(21), 40, 64));
        assertEquals(List.of(), TrackerTrails.dots(last, HERE, yaw(0), 120, 9), "nor out of range");
        assertEquals(1, TrackerTrails.dots(last, HERE, yaw(61), 360, 32).size());
    }

    @Test
    void sizeTwoIsBig() {
        assertTrue(TrackerDot.big(1.4, 1.6), "a horse");
        assertFalse(TrackerDot.big(0.6, 1.95), "a man or an Architect");
    }
}
