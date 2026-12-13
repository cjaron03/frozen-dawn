package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.data.DescentSiteState;
import com.frozendawn.data.HelionSiteState;
import com.frozendawn.gametest.GameTestReporting;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.world.HelionSitePlacement;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The world's descent (Rulings 4 to 6): built once on a fresh candidate, never over explored ground, sealed against
 * water, apart from Helion halls, and remembered across a save. Each test arms its own {@link DescentSiteState}, so
 * the world's own plan is never built here.
 */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescentSiteGameTest {
    @BeforeBatch(batch = "descent_site")
    public static void report(ServerLevel level) {
        GameTestReporting.installReporter(level);
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_site", timeoutTicks = 4000)
    public static void aFreshCandidateIsBuiltOnce(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos top = topAt(h, 0);
        DescentSiteState state = new DescentSiteState();
        BoundingBox ground = groundOver(top);
        Set<ChunkPos> chunks = DescentSitePlan.footprint(top);
        for (ChunkPos c : chunks) {
            level.setChunkForced(c.x, c.z, true);
            level.getChunk(c.x, c.z);
        }
        h.startSequence()
                .thenWaitUntil(() -> {
                    for (ChunkPos c : chunks) h.assertTrue(level.hasChunk(c.x, c.z), "waiting for " + c);
                })
                .thenExecute(() -> {
                    try {
                        raise(level, ground);
                        h.assertTrue(DescentSitePlacement.unsuitable(level, top) == null,
                                "the raised ground suits a descent: " + DescentSitePlacement.unsuitable(level, top));
                        state.setOrigin(originFor(level, top));
                        for (ChunkPos c : chunks) DescentSitePlacement.observe(level, state, c, true);
                        h.assertTrue(DescentSitePlan.ready(state.progress(), top), "every footprint chunk is fresh");
                        DescentSitePlacement.tick(level, state);
                        h.assertTrue(state.built(), "the descent is built");
                        h.assertTrue(state.boxes().size() == DescentLayout.pieces().size() + 1,
                                "the pieces and the shaft are recorded: " + state.boxes().size());
                        h.assertTrue(level.getBlockState(top.offset(7, 5, 4)).getBlock() instanceof DescentSeatedFigureBlock,
                                "the site stands at the candidate");
                        h.assertTrue(state.hatch() != null && state.hatch().getY() == ground.maxY()
                                && level.getBlockState(state.hatch()).is(Blocks.IRON_TRAPDOOR), "the hatch stands over it: " + state.hatch());
                        BlockPos marker = top.offset(5, 6, 3);
                        level.setBlock(marker, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                        DescentSitePlacement.tick(level, state);
                        h.assertTrue(level.getBlockState(marker).is(Blocks.STONE)
                                && state.boxes().size() == DescentLayout.pieces().size() + 1, "a second tick builds nothing");
                        BlockPos elsewhere = new BlockPos(top.getX() + 48, top.getY() + 5, top.getZ());
                        var before = level.getBlockState(elsewhere);
                        h.assertTrue(!DescentSitePlacement.here(level, state, elsewhere.getX(), elsewhere.getZ()),
                                "here refuses a second descent");
                        h.assertTrue(level.getBlockState(elsewhere).equals(before), "and builds nothing");
                    } finally {
                        clear(level, List.of(ground));
                        clear(level, state.boxes());
                        for (ChunkPos c : chunks) level.setChunkForced(c.x, c.z, false);
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_site")
    public static void anExploredCandidateMovesOn(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos top = topAt(h, 1);
        DescentSiteState state = new DescentSiteState();
        state.setOrigin(originFor(level, top));
        var footprint = DescentSitePlan.footprint(top).iterator();
        DescentSitePlacement.observe(level, state, footprint.next(), true);
        DescentSitePlacement.observe(level, state, footprint.next(), false);
        h.assertTrue(state.progress().index() == 1 && state.progress().fresh().isEmpty(),
                "an explored chunk moves the plan on: " + state.progress());
        for (ChunkPos c : DescentSitePlan.footprint(top)) DescentSitePlacement.observe(level, state, c, true);
        DescentSitePlacement.tick(level, state);
        h.assertTrue(!state.built() && state.boxes().isEmpty(), "nothing is built at the explored candidate");
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_site", timeoutTicks = 4000)
    public static void theDescentKeepsWaterOut(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        BlockPos top = new BlockPos(origin.getX() + 4096 + 512 * 2, 200, origin.getZ() - 4096);
        BoundingBox stack = DescentLayout.box(top);
        int siteTop = top.getY() + DescentLayout.pieces().getFirst().size().getY() - 1;
        BoundingBox water = new BoundingBox(stack.minX() - 2, stack.minY() - 2, stack.minZ() - 2, stack.maxX() + 2, siteTop + 6,
                stack.maxZ() + 2);
        Set<ChunkPos> chunks = DescentSitePlan.footprint(top);
        for (ChunkPos c : chunks) {
            level.setChunkForced(c.x, c.z, true);
            level.getChunk(c.x, c.z);
        }
        List<BoundingBox>[] built = new List[1];
        h.startSequence()
                .thenWaitUntil(() -> {
                    for (ChunkPos c : chunks) h.assertTrue(level.hasChunk(c.x, c.z) && level.areEntitiesLoaded(c.toLong()), "waiting for " + c);
                })
                .thenExecute(() -> {
                    for (BlockPos p : BlockPos.betweenClosed(water.minX(), water.minY(), water.minZ(), water.maxX(), water.maxY(), water.maxZ()))
                        level.setBlock(p, Blocks.WATER.defaultBlockState(), 2 | 16);
                    built[0] = DescentSitePlacement.build(level, top);
                    h.assertTrue(built[0].size() == DescentLayout.pieces().size() + 1, "the pieces and the shaft: " + built[0].size());
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    try {
                        for (BoundingBox box : built[0]) {
                            for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                                h.assertTrue(level.getFluidState(p).isEmpty(), "water got in at " + p);
                            }
                        }
                    } finally {
                        for (BlockPos p : BlockPos.betweenClosed(water.minX(), water.minY(), water.minZ(), water.maxX(), water.maxY(), water.maxZ()))
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                        clear(level, built[0]);
                        for (ChunkPos c : chunks) level.setChunkForced(c.x, c.z, false);
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_site")
    public static void theDescentAndHelionKeepApart(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos top = topAt(h, 3);
        BoundingBox stack = DescentLayout.box(top);
        int cx = (stack.minX() + stack.maxX()) / 2, cz = (stack.minZ() + stack.maxZ()) / 2;
        BlockPos hall = new BlockPos(stack.maxX() + 40, 40, cz);
        HelionSiteState halls = HelionSiteState.get(level.getServer());
        DescentSiteState world = DescentSiteState.get(level.getServer());
        BlockPos keptOrigin = world.origin();
        try {
            h.assertTrue(!"near helion site".equals(DescentSitePlacement.unsuitable(level, top)), "no hall near yet");
            halls.markBuilt(hall.getX() >> 4, hall.getZ() >> 4, hall);
            h.assertTrue("near helion site".equals(DescentSitePlacement.unsuitable(level, top)),
                    "a hall within 64 blocks turns the descent away: " + DescentSitePlacement.unsuitable(level, top));
            halls.forgetForTest(hall);
            world.setOrigin(originFor(DescentSitePlan.candidate(level.getSeed(), BlockPos.ZERO, world.progress().index(),
                    level.getMinBuildHeight()), top));
            h.assertTrue("near descent".equals(HelionSitePlacement.unsuitable(level, cx, cz)),
                    "a planned descent turns a Helion site away: " + HelionSitePlacement.unsuitable(level, cx, cz));
            h.assertTrue(!"near descent".equals(HelionSitePlacement.unsuitable(level, stack.maxX() + 200, cz)),
                    "but not one 200 blocks off");
        } finally {
            halls.forgetForTest(hall);
            world.setOrigin(keptOrigin);
        }
        h.succeed();
    }

    /** The review (2026-12-12): fresh ground a player has since lived on, or stands in, is not built over. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_site", timeoutTicks = 4000)
    public static void aLivedInCandidateMovesOn(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos top = topAt(h, 4);
        DescentSiteState state = new DescentSiteState();
        BoundingBox ground = groundOver(top);
        Set<ChunkPos> chunks = DescentSitePlan.footprint(top);
        for (ChunkPos c : chunks) {
            level.setChunkForced(c.x, c.z, true);
            level.getChunk(c.x, c.z);
        }
        h.startSequence()
                .thenWaitUntil(() -> {
                    for (ChunkPos c : chunks) h.assertTrue(level.hasChunk(c.x, c.z), "waiting for " + c);
                })
                .thenExecute(() -> {
                    var lived = level.getChunk(chunks.iterator().next().x, chunks.iterator().next().z);
                    try {
                        raise(level, ground);
                        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "descent_caver"));
                        player.setPos(top.getX() + 4.5, top.getY() + 5, top.getZ() + 3.5);
                        h.assertTrue(DescentSitePlacement.occupied(List.of(player), top), "a player in the stack's box holds the build");
                        player.setPos(top.getX() + 4.5, ground.maxY() + 1, top.getZ() + 3.5);
                        h.assertTrue(!DescentSitePlacement.occupied(List.of(player), top), "a player on the ground over it does not");
                        lived.setInhabitedTime(12000);
                        h.assertTrue("lived in".equals(DescentSitePlacement.unsuitable(level, top)),
                                "ten minutes spent in a footprint chunk turns the candidate away: " + DescentSitePlacement.unsuitable(level, top));
                        state.setOrigin(originFor(level, top));
                        for (ChunkPos c : chunks) DescentSitePlacement.observe(level, state, c, true);
                        DescentSitePlacement.tick(level, state);
                        h.assertTrue(!state.built() && state.progress().index() == 1, "the plan moves on: " + state.progress());
                    } finally {
                        lived.setInhabitedTime(0);
                        clear(level, List.of(ground));
                        clear(level, state.boxes());
                        for (ChunkPos c : chunks) level.setChunkForced(c.x, c.z, false);
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_site")
    public static void theStateSurvivesASave(GameTestHelper h) {
        DescentSiteState state = new DescentSiteState();
        state.setOrigin(new BlockPos(12, 70, -34));
        state.setProgress(new DescentSitePlan.Progress(3, Set.of(new ChunkPos(4, -5), new ChunkPos(-6, 7))));
        List<BoundingBox> boxes = List.of(new BoundingBox(1, -58, 2, 13, 37, 11), new BoundingBox(1, 37, 6, 3, 66, 8));
        state.record(boxes);
        state.markBuilt(new BlockPos(2, 66, 7));
        var registries = h.getLevel().registryAccess();
        DescentSiteState loaded = DescentSiteState.load(state.save(new CompoundTag(), registries), registries);
        h.assertTrue(new BlockPos(12, 70, -34).equals(loaded.origin()), "origin " + loaded.origin());
        h.assertTrue(state.progress().equals(loaded.progress()), "progress " + loaded.progress());
        h.assertTrue(loaded.built() && new BlockPos(2, 66, 7).equals(loaded.hatch()), "built at " + loaded.hatch());
        h.assertTrue(boxes.equals(loaded.boxes()), "boxes " + loaded.boxes());
        DescentSiteState empty = DescentSiteState.load(new DescentSiteState().save(new CompoundTag(), registries), registries);
        h.assertTrue(empty.origin() == null && !empty.built() && empty.boxes().isEmpty()
                && empty.progress().equals(new DescentSitePlan.Progress(0, Set.of())), "a world with no plan yet");
        h.succeed();
    }

    /** The ring origin that puts candidate 0 of this world at {@code top}. */
    static BlockPos originFor(ServerLevel level, BlockPos top) {
        return originFor(DescentSitePlan.candidate(level.getSeed(), BlockPos.ZERO, 0, level.getMinBuildHeight()), top);
    }

    /** The ring origin that moves a candidate planned from the zero origin, {@code fromZero}, to {@code top}. */
    static BlockPos originFor(BlockPos fromZero, BlockPos top) {
        return new BlockPos(top.getX() - fromZero.getX(), 0, top.getZ() - fromZero.getZ());
    }

    static void clear(ServerLevel level, List<BoundingBox> boxes) {
        for (BoundingBox b : boxes)
            for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
    }

    /** A candidate's site corner far from the test grid, at the depth a plan puts it; lanes keep tests apart. */
    static BlockPos topAt(GameTestHelper h, int lane) {
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        int y = DescentSitePlan.candidate(0, BlockPos.ZERO, 0, h.getLevel().getMinBuildHeight()).getY();
        return new BlockPos(origin.getX() + 4096 + 512 * lane, y, origin.getZ() - 4096);
    }

    /** Ground deep enough over the stack, for a flat test world: stone to 20 blocks over the site, grass on top. */
    static BoundingBox groundOver(BlockPos top) {
        BoundingBox stack = DescentLayout.box(top);
        int surface = top.getY() + DescentLayout.pieces().getFirst().size().getY() - 1 + 20;
        return new BoundingBox(stack.minX() - 2, stack.minY() - 1, stack.minZ() - 2, stack.maxX() + 2, surface, stack.maxZ() + 2);
    }

    static void raise(ServerLevel level, BoundingBox ground) {
        for (BlockPos p : BlockPos.betweenClosed(ground.minX(), ground.minY(), ground.minZ(), ground.maxX(), ground.maxY(), ground.maxZ()))
            level.setBlock(p, (p.getY() == ground.maxY() ? Blocks.GRASS_BLOCK : Blocks.STONE).defaultBlockState(), 2 | 16);
    }

    private DescentSiteGameTest() {
    }
}
