package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestReporting;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The placed stack: each chamber holds its own era (CH-44), the route is open, no instrument starts playing. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescentPlacementGameTest {
    @BeforeBatch(batch = "descent_placement")
    public static void report(ServerLevel level) {
        GameTestReporting.installReporter(level);
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_placement", timeoutTicks = 4000)
    public static void eachChamberHoldsItsOwnEra(GameTestHelper h) {
        withPlacedStack(h, 0, origins -> {
            List<DescentLayout.Piece> pieces = DescentLayout.pieces();
            for (int i = 0; i < pieces.size(); i++) {
                DescentLayout.Piece piece = pieces.get(i);
                BlockPos min = origins.get(i);
                List<DescentEra> instruments = new ArrayList<>();
                List<DescentEra> marks = new ArrayList<>();
                for (BlockPos p : BlockPos.betweenClosed(min, max(min, piece))) {
                    BlockState state = h.getLevel().getBlockState(p);
                    if (state.getBlock() instanceof DescentInstrumentBlock b) instruments.add(b.era());
                    if (state.getBlock() instanceof DescentMarkBlock b) marks.add(b.era());
                }
                Set<String> paintings = new HashSet<>();
                List<String> all = new ArrayList<>();
                for (Painting painting : paintingsIn(h, min, piece)) {
                    String variant = painting.getVariant().unwrapKey().orElseThrow().location().toString();
                    all.add(variant);
                    paintings.add(variant);
                }
                List<DescentEra> own = piece.era().map(List::of).orElse(List.of());
                h.assertTrue(instruments.equals(own), piece.id() + " instruments " + instruments);
                h.assertTrue(marks.equals(own), piece.id() + " marks " + marks);
                Set<String> expected = new HashSet<>();
                piece.era().ifPresent(era -> expected.add("frozendawn:descent/" + era.id()));
                if (piece.id().equals("house_1816")) expected.add("frozendawn:descent/portrait_1816");
                if (piece.id().equals("chamber_zero")) expected.add("frozendawn:descent/chamber_zero_scratches");
                h.assertTrue(paintings.equals(expected) && all.size() == expected.size(),
                        piece.id() + " paintings " + all + ", expected " + expected);
            }
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_placement", timeoutTicks = 4000)
    public static void theRouteIsOpen(GameTestHelper h) {
        withPlacedStack(h, 1, origins -> {
            List<DescentLayout.Piece> pieces = DescentLayout.pieces();
            for (int i = 0; i + 1 < pieces.size(); i++) {
                BlockPos exit = origins.get(i).offset(pieces.get(i).exit());
                BlockPos entry = origins.get(i + 1).offset(pieces.get(i + 1).entry());
                for (BlockPos p : List.of(exit, exit.above(), entry, entry.above())) {
                    h.assertTrue(h.getLevel().getBlockState(p).isAir(), "the joint from " + pieces.get(i).id()
                            + " to " + pieces.get(i + 1).id() + " is blocked at " + p + " by " + h.getLevel().getBlockState(p));
                }
            }
        });
    }

    /**
     * The crawl has a stretch only a crawling player fits, and its floor puts a player on their belly there and in
     * every cell that leads into it: the mouth, where a standing player would otherwise stop, and the drops.
     */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_placement", timeoutTicks = 4000)
    public static void theCrawlMakesAPlayerCrawl(GameTestHelper h) {
        withPlacedStack(h, 6, origins -> {
            int i = DescentLayout.pieces().indexOf(DescentLayout.piece("crawl").orElseThrow());
            int low = 0;
            for (BlockPos p : BlockPos.betweenClosed(origins.get(i), max(origins.get(i), DescentLayout.pieces().get(i)))) {
                var level = h.getLevel();
                if (!level.getBlockState(p).isAir() || level.getBlockState(p.above()).isAir()
                        || level.getBlockState(p.below()).isAir()) continue;
                low++;
                h.assertTrue(level.getBlockState(p.below()).is(ModBlocks.DESCENT_CRAWL_FLOOR.get()),
                        "a block-high cell at " + p + " stands on " + level.getBlockState(p.below()));
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos next = p.relative(side);
                    if (!level.getBlockState(next).isAir()) continue;
                    // The first floor within the one-block drop the hold reaches through; none is a drop out of the crawl.
                    BlockPos under = level.getBlockState(next.below()).isAir() ? next.below(2) : next.below();
                    BlockState floor = level.getBlockState(under);
                    h.assertTrue(floor.isAir() || floor.is(ModBlocks.DESCENT_CRAWL_FLOOR.get()),
                            "the way into the block-high cell at " + p + " stands on " + floor + " at " + under);
                }
            }
            h.assertTrue(low >= 6, "the crawl has " + low + " block-high cells");
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_placement", timeoutTicks = 4000)
    public static void noInstrumentStartsPlaying(GameTestHelper h) {
        withPlacedStack(h, 2, origins -> {
            List<DescentLayout.Piece> pieces = DescentLayout.pieces();
            int found = 0;
            for (int i = 0; i < pieces.size(); i++) {
                for (BlockPos p : BlockPos.betweenClosed(origins.get(i), max(origins.get(i), pieces.get(i)))) {
                    BlockState state = h.getLevel().getBlockState(p);
                    if (state.getBlock() instanceof DescentInstrumentBlock) {
                        found++;
                        h.assertTrue(!state.getValue(DescentInstrumentBlock.PLAYING), "playing at " + p);
                    }
                }
            }
            h.assertTrue(found == DescentEra.values().length, "placed " + found + " instruments");
        });
    }

    /** The site's slot shows the line in a world where Maeve has not escaped (the only kind until E11). */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_placement", timeoutTicks = 4000)
    public static void aPlacedSlotShowsTheLine(GameTestHelper h) {
        withPlacedStack(h, 3, origins -> {
            DescentLayout.Piece site = DescentLayout.pieces().getFirst();
            List<DescentSlotBlockEntity> slots = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(origins.getFirst(), max(origins.getFirst(), site))) {
                if (h.getLevel().getBlockEntity(p) instanceof DescentSlotBlockEntity slot) slots.add(slot);
            }
            h.assertTrue(slots.size() == 1, "the site holds one slot: " + slots.size());
            h.assertTrue(!slots.getFirst().isEmpty(), "the slot shows the line");
        });
    }

    /** Paintings re-check their wall and their neighbours every 100 ticks: every one must still hang after that. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_placement", timeoutTicks = 4000)
    public static void everyPaintingStaysHung(GameTestHelper h) {
        withPlacedStack(h, 4, 120, origins -> {
            List<DescentLayout.Piece> pieces = DescentLayout.pieces();
            int expected = 0;
            int hanging = 0;
            for (int i = 0; i < pieces.size(); i++) {
                DescentLayout.Piece piece = pieces.get(i);
                expected += piece.era().isPresent() ? 1 : 0;
                hanging += paintingsIn(h, origins.get(i), piece).size();
            }
            expected += 2;  // the 1816 portrait and chamber zero's scratches
            h.assertTrue(hanging == expected, "paintings still hung after their wall checks: " + hanging + " of " + expected);
        });
    }

    /** No air in the stack opens onto unplaced terrain: every open face of a piece meets another piece. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_placement", timeoutTicks = 4000)
    public static void theStackIsSealed(GameTestHelper h) {
        withPlacedStack(h, 5, 0, origins -> {
            List<DescentLayout.Piece> pieces = DescentLayout.pieces();
            List<String> open = new ArrayList<>();
            for (int i = 0; i < pieces.size(); i++) {
                BlockPos min = origins.get(i);
                BlockPos max = max(min, pieces.get(i));
                for (BlockPos p : BlockPos.betweenClosed(min, max)) {
                    if (!h.getLevel().getBlockState(p).isAir()) continue;
                    for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                        BlockPos out = p.relative(d);
                        if (inside(out, min, max) || inAnyPiece(out, origins, pieces)) continue;
                        if (i == 0 && d == net.minecraft.core.Direction.UP) continue;
                        open.add(pieces.get(i).id() + " " + p.subtract(min).toShortString() + " " + d);
                    }
                }
            }
            h.assertTrue(open.isEmpty(), "air open to the world: " + open);
        });
    }

    private static boolean inside(BlockPos p, BlockPos min, BlockPos max) {
        return p.getX() >= min.getX() && p.getY() >= min.getY() && p.getZ() >= min.getZ()
                && p.getX() <= max.getX() && p.getY() <= max.getY() && p.getZ() <= max.getZ();
    }

    private static boolean inAnyPiece(BlockPos p, List<BlockPos> origins, List<DescentLayout.Piece> pieces) {
        for (int i = 0; i < pieces.size(); i++) if (inside(p, origins.get(i), max(origins.get(i), pieces.get(i)))) return true;
        return false;
    }

    static BlockPos max(BlockPos min, DescentLayout.Piece piece) {
        return min.offset(piece.size()).offset(-1, -1, -1);
    }

    static List<Painting> paintingsIn(GameTestHelper h, BlockPos min, DescentLayout.Piece piece) {
        AABB box = AABB.encapsulatingFullBlocks(min, max(min, piece));
        return h.getLevel().getEntitiesOfClass(Painting.class, box.inflate(0.5),
                p -> box.contains(p.getPos().getCenter()));
    }

    /**
     * Places the stack well away from the test grid ({@code slot} keeps parallel tests apart), waits until its chunks
     * are loaded, runs {@code check}, then clears it.
     */
    static void withPlacedStack(GameTestHelper h, int slot, Consumer<List<BlockPos>> check) {
        withPlacedStack(h, slot, 0, check);
    }

    /** As above, running {@code check} {@code settle} ticks after placing. */
    static void withPlacedStack(GameTestHelper h, int slot, int settle, Consumer<List<BlockPos>> check) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        BlockPos top = new BlockPos(origin.getX() + 2048 + 96 * slot, 230, origin.getZ() - 1024);
        List<BlockPos> origins = DescentLayout.origins(top);
        Set<ChunkPos> chunks = chunks(origins);
        for (ChunkPos c : chunks) {
            level.setChunkForced(c.x, c.z, true);
            level.getChunk(c.x, c.z);  // generated now: a sprinted server's ticks outrun the generator's threads
        }
        h.startSequence()
                .thenWaitUntil(() -> {
                    for (ChunkPos c : chunks) {
                        h.assertTrue(level.hasChunk(c.x, c.z) && level.areEntitiesLoaded(c.toLong()), "waiting for chunk " + c);
                    }
                })
                .thenExecute(() -> h.assertTrue(DescentPlacer.place(level, top).equals(origins), "placed where the layout says"))
                .thenIdle(settle)
                .thenExecute(() -> {
                    try {
                        check.accept(origins);
                    } finally {
                        clear(level, origins);
                        for (ChunkPos c : chunks) level.setChunkForced(c.x, c.z, false);
                    }
                })
                .thenSucceed();
    }

    static Set<ChunkPos> chunks(List<BlockPos> origins) {
        Set<ChunkPos> out = new HashSet<>();
        List<DescentLayout.Piece> pieces = DescentLayout.pieces();
        for (int i = 0; i < pieces.size(); i++) {
            BlockPos min = origins.get(i);
            BlockPos max = max(min, pieces.get(i));
            for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++)
                for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) out.add(new ChunkPos(x, z));
        }
        return out;
    }

    static void clear(ServerLevel level, List<BlockPos> origins) {
        List<DescentLayout.Piece> pieces = DescentLayout.pieces();
        for (int i = 0; i < pieces.size(); i++) {
            BlockPos min = origins.get(i);
            BlockPos max = max(min, pieces.get(i));
            level.getEntities((Entity) null, AABB.encapsulatingFullBlocks(min, max).inflate(1),
                    e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
            for (BlockPos p : BlockPos.betweenClosed(min, max)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
    }

    private DescentPlacementGameTest() {
    }
}
