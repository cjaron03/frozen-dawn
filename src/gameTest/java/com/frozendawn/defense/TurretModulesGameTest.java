package com.frozendawn.defense;

import static com.frozendawn.defense.SweepTurretBoltsGameTest.*;
import static com.frozendawn.defense.SweepTurretGameTest.*;
import static com.frozendawn.defense.TrackerFixtures.*;
import static com.frozendawn.defense.WallTrackerGameTest.POWERED_PING;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.block.SweepTurretMenu;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModEffects;
import com.frozendawn.init.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sweep turret's Beam, Sensors and Mount modules: what fits, and what each does. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TurretModulesGameTest {
    private TurretModulesGameTest() {}

    private static final int JOULES = 2_000_000;
    private static final double SLOW = 0.06;
    private static final int BEAM = 0, SENSORS = 1, MOUNT = 2;
    /** The first hotbar slot in the turret's menu, after its own three and the 27 above the hotbar. */
    private static final int HAND = 30;
    /** The wall block a level bolt strikes. */
    private static final BlockPos STRUCK = new BlockPos(AT.getX(), AT.getY(), 6);

    // ---------------------------------------------------------------- slots

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_slots", timeoutTicks = 100)
    public static void theSlotsRefuseTooMuch(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            for (boolean shift : new boolean[]{false, true}) {
                String how = shift ? " by shift-click" : " by click";
                fit(turret(h), 0, 0, 0);
                var player = viewer(h);
                var menu = open(h, player);
                put(menu, player, BEAM, 3, shift);
                fitted(h, player, 2, 0, 0, 1, "Two beams fit and the third stays" + how);
                put(menu, player, MOUNT, 2, shift);
                fitted(h, player, 2, 0, 2, 0, "Two mounts fit beside them" + how);
                put(menu, player, SENSORS, 3, shift);
                fitted(h, player, 2, 2, 2, 1, "All three kinds fit at tier II" + how);
                player.getInventory().clearContent();
                menu.clicked(MOUNT, 0, shift ? ClickType.QUICK_MOVE : ClickType.PICKUP, player);
                if (!shift) menu.clicked(HAND, 0, ClickType.PICKUP, player);
                fitted(h, player, 2, 2, 0, 2, "Both mounts come back out" + how);
                player.closeContainer();
            }
            h.assertTrue(!turret(h).moduleSlots().canPlaceItem(BEAM, new ItemStack(item(MOUNT))), "Each slot takes its own kind");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_in_hand", timeoutTicks = 100)
    public static void aModuleInHandOpensTheScreen(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            var player = viewer(h);
            for (int kind : new int[]{BEAM, SENSORS, MOUNT}) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(kind)));
                open(h, player);
                h.assertTrue(player.getMainHandItem().is(item(kind)), "The module stays in hand until it is fitted");
                player.closeContainer();
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.STONE));
            use(h, player);
            h.assertTrue(player.containerMenu == player.inventoryMenu, "Anything else in hand opens nothing");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_drop", timeoutTicks = 100)
    public static void modulesDropWhenItBreaks(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            fit(turret(h), 1, 0, 2);
            edit(h, tag -> turret(h).moduleSlots().clearContent());
            h.assertTrue(turret(h).modules().equals(new TurretModules(1, 0, 2)), "A save and load keeps them: " + turret(h).modules());
            var turrets = breakIt(h);
            dropped(h, 1, 0, 2);
            h.assertTrue(ItemStack.isSameItemSameComponents(turrets.getFirst(), new ItemStack(ModItems.SWEEP_TURRET.get())), "The turret drops without them");
            place(h);
            fit(turret(h), 0, 1, 2);
            edit(h, tag -> tag.putInt("wear", BarrelWear.WRECKED));
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(status(h) == SweepTurretBlock.Status.WRECKED, "A wreck");
            h.assertTrue(lying(h).isEmpty(), "drops nothing while it stands");
            h.assertTrue(breakIt(h).isEmpty(), "nor itself when broken,");
            dropped(h, 0, 1, 2);
            place(h);
            fit(turret(h), 2, 1, 0);
            edit(h, tag -> tag.remove("modules"));
            h.assertTrue(turret(h).modules().equals(TurretModules.NONE), "A turret saved before there were modules has none");
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- Beam

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_sear", timeoutTicks = 200)
    public static void beamTwoSearsOneDeeper(GameTestHelper h) {
        Mob[] body = {null};
        Gun[] gun = {null};
        int[] tick = {0};
        ready(h, s -> s.thenExecute(() -> {
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 2));
            gun[0] = gun(h, AT, body[0]);
            fit(gun[0].turret(), 2, 0, 0);
        }).thenExecuteFor(60, () -> gun[0].fire(h, tick[0]++)
        ).thenExecute(() -> {
            var seared = body[0].getEffect(ModEffects.SEARED);
            h.assertTrue(seared != null && seared.getAmplifier() == 1, "Seared II after three seconds, and no deeper: " + seared);
        }).thenSucceed());
    }

    /** The balance rule still holds: 40 health and no armour is no quick kill. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_kill", timeoutTicks = 400)
    public static void beamTwoStillTakesTime(GameTestHelper h) {
        var hits = hits(h);
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            fit(armed(h), 2, 0, 0);
            bank(h, JOULES);
            body[0] = health(still(h, EntityType.ZOMBIE, X, 4, Z + 6), 40);
        }).thenWaitUntil(() -> h.assertTrue(body[0].isDeadOrDying(), "It dies")
        ).thenExecute(() -> {
            long lasted = h.getTick() - hits.getFirst().tick();
            h.assertTrue(lasted >= 50 && lasted < 80, "Sooner than without the module, but not at once: " + lasted);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_ice", timeoutTicks = 300)
    public static void beamTwoMeltsPackedIce(GameTestHelper h) {
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            fit(armed(h), 1, 0, 0);
            bank(h, JOULES);
            wall(h, Blocks.PACKED_ICE);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 6));
        }).thenExecuteAfter(PAID, () -> {
            h.assertTrue(turret(h).targets().isEmpty(), "Beam I does not see through packed ice");
            fit(turret(h), 2, 0, 0);
        }).thenWaitUntil(() -> h.assertTrue(turret(h).targets().contains(body[0]), "Beam II does")
        ).thenExecute(() -> h.assertBlockPresent(Blocks.PACKED_ICE, STRUCK)
        ).thenWaitUntil(() -> h.assertTrue(h.getBlockState(STRUCK).isAir(), "and its first bolt melts what it strikes")
        ).thenExecute(() -> wall(h, Blocks.BLUE_ICE)
        ).thenExecuteAfter(2, () -> h.assertTrue(turret(h).targets().isEmpty(), "Blue ice stops it")).thenSucceed());
    }

    // ---------------------------------------------------------------- Sensors

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_reach", timeoutTicks = 200)
    public static void sensorsReachTwenty(GameTestHelper h) { reach(h, false); }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_reach_tracked", timeoutTicks = 300)
    public static void sensorsReachTwentyOnATracker(GameTestHelper h) { reach(h, true); }

    private static void reach(GameTestHelper h, boolean tracked) {
        var at = new BlockPos(10, 4, 0);
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            placeAt(h, at).setArmed(true);
            cores(h, at);
            if (tracked) {
                WallTrackerGameTest.placeTracker(h, at.east(2));
                link(h, at, at.east(2));
                body[0] = tough(walker(h, EntityType.ZOMBIE, X, 4, 19.5, SLOW));
            } else body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, 19.5));
        }).thenExecuteAfter(POWERED_PING + 2, () -> {
            h.assertTrue(at(h, at).fixedAim() != tracked, "It follows a tracker, or watches its line");
            h.assertTrue(at(h, at).targets().isEmpty(), "Nineteen blocks is out of range");
            fit(at(h, at), 0, 1, 0);
        }).thenWaitUntil(() -> h.assertTrue(at(h, at).targets().contains(body[0]), "With Sensors it is a target")).thenSucceed());
    }

    /** On its cores' 40 kW it watches but never fires, so nothing moves the body. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_hold", timeoutTicks = 500)
    public static void sensorsTwoHoldsAStillTarget(GameTestHelper h) {
        Mob[] body = {null};
        long[] seen = {0};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            fit(turret(h), 0, 2, 0);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 6));
        }).thenExecuteFor(POWERED_PING, () -> {
            body[0].setDeltaMovement((h.getTick() / 10) % 2 == 0 ? SLOW : -SLOW, 0, 0);
            if (tracker(h).seen().contains(body[0])) seen[0] = tracker(h).pingedAt();
        }).thenExecute(() -> {
            h.assertTrue(turret(h).targets().contains(body[0]), "A target while it moves");
            body[0].setDeltaMovement(0, 0, 0);
        }).thenExecuteFor(300, () -> {
            long now = h.getLevel().getGameTime();
            if (tracker(h).seen().contains(body[0])) seen[0] = tracker(h).pingedAt();
            boolean held = turret(h).targets().contains(body[0]);
            h.assertTrue(held || now - seen[0] >= 200, "Held for ten seconds: " + (now - seen[0]));
            h.assertTrue(!held || now - seen[0] < 220, "and no longer: " + (now - seen[0]));
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_hold_sight", timeoutTicks = 300)
    public static void aHeldTargetStillNeedsSight(GameTestHelper h) {
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            fit(turret(h), 0, 2, 0);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 8));
        }).thenExecuteFor(POWERED_PING, () -> body[0].setDeltaMovement((h.getTick() / 10) % 2 == 0 ? SLOW : -SLOW, 0, 0)
        ).thenExecuteAfter(1, () -> body[0].setDeltaMovement(0, 0, 0)
        ).thenExecuteAfter(2 * TrackerScan.PING_TICKS, () -> {
            h.assertTrue(!tracker(h).seen().contains(body[0]) && turret(h).targets().contains(body[0]), "Held after the tracker lost it");
            h.assertTrue(turret(h).view().target() >= 0, "and still shown on the dial");
            wall(h, Blocks.STONE);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).targets().isEmpty(), "Behind a wall it is lost");
            wall(h, Blocks.AIR);
        }).thenExecuteAfter(2, () -> h.assertTrue(turret(h).targets().isEmpty(), "for good")).thenSucceed());
    }

    // ---------------------------------------------------------------- Mount

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_mount", timeoutTicks = 200)
    public static void aFullMountTurnsAllTheWay(GameTestHelper h) {
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            turret(h).turn(12);
            fit(turret(h), 0, 0, 1);
            body[0] = tough(walker(h, EntityType.ZOMBIE, X, 4, Z + 8, SLOW));
        }).thenExecuteAfter(POWERED_PING + 2, () -> {
            h.assertTrue(tracker(h).seen().contains(body[0]), "The tracker sees it");
            h.assertTrue(turret(h).targets().isEmpty(), "Behind a Mount I");
            fit(turret(h), 0, 0, 2);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).targets().contains(body[0]), "but not behind a Mount II");
            fit(turret(h), 0, 0, 1);
            turret(h).turn(-7);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).targets().contains(body[0]), "A Mount I reaches out to the side");
            fit(turret(h), 0, 0, 0);
        }).thenExecuteAfter(2, () -> h.assertTrue(turret(h).targets().isEmpty(), "and none does not")).thenSucceed());
    }

    // ---------------------------------------------------------------- mid-fire

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "turret_modules_pulled", timeoutTicks = 400)
    public static void pullingAModuleMidFire(GameTestHelper h) {
        Mob[] body = {null};
        ServerPlayer[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            linkTracker(h);
            turret(h).turn(12);
            fit(turret(h), 1, 0, 2);
            body[0] = tough(walker(h, EntityType.ZOMBIE, X, 4, Z + 8, SLOW));
            player[0] = viewer(h);
            open(h, player[0]);
        }).thenWaitUntil(() -> {
            h.assertTrue(turret(h).isFiring(), "Firing");
            onTick(h, 5);
        }).thenExecute(() -> {
            h.assertTrue(turret(h).drawnWatts() == 110_000, "Three tiers at 10 kW: " + turret(h).drawnWatts());
            player[0].containerMenu.clicked(BEAM, 0, ClickType.QUICK_MOVE, player[0]);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).isFiring() && turret(h).drawnWatts() == 110_000, "This second is paid for: " + turret(h).drawnWatts());
            h.assertTrue(turret(h).neededWatts() == 100_000, "It asks less of the next: " + turret(h).neededWatts());
        }).thenWaitUntil(() -> onTick(h, 3)
        ).thenExecute(() -> {
            h.assertTrue(turret(h).isFiring() && turret(h).drawnWatts() == 100_000, "Still firing, on less: " + turret(h).drawnWatts());
            player[0].containerMenu.clicked(MOUNT, 0, ClickType.QUICK_MOVE, player[0]);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).targets().isEmpty() && !turret(h).isFiring(), "Out of its arc at once");
            fitted(h, player[0], 0, 0, 0, 1 + 2, "Each module is in the player's inventory once");
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    private static Item item(int slot) {
        return List.of(ModItems.TURRET_BEAM_MODULE, ModItems.TURRET_SENSOR_MODULE, ModItems.TURRET_MOUNT_MODULE).get(slot).get();
    }

    static void fit(SweepTurretBlockEntity turret, int... tiers) {
        turret.moduleSlots().clearContent();
        for (int i = 0; i < tiers.length; i++) turret.moduleSlots().setItem(i, tiers[i] == 0 ? ItemStack.EMPTY : new ItemStack(item(i), tiers[i]));
    }

    private static SweepTurretMenu open(GameTestHelper h, ServerPlayer player) {
        use(h, player);
        h.assertTrue(player.containerMenu instanceof SweepTurretMenu menu && menu.slots.size() == 39, "The screen has three module slots and the inventory");
        return (SweepTurretMenu) player.containerMenu;
    }

    /** Offers the slot's own kind from the hotbar. What does not fit goes back there. */
    private static void put(SweepTurretMenu menu, ServerPlayer player, int slot, int count, boolean shift) {
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(item(slot), count));
        if (shift) menu.clicked(HAND, 0, ClickType.QUICK_MOVE, player);
        else for (int click : new int[]{HAND, slot, HAND}) menu.clicked(click, 0, ClickType.PICKUP, player);
    }

    /** Checks what the turret holds, and how many modules the player has left. */
    private static void fitted(GameTestHelper h, ServerPlayer player, int beam, int sensors, int mount, int left, String what) {
        int have = 0;
        for (int slot = 0; slot < 3; slot++) have += player.getInventory().countItem(item(slot));
        h.assertTrue(turret(h).modules().equals(new TurretModules(beam, sensors, mount)), what + ": " + turret(h).modules());
        h.assertTrue(have == left && player.containerMenu.getCarried().isEmpty(), what + ", " + left + " with the player: " + have);
    }

    private static List<ItemEntity> lying(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(AT)).inflate(3));
    }

    /** Checks that these modules and nothing else lie by the turret, and picks them up. */
    private static void dropped(GameTestHelper h, int... counts) {
        var items = lying(h);
        for (int slot = 0; slot < 3; slot++) {
            var item = item(slot);
            int found = items.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
            h.assertTrue(found == counts[slot], "Drops " + counts[slot] + " of " + item + ": " + found);
        }
        items.forEach(ItemEntity::discard);
    }
}
