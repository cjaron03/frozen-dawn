package com.frozendawn.defense;

import static com.frozendawn.defense.ArcFenceGameTest.FIRST_LIVE;
import static com.frozendawn.defense.ArcFenceGameTest.Y;
import static com.frozendawn.defense.ArcFenceGameTest.Z;
import static com.frozendawn.defense.ArcFenceGameTest.fence;
import static com.frozendawn.defense.ArcFenceGameTest.live;
import static com.frozendawn.defense.ArcFenceGameTest.post;
import static com.frozendawn.defense.ArcFenceGameTest.postEntity;
import static com.frozendawn.defense.ArcFenceGameTest.ready;
import static com.frozendawn.defense.ArcFenceGameTest.supply;
import static com.frozendawn.defense.ArcFenceShockGameTest.poweredFence;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFencePostBlock;
import com.frozendawn.block.ArcFencePostBlockEntity;
import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.block.FloodlightBlock;
import com.frozendawn.block.GeothermalCoreBlockEntity;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.power.PowerLinkRules;
import com.frozendawn.power.PowerNetworks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Arc Fence's fault lights and alarm: Rulings 8 and 9 of docs/base-defense-plan.md. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcFenceAlarmGameTest {
    private static final BlockPos CORE = new BlockPos(9, Y, 10);

    /** One span with every fault at once, mended one fault at a time. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_alarm", timeoutTicks = 400)
    public static void eachFaultHasItsLight(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 1, 19);  // 17 wires
            wet(h, 4);
            ice(h, 8, ArcFenceWireBlock.MAX_ICE);
        }).thenExecuteAfter(25, () -> {
            shows(h, 1, ArcFenceFault.TOO_LONG);
            shows(h, 19, ArcFenceFault.TOO_LONG);
            h.setBlock(new BlockPos(18, Y, Z), ModBlocks.ARC_FENCE_POST.get());
        }).thenExecuteAfter(25, () -> {
            shows(h, 1, ArcFenceFault.WET);
            shows(h, 19, ArcFenceFault.NONE);  // no wire beside it now
            h.setBlock(new BlockPos(4, Y, Z + 1), Blocks.STONE);
        }).thenExecuteAfter(25, () -> {
            shows(h, 1, ArcFenceFault.ICED);
            ice(h, 8, 0);
        }).thenExecuteAfter(25, () -> {
            shows(h, 1, ArcFenceFault.NO_POWER);
            supply(h, h.absolutePos(CORE), 10, post(h, 1));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 3), "Mended and paid, the span is live");
            shows(h, 1, ArcFenceFault.NONE);
            shows(h, 18, ArcFenceFault.NONE);  // unpaid itself, but the other post pays for the span
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_alarm", timeoutTicks = 200)
    public static void anEmptyHandNamesTheWire(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 1, 8);
            wet(h, 4);
        }).thenExecuteAfter(25, () -> {
            var wire = post(h, 4);
            reads(h, 1, "wet", wire.getX(), wire.getY(), wire.getZ());
            h.setBlock(new BlockPos(4, Y, Z + 1), Blocks.STONE);
        }).thenExecuteAfter(25, () -> reads(h, 1, "no_power")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock_alarm", timeoutTicks = 400)
    public static void aShockRaisesTheAlarm(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 20)).thenExecuteAfter(FIRST_LIVE, () -> {
            quiet(h, 2);
            shock(h, 4);
            sounds(h, 2);
        }).thenExecuteFor(ArcFencePostBlockEntity.ALARM_TICKS - 2, () -> sounds(h, 2))
                .thenExecuteAfter(3, () -> quiet(h, 2)).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_alarm", timeoutTicks = 300)
    public static void aCutWireRaisesTheAlarm(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 20)).thenExecuteAfter(FIRST_LIVE, () -> {
            quiet(h, 2);
            h.getLevel().destroyBlock(post(h, 4), false);
            sounds(h, 2);
            h.assertTrue(ArcFenceGrid.payer(h.getLevel(), post(h, 4)).isEmpty(), "Nobody pays for wire that is gone");
        }).thenExecuteAfter(25, () -> {
            h.assertTrue(live(h, 3) && live(h, 5), "Both halves stay live");
            sounds(h, 2);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_alarm", timeoutTicks = 300)
    public static void aBrokenGateRaisesTheAlarm(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> ArcFenceGateGameTest.poweredGate(h)).thenExecuteAfter(FIRST_LIVE, () -> {
            quiet(h, 2);
            h.getLevel().destroyBlock(post(h, ArcFenceGateGameTest.GATE), false);
            sounds(h, 2);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_alarm", timeoutTicks = 300)
    public static void losingPowerRaisesTheAlarm(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 10)).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 4), "Live while the core pays");
            quiet(h, 2);
            ((GeothermalCoreBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(CORE))).setPowerShare(0);
        }).thenWaitUntil(() -> h.assertTrue(!live(h, 4), "The span goes dead")).thenExecute(() -> {
            sounds(h, 2);
            sounds(h, 7);
        }).thenSucceed());
    }

    /** The post left standing raises it: the one that paid is gone. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_alarm", timeoutTicks = 300)
    public static void breakingThePayingPostRaisesTheAlarm(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 7);
            supply(h, h.absolutePos(CORE), 10, post(h, 2));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 4), "Live while one post pays");
            quiet(h, 7);
            h.getLevel().destroyBlock(post(h, 2), false);
        }).thenWaitUntil(() -> h.assertTrue(!live(h, 4), "The span goes dead")).thenExecute(() -> sounds(h, 7)).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_alarm_light", timeoutTicks = 500)
    public static void theAlarmCallsAFloodlight(GameTestHelper h) {
        BlockPos own = new BlockPos(2, Y, 14), other = new BlockPos(6, Y, 14), otherCore = new BlockPos(6, Y, 17);
        ready(h, s -> s.thenExecute(() -> {
            poweredFence(h, 20);
            sentinel(h, own);
            sentinel(h, other);
            h.assertTrue(PowerNetworks.link(h.getLevel(), h.absolutePos(CORE), h.absolutePos(own)) == PowerLinkRules.Result.OK, "A light on the fence's network");
            supply(h, h.absolutePos(otherCore), 20, h.absolutePos(other));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(!FloodlightGameTest.lit(h, h.absolutePos(own)), "Dark while the fence is quiet");
            shock(h, 4);
        }).thenExecuteAfter(40, () -> {
            h.assertTrue(FloodlightGameTest.lit(h, h.absolutePos(own)), "The alarm lights it within 40 ticks");
            h.assertTrue(!FloodlightGameTest.lit(h, h.absolutePos(other)), "but not a light on another network");
        }).thenExecuteAfter(ArcFencePostBlockEntity.ALARM_TICKS - 40 + 2, () ->
            h.assertTrue(!FloodlightGameTest.lit(h, h.absolutePos(own)), "Out when the alarm ends")).thenSucceed());
    }

    /** Both posts saved and loaded again beside wire that still says it is live. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_alarm", timeoutTicks = 400)
    public static void loadingIsQuiet(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 20)).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 4), "Live before the save");
            reload(h, 2);
            reload(h, 7);
        }).thenExecuteFor(FIRST_LIVE, () -> {
            quiet(h, 2);
            quiet(h, 7);
        }).thenExecute(() -> {
            h.assertTrue(live(h, 4), "Live again after the load");
            shock(h, 4);
        }).thenExecuteAfter(20, () -> {
            reload(h, 2);
            sounds(h, 2);  // an alarm caught by the save goes on, so what it powers is let go in the end
        }).thenExecuteAfter(ArcFencePostBlockEntity.ALARM_TICKS, () -> quiet(h, 2)).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    /** A water source in a stone cup, open only to the wire at x. */
    private static void wet(GameTestHelper h, int x) {
        for (var stone : List.of(new BlockPos(x, Y - 1, Z + 1), new BlockPos(x - 1, Y, Z + 1), new BlockPos(x + 1, Y, Z + 1),
                new BlockPos(x, Y, Z + 2))) h.setBlock(stone, Blocks.STONE);
        h.setBlock(new BlockPos(x, Y, Z + 1), Blocks.WATER);
    }

    private static void ice(GameTestHelper h, int x, int ice) {
        h.getLevel().setBlock(post(h, x), h.getLevel().getBlockState(post(h, x)).setValue(ArcFenceWireBlock.ICE, ice), 3);
    }

    private static void sentinel(GameTestHelper h, BlockPos at) {
        h.setBlock(at.north(), Blocks.STONE);
        h.setBlock(at, ModBlocks.FLOODLIGHT.get().defaultBlockState().setValue(FloodlightBlock.FACE, AttachFace.WALL)
                .setValue(FloodlightBlock.FACING, Direction.SOUTH).setValue(FloodlightBlock.SENTINEL, true));
    }

    /** One shock from the wire at x, on a husk standing clear of it. */
    private static void shock(GameTestHelper h, int x) {
        var husk = (LivingEntity) TrackerFixtures.still(h, EntityType.HUSK, x + 0.5, Y, Z + 3.5);
        h.assertTrue(ArcFenceWireBlock.shock(h.getLevel(), post(h, x), husk), "Shocked");
        husk.discard();
    }

    private static void reload(GameTestHelper h, int x) {
        var level = h.getLevel();
        var saved = postEntity(h, x).saveWithFullMetadata(level.registryAccess());
        postEntity(h, x).onChunkUnloaded();
        level.removeBlockEntity(post(h, x));
        var loaded = new ArcFencePostBlockEntity(post(h, x), level.getBlockState(post(h, x)));
        loaded.loadWithComponents(saved, level.registryAccess());
        level.setBlockEntity(loaded);
    }

    private static void shows(GameTestHelper h, int x, ArcFenceFault fault) {
        var shown = h.getBlockState(new BlockPos(x, Y, Z)).getValue(ArcFencePostBlock.FAULT);
        h.assertTrue(shown == fault, "The post at x " + x + " shows " + fault + ", not " + shown);
    }

    private static void reads(GameTestHelper h, int x, String key, Object... args) {
        var text = postEntity(h, x).reading();
        h.assertTrue(text.getContents() instanceof TranslatableContents words
                && words.getKey().equals("message.frozendawn.arc_fence_post." + key) && List.of(words.getArgs()).equals(List.of(args)),
                "The post at x " + x + " reads " + key + " " + List.of(args) + ", not " + text);
    }

    private static void sounds(GameTestHelper h, int x) {
        h.assertTrue(postEntity(h, x).alarmed(), "The post at x " + x + " sounds its alarm");
        h.assertTrue(signal(h, x) == 15, "and gives redstone 15, not " + signal(h, x));
    }

    private static void quiet(GameTestHelper h, int x) {
        h.assertTrue(!postEntity(h, x).alarmed() && signal(h, x) == 0, "The post at x " + x + " is quiet");
    }

    private static int signal(GameTestHelper h, int x) {
        return h.getLevel().getBestNeighborSignal(post(h, x).above());
    }
}
