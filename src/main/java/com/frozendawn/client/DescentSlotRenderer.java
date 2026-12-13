package com.frozendawn.client;

import com.frozendawn.descent.DescentSlot;
import com.frozendawn.descent.DescentSlotBlock;
import com.frozendawn.descent.DescentSlotBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;

/**
 * Draws the CH-18 line on the 2077 slot's face, in the death screen's color, at about a sign's text size, with no
 * frame, header or date. The line is lit as a screen is; an empty slot draws nothing.
 */
public final class DescentSlotRenderer implements BlockEntityRenderer<DescentSlotBlockEntity> {
    /** The death screen's own text color. */
    private static final int COLOR = 0xFFFFFF;
    /** Block units per font pixel: a sign's 1/96, a little smaller so the line fits on one block. */
    private static final float SCALE = 0.9F / 96F;
    private final Font font;

    public DescentSlotRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public void render(DescentSlotBlockEntity slot, float partial, PoseStack pose, MultiBufferSource buffers, int light,
                       int overlay) {
        if (slot.isEmpty()) return;
        var facing = slot.getBlockState().getValue(DescentSlotBlock.FACING);
        Component line = Component.translatable(DescentSlot.LINE);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(0F, 0F, -0.5F + 1F / 16F + 0.002F);  // just off the panel's face
        pose.scale(SCALE, -SCALE, SCALE);
        font.drawInBatch(line, -font.width(line) / 2F, -font.lineHeight / 2F, COLOR, false, pose.last().pose(), buffers,
                Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
