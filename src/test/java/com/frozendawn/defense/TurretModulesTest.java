package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TurretModulesTest {
    @Test
    void whatFits() {
        for (int beam = 0; beam <= 2; beam++) {
            for (int sensors = 0; sensors <= 2; sensors++) {
                for (int mount = 0; mount <= 2; mount++) {
                    assertTrue(new TurretModules(beam, sensors, mount).valid(), beam + ", " + sensors + ", " + mount);
                }
            }
        }
        assertFalse(new TurretModules(3, 0, 0).valid(), "no tier III");
        assertFalse(new TurretModules(0, -1, 0).valid(), "no tier below none");
    }

    @Test
    void eachTierDoesWhatItSays() {
        float[] damage = {1.2F, 1.5F, 1.8F};
        int[] cuts = {1, 1, 3};
        double[] range = {16, 20, 20};
        int[] hold = {0, 0, 200};
        double[] halfArc = {45, 90, 180};
        for (int tier = 0; tier <= 2; tier++) {
            assertEquals(damage[tier], new TurretModules(tier, 0, 0).damage(), 1e-6F);
            assertEquals(cuts[tier], new TurretModules(tier, 0, 0).searCuts());
            assertEquals(tier == 2, new TurretModules(tier, 0, 0).meltsPackedIce());
            assertEquals(range[tier], new TurretModules(0, tier, 0).range());
            assertEquals(hold[tier], new TurretModules(0, tier, 0).holdTicks());
            assertEquals(halfArc[tier], new TurretModules(0, 0, tier).halfArc());
        }
    }

    @Test
    void onlyBeamTwoSearsDeeper() {
        for (int beam = 0; beam <= 2; beam++) {
            TurretModules modules = new TurretModules(beam, 0, 0);
            int held = 0;
            for (int bolt = 0; bolt < 100; bolt++) {
                held = Math.max(held, Sear.duration(held, modules.searCuts(), modules.searCap()));
            }
            assertEquals(beam == 2 ? 1 : 0, Sear.amplifier(held, 0), "Beam " + beam);
        }
    }

    @Test
    void powerRisesTenPerTier() {
        assertEquals(80_000, TurretModules.NONE.fireWatts());
        assertEquals(90_000, new TurretModules(0, 1, 0).fireWatts());
        assertEquals(110_000, new TurretModules(2, 1, 0).fireWatts());
        assertEquals(140_000, new TurretModules(2, 2, 2).fireWatts());
    }

    @Test
    void aSoulNeedsSensorsTwo() {
        assertTrue(new TurretModules(0, 2, 0, true).awake());
        assertFalse(new TurretModules(0, 1, 0, true).awake());
        assertFalse(new TurretModules(2, 2, 2).awake());
    }

    @Test
    void onlyAnAwakeSoulDrawsMore() {
        assertEquals(130_000, new TurretModules(0, 2, 0, true).fireWatts());
        assertEquals(170_000, new TurretModules(2, 2, 2, true).fireWatts());
        assertEquals(90_000, new TurretModules(0, 1, 0, true).fireWatts());
    }
}
