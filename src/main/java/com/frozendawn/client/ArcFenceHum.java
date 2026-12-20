package com.frozendawn.client;

import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.init.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The Arc Fence's hum near live wire: one looping sound at the nearest live wire the client has seen within 8 blocks.
 * Live wire is found by the block's display ticks, so this costs nothing where there is no fence.
 */
@OnlyIn(Dist.CLIENT)
public final class ArcFenceHum extends AbstractTickableSoundInstance {
    public static final double RANGE = 8;
    private static final float VOLUME = 0.5F, FADE = 0.05F;
    private static ArcFenceHum playing;
    private BlockPos wire;
    private boolean fading;

    private ArcFenceHum(BlockPos wire) {
        super(ModSounds.ARC_FENCE_HUM.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.looping = true;
        this.delay = 0;
        this.relative = false;
        this.attenuation = Attenuation.LINEAR;
        this.volume = 0.01F;
        moveTo(wire);
    }

    private void moveTo(BlockPos pos) {
        wire = pos.immutable();
        x = pos.getX() + 0.5;
        y = pos.getY() + 0.5;
        z = pos.getZ() + 0.5;
    }

    /** A display tick of a live wire. */
    public static void liveWire(Level level, BlockPos pos, RandomSource random) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        double distance = mc.player.position().distanceTo(pos.getCenter());
        if (distance <= RANGE) {
            // The engine drops a sound on disconnect, or never starts one without a free channel, and neither stops
            // it: ask the engine whether it is still playing, or the hum would never start again this session.
            if (playing == null || playing.fading || !mc.getSoundManager().isActive(playing)) {
                playing = new ArcFenceHum(pos);
                mc.getSoundManager().play(playing);
            } else if (distance < mc.player.position().distanceTo(playing.wire.getCenter())) {
                playing.moveTo(pos);
            }
        }
    }

    @Override public void tick() {
        var mc = Minecraft.getInstance();
        boolean keep = mc.player != null && mc.level != null && !mc.player.isRemoved()
                && mc.player.position().distanceTo(wire.getCenter()) <= RANGE + 1
                && mc.level.getBlockState(wire).getBlock() instanceof ArcFenceWireBlock
                && mc.level.getBlockState(wire).getValue(ArcFenceWireBlock.LIVE);
        fading = !keep;
        volume = keep ? Math.min(VOLUME, volume + FADE) : volume - FADE;
        if (volume <= 0) {
            volume = 0;
            stop();
        }
    }
}
