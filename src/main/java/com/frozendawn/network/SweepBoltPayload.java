package com.frozendawn.network;

import com.frozendawn.FrozenDawn;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** One bolt leaving a turret. The client flies its own copy; the server's alone does harm. */
public record SweepBoltPayload(BlockPos turret, Vec3 from, Vec3 direction, float range) implements CustomPacketPayload {
    public static final Type<SweepBoltPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "sweep_bolt"));
    private static final StreamCodec<ByteBuf, Vec3> VEC3 = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<ByteBuf, SweepBoltPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SweepBoltPayload::turret, VEC3, SweepBoltPayload::from,
            VEC3, SweepBoltPayload::direction, ByteBufCodecs.FLOAT, SweepBoltPayload::range, SweepBoltPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
