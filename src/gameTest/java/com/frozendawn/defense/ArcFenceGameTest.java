package com.frozendawn.defense;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFencePostBlockEntity;
import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.block.GeothermalCoreBlockEntity;
import com.frozendawn.gametest.GameTestPacing;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.power.PowerLinkRules;
import com.frozendawn.power.PowerNetworks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Arc Fence's spans on the grid: Rulings 1 to 4 of docs/arc-fence-plan.md. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcFenceGameTest {
    /** Past the first grid allocation (every 20 ticks) and the post's next tick, with room to spare. */
    static final int FIRST_LIVE = 45;
    static final int Y = 4, Z = 4;

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence", timeoutTicks = 300)
    public static void aPoweredSpanGoesLive(GameTestHelper h) {
        var core = h.absolutePos(new BlockPos(4, Y, 8));
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 7);
            supply(h, core, 10, post(h, 2), post(h, 7));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            for (int x = 3; x <= 6; x++) h.assertTrue(live(h, x), "Wire at x " + x + " is live: " + reading(h, 2));
            h.assertTrue(postEntity(h, 2).paid() && postEntity(h, 7).paid(), "Both posts are paid");
            h.getLevel().setBlock(core, Blocks.AIR.defaultBlockState(), 3);
        }).thenExecuteAfter(25, () -> {
            for (int x = 3; x <= 6; x++) h.assertTrue(!live(h, x), "With the supply gone, wire at x " + x + " is dead");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence", timeoutTicks = 300)
    public static void aWetSpanIsDead(GameTestHelper h) {
        var core = h.absolutePos(new BlockPos(7, Y, 10));
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 7);
            fence(h, 7, 12);
            supply(h, core, 10, post(h, 2), post(h, 7), post(h, 12));
            // A water source in a stone cup, open only to the wire at x 4.
            h.setBlock(new BlockPos(4, Y - 1, Z + 1), Blocks.STONE);
            h.setBlock(new BlockPos(3, Y, Z + 1), Blocks.STONE);
            h.setBlock(new BlockPos(5, Y, Z + 1), Blocks.STONE);
            h.setBlock(new BlockPos(4, Y, Z + 2), Blocks.STONE);
            h.setBlock(new BlockPos(4, Y, Z + 1), Blocks.WATER);
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            for (int x = 3; x <= 6; x++) h.assertTrue(!live(h, x), "The wet span stays dead at x " + x);
            for (int x = 8; x <= 11; x++) h.assertTrue(live(h, x), "The span past the next post is live at x " + x);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence", timeoutTicks = 300)
    public static void aLongSpanIsDead(GameTestHelper h) {
        var core = h.absolutePos(new BlockPos(10, Y, 8));
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 1, 19);  // 17 wires
            supply(h, core, 10, post(h, 1), post(h, 19));
        }).thenExecuteAfter(FIRST_LIVE + 20, () -> {
            for (int x = 2; x <= 18; x++) h.assertTrue(!live(h, x), "Seventeen wires never go live, x " + x);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence", timeoutTicks = 300)
    public static void aTangleStopsAtTheCap(GameTestHelper h) {
        var core = h.absolutePos(new BlockPos(2, Y, 8));
        List<BlockPos> wires = new ArrayList<>();
        ready(h, s -> s.thenExecute(() -> {
            h.setBlock(new BlockPos(2, Y, Z), ModBlocks.ARC_FENCE_POST.get());
            for (int x = 3; x < 13; x++) for (int y = Y; y < Y + 10; y++) {
                var p = new BlockPos(x, y, Z);
                h.setBlock(p, ModBlocks.ARC_FENCE_WIRE.get());
                wires.add(p);
            }
            supply(h, core, 10, post(h, 2));
        }).thenExecuteAfter(FIRST_LIVE + 20, () -> {
            var span = ArcFenceSpans.find(p -> h.getLevel().getBlockState(p).getBlock() instanceof ArcFenceWireBlock,
                    p -> h.getLevel().getBlockEntity(p) instanceof ArcFencePostBlockEntity, h.absolutePos(wires.get(0)),
                    ArcFenceSpans.CAP);
            h.assertTrue(span.capped() && span.wires().size() == ArcFenceSpans.CAP, "The search stops at 64: " + span.wires().size());
            for (var p : wires) h.assertTrue(!h.getBlockState(p).getValue(ArcFenceWireBlock.LIVE), "100 wires stay dead at " + p);
            h.assertTrue(!postEntity(h, 2).wantsPower(), "A post on nothing but a tangle draws nothing");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence", timeoutTicks = 300)
    public static void eachPostDrawsFiveHundred(GameTestHelper h) {
        var core = h.absolutePos(new BlockPos(4, Y, 8));
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 7);
            supply(h, core, 10, post(h, 2), post(h, 7));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(ArcFencePostBlockEntity.WATTS == 500 && ArcFencePostBlockEntity.PULSE_WATTS == 1000, "500 W a post, 1 kW a shock");
            int demand = PowerNetworks.monitorReading(h.getLevel(), core).demandWatts();
            h.assertTrue(demand == 1000, "Two posts draw 1000 W between them, not " + demand);
            h.assertTrue(live(h, 4), "and the span is live");
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    static void ready(GameTestHelper h, Consumer<GameTestSequence> body) {
        GameTestPacing.whenTicking(h, () -> body.accept(h.startSequence()));
    }

    /** Posts at x0 and x1 on the line (y Y, z Z), wire between them. */
    static void fence(GameTestHelper h, int x0, int x1) {
        h.setBlock(new BlockPos(x0, Y, Z), ModBlocks.ARC_FENCE_POST.get());
        h.setBlock(new BlockPos(x1, Y, Z), ModBlocks.ARC_FENCE_POST.get());
        for (int x = x0 + 1; x < x1; x++) h.setBlock(new BlockPos(x, Y, Z), ModBlocks.ARC_FENCE_WIRE.get());
    }

    static BlockPos post(GameTestHelper h, int x) {
        return h.absolutePos(new BlockPos(x, Y, Z));
    }

    /** A geothermal core at share percent of 20 kW, linked straight to each post. */
    static void supply(GameTestHelper h, BlockPos core, int share, BlockPos... posts) {
        h.getLevel().setBlock(core, ModBlocks.GEOTHERMAL_CORE.get().defaultBlockState(), 3);
        ((GeothermalCoreBlockEntity) h.getLevel().getBlockEntity(core)).setPowerShare(share);
        for (var post : posts)
            h.assertTrue(PowerNetworks.link(h.getLevel(), core, post) == PowerLinkRules.Result.OK, "Linked to the post at " + post);
    }

    static boolean live(GameTestHelper h, int x) {
        return h.getBlockState(new BlockPos(x, Y, Z)).getValue(ArcFenceWireBlock.LIVE);
    }

    static ArcFencePostBlockEntity postEntity(GameTestHelper h, int x) {
        return (ArcFencePostBlockEntity) h.getLevel().getBlockEntity(post(h, x));
    }

    static String reading(GameTestHelper h, int x) {
        return String.valueOf(PowerNetworks.monitorReading(h.getLevel(), post(h, x)));
    }
}
