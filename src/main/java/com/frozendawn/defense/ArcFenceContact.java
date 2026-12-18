package com.frozendawn.defense;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFenceWireBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Players touching live Arc Fence wire. A mob finds the wire through {@code entityInside} as it moves; a player moves by
 * packets between ticks, and one leaning still on the wire sends none, so each tick looks round every player's box.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class ArcFenceContact {
    private ArcFenceContact() {}

    @SubscribeEvent public static void levelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative()) touch(level, player);
        }
    }

    private static void touch(ServerLevel level, ServerPlayer player) {
        var box = player.getBoundingBox().inflate(ArcFenceWireBlock.REACH);
        for (BlockPos pos : BlockPos.betweenClosed((int) Math.floor(box.minX), (int) Math.floor(box.minY), (int) Math.floor(box.minZ),
                (int) Math.floor(box.maxX), (int) Math.floor(box.maxY), (int) Math.floor(box.maxZ))) {
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof ArcFenceWireBlock && state.getValue(ArcFenceWireBlock.LIVE)
                    && ArcFenceWireBlock.touches(state, level, pos, player)) {
                ArcFenceWireBlock.shock(level, pos.immutable(), player);
                return;
            }
        }
    }
}
