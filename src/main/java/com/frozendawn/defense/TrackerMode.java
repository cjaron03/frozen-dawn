package com.frozendawn.defense;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** The handheld tracker's modes: how wide and far each looks, and what it draws while held. */
public enum TrackerMode implements StringRepresentable {
    SCAN(120, 32, 500),
    FOCUS(40, 64, 1500),
    /** The linked Wall Tracker's last ping, north up. */
    FEED(360, 24, 500);

    public static final Codec<TrackerMode> CODEC = StringRepresentable.fromEnum(TrackerMode::values);
    public static final StreamCodec<ByteBuf, TrackerMode> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(TrackerMode::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), TrackerMode::ordinal);

    private final double arcDegrees, range;
    private final int watts;

    TrackerMode(double arcDegrees, double range, int watts) {
        this.arcDegrees = arcDegrees;
        this.range = range;
        this.watts = watts;
    }

    public double arcDegrees() { return arcDegrees; }
    public double range() { return range; }
    public int watts() { return watts; }

    /** The mode a sneak-use steps to; the feed only once a Wall Tracker is linked. */
    public TrackerMode next(boolean linked) {
        return switch (this) {
            case SCAN -> FOCUS;
            case FOCUS -> linked ? FEED : SCAN;
            case FEED -> SCAN;
        };
    }

    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
}
