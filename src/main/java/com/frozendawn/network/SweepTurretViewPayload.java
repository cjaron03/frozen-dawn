package com.frozendawn.network;

import com.frozendawn.FrozenDawn;
import com.frozendawn.defense.TrackerDot;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * What a turret's dial shows, sent to whoever has its screen open: the dots its trackers follow, nearest first, with
 * bearings from where the arc faces, and which of them it is aiming at, or -1.
 */
public record SweepTurretViewPayload(BlockPos turret, List<TrackerDot> dots, int target) implements CustomPacketPayload {
    public static final int MAX = 64;
    public static final Type<SweepTurretViewPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "sweep_turret_view"));
    public static final StreamCodec<ByteBuf, SweepTurretViewPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SweepTurretViewPayload::turret,
            TrackerDot.STREAM_CODEC.apply(ByteBufCodecs.list(MAX)), SweepTurretViewPayload::dots,
            ByteBufCodecs.VAR_INT, SweepTurretViewPayload::target, SweepTurretViewPayload::new);

    /** Cut to the nearest dots. */
    public static SweepTurretViewPayload of(BlockPos turret, List<TrackerDot> dots, int target) {
        return new SweepTurretViewPayload(turret, List.copyOf(dots.subList(0, Math.min(MAX, dots.size()))), target < MAX ? target : -1);
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
