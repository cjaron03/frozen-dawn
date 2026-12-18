package com.frozendawn.defense;

import static com.frozendawn.defense.TrackerFixtures.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.GeothermalCoreBlockEntity;
import com.frozendawn.block.WallTrackerBlock;
import com.frozendawn.block.WallTrackerBlockEntity;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.power.PowerLinkRules;
import com.frozendawn.power.PowerNetworks;
import java.util.ArrayList;
import java.util.List;
import com.frozendawn.item.ProximityTrackerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WallTrackerGameTest {
    /** Long enough for the first grid allocation (every 20 ticks) and then a ping (every 40). */
    static final int POWERED_PING = 20 + TrackerScan.PING_TICKS + 2;
    static final BlockPos AT = new BlockPos(4, 4, 4);

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "wall_tracker", timeoutTicks = 300)
    public static void theWallTrackerSignalsByDistance(GameTestHelper h) {
        var tracker = h.absolutePos(AT);
        ready(h, s -> s.thenExecute(() -> { placeTracker(h, AT); power(h, tracker, 10); })
                .thenExecuteAfter(POWERED_PING, () -> {
                    var be = entity(h, tracker);
                    h.assertTrue(be.powered(), "The tracker is on the grid: " + PowerNetworks.monitorReading(h.getLevel(), tracker));
                    h.assertTrue(be.signal() == 0 && !active(h, tracker), "No mover: signal 0, not active");
                    walker(h, EntityType.PIG, 4.5, 4.5, 16.5);  // 12 blocks south of the lens
                }).thenExecuteAfter(TrackerScan.PING_TICKS + 2, () -> {
                    var be = entity(h, tracker);
                    h.assertTrue(be.signal() == 8, "Twelve blocks gives 15 - floor(12 * 15 / 24) = 8, not " + be.signal());
                    h.assertTrue(active(h, tracker), "A blip makes it active");
                    h.assertTrue(be.nearest().isPresent() && Math.abs(be.nearest().getAsDouble() - 12) < 0.2, "It keeps the nearest distance");
                    h.assertTrue(h.getLevel().getBestNeighborSignal(h.absolutePos(new BlockPos(4, 4, 5))) == 8,
                            "The block beside it reads the signal");
                }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "wall_tracker", timeoutTicks = 400)
    public static void theWallTrackerSeesAWalkingPlayer(GameTestHelper h) {
        var tracker = h.absolutePos(AT);
        ready(h, s -> s.thenExecute(() -> { placeTracker(h, AT); power(h, tracker, 10); })
                .thenExecute(() -> pacer(h, 4.5, 16.5, POWERED_PING + 2 * TrackerScan.PING_TICKS))  // 12 blocks south
                .thenExecuteAfter(POWERED_PING + TrackerScan.PING_TICKS, () -> {
                    var be = entity(h, tracker);
                    h.assertTrue(be.powered(), "The tracker is on the grid: " + PowerNetworks.monitorReading(h.getLevel(), tracker));
                    h.assertTrue(active(h, tracker) && be.signal() == 8, "A walking player blips: signal 8, not " + be.signal());
                }).thenExecuteAfter(3 * TrackerScan.PING_TICKS, () ->
                        h.assertTrue(!active(h, tracker), "Once the player stands still, it stops blipping"))
                .thenSucceed());
    }

    /**
     * A mob in a chunk that does not tick its entities keeps whatever step it last took: it is not moving. A wall tracker
     * ticks in such a chunk at the edge of the loaded area and must not blip on it forever. An unloaded chunk stands in.
     */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "wall_tracker")
    public static void aMobWhoseChunkDoesNotTickIsStill(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(AT);
        var at = origin.offset(-4000, 0, -4000);
        h.assertTrue(!level.isPositionEntityTicking(at), "The far chunk does not tick entities");
        var pig = EntityType.PIG.create(level);
        pig.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        pig.xo -= 0.2;  // frozen mid-stride
        var blips = TrackerScan.blips(ProximityTrackerItem.movers(List.of(pig)), pig.position().add(4, 0, 0), null, 360,
                WallTrackerBlockEntity.RANGE);
        h.assertTrue(blips.isEmpty(), "A mob that is not ticking is not moving");
        ready(h, s -> s.thenExecute(() -> {
            // Control: the same step where entities tick is a blip.
            pig.moveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
            pig.xo -= 0.2;
            h.assertTrue(level.isPositionEntityTicking(origin), "The test area ticks entities");
            h.assertTrue(TrackerScan.blips(ProximityTrackerItem.movers(List.of(pig)), pig.position().add(4, 0, 0), null, 360,
                    WallTrackerBlockEntity.RANGE).size() == 1, "A ticking mob's step is a blip");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "wall_tracker", timeoutTicks = 300)
    public static void theWallTrackerNeedsPower(GameTestHelper h) {
        var tracker = h.absolutePos(AT);
        ready(h, s -> s.thenExecute(() -> {
            placeTracker(h, AT);
            power(h, tracker, 0);
            walker(h, EntityType.PIG, 4.5, 4.5, 12.5);
        }).thenExecuteAfter(POWERED_PING + TrackerScan.PING_TICKS, () -> {
            var be = entity(h, tracker);
            h.assertTrue(!be.powered() && be.signal() == 0 && be.nearest().isEmpty(), "With no supply, a walking pig gives no signal");
            h.assertTrue(!active(h, tracker) && !h.getLevel().getBlockState(tracker).getValue(WallTrackerBlock.POWERED),
                    "and the lens stays dark");
            h.assertTrue(WallTrackerBlockEntity.WATTS == 1000 && WallTrackerBlockEntity.RANGE == 24, "1 kW, 24 blocks");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "wall_tracker", timeoutTicks = 360)
    public static void theWallTrackerPingsOnTheClock(GameTestHelper h) {
        var tracker = h.absolutePos(AT);
        List<Long> changes = new ArrayList<>();
        int[] last = {-1};
        ready(h, s -> s.thenExecute(() -> { placeTracker(h, AT); power(h, tracker, 10); })
                .thenExecuteAfter(POWERED_PING, () -> {
                    walker(h, EntityType.PIG, 4.5, 4.5, 10.5);
                    h.startSequence().thenExecuteFor(100_000, () -> {
                        if (!(h.getLevel().getBlockEntity(tracker) instanceof WallTrackerBlockEntity be)) return;
                        int seen = be.signal() * 2 + (active(h, tracker) ? 1 : 0);
                        if (last[0] >= 0 && seen != last[0]) changes.add(h.getLevel().getGameTime());
                        last[0] = seen;
                    });
                }).thenExecuteAfter(3 * TrackerScan.PING_TICKS, () -> {
                    h.assertTrue(!changes.isEmpty(), "The pig showed up");
                    h.assertTrue(changes.stream().allMatch(TrackerScan::isPing), "State changes only on ping ticks: " + changes);
                }).thenSucceed());
    }

    static void placeTracker(GameTestHelper h, BlockPos relative) {
        h.setBlock(relative.below(), Blocks.STONE);
        h.setBlock(relative, ModBlocks.WALL_TRACKER.get().defaultBlockState()
                .setValue(WallTrackerBlock.FACE, AttachFace.FLOOR).setValue(WallTrackerBlock.FACING, Direction.SOUTH));
    }

    /** A geothermal core two blocks west, linked straight to the device, at share percent of 20 kW. */
    static BlockPos power(GameTestHelper h, BlockPos device, int share) {
        var core = device.west(2);
        h.getLevel().setBlock(core, ModBlocks.GEOTHERMAL_CORE.get().defaultBlockState(), 3);
        ((GeothermalCoreBlockEntity) h.getLevel().getBlockEntity(core)).setPowerShare(share);
        h.assertTrue(PowerNetworks.link(h.getLevel(), core, device) == PowerLinkRules.Result.OK, "Linked to the core");
        return core;
    }

    static WallTrackerBlockEntity entity(GameTestHelper h, BlockPos pos) {
        return (WallTrackerBlockEntity) h.getLevel().getBlockEntity(pos);
    }

    static boolean active(GameTestHelper h, BlockPos pos) {
        return h.getLevel().getBlockState(pos).getValue(WallTrackerBlock.ACTIVE);
    }
}
