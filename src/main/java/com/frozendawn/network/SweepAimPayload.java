package com.frozendawn.network;

import com.frozendawn.FrozenDawn;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Where a turret's gun points this tick, sent to everyone near it while it has a target. The length is how far its
 * laser reaches before it meets the target, and the heat how hot the barrel is, 0 to 1.
 */
public record SweepAimPayload(BlockPos turret, float yaw, float pitch, float length, float heat, int flags) implements CustomPacketPayload {
    public static final int FIRING = 1;
    public static final int LASER = 2;
    public static final int PAST_LIMIT = 4;
    public static final Type<SweepAimPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "sweep_aim"));
    public static final StreamCodec<ByteBuf, SweepAimPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SweepAimPayload::turret,
            ByteBufCodecs.FLOAT, SweepAimPayload::yaw,
            ByteBufCodecs.FLOAT, SweepAimPayload::pitch,
            ByteBufCodecs.FLOAT, SweepAimPayload::length,
            ByteBufCodecs.FLOAT, SweepAimPayload::heat,
            ByteBufCodecs.VAR_INT, SweepAimPayload::flags, SweepAimPayload::new);

    public boolean has(int flag) { return (flags & flag) != 0; }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
