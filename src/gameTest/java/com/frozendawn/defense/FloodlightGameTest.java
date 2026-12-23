package com.frozendawn.defense;

import static com.frozendawn.defense.TrackerFixtures.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.FloodlightBlock;
import com.frozendawn.block.GeothermalCoreBlockEntity;
import com.frozendawn.block.WallTrackerBlock;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.power.PowerLinkRules;
import com.frozendawn.power.PowerNetworks;
import com.frozendawn.world.HeadlampBeam;
import com.frozendawn.world.ReadyChunks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FloodlightGameTest {
    /**
     * The light hangs on the north wall of the structure and shines south, past the structure's far edge. Tests in a
     * batch stand 26 blocks apart along x, so a beam along x would reach the next test's tunnel.
     */
    static final BlockPos LIGHT = new BlockPos(10, 4, 1);
    static final BlockPos TRACKER = new BlockPos(16, 4, 10);
    static final int TUNNEL = 32;

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "floodlight", timeoutTicks = 400)
    public static void theFloodlightLightsTwentyFourBlocks(GameTestHelper h) {
        var light = h.absolutePos(LIGHT);
        ready(h, s -> s.thenExecute(() -> forceTunnel(h, light)).thenWaitUntil(() -> tunnelReady(h, light))
                .thenExecute(() -> { placeLight(h, false); power(h, light, 10); })
                .thenExecuteAfter(45, () -> {
                    h.assertTrue(h.getLevel().getBlockState(light).getValue(FloodlightBlock.LIT), "An enabled, powered floodlight is lit");
                    var beam = beam(h, light);
                    h.assertTrue(!beam.isEmpty(), "It lays a beam");
                    double eye = eye(h, light).z;
                    h.assertTrue(beam.stream().allMatch(p -> p.getCenter().z - eye <= FloodlightBlock.RANGE + 0.5),
                            "No beam light past 24 blocks: " + beam);
                    var at20 = BlockPos.containing(eye(h, light).add(0, 0, 20));
                    var state = h.getLevel().getBlockState(at20);
                    h.assertTrue(state.is(ModBlocks.HELD_LANTERN_LIGHT) && state.getValue(LightBlock.LEVEL) >= 9,
                            "Light at least 9 twenty blocks out, not " + state);
                    h.assertTrue(PowerNetworks.monitorReading(h.getLevel(), light).demandWatts() == FloodlightBlock.WATTS, "It draws 400 W lit");
                }).thenExecute(() -> unforceTunnel(h, light)).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "floodlight", timeoutTicks = 400)
    public static void theFloodlightCleansUp(GameTestHelper h) {
        var light = h.absolutePos(LIGHT);
        GeothermalCoreBlockEntity[] core = new GeothermalCoreBlockEntity[1];
        ready(h, s -> s.thenExecute(() -> forceTunnel(h, light)).thenWaitUntil(() -> tunnelReady(h, light))
                .thenExecute(() -> { placeLight(h, false); core[0] = core(h, power(h, light, 10)); })
                .thenExecuteAfter(45, () -> h.assertTrue(!beam(h, light).isEmpty(), "Lit first"))
                .thenExecute(() -> toggle(h, light, FloodlightBlock.ENABLED))
                .thenExecuteAfter(3, () -> h.assertTrue(beam(h, light).isEmpty(), "Disabled: no beam light remains"))
                .thenExecute(() -> toggle(h, light, FloodlightBlock.ENABLED))
                .thenExecuteAfter(45, () -> h.assertTrue(!beam(h, light).isEmpty(), "Enabled again: lit"))
                .thenExecute(() -> core[0].setPowerShare(0))
                .thenExecuteAfter(45, () -> h.assertTrue(beam(h, light).isEmpty(), "Unpowered: no beam light remains"))
                .thenExecute(() -> core[0].setPowerShare(10))
                .thenExecuteAfter(45, () -> h.assertTrue(!beam(h, light).isEmpty(), "Powered again: lit"))
                .thenExecute(() -> h.getLevel().destroyBlock(light, false))
                .thenExecuteAfter(3, () -> h.assertTrue(beam(h, light).isEmpty(), "Broken: no beam light remains"))
                .thenExecute(() -> unforceTunnel(h, light)).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "floodlight", timeoutTicks = 500)
    public static void sentinelFollowsAnActiveTracker(GameTestHelper h) {
        var light = h.absolutePos(LIGHT);
        var tracker = h.absolutePos(TRACKER);
        List<long[]> events = new ArrayList<>();  // {gameTime, trackerActive, lightLit}
        Mob[] pig = new Mob[1];
        ready(h, s -> s.thenExecute(() -> {
            placeLight(h, true);
            placeTracker(h, TRACKER);
            var core = power(h, light, 10);
            h.assertTrue(PowerNetworks.link(h.getLevel(), core, tracker) == PowerLinkRules.Result.OK, "Tracker on the light's network");
            h.startSequence().thenExecuteFor(100_000, () -> record(h, tracker, light, events));
        }).thenExecuteAfter(WallTrackerGameTest.POWERED_PING + TrackerScan.PING_TICKS, () -> {
            h.assertTrue(!lit(h, light), "A Sentinel floodlight is out while the tracker is quiet");
            h.assertTrue(PowerNetworks.monitorReading(h.getLevel(), light).demandWatts() == 1000, "and draws nothing: only the tracker's 1 kW");
            pig[0] = walker(h, EntityType.PIG, 16.5, 4.5, 16.5);
        }).thenWaitUntil(() -> h.assertTrue(lit(h, light), "Lit once the tracker sees the pig"))
                .thenExecute(() -> {
                    record(h, tracker, light, events);  // this tick, before the recorder's own turn
                    long active = firstChange(events, 1, true), on = firstChange(events, 2, true);
                    h.assertTrue(active >= 0 && on - active <= 20, "Lit within 20 ticks of the tracker going active: " + active + " -> " + on);
                    pig[0].discard();
                }).thenWaitUntil(() -> h.assertTrue(!lit(h, light), "Out once the tracker goes quiet"))
                .thenExecute(() -> {
                    record(h, tracker, light, events);  // this tick, before the recorder's own turn
                    long quiet = firstChange(events, 1, false), off = firstChange(events, 2, false);
                    h.assertTrue(quiet >= 0 && off >= quiet && off - quiet <= TrackerScan.PING_TICKS + 20,
                            "Out within a ping and 20 ticks: " + quiet + " -> " + off + " " + changes(events));
                }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "floodlight_release", timeoutTicks = 400)
    public static void aBrokenTrackerReleasesItsLight(GameTestHelper h) {
        var light = h.absolutePos(LIGHT);
        var tracker = h.absolutePos(TRACKER);
        ready(h, s -> s.thenExecute(() -> {
            placeLight(h, true);
            placeTracker(h, TRACKER);
            var core = power(h, light, 10);
            h.assertTrue(PowerNetworks.link(h.getLevel(), core, tracker) == PowerLinkRules.Result.OK, "Tracker on the light's network");
            walker(h, EntityType.PIG, 16.5, 4.5, 16.5);
        }).thenWaitUntil(() -> h.assertTrue(lit(h, light), "Lit once the tracker sees the pig")).thenExecute(() -> {
            h.getLevel().destroyBlock(tracker, false);
            var state = h.getLevel().getBlockState(light);
            h.assertTrue(!state.getValue(FloodlightBlock.ALERT) && !state.getValue(FloodlightBlock.LIT), "Out in the tick its tracker breaks");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "floodlight", timeoutTicks = 400)
    public static void sentinelIgnoresAnotherNetwork(GameTestHelper h) {
        var light = h.absolutePos(LIGHT);
        var tracker = h.absolutePos(TRACKER);
        ready(h, s -> s.thenExecute(() -> {
            placeLight(h, true);
            placeTracker(h, TRACKER);
            power(h, light, 10);
            power(h, tracker, 10);  // its own core: a second network
            walker(h, EntityType.PIG, 16.5, 4.5, 16.5);
        }).thenExecuteAfter(WallTrackerGameTest.POWERED_PING + TrackerScan.PING_TICKS + 2, () ->
            h.assertTrue(h.getLevel().getBlockState(tracker).getValue(WallTrackerBlock.ACTIVE), "The other network's tracker is active")
        ).thenExecuteFor(60, () ->
            h.assertTrue(!lit(h, light), "A tracker on another network never lights it")
        ).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "floodlight", timeoutTicks = 100)
    public static void theHeadlampKeepsItsRange(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            var eye = h.absolutePos(new BlockPos(1, 6, 10)).getCenter();
            var headlamp = HeadlampBeam.project(h.getLevel(), eye, new Vec3(1, 0, 0));
            h.assertTrue(!headlamp.isEmpty() && headlamp.keySet().stream().allMatch(p -> p.getCenter().distanceTo(eye) <= HeadlampBeam.RANGE + 1),
                    "The headlamp beam stops at 16: " + headlamp);
            h.assertTrue(headlamp.containsValue(9), "and still fades to 9 at its end");
            h.assertTrue(headlamp.equals(HeadlampBeam.project(h.getLevel(), eye, new Vec3(1, 0, 0), HeadlampBeam.RANGE)),
                    "The range overload at 16 is the same beam");
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    static void placeLight(GameTestHelper h, boolean sentinel) {
        h.setBlock(LIGHT.north(), Blocks.STONE);
        h.setBlock(LIGHT, ModBlocks.FLOODLIGHT.get().defaultBlockState().setValue(FloodlightBlock.FACE, AttachFace.WALL)
                .setValue(FloodlightBlock.FACING, Direction.SOUTH).setValue(FloodlightBlock.SENTINEL, sentinel));
    }

    static void placeTracker(GameTestHelper h, BlockPos relative) {
        WallTrackerGameTest.placeTracker(h, relative);
    }

    static BlockPos power(GameTestHelper h, BlockPos device, int share) {
        var core = device.west(2);
        h.getLevel().setBlock(core, ModBlocks.GEOTHERMAL_CORE.get().defaultBlockState(), 3);
        core(h, core).setPowerShare(share);
        h.assertTrue(PowerNetworks.link(h.getLevel(), core, device) == PowerLinkRules.Result.OK, "Linked to the core");
        return core;
    }

    static GeothermalCoreBlockEntity core(GameTestHelper h, BlockPos core) {
        return (GeothermalCoreBlockEntity) h.getLevel().getBlockEntity(core);
    }

    static void toggle(GameTestHelper h, BlockPos light, net.minecraft.world.level.block.state.properties.BooleanProperty property) {
        var state = h.getLevel().getBlockState(light);
        FloodlightBlock.toggle(h.getLevel(), light, state, property);
    }

    static boolean lit(GameTestHelper h, BlockPos light) {
        var state = h.getLevel().getBlockState(light);
        return state.is(ModBlocks.FLOODLIGHT) && state.getValue(FloodlightBlock.LIT);
    }

    static Vec3 eye(GameTestHelper h, BlockPos light) {
        return FloodlightBlock.eye(light, ModBlocks.FLOODLIGHT.get().defaultBlockState()
                .setValue(FloodlightBlock.FACE, AttachFace.WALL).setValue(FloodlightBlock.FACING, Direction.SOUTH));
    }

    /** Every beam light along the tunnel south of the light. */
    static List<BlockPos> beam(GameTestHelper h, BlockPos light) {
        var found = new ArrayList<BlockPos>();
        for (int ahead = 1; ahead <= TUNNEL; ahead++) for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            var p = light.offset(dx, dy, ahead);
            if (h.getLevel().getBlockState(p).is(ModBlocks.HELD_LANTERN_LIGHT)) found.add(p);
        }
        return found;
    }

    /** The tunnel runs past the structure's edge, whose chunks the test would otherwise not hold loaded. */
    static void forceTunnel(GameTestHelper h, BlockPos light) {
        for (int dz = 0; dz <= TUNNEL; dz += 8) {
            var chunk = new ChunkPos(light.south(dz));
            h.getLevel().setChunkForced(chunk.x, chunk.z, true);
        }
    }

    static void unforceTunnel(GameTestHelper h, BlockPos light) {
        var inside = h.getBounds();
        for (int dz = 0; dz <= TUNNEL; dz += 8) {
            var p = light.south(dz);
            if (inside.contains(p.getX(), inside.minY, p.getZ())) continue;
            var chunk = new ChunkPos(p);
            h.getLevel().setChunkForced(chunk.x, chunk.z, false);
        }
    }

    static void tunnelReady(GameTestHelper h, BlockPos light) {
        h.assertTrue(ReadyChunks.ready(h.getLevel(), light.south(TUNNEL)), "Waiting for the tunnel's far chunk");
    }

    static void record(GameTestHelper h, BlockPos tracker, BlockPos light, List<long[]> events) {
        var trackerState = h.getLevel().getBlockState(tracker);
        var lightState = h.getLevel().getBlockState(light);
        if (!trackerState.is(ModBlocks.WALL_TRACKER) || !lightState.is(ModBlocks.FLOODLIGHT)) return;
        events.add(new long[]{h.getLevel().getGameTime(), trackerState.getValue(WallTrackerBlock.ACTIVE) ? 1 : 0,
                lightState.getValue(FloodlightBlock.LIT) ? 1 : 0});
    }

    static String changes(List<long[]> events) {
        var out = new StringBuilder();
        for (int i = 0; i < events.size(); i++)
            if (i == 0 || events.get(i)[1] != events.get(i - 1)[1] || events.get(i)[2] != events.get(i - 1)[2])
                out.append(java.util.Arrays.toString(events.get(i)));
        return out + " last=" + java.util.Arrays.toString(events.get(events.size() - 1));
    }

    /** The game time at which the given column first took the value after holding the other one, or -1. */
    static long firstChange(List<long[]> events, int column, boolean to) {
        long want = to ? 1 : 0;
        for (int i = 1; i < events.size(); i++)
            if (events.get(i)[column] == want && events.get(i - 1)[column] != want) return events.get(i)[0];
        return -1;
    }
}
