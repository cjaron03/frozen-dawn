package com.frozendawn.defense;

import com.frozendawn.defense.TrackerScan.Height;
import com.frozendawn.defense.TrackerScan.Mover;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrackerScanTest {
    private static final Vec3 ORIGIN = new Vec3(0, 64, 0);
    private static final Vec3 SOUTH = new Vec3(0, 0, 1);

    /** A man-sized mover at (x, y, z) that stepped `moved` blocks along x since the last tick. */
    private static Mover walker(double x, double y, double z, double moved) {
        return new Mover(new Vec3(x, y, z), new Vec3(x - moved, y, z), 0.6, 1.8, false);
    }

    private static List<TrackerScan.Blip> scan(double arc, Vec3 facing, Mover... movers) {
        return TrackerScan.blips(List.of(movers), ORIGIN, facing, arc, 32);
    }

    @Test
    void aStillMoverIsNoBlip() {
        assertTrue(scan(360, null, walker(0, 64, 10, 0.04)).isEmpty());
        assertEquals(1, scan(360, null, walker(0, 64, 10, 0.045)).size());
        assertTrue(scan(360, null, walker(0, 64, 10, 0)).isEmpty());
    }

    @Test
    void aRabbitIsTooSmall() {
        var rabbit = new Mover(new Vec3(0, 64, 10), new Vec3(-0.2, 64, 10), 0.4, 0.5, false);
        var sheep = new Mover(new Vec3(0, 64, 10), new Vec3(-0.2, 64, 10), 0.6, 0.9, false);
        assertTrue(scan(360, null, rabbit).isEmpty());
        assertEquals(1, scan(360, null, sheep).size());
    }

    @Test
    void itemsAndFallingBlocksAlwaysCount() {
        var item = new Mover(new Vec3(0, 64, 10), new Vec3(0, 64.3, 10), 0.25, 0.25, true);
        assertEquals(1, scan(360, null, item).size());
    }

    @Test
    void theArcIsCentredOnFacing() {
        double r = 10;
        var at59 = walker(-r * Math.sin(Math.toRadians(59)), 64, r * Math.cos(Math.toRadians(59)), 0.2);
        var at61 = walker(-r * Math.sin(Math.toRadians(61)), 64, r * Math.cos(Math.toRadians(61)), 0.2);
        var behind = walker(0, 64, -10, 0.2);
        assertEquals(1, scan(120, SOUTH, at59).size());
        assertTrue(scan(120, SOUTH, at61).isEmpty());
        assertTrue(scan(120, SOUTH, behind).isEmpty());
        assertEquals(3, scan(120, null, at59, at61, behind).size());
        // Facing west of south: the bearing is measured to the holder's right, so the blip at 59 reads +59.
        assertEquals(59, scan(120, SOUTH, at59).get(0).bearingDegrees(), 1e-6);
    }

    @Test
    void theArcIgnoresPitch() {
        var ahead = walker(0, 64, 10, 0.2);
        assertEquals(1, TrackerScan.blips(List.of(ahead), ORIGIN, new Vec3(0, -0.9, 0.1), 120, 32).size());
    }

    @Test
    void rangeIsInclusive() {
        assertEquals(1, scan(360, null, walker(0, 64, 32.0, 0.2)).size());
        assertTrue(scan(360, null, walker(0, 64, 32.01, 0.2)).isEmpty());
        assertEquals(32.0, scan(360, null, walker(0, 64, 32.0, 0.2)).get(0).distance(), 1e-9);
    }

    @Test
    void heightIsAboveOrBelowPastTwo() {
        assertEquals(Height.LEVEL, scan(360, null, walker(0, 66, 10, 0.2)).get(0).height());
        assertEquals(Height.ABOVE, scan(360, null, walker(0, 66.1, 10, 0.2)).get(0).height());
        assertEquals(Height.BELOW, scan(360, null, walker(0, 61.9, 10, 0.2)).get(0).height());
    }

    @Test
    void blipsComeNearestFirstAndNameTheirMover() {
        var far = walker(0, 64, 20, 0.2);
        var near = walker(0, 64, 5, 0.2);
        var blips = scan(360, null, far, near);
        assertEquals(5, blips.get(0).distance(), 1e-9);
        assertEquals(1, blips.get(0).mover());
        assertEquals(0, blips.get(1).mover());
        assertFalse(blips.get(0).noise());
    }

    @Test
    void pingsEveryFortyTicks() {
        assertTrue(TrackerScan.isPing(0));
        assertTrue(TrackerScan.isPing(40));
        assertFalse(TrackerScan.isPing(39));
        assertFalse(TrackerScan.isPing(41));
    }

    @Test
    void noiseLiesInTheArcFourToTwentyFourBlocksOut() {
        var random = net.minecraft.util.RandomSource.create(7);
        for (int i = 0; i < 200; i++) {
            var noise = TrackerScan.noise(random, 2, 120);
            assertEquals(2, noise.size());
            for (var blip : noise) {
                assertTrue(blip.noise());
                assertEquals(Height.LEVEL, blip.height());
                assertTrue(Math.abs(blip.bearingDegrees()) <= 60, "bearing " + blip.bearingDegrees());
                assertTrue(blip.distance() >= 4 && blip.distance() <= 24, "distance " + blip.distance());
            }
        }
        assertTrue(TrackerScan.noise(random, 0, 360).isEmpty());
    }

    @Test
    void theGlitchDropsAboutHalfTheSameWayEachTime() {
        int dropped = 0;
        for (long key = 0; key < 2000; key++) {
            assertEquals(TrackerScan.dropped(12, key), TrackerScan.dropped(12, key));
            if (TrackerScan.dropped(12, key)) dropped++;
        }
        assertTrue(dropped > 850 && dropped < 1150, "dropped " + dropped);
        int changed = 0;
        for (long key = 0; key < 200; key++) if (TrackerScan.dropped(12, key) != TrackerScan.dropped(13, key)) changed++;
        assertTrue(changed > 50, "a new ping draws again: " + changed);
    }
}
