package com.frozendawn.defense;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.entity.ArchitectEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Bodies the Arc Fence reaches each tick. A mob finds the wire through {@code entityInside} as it moves; a player moves
 * by packets between ticks, and one leaning still on the wire sends none, so each tick looks round every player's box.
 * Live wire also arcs to an Architect within {@link ArcFenceWireBlock#ARC_REACH}, touching or not, so one scaffolding
 * up beside the fence is shocked and stunned: only one that acts for itself ({@link ArchitectEntity#isStunnable}). The
 * arc rests between shocks, so some get over; touching shocks through {@code entityInside} regardless.
 * Any other hostile mob is arced to within {@link ArcFenceWireBlock#MOB_ARC_REACH}.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class ArcFenceContact {
    private ArcFenceContact() {}

    @SubscribeEvent public static void levelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative()) reach(level, player, ArcFenceWireBlock.REACH);
        }
        for (ArchitectEntity architect : level.getEntities(EntityTypeTest.forClass(ArchitectEntity.class),
                architect -> architect.isAlive() && architect.isStunnable() && ArcFenceWireBlock.mayArc(architect)
                        && level.isPositionEntityTicking(architect.blockPosition()))) {
            reach(level, architect, ArcFenceWireBlock.ARC_REACH);
        }
        for (Mob mob : level.getEntities(EntityTypeTest.forClass(Mob.class), mob -> mob instanceof Enemy && !(mob instanceof ArchitectEntity)
                && mob.isAlive() && level.isPositionEntityTicking(mob.blockPosition()))) {
            reach(level, mob, ArcFenceWireBlock.MOB_ARC_REACH);
        }
    }

    /** Shocks the body from the first live wire within reach of its box. */
    static void reach(ServerLevel level, LivingEntity body, double reach) {
        var box = body.getBoundingBox().inflate(reach);
        for (BlockPos pos : BlockPos.betweenClosed((int) Math.floor(box.minX), (int) Math.floor(box.minY), (int) Math.floor(box.minZ),
                (int) Math.floor(box.maxX), (int) Math.floor(box.maxY), (int) Math.floor(box.maxZ))) {
            if (!level.isLoaded(pos)) continue;   // never load a chunk to look
            var state = level.getBlockState(pos);
            if (ArcFenceWireBlock.shocks(state) && ArcFenceWireBlock.touches(state, level, pos, body, reach)) {
                ArcFenceWireBlock.shock(level, pos.immutable(), body);
                return;
            }
        }
    }
}
