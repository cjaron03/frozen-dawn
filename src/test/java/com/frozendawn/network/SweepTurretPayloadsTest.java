package com.frozendawn.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SweepTurretPayloadsTest {
    private static final BlockPos TURRET = new BlockPos(-1204, -61, 88_417);

    private static <T> T sent(StreamCodec<ByteBuf, T> codec, T payload) {
        var buffer = Unpooled.buffer();
        codec.encode(buffer, payload);
        var read = codec.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "bytes left over");
        return read;
    }

    @Test void payloadsRoundTrip() {
        int all = SweepAimPayload.FIRING | SweepAimPayload.LASER | SweepAimPayload.PAST_LIMIT;
        assertEquals(7, all, "three flags of their own");
        for (int flags : new int[]{all, 0}) {
            var aim = new SweepAimPayload(TURRET, -172.5F, 38.25F, 15.75F, 0.625F, flags);
            assertEquals(aim, sent(SweepAimPayload.STREAM_CODEC, aim));
        }
        var bolt = new SweepBoltPayload(TURRET, new Vec3(-1203.5, -60.1875, 88_417.5), new Vec3(0.6, -0.1, 0.7), 16);
        assertEquals(bolt, sent(SweepBoltPayload.STREAM_CODEC, bolt));
        var hover = new SweepHoverPayload(TURRET, 20);
        assertEquals(hover, sent(SweepHoverPayload.STREAM_CODEC, hover));
    }
}
