package com.frozendawn.defense;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One dot as a tracker's glass draws it. {@code bearingDegrees} is measured as in {@link TrackerScan.Blip}. A trail is
 * where a mover stood at the last ping: it shows, but nothing counts it.
 */
public record TrackerDot(double distance, double bearingDegrees, TrackerScan.Height height, int flags) {
    public static final int BIG = 1, FRIEND = 2, TRAIL = 4;
    /** Width times height from which a mover draws big: a horse, a golem, a ravager. */
    public static final double BIG_SIZE = 2;

    public static final StreamCodec<ByteBuf, TrackerDot> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, TrackerDot::distance, ByteBufCodecs.DOUBLE, TrackerDot::bearingDegrees,
            ByteBufCodecs.idMapper(i -> TrackerScan.Height.values()[Math.floorMod(i, 3)], TrackerScan.Height::ordinal), TrackerDot::height,
            ByteBufCodecs.VAR_INT, TrackerDot::flags, TrackerDot::new);

    public static boolean big(double width, double height) { return width * height >= BIG_SIZE; }

    public boolean big() { return (flags & BIG) != 0; }
    public boolean friend() { return (flags & FRIEND) != 0; }
    public boolean trail() { return (flags & TRAIL) != 0; }
}
