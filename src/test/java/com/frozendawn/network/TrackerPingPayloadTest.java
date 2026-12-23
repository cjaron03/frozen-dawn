package com.frozendawn.network;

import com.frozendawn.defense.TrackerDot;
import com.frozendawn.defense.TrackerScan;
import io.netty.buffer.Unpooled;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TrackerPingPayloadTest {
    @Test void payloadRoundTrips() {
        var dots = List.of(new TrackerDot(10, 90, TrackerScan.Height.LEVEL, TrackerDot.BIG),
                new TrackerDot(12.5, -170, TrackerScan.Height.BELOW, TrackerDot.FRIEND | TrackerDot.TRAIL));
        for (var expected : List.of(new TrackerPingPayload(List.of(), true, true, dots),
                new TrackerPingPayload(List.of(), true, false, List.of()),
                new TrackerPingPayload(List.of(7, 4000), false, false, List.of()))) {
            var buffer = Unpooled.buffer();
            try {
                TrackerPingPayload.STREAM_CODEC.encode(buffer, expected);
                assertEquals(expected, TrackerPingPayload.STREAM_CODEC.decode(buffer));
                assertEquals(0, buffer.readableBytes());
            } finally { buffer.release(); }
        }
    }

    @Test void aCrowdIsCutToTheNearest() {
        var crowd = new java.util.ArrayList<TrackerDot>();
        for (int i = 0; i < 100; i++) crowd.add(new TrackerDot(i / 8.0, 0, TrackerScan.Height.LEVEL, 0));
        assertEquals(crowd.subList(0, 64), TrackerPingPayload.feed(crowd).dots());
    }
}
