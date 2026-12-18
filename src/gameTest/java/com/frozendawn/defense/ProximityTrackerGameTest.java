package com.frozendawn.defense;

import static com.frozendawn.defense.TrackerFixtures.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModDataComponents;
import com.frozendawn.item.PowerCellItem;
import com.frozendawn.item.ProximityTrackerItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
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
        h.assertTrue(cell(p) == FULL - 200 * ProximityTrackerItem.JOULES_PER_TICK, "In hand it pays 25 J a tick: " + cell(p));
        h.assertTrue(ProximityTrackerItem.JOULES_PER_TICK == 25 && ProximityTrackerItem.WATTS == 500, "0.5 kW is 25 J a tick");
        h.assertTrue(held.getOrDefault(ModDataComponents.TRACKER_POWERED.get(), false), "Paid, it reads powered");

        p.getInventory().setItem(1, ItemStack.EMPTY);
        p.getInventory().tick();
        h.assertTrue(!held.getOrDefault(ModDataComponents.TRACKER_POWERED.get(), true), "With no charge it goes dark");

        p.getInventory().setItem(1, PowerCellItem.charged(FULL));
        p.getInventory().setItem(p.getInventory().selected, ItemStack.EMPTY);
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, held);
        p.getInventory().tick();
        h.assertTrue(cell(p) == FULL - ProximityTrackerItem.JOULES_PER_TICK, "It works in the off hand too");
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
            var blips = ProximityTrackerItem.scan(h.getLevel(), p);
            h.assertTrue(blips.size() == 1, "A pig walking 10 blocks ahead, behind stone, is one blip: " + blips);
            h.assertTrue(Math.abs(blips.get(0).distance() - 10) < 1.5, "at about ten blocks: " + blips);
            pig[0].discard();
            still(h, EntityType.PIG, 10.5, 4, 14.5);
        }).thenExecuteAfter(3, () ->
            h.assertTrue(ProximityTrackerItem.scan(h.getLevel(), p).isEmpty(), "The same pig standing still is none")
        ).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "proximity_tracker", timeoutTicks = 200)
    public static void theTrackerIgnoresWhatIsBehind(GameTestHelper h) {
        var p = holder(h, 10.5, 14.5, 0, FULL);
        ready(h, s -> s.thenExecute(() -> walker(h, EntityType.PIG, 10.5, 4, 4.5)).thenExecuteAfter(5, () -> {
            h.assertTrue(ProximityTrackerItem.scan(h.getLevel(), p).isEmpty(), "A pig walking 10 blocks behind is no blip");
            p.setYRot(180);
            p.setYHeadRot(180);
            h.assertTrue(ProximityTrackerItem.scan(h.getLevel(), p).size() == 1, "Turned round, the holder sees it");
        }).thenSucceed());
    }

    private static int cell(net.minecraft.server.level.ServerPlayer p) {
        return PowerCellItem.energy(p.getInventory().getItem(1));
    }
}
