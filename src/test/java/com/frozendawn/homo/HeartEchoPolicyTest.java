package com.frozendawn.homo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeartEchoPolicyTest {
    @Test
    void echoOnlyGuidesTheLastThreeNodes() {
        assertFalse(HeartEchoPolicy.canSpawn(100.0F, true, 0));
        assertFalse(HeartEchoPolicy.canSpawn(100.0F, true, 1));
        assertFalse(HeartEchoPolicy.canSpawn(49.99F, true, 2));
        assertTrue(HeartEchoPolicy.canSpawn(50.0F, true, 2));
        assertFalse(HeartEchoPolicy.canSpawn(100.0F, false, 2));
        assertFalse(HeartEchoPolicy.canSpawn(100.0F, true, -1));
    }

    @Test
    void survivingArchiveProvidesMoreFrequentEchoes() {
        assertTrue(HeartEchoPolicy.respawnCooldownTicks(1.0F, 0)
                < HeartEchoPolicy.respawnCooldownTicks(0.0F, 0));
        assertTrue(HeartEchoPolicy.respawnCooldownTicks(1.0F, 4)
                < HeartEchoPolicy.respawnCooldownTicks(1.0F, 0));
    }

    @Test
    void violenceFloorAccumulatesButIsBounded() {
        assertEquals(5.0F, HeartEchoPolicy.nextViolenceFloor(0.0F));
        assertEquals(30.0F, HeartEchoPolicy.nextViolenceFloor(29.0F));
        assertEquals(30.0F, HeartEchoPolicy.nextViolenceFloor(30.0F));
    }

    @Test
    void onlyTheLastNodeIsTheFounders() {
        assertTrue(HeartEchoPolicy.isFounderNode(4));
        for (int node : new int[] {-1, 0, 1, 2, 3, 5}) {
            assertFalse(HeartEchoPolicy.isFounderNode(node), "node " + node);
        }
    }

    @Test
    void herFadeTakesForty() {
        assertEquals(40, HeartEchoPolicy.FOUNDER_FADE_IN_TICKS);
        assertEquals(0.5F, HeartEchoPolicy.fadeIn(20.0F, true), 1.0E-6F);
        assertEquals(1.0F, HeartEchoPolicy.fadeIn(40.0F, true), 1.0E-6F);
        assertEquals(1.0F, HeartEchoPolicy.fadeIn(60.0F, true), 1.0E-6F);
        assertEquals(0.5F, HeartEchoPolicy.fadeIn(10.0F, false), 1.0E-6F);
        assertEquals(1.0F, HeartEchoPolicy.fadeIn(20.0F, false), 1.0E-6F);
    }

    @Test
    void patienceIsUnchanged() {
        assertEquals(160, HeartEchoPolicy.PATIENCE_TICKS);
    }
}
