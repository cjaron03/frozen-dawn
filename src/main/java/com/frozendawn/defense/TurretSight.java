package com.frozendawn.defense;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where a sweep turret's laser and bolts stop. Snow and thin ice stop neither, and with Beam II ({@code packed}) nor does packed ice. */
public final class TurretSight {
    private TurretSight() {}

    /** What a bolt melts its way through, and the laser shines through. */
    public static boolean passes(BlockState state, boolean packed) {
        return state.is(BlockTags.SNOW) || state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE) || packed && state.is(Blocks.PACKED_ICE);
    }

    /** The first solid point on the way, or {@code to} when nothing is. Land that is not loaded stops it, and stays unloaded. */
    public static Vec3 end(Level level, BlockPos turret, Vec3 from, Vec3 to, boolean packed) {
        return BlockGetter.traverseBlocks(from, to, level, (world, pos) -> {
            if (pos.equals(turret)) return null;
            if (!world.isLoaded(pos)) return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            var state = world.getBlockState(pos);
            if (passes(state, packed)) return null;
            var hit = world.clipWithInteractionOverride(from, to, pos.immutable(), state.getCollisionShape(world, pos), state);
            return hit == null ? null : hit.getLocation();
        }, world -> to);
    }

    public static boolean clear(Level level, BlockPos turret, Vec3 from, Vec3 to, boolean packed) {
        return end(level, turret, from, to, packed) == to;
    }
}
