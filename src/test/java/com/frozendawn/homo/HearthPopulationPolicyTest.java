package com.frozendawn.homo;

import com.frozendawn.data.ReturnedHearthSavedData;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HearthPopulationPolicyTest {

    @Test
    void everyRoleHasAStableUniqueIntactAnchor() {
        long seed = 424242L;
        Set<BlockPos> anchors = new HashSet<>();
        for (HearthPopulationRole role : HearthPopulationRole.values()) {
            BlockPos first = HearthPopulationPolicy.anchorOffset(role, seed);
            BlockPos second = HearthPopulationPolicy.anchorOffset(role, seed);
            assertEquals(first, second);
            assertTrue(anchors.add(first));
            assertTrue(Math.abs(first.getX())
                    <= HearthReconciliationPolicy.INTACT_FOOTPRINT_RADIUS);
            assertTrue(Math.abs(first.getZ())
                    <= HearthReconciliationPolicy.INTACT_FOOTPRINT_RADIUS);
        }
        assertEquals(EnumSet.allOf(HearthPopulationRole.class).size(), anchors.size());
    }

    @Test
    void replacementDelayUsesAnInclusiveBoundary() {
        assertFalse(HearthPopulationPolicy.isReplacementReady(2200L, 2199L));
        assertTrue(HearthPopulationPolicy.isReplacementReady(2200L, 2200L));
        assertTrue(HearthPopulationPolicy.isReplacementReady(-1L, 0L));
    }

    @Test
    void onlyPermanentOrsathaeIsHostile() {
        assertFalse(HearthPopulationPolicy.isHostileRelationship(
                ReturnedHearthSavedData.HiveRelationship.NEUTRAL));
        assertFalse(HearthPopulationPolicy.isHostileRelationship(
                ReturnedHearthSavedData.HiveRelationship.SUSPICIOUS));
        assertTrue(HearthPopulationPolicy.isHostileRelationship(
                ReturnedHearthSavedData.HiveRelationship.ORSATHAE));
    }
}
