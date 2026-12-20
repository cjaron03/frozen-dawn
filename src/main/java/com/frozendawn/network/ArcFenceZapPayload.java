package com.frozendawn.network;

import com.frozendawn.FrozenDawn;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** One Arc Fence shock, for everyone who sees the body: the bolt leaves the wire at from and follows the entity. */
public record ArcFenceZapPayload(Vector3f from, int entity) implements CustomPacketPayload {
    public static final Type<ArcFenceZapPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "arc_fence_zap"));
    public static final StreamCodec<ByteBuf, ArcFenceZapPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VECTOR3F, ArcFenceZapPayload::from, ByteBufCodecs.VAR_INT, ArcFenceZapPayload::entity, ArcFenceZapPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
