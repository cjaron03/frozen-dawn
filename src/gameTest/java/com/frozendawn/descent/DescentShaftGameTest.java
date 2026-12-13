package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestReporting;
import com.frozendawn.gametest.GameTestTemplates;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The hatch and shaft (Ruling 1): a ladder in a concrete ring from the site's ceiling to a hatch flush with the ground. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescentShaftGameTest {
    private static final int DEPTH = 30;
    private static final java.util.Set<net.minecraft.world.level.block.Block> BROKEN = java.util.Set.of(
            Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE);  // the ground's top block, above the site's ceiling

    @BeforeBatch(batch = "descent_shaft")
    public static void report(ServerLevel level) {
        GameTestReporting.installReporter(level);
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_shaft", timeoutTicks = 4000)
    public static void theShaftReachesTheSurface(GameTestHelper h) {
        withShaft(h, 0, false, (top, ground) -> {
            ServerLevel level = h.getLevel();
            BlockPos hole = top.offset(DescentLayout.SHAFT);
            BlockPos hatch = new BlockPos(hole.getX(), ground, hole.getZ());
            BlockState trapdoor = level.getBlockState(hatch);
            h.assertTrue(trapdoor.is(Blocks.IRON_TRAPDOOR) && !trapdoor.getValue(TrapDoorBlock.OPEN)
                    && trapdoor.getValue(TrapDoorBlock.HALF) == Half.TOP, "a closed iron trapdoor at the ground: " + trapdoor);
            int y = ground - 1;
            while (level.getBlockState(new BlockPos(hole.getX(), y, hole.getZ())).is(Blocks.LADDER)) y--;
            h.assertTrue(y < hole.getY() - 4, "the ladder runs unbroken from the hatch into the site, stopping at " + y);
            h.assertTrue(y == top.getY() + 4, "the ladder stands on the site's floor, at " + y);
            java.util.Set<net.minecraft.world.level.block.Block> stones = new java.util.HashSet<>();
            for (int wy = hole.getY() + 1; wy <= ground; wy++) {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos p = new BlockPos(hole.getX() + dx, wy, hole.getZ() + dz);
                    BlockState wall = level.getBlockState(p);
                    if (wy >= ground - 1) {
                        h.assertTrue(BROKEN.contains(wall.getBlock()), "an old broken-stone collar at " + p + ": " + wall);
                        stones.add(wall.getBlock());
                    } else {
                        h.assertTrue(wall.is(Blocks.LIGHT_GRAY_CONCRETE), "concrete round the shaft at " + p + ": " + wall);
                    }
                }
            }
            h.assertTrue(stones.size() >= 3, "the collar is a mix of broken stone: " + stones);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                BlockPos over = new BlockPos(hole.getX() + dx, ground + 1, hole.getZ() + dz);
                boolean drift = dz == 1 && dx != 0;
                h.assertTrue(drift ? level.getBlockState(over).is(Blocks.SNOW) : level.getBlockState(over).isAir(),
                        (drift ? "snow drifts back over the collar's south corner at " : "the collar is bare at ") + over);
            }
            h.assertTrue(level.getBlockState(new BlockPos(hole.getX() + 2, ground + 1, hole.getZ())).is(Blocks.SNOW),
                    "the snow round the collar stays");
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_shaft", timeoutTicks = 4000)
    public static void theShaftWallsACave(GameTestHelper h) {
        withShaft(h, 1, true, (top, ground) -> {
            ServerLevel level = h.getLevel();
            BlockPos hole = top.offset(DescentLayout.SHAFT);
            for (int y = hole.getY() + 10; y <= hole.getY() + 13; y++) {
                h.assertTrue(level.getBlockState(new BlockPos(hole.getX(), y, hole.getZ())).is(Blocks.LADDER), "ladder at " + y);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos p = new BlockPos(hole.getX() + dx, y, hole.getZ() + dz);
                    h.assertTrue(level.getBlockState(p).is(Blocks.LIGHT_GRAY_CONCRETE), "the wall stands through the cave at " + p);
                }
            }
            h.assertTrue(level.getBlockState(new BlockPos(hole.getX() + 2, hole.getY() + 11, hole.getZ())).isAir(),
                    "the cave beside the wall stays open");
        });
    }

    interface Check {
        void accept(BlockPos top, int ground);
    }

    /**
     * Places the stack, buries its site under {@link #DEPTH} blocks of stone topped with snowy grass (an air pocket
     * across the shaft's column with {@code cave}), builds the shaft, checks it, then clears everything.
     */
    private static void withShaft(GameTestHelper h, int slot, boolean cave, Check check) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        BlockPos top = new BlockPos(origin.getX() + 2048 + 96 * slot, 190, origin.getZ() - 1536);
        List<BlockPos> origins = DescentLayout.origins(top);
        BlockPos hole = top.offset(DescentLayout.SHAFT);
        int ground = hole.getY() + DEPTH;
        BlockPos low = new BlockPos(hole.getX() - 3, hole.getY() + 1, hole.getZ() - 3);
        BlockPos high = new BlockPos(hole.getX() + 3, ground + 1, hole.getZ() + 3);
        Set<ChunkPos> chunks = DescentPlacementGameTest.chunks(origins);
        for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++)
            for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) chunks.add(new ChunkPos(x, z));
        for (ChunkPos c : chunks) {
            level.setChunkForced(c.x, c.z, true);
            level.getChunk(c.x, c.z);
        }
        h.startSequence()
                .thenWaitUntil(() -> {
                    for (ChunkPos c : chunks) h.assertTrue(level.hasChunk(c.x, c.z) && level.areEntitiesLoaded(c.toLong()),
                            "waiting for chunk " + c);
                })
                .thenExecute(() -> {
                    DescentPlacer.place(level, top);
                    for (BlockPos p : BlockPos.betweenClosed(low, high)) {
                        int dy = p.getY() - hole.getY();
                        BlockState s = p.getY() > ground ? Blocks.SNOW.defaultBlockState()
                                : p.getY() == ground ? Blocks.GRASS_BLOCK.defaultBlockState()
                                : cave && dy >= 10 && dy <= 13 ? Blocks.AIR.defaultBlockState()
                                : Blocks.STONE.defaultBlockState();
                        level.setBlock(p, s, 2 | 16);
                    }
                    BoundingBox box = DescentShaft.build(level, top);
                    h.assertTrue(box.equals(new BoundingBox(hole.getX() - 1, hole.getY(), hole.getZ() - 1, hole.getX() + 1,
                            ground, hole.getZ() + 1)), "the shaft's box runs from the site's ceiling to the collar: " + box);
                })
                .thenExecute(() -> {
                    try {
                        check.accept(top, ground);
                    } finally {
                        for (BlockPos p : BlockPos.betweenClosed(low, high)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                        DescentPlacementGameTest.clear(level, origins);
                        for (ChunkPos c : chunks) level.setChunkForced(c.x, c.z, false);
                    }
                })
                .thenSucceed();
    }

    private DescentShaftGameTest() {
    }
}
