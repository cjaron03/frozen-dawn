package com.frozendawn.descent;

import com.frozendawn.client.model.FounderEchoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FounderEchoModelTest {
    @Test
    void herHeightMatchesAnEcho() {
        assertEquals(32, FounderEchoModel.heightPixels(), 1, "a player model's height, before the 1.08 stretch");
        ModelPart root = FounderEchoModel.createLayer().bakeRoot();
        float[] span = {Float.MAX_VALUE, -Float.MAX_VALUE};
        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            span[0] = Math.min(span[0], cube.minY);
            span[1] = Math.max(span[1], cube.maxY);
        });
        assertTrue(span[0] >= -9.5F && span[1] <= 24.5F, "her drawn boxes stay within a pixel of an Echo: "
                + span[0] + " to " + span[1]);
        assertEquals(24.0F, span[1], 0.5F, "she stands on the ground");
    }

    @Test
    void sheHasNoLegs() {
        ModelPart root = FounderEchoModel.createLayer().bakeRoot();
        assertFalse(root.hasChild("left_leg"));
        assertFalse(root.hasChild("right_leg"));
        assertFalse(root.hasChild("left_arm"));
        assertFalse(root.hasChild("right_arm"));
        assertTrue(root.hasChild("head"), "her head pitches with the gaze, as an Echo's does");
    }
}
