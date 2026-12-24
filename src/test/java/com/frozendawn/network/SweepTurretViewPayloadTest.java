package com.frozendawn.network;

import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerScan;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SweepTurretViewPayloadTest {
    @Test void payloadRoundTrips() {
        var turret = new BlockPos(-30, 71, 4_000_000);
        for (var expected : List.of(new SweepTurretViewPayload(turret, List.of(), -1), new SweepTurretViewPayload(turret, crowd(64), 63))) {
            var buffer = Unpooled.buffer();
            try {
                SweepTurretViewPayload.STREAM_CODEC.encode(buffer, expected);
                assertEquals(expected, SweepTurretViewPayload.STREAM_CODEC.decode(buffer));
                assertEquals(0, buffer.readableBytes());
            } finally { buffer.release(); }
        }
    }

    @Test void aCrowdIsCutAndATargetBeyondTheCutIsNotNamed() {
        assertEquals(new SweepTurretViewPayload(BlockPos.ZERO, crowd(64), 63), SweepTurretViewPayload.of(BlockPos.ZERO, crowd(100), 63));
        assertEquals(new SweepTurretViewPayload(BlockPos.ZERO, crowd(64), -1), SweepTurretViewPayload.of(BlockPos.ZERO, crowd(100), 64));
    }

    private static List<TrackerDot> crowd(int size) {
        var dots = new ArrayList<TrackerDot>();
        for (int i = 0; i < size; i++) dots.add(new TrackerDot(i / 8.0, i - 50, TrackerScan.Height.LEVEL, i % 4));
        return dots;
    }
}
