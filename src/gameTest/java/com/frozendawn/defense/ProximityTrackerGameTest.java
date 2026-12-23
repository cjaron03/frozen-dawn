package com.frozendawn.defense;

import static com.frozendawn.defense.TrackerFixtures.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModDataComponents;
import com.frozendawn.init.ModItems;
import com.frozendawn.item.PowerCellItem;
import com.frozendawn.item.ProximityTrackerItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProximityTrackerGameTest {
    private static final int FULL = PowerCellItem.CAPACITY_JOULES;

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 100)
    public static void theTrackerPaysOnlyWhenOnAndHeld(GameTestHelper h) {
        var p = holder(h, 10.5, 10.5, 0, FULL);
        var tracker = p.getMainHandItem();
        tracker.set(ModDataComponents.TRACKER_ON.get(), false);
        for (int t = 0; t < 200; t++) p.getInventory().tick();
        h.assertTrue(cell(p) == FULL, "Switched off, it pays nothing: " + cell(p));

        tracker.set(ModDataComponents.TRACKER_ON.get(), true);
        p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
        p.getInventory().setItem(9, tracker);
        for (int t = 0; t < 200; t++) p.getInventory().tick();
        h.assertTrue(cell(p) == FULL, "Switched on but stowed in the pack, it pays nothing: " + cell(p));

        p.getInventory().setItem(9, ItemStack.EMPTY);
        h.setBlock(new BlockPos(2, 2, 2), Blocks.CHEST);
        var chest = (ChestBlockEntity) h.getBlockEntity(new BlockPos(2, 2, 2));
        chest.setItem(0, tracker);
        for (int t = 0; t < 200; t++) p.getInventory().tick();
        h.assertTrue(cell(p) == FULL, "Switched on in a chest, it pays nothing: " + cell(p));
        h.assertTrue(!tracker.getOrDefault(ModDataComponents.TRACKER_POWERED.get(), false), "Stowed, it does not read powered");

        var held = chest.removeItemNoUpdate(0);
        p.getInventory().setItem(p.getInventory().selected, held);
        for (int t = 0; t < 200; t++) p.getInventory().tick();
        h.assertTrue(cell(p) == FULL - 200 * 25, "In hand it pays 25 J a tick: " + cell(p));
        h.assertTrue(held.getOrDefault(ModDataComponents.TRACKER_POWERED.get(), false), "Paid, it reads powered");

        p.getInventory().setItem(1, ItemStack.EMPTY);
        p.getInventory().tick();
        h.assertTrue(!held.getOrDefault(ModDataComponents.TRACKER_POWERED.get(), true), "With no charge it goes dark");

        p.getInventory().setItem(1, PowerCellItem.charged(FULL));
        p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, held);
        p.getInventory().tick();
        h.assertTrue(cell(p) == FULL - 25, "It works in the off hand too");
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 200)
    public static void theTrackerSeesAWalkingMobThroughAWall(GameTestHelper h) {
        var p = holder(h, 10.5, 4.5, 0, FULL);  // yaw 0 looks south, +z
        Mob[] pig = new Mob[1];
        ready(h, s -> s.thenExecute(() -> {
            for (int x = 8; x <= 13; x++) for (int y = 2; y <= 8; y++) h.setBlock(new BlockPos(x, y, 8), Blocks.STONE);
            pig[0] = walker(h, EntityType.PIG, 10.5, 4, 14.5);
        }).thenExecuteAfter(5, () -> {
            var blips = ProximityTrackerItem.ping(h.getLevel(), p).real();
            h.assertTrue(blips.size() == 1, "A pig walking 10 blocks ahead, behind stone, is one blip: " + blips);
            h.assertTrue(Math.abs(blips.get(0).distance() - 10) < 1.5, "at about ten blocks: " + blips);
            pig[0].discard();
            still(h, EntityType.PIG, 10.5, 4, 14.5);
        }).thenExecuteAfter(3, () ->
            h.assertTrue(ProximityTrackerItem.ping(h.getLevel(), p).real().isEmpty(), "The same pig standing still is none")
        ).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 200)
    public static void theTrackerIgnoresWhatIsBehind(GameTestHelper h) {
        var p = holder(h, 10.5, 14.5, 0, FULL);
        ready(h, s -> s.thenExecute(() -> walker(h, EntityType.PIG, 10.5, 4, 4.5)).thenExecuteAfter(5, () -> {
            h.assertTrue(ProximityTrackerItem.ping(h.getLevel(), p).real().isEmpty(), "A pig walking 10 blocks behind is no blip");
            p.setYRot(180);
            p.setYHeadRot(180);
            h.assertTrue(ProximityTrackerItem.ping(h.getLevel(), p).real().size() == 1, "Turned round, the holder sees it");
        }).thenSucceed());
    }

    /** The holder stands far off and looks at mobs in the fixture, whose chunks tick. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 200)
    public static void focusReachesSixtyFour(GameTestHelper h) {
        var p = holder(h, 10.5, -39.5, 0, FULL);
        ready(h, s -> s.thenExecute(() -> {
            var ahead = walker(h, EntityType.HUSK, 10.5, 4, 10.5);
            h.startSequence().thenExecuteAfter(5, () -> {
                h.assertTrue(sees(h, p, TrackerMode.FOCUS, ahead), "Focus sees a husk walking 50 blocks dead ahead");
                h.assertTrue(!sees(h, p, TrackerMode.SCAN, ahead), "Scan does not");
                p.setPos(h.absoluteVec(new Vec3(0.5, 4, -6.8)));  // now 20 blocks off, 30 degrees to the left
                h.assertTrue(sees(h, p, TrackerMode.SCAN, ahead), "Scan sees it 20 blocks off and 30 degrees aside");
                h.assertTrue(!sees(h, p, TrackerMode.FOCUS, ahead), "Focus does not");
            }).thenSucceed();
        }));
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 200)
    public static void lookingStraightDownKeepsTheArc(GameTestHelper h) {
        var p = holder(h, 10.5, 4.5, 0, FULL);
        ready(h, s -> s.thenExecute(() -> {
            var pig = walker(h, EntityType.PIG, 10.5, 4, 14.5);
            h.startSequence().thenExecuteAfter(5, () -> {
                p.setXRot(90);
                h.assertTrue(sees(h, p, TrackerMode.SCAN, pig), "Looking straight down, a pig ahead is still ahead");
                p.setYRot(180);
                h.assertTrue(!sees(h, p, TrackerMode.SCAN, pig), "and a pig behind is still behind");
            }).thenSucceed();
        }));
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 100)
    public static void focusCostsThreeTimes(GameTestHelper h) {
        var p = holder(h, 10.5, 10.5, 0, FULL);
        for (int t = 0; t < 20; t++) p.getInventory().tick();
        h.assertTrue(cell(p) == FULL - 500, "A second of Scan is 500 J: " + (FULL - cell(p)));
        p.getMainHandItem().set(ModDataComponents.TRACKER_MODE.get(), TrackerMode.FOCUS);
        for (int t = 0; t < 20; t++) p.getInventory().tick();
        h.assertTrue(cell(p) == FULL - 2000, "A second of Focus is 1,500 J: " + (FULL - 500 - cell(p)));
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 100)
    public static void sneakUseSkipsTheFeedUnlinked(GameTestHelper h) {
        var p = holder(h, 10.5, 10.5, 0, FULL);
        var tracker = p.getMainHandItem();
        h.assertTrue(ProximityTrackerItem.mode(tracker) == TrackerMode.SCAN, "It starts in Scan");
        p.setShiftKeyDown(true);
        tracker.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(ProximityTrackerItem.mode(tracker) == TrackerMode.FOCUS, "Sneak-use steps to Focus");
        tracker.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(ProximityTrackerItem.mode(tracker) == TrackerMode.SCAN, "and, unlinked, back to Scan");
        h.assertTrue(ProximityTrackerItem.on(tracker), "It stays switched on throughout");
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 100)
    public static void twoTrackersPingOnce(GameTestHelper h) {
        var p = holder(h, 10.5, 10.5, 0, FULL);
        var main = p.getMainHandItem();
        var off = main.copy();
        p.setItemInHand(InteractionHand.OFF_HAND, off);
        p.getInventory().tick();
        h.assertTrue(ProximityTrackerItem.powered(main) && ProximityTrackerItem.powered(off), "Both are live");
        h.assertTrue(ProximityTrackerItem.pings(p, main) && !ProximityTrackerItem.pings(p, off), "Only the main hand's pings");
        main.set(ModDataComponents.TRACKER_ON.get(), false);
        p.getInventory().tick();
        h.assertTrue(ProximityTrackerItem.pings(p, off), "With that one off, the other's does");
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker")
    public static void aBadgeMarksAFriend(GameTestHelper h) {
        var p = holder(h, 10.5, 4.5, 0, FULL);
        var friend = player(h, 10.5, 12.5);
        var ping = ProximityTrackerItem.ping(h.getLevel(), p, TrackerMode.SCAN);
        h.assertTrue(ProximityTrackerItem.friends(ping).friends().isEmpty(), "A player with no badge is not marked");
        friend.getInventory().setItem(20, new ItemStack(ModItems.ORSA_ID_BADGE.get()));
        h.assertTrue(ProximityTrackerItem.friends(ping).friends().equals(List.of(friend.getId())), "A badge anywhere in the pack marks them");
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker")
    public static void useOnAWallTrackerLinks(GameTestHelper h) {
        var p = holder(h, 10.5, 10.5, 0, FULL);
        var tracker = p.getMainHandItem();
        WallTrackerGameTest.placeTracker(h, new BlockPos(4, 4, 4));
        WallTrackerGameTest.placeTracker(h, new BlockPos(6, 4, 4));
        for (var at : List.of(new BlockPos(4, 4, 4), new BlockPos(6, 4, 4))) {
            var pos = h.absolutePos(at);
            var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
            h.assertTrue(tracker.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit)).consumesAction(), "The use is spent on the link");
            h.assertTrue(GlobalPos.of(h.getLevel().dimension(), pos).equals(tracker.get(ModDataComponents.TRACKER_LINK.get())),
                    "It holds the last Wall Tracker used");
        }
        h.assertTrue(ProximityTrackerItem.on(tracker), "Linking does not switch it off");
        p.setShiftKeyDown(true);
        for (var mode : List.of(TrackerMode.FOCUS, TrackerMode.FEED, TrackerMode.SCAN)) {
            tracker.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(ProximityTrackerItem.mode(tracker) == mode, "Linked, sneak-use steps to " + mode);
        }
        h.succeed();
    }

    private static boolean sees(GameTestHelper h, ServerPlayer p, TrackerMode mode, Entity mover) {
        var ping = ProximityTrackerItem.ping(h.getLevel(), p, mode);
        return ping.real().stream().anyMatch(blip -> ping.entity(blip) == mover);
    }

    private static int cell(ServerPlayer p) {
        return PowerCellItem.energy(p.getInventory().getItem(1));
    }
}
