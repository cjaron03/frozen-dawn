package com.frozendawn.client;

import com.frozendawn.network.HeartEchoStatePayload;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FounderEchoChoiceTest {
    private static HeartEchoStatePayload active(int generation, int node) {
        return new HeartEchoStatePayload(generation, HeartEchoStatePayload.ACTIVE,
                0.0D, 64.0D, 0.0D, node, 0, 0);
    }

    @Test
    void eachSpawnChoosesAfresh() {
        assertTrue(HeartEchoClient.founderFor(active(1, 4)));
        assertFalse(HeartEchoClient.founderFor(active(2, 2)));
        assertFalse(HeartEchoClient.founderFor(active(3, 3)));
        assertTrue(HeartEchoClient.founderFor(active(4, 4)));
    }
}
