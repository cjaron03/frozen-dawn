package com.frozendawn.network;

import com.frozendawn.FrozenDawn;
import com.frozendawn.defense.TrackerDot;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * What a handheld tracker's holder cannot work out for themself, sent to them alone at each paid ping: which players near
 * them carry a badge or, on the base feed, whether the linked Wall Tracker answers and the dots it saw.
 */
public record TrackerPingPayload(List<Integer> friends, boolean feed, boolean signal, List<TrackerDot> dots) implements CustomPacketPayload {
    public static final int MAX = 64;
    public static final Type<TrackerPingPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "tracker_ping"));
    public static final StreamCodec<ByteBuf, TrackerPingPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(MAX)), TrackerPingPayload::friends,
            ByteBufCodecs.BOOL, TrackerPingPayload::feed, ByteBufCodecs.BOOL, TrackerPingPayload::signal,
            TrackerDot.STREAM_CODEC.apply(ByteBufCodecs.list(MAX)), TrackerPingPayload::dots, TrackerPingPayload::new);

    public static TrackerPingPayload friends(List<Integer> friends) { return new TrackerPingPayload(first(friends), false, false, List.of()); }

    /** The base feed, cut to the first dots: live ones come before trails, each nearest first. */
    public static TrackerPingPayload feed(List<TrackerDot> dots) { return new TrackerPingPayload(List.of(), true, true, first(dots)); }

    public static TrackerPingPayload noSignal() { return new TrackerPingPayload(List.of(), true, false, List.of()); }

    private static <T> List<T> first(List<T> list) { return List.copyOf(list.subList(0, Math.min(MAX, list.size()))); }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
