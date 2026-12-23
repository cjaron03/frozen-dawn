package com.frozendawn.defense;

import static com.frozendawn.defense.TrackerFixtures.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.item.PowerCellItem;
import com.frozendawn.item.ProximityTrackerItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TrackerTouchesGameTest {
    static final int FULL = PowerCellItem.CAPACITY_JOULES;
    static final BlockPos CORE = new BlockPos(10, 4, 0);
    static final String SIGNALS_MOVING = "signals_moving", GAME_OVER_MAN = "game_over_man";

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "tracker_snow", timeoutTicks = 600)
    public static void snowAddsNoiseButNoAdvancement(GameTestHelper h) {
        var level = h.getLevel();
        boolean wasRaining = level.isRaining();
        var p = holder(h, 10.5, 10.5, 0, FULL);
        List<Integer> sizes = new ArrayList<>();
        ready(h, s -> s.thenExecute(() -> {
            var from = h.absolutePos(BlockPos.ZERO);
            var to = h.absolutePos(new BlockPos(20, 15, 20));
            run(h, "fillbiome " + from.getX() + " " + from.getY() + " " + from.getZ() + " " + to.getX() + " " + to.getY() + " "
                    + to.getZ() + " minecraft:snowy_plains");
            level.setWeatherParameters(0, 12_000, true, false);
            level.setRainLevel(1);
        }).thenExecuteFor(12 * TrackerScan.PING_TICKS, () -> {
            level.setRainLevel(1);
            p.getInventory().tick();
            if (!TrackerScan.isPing(level.getGameTime())) return;
            var ping = ProximityTrackerItem.ping(level, p);
            h.assertTrue(ProximityTrackerItem.snowing(level, p.blockPosition()), "It snows at the holder");
            h.assertTrue(ping.shown().size() <= 2 && ping.shown().stream().allMatch(TrackerScan.Blip::noise),
                    "No movers: up to two blips, all noise: " + ping.shown());
            sizes.add(ping.shown().size());
        }).thenExecute(() -> {
            h.assertTrue(sizes.stream().anyMatch(n -> n > 0), "Snow showed some noise over the pings: " + sizes);
            h.assertTrue(!granted(p, SIGNALS_MOVING) && !granted(p, GAME_OVER_MAN), "Noise earns no advancement");
            if (!wasRaining) { level.setWeatherParameters(0, 0, false, false); level.setRainLevel(0); }
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "tracker_stillpoint", timeoutTicks = 1200)
    public static void theStillpointDropsBlips(GameTestHelper h) {
        var level = h.getLevel();
        var p = holder(h, 10.5, 2.5, 0, FULL);
        int[] seen = {0, 0};  // {unglitched, shown}
        ready(h, s -> s.thenExecute(() -> {
            // On the slot's centre line, so it stays more than 24 blocks from the next test's holder, and gone after.
            h.setBlock(CORE, ModBlocks.INERT_CONVERGENCE_CORE.get());
            afterwards(h, () -> level.removeBlock(h.absolutePos(CORE), false));
            for (int i = 0; i < 4; i++) walker(h, EntityType.PIG, 5.5 + 3 * i, 4, 12.5 + (i % 2) * 3);
        }).thenIdle(2).thenExecuteFor(20 * TrackerScan.PING_TICKS + 1, () -> {
            p.getInventory().tick();
            if (!TrackerScan.isPing(level.getGameTime())) return;
            var ping = ProximityTrackerItem.ping(level, p);
            h.assertTrue(ping.glitch(), "Beside a Stillpoint core the ping glitches");
            int all = TrackerScan.blips(ProximityTrackerItem.movers(level, p, TrackerMode.SCAN.range()), p.position(),
                    p.getLookAngle(), TrackerMode.SCAN.arcDegrees(), TrackerMode.SCAN.range()).size();
            h.assertTrue(all == 4, "Four walking pigs in the arc, not " + all);
            seen[0] += all;
            seen[1] += ping.real().size();
        }).thenExecute(() -> {
            double dropped = 1 - (double) seen[1] / seen[0];
            h.assertTrue(seen[0] >= 80 && dropped >= 0.3 && dropped <= 0.7, "Between 30% and 70% dropped, not " + dropped + " of " + seen[0]);
        }).thenSucceed());
    }

    /** The owner, 2026-12-22: "iron golems do not show up on the tracker?" Theirs is among the slowest strolls there are. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "tracker_stroll", timeoutTicks = 400)
    public static void aStrollingGolemShows(GameTestHelper h) {
        var golem = new IronGolem[1];
        var steps = new ArrayList<Double>();
        ready(h, s -> s.thenExecute(() -> {
            for (var pos : BlockPos.betweenClosed(4, 3, 9, 18, 3, 11)) h.setBlock(pos, Blocks.STONE);
            golem[0] = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(5.5, 4, 10.5));
        }).thenIdle(5).thenExecute(() -> {
            var to = h.absoluteVec(new Vec3(16.5, 4, 10.5));
            h.assertTrue(golem[0].getNavigation().moveTo(to.x, to.y, to.z, 0.6), "It has a path, at the speed vanilla strolls it");
        }).thenIdle(40).thenExecuteFor(40, () -> {
            var mover = ProximityTrackerItem.movers(List.of((Entity) golem[0]));
            steps.add(mover.get(0).pos().distanceTo(mover.get(0).lastPos()));
            h.assertTrue(TrackerScan.blips(mover, golem[0].position(), null, 360, 32).size() == 1,
                    "A golem strolling " + steps.get(steps.size() - 1) + " blocks a tick shows");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "tracker_signals", timeoutTicks = 400)
    public static void signalsMovingNeedsNoSight(GameTestHelper h) {
        var level = h.getLevel();
        var p = holder(h, 10.5, 2.5, 0, FULL);
        ready(h, s -> s.thenExecute(() -> walker(h, EntityType.PIG, 10.5, 4, 6.5))  // four blocks ahead
                .thenExecuteFor(2 * TrackerScan.PING_TICKS + 1, () -> p.getInventory().tick())
                .thenExecute(() -> {
                    h.assertTrue(!granted(p, SIGNALS_MOVING), "A mover four blocks away in plain sight earns nothing");
                    for (int x = 7; x <= 14; x++) for (int y = 3; y <= 8; y++) h.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
                }).thenExecuteFor(2 * TrackerScan.PING_TICKS + 1, () -> p.getInventory().tick())
                .thenExecute(() -> h.assertTrue(granted(p, SIGNALS_MOVING), "The same mover behind stone earns Signal's Moving"))
                .thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "tracker_crowd", timeoutTicks = 400)
    public static void gameOverManCountsNine(GameTestHelper h) {
        var p = holder(h, 10.5, 2.5, 0, FULL);
        ready(h, s -> s.thenExecute(() -> {
            for (int i = 0; i < 8; i++) walker(h, EntityType.PIG, 4.5 + 3 * (i % 4), 4, 9.5 + 4 * (i / 4));
        }).thenExecuteFor(2 * TrackerScan.PING_TICKS + 1, () -> p.getInventory().tick())
                .thenExecute(() -> {
                    h.assertTrue(ProximityTrackerItem.ping(h.getLevel(), p).real().size() == 8, "Eight blips");
                    h.assertTrue(!granted(p, GAME_OVER_MAN), "Eight blips earn nothing");
                    walker(h, EntityType.PIG, 10.5, 4, 18.5);
                }).thenExecuteFor(2 * TrackerScan.PING_TICKS + 1, () -> p.getInventory().tick())
                .thenExecute(() -> h.assertTrue(granted(p, GAME_OVER_MAN), "Nine earn Game Over, Man"))
                .thenSucceed());
    }

    static boolean granted(ServerPlayer player, String name) {
        var holder = player.getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, name));
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    /** Runs once the test passes or fails, so nothing it leaves glitches a later test nearby. */
    static void afterwards(GameTestHelper h, Runnable cleanup) {
        h.testInfo.addListener(new GameTestListener() {
            public void testStructureLoaded(GameTestInfo info) { }
            public void testPassed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            public void testFailed(GameTestInfo info, GameTestRunner runner) { cleanup.run(); }
            public void testAddedForRerun(GameTestInfo old, GameTestInfo next, GameTestRunner runner) { }
        });
    }

    static void run(GameTestHelper h, String command) {
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(h.getLevel())
                .withPermission(4).withSuppressedOutput(), command);
    }
}
