package com.frozendawn.client;

import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.init.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The Arc Fence's sound near live wire: one looping hum at the nearest live wire the client has seen within 8 blocks,
 * and now and then a crackling arc with a few sparks. Live wire is found by the block's display ticks, so this costs
 * nothing where there is no fence.
 */
@OnlyIn(Dist.CLIENT)
public final class ArcFenceHum extends AbstractTickableSoundInstance {
    public static final double RANGE = 8;
    private static final float VOLUME = 0.5F, FADE = 0.05F;
    /** One arc in this many display ticks of a live wire: a short fence crackles every few seconds. */
    private static final int ARC_ODDS = 20;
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
            if (playing == null || playing.isStopped() || playing.fading) {
                playing = new ArcFenceHum(pos);
                mc.getSoundManager().play(playing);
            } else if (distance < mc.player.position().distanceTo(playing.wire.getCenter())) {
                playing.moveTo(pos);
            }
        }
        if (random.nextInt(ARC_ODDS) == 0) {
            float pitch = 0.8F + random.nextFloat() * 0.4F;
            level.playLocalSound(pos, ModSounds.ARC_FENCE_ARC.get(), SoundSource.BLOCKS, 0.6F, pitch, false);
            double sx = pos.getX() + 0.5, sy = pos.getY() + (2 + 5 * random.nextInt(3) + 0.5) / 16.0, sz = pos.getZ() + 0.5;
            for (int i = 0; i < 4; i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, sx, sy, sz,
                        (random.nextDouble() - 0.5) * 0.2, random.nextDouble() * 0.1, (random.nextDouble() - 0.5) * 0.2);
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
