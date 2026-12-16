package com.frozendawn.client.model;

import com.frozendawn.FrozenDawn;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * The outline the Heart's last Echo wears: a bonnet, a shawl and a skirt to the ground, with no legs
 * or separate arms. Player-model pixels, head top at y -8 and feet at y 24, front at -z, so the
 * renderer draws it in the player model's place with the same stretch, colour and aperture.
 */
public final class FounderEchoModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "founder_echo"), "main");

    /** As the player layer has its outer layer, every box has a grown twin, so she is as dense as an Echo. */
    private static final CubeDeformation TWIN = new CubeDeformation(0.25F);

    private static final float[][] HEAD = {
            {-4, -8, -4, 4, 0, 4},        // head
            {-5, -9, -3, 5, -8, 5},       // bonnet crown
            {-6, -9, -6, 6, -8, -5},      // front ring, top
            {-6, -8, -6, -4, -1, -5},     // front ring, sides
            {4, -8, -6, 6, -1, -5},
            {-5, -8, -5, -4, -1, 5},      // bonnet sides
            {4, -8, -5, 5, -1, 5},
            {-4, -8, 4, 4, -1, 5},        // bonnet back
    };
    private static final float[][] SHAWL = {
            {-5, 0, -3, 5, 3, 3},         // over the shoulders
            {-6, 3, -3, 6, 10, 3},        // over the arms
            {-2, 10, -4, 2, 12, -3},      // its crossed ends, at the front
    };
    private static final float[][] SKIRT = {
            {-4, 9, -3, 4, 14, 3},
            {-5, 14, -3.5F, 5, 19, 3.5F},
            {-6, 19, -4, 6, 24, 4},       // the hem
    };

    private FounderEchoModel() {
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", boxes(HEAD), PartPose.ZERO);
        root.addOrReplaceChild("shawl", boxes(SHAWL), PartPose.ZERO);
        root.addOrReplaceChild("skirt", boxes(SKIRT), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** From the bonnet's top to the hem, without the twins' growth. */
    public static int heightPixels() {
        float top = Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        for (float[][] part : new float[][][] {HEAD, SHAWL, SKIRT}) {
            for (float[] b : part) {
                top = Math.min(top, b[1]);
                bottom = Math.max(bottom, b[4]);
            }
        }
        return Math.round(bottom - top);
    }

    private static CubeListBuilder boxes(float[][] boxes) {
        CubeListBuilder builder = CubeListBuilder.create();
        for (float[] b : boxes) {
            builder.addBox(b[0], b[1], b[2], b[3] - b[0], b[4] - b[1], b[5] - b[2]);
        }
        for (float[] b : boxes) {
            builder.addBox(b[0], b[1], b[2], b[3] - b[0], b[4] - b[1], b[5] - b[2], TWIN);
        }
        return builder;
    }
}
