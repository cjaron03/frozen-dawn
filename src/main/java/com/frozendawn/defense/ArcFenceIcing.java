package com.frozendawn.defense;

import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.block.ResistiveHeaterBlockEntity;
import com.frozendawn.item.ProximityTrackerItem;
import com.frozendawn.world.CombustionAtmosphere;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ruling 7 of docs/arc-fence-plan.md: wire that sees the sky ices in snowfall, one step per random tick, and never in
 * vacuum. A Resistive Heater within {@link ArcFenceWireBlock#HEATER_REACH} that the grid paid to de-ice this second
 * lowers it one step instead.
 */
public final class ArcFenceIcing {
    private ArcFenceIcing() {}

    /** One random tick of a wire. */
    public static void randomTick(ServerLevel level, BlockPos pos, BlockState state) {
        int ice = state.getValue(ArcFenceWireBlock.ICE);
        int next = heated(level, pos) ? ice - 1 : snowsOn(level, pos) ? ice + 1 : ice;
        next = Math.clamp(next, 0, ArcFenceWireBlock.MAX_ICE);
        if (next != ice) level.setBlock(pos, state.setValue(ArcFenceWireBlock.ICE, next), Block.UPDATE_CLIENTS);
    }

    /** Snow falls on the wire from open sky, outside vacuum. */
    public static boolean snowsOn(ServerLevel level, BlockPos pos) {
        return ProximityTrackerItem.snowing(level, pos) && level.canSeeSky(pos.above()) && !CombustionAtmosphere.isVacuum(level);
    }

    /** A heater at pos has wire to keep clear: some wire within reach is iced or icing. */
    public static boolean wantsHeat(ServerLevel level, BlockPos heater) {
        int r = ArcFenceWireBlock.HEATER_REACH;
        for (var pos : BlockPos.betweenClosed(heater.offset(-r, -r, -r), heater.offset(r, r, r))) {
            if (!level.isLoaded(pos)) continue;   // never load a chunk to look
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof ArcFenceWireBlock
                    && (state.getValue(ArcFenceWireBlock.ICE) > 0 || snowsOn(level, pos))) return true;
        }
        return false;
    }

    /** A heater within reach of the wire was paid to de-ice at the latest allocation. */
    public static boolean heated(ServerLevel level, BlockPos wire) {
        int r = ArcFenceWireBlock.HEATER_REACH;
        long now = level.getGameTime();
        for (var pos : BlockPos.betweenClosed(wire.offset(-r, -r, -r), wire.offset(r, r, r))) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ResistiveHeaterBlockEntity heater && heater.deIcing(now)) return true;
        }
        return false;
    }
}
