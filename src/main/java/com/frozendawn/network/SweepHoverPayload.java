package com.frozendawn.network;

import com.frozendawn.FrozenDawn;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** How far a soul turret's gun is out of its box, in fifths of a block, sent to everyone near it each tick it moves. */
public record SweepHoverPayload(BlockPos turret, int steps) implements CustomPacketPayload {
    public static final Type<SweepHoverPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "sweep_hover"));
    public static final StreamCodec<ByteBuf, SweepHoverPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SweepHoverPayload::turret,
            ByteBufCodecs.VAR_INT, SweepHoverPayload::steps, SweepHoverPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
