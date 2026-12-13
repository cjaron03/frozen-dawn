package com.frozendawn.descent;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * The way in (CH-44): a ladder from the site's ceiling hole up to the surface, walled in light-gray concrete one block
 * thick through whatever it meets, caves included, under a closed iron trapdoor. Its top two rings, the collar flush
 * with the ground, are old broken stone, with the ground's snow left drifted over the south corners (the owner's pass,
 * 2026-12-12). Nothing else marks it: no light, sign, post or path.
 */
public final class DescentShaft {
    private static final BlockState WALL = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
    private static final List<BlockState> BROKEN = List.of(Blocks.CRACKED_STONE_BRICKS.defaultBlockState(),
            Blocks.COBBLESTONE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
            Blocks.ANDESITE.defaultBlockState());
    private static final BlockState LADDER = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
    private static final BlockState HATCH = Blocks.IRON_TRAPDOOR.defaultBlockState()
            .setValue(TrapDoorBlock.FACING, Direction.NORTH).setValue(TrapDoorBlock.HALF, Half.TOP);

    private DescentShaft() {
    }

    /** Builds the shaft over the stack whose site's minimum corner is {@code top}; returns its box, ceiling to collar. */
    public static BoundingBox build(ServerLevel level, BlockPos top) {
        BlockPos hole = top.offset(DescentLayout.SHAFT);
        int x = hole.getX(), z = hole.getZ();
        int ground = Math.max(ground(level, x, z), hole.getY() + 1);
        for (int y = hole.getY() + 1; y <= ground; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = new BlockPos(x + dx, y, z + dz);
                    BlockState state = dx == 0 && dz == 0 ? (y == ground ? HATCH : LADDER) : y >= ground - 1 ? broken(p) : WALL;
                    level.setBlock(p, state, Block.UPDATE_CLIENTS);
                }
            }
        }
        // Snow or plants lying on the collar go, so it stays flush with the ground, except snow drifted over its south
        // corners.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos over = new BlockPos(x + dx, ground + 1, z + dz);
                BlockState state = level.getBlockState(over);
                if (dz == 1 && dx != 0 && state.is(Blocks.SNOW)) continue;
                if (!state.isAir() && state.canBeReplaced() && state.getFluidState().isEmpty())
                    level.setBlock(over, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return new BoundingBox(x - 1, hole.getY(), z - 1, x + 1, ground, z + 1);
    }

    /** One block of the old collar, the same at a position every time. */
    private static BlockState broken(BlockPos p) {
        return BROKEN.get((int) Math.floorMod(Mth.getSeed(p.getX(), p.getY(), p.getZ()) >> 16, BROKEN.size()));
    }

    /** The top block of the ground at a column: the first motion-blocking block, below any tree standing there. */
    static int ground(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        while (y > level.getMinBuildHeight()) {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.canBeReplaced()) break;
            y--;
        }
        return y;
    }
}
