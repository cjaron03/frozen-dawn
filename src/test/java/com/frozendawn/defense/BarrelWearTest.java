package com.frozendawn.defense;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BarrelWearTest {
    @Test
    void twentySecondsWreckIt() {
        int wear = 0;
        assertEquals(0, BarrelWear.stage(wear));
        assertEquals(100, BarrelWear.percent(wear));
        for (int i = 1; i < 400; i++) {
            wear = BarrelWear.burn(wear);
            assertEquals(i < 200 ? 1 : 2, BarrelWear.stage(wear), "after " + i);
            assertTrue(BarrelWear.percent(wear) > 0, "A working gun never reads 0%");
        }
        wear = BarrelWear.burn(wear);
        assertEquals(3, BarrelWear.stage(wear));
        assertEquals(0, BarrelWear.percent(wear));
        assertEquals(BarrelWear.WRECKED, BarrelWear.burn(wear));
    }

    @Test
    void fourScrapsRepairIt() {
        int wear = 399;
        for (int left : new int[] {299, 199, 99, 0, 0}) assertEquals(left, wear = BarrelWear.repair(wear));
        assertEquals(BarrelWear.WRECKED, BarrelWear.repair(BarrelWear.WRECKED));
    }
}
