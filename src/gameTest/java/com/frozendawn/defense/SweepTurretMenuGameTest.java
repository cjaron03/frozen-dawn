package com.frozendawn.defense;

import static com.frozendawn.defense.SweepTurretGameTest.*;
import static com.frozendawn.defense.TrackerFixtures.*;
import static com.frozendawn.defense.WallTrackerGameTest.POWERED_PING;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretMenu;
import com.frozendawn.block.SweepTurretMenu.Reason;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModItems;
import com.frozendawn.item.PowerCellItem;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sweep turret's screen, from the server's side: who may open it, what its buttons do and what it says. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SweepTurretMenuGameTest {
    private static final int JOULES = 500_000;

    private SweepTurretMenuGameTest() {}

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_buttons", timeoutTicks = 100)
    public static void eachButtonDoesOneThing(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            var turret = place(h);
            var player = viewer(h);
            var menu = open(h, player);
            h.assertTrue(menu.status() == SweepTurretBlock.Status.OFF && menu.cutoff() && menu.barrel() == 100 && menu.bootDue(),
                    "It opens on the turret as placed");
            turret.setMode(TurretTargeting.STUNNED_FIRST);
            var was = Settings.of(h);
            press(h, menu, player, SweepTurretMenu.ARM, was = new Settings(true, was.mode, was.yaw, was.cutoff, was.boot));
            press(h, menu, player, SweepTurretMenu.ARM, was = new Settings(false, was.mode, was.yaw, was.cutoff, was.boot));
            for (var mode : TurretTargeting.values())
                press(h, menu, player, SweepTurretMenu.MODE + mode.ordinal(), was = new Settings(was.armed, mode, was.yaw, was.cutoff, was.boot));
            press(h, menu, player, SweepTurretMenu.TURN_LEFT, was = new Settings(was.armed, was.mode, -15, was.cutoff, was.boot));
            press(h, menu, player, SweepTurretMenu.TURN_RIGHT, was = new Settings(was.armed, was.mode, 0, was.cutoff, was.boot));
            press(h, menu, player, SweepTurretMenu.SHOW_RANGE, was);
            press(h, menu, player, SweepTurretMenu.CUTOFF, was = new Settings(was.armed, was.mode, was.yaw, false, was.boot));
            press(h, menu, player, SweepTurretMenu.CUTOFF, was = new Settings(was.armed, was.mode, was.yaw, true, was.boot));
            press(h, menu, player, SweepTurretMenu.BOOTED, was = new Settings(was.armed, was.mode, was.yaw, was.cutoff, false));
            for (int unknown : List.of(-1, 10, 99)) {
                h.assertTrue(!menu.clickMenuButton(player, unknown), "There is no button " + unknown);
                h.assertTrue(Settings.of(h).equals(was), "and it changes nothing");
            }
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_reach", timeoutTicks = 100)
    public static void tooFarAwayDoesNothing(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            var turret = place(h);
            var player = viewer(h);
            var menu = open(h, player);
            player.setPos(turret.getBlockPos().getCenter().add(0, 0, 9));
            h.assertTrue(!menu.clickMenuButton(player, SweepTurretMenu.ARM) && !turret.armed(), "Nine blocks off, it can't be armed");
            player.tick();
            h.assertTrue(player.containerMenu == player.inventoryMenu, "and the screen closes");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_reason", timeoutTicks = 500)
    public static void theReasonIsTheFirstThatApplies(GameTestHelper h) {
        ServerPlayer[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            player[0] = viewer(h);
            open(h, player[0]);
            edit(h, tag -> tag.putInt("lockout", 240));
            reason(h, player[0], Reason.OFF);
            turret(h).setArmed(true);
            reason(h, player[0], Reason.NO_LINK);
            bank(h, 0);
        }).thenExecuteAfter(2, () -> {
            reason(h, player[0], Reason.OVERHEATED);
            edit(h, tag -> tag.putInt("lockout", 0));
        }).thenExecuteAfter(PAID, () -> {
            reason(h, player[0], Reason.NO_POWER);
            var menu = (SweepTurretMenu) player[0].containerMenu;
            h.assertTrue(menu.drawnWatts() == 0 && menu.neededWatts() == 25_000, "It gets nothing of 25 kW: " + menu.drawnWatts() + " of " + menu.neededWatts());
            storage(h).setItem(0, PowerCellItem.charged(JOULES));
        }).thenExecuteAfter(PAID, () -> {
            reason(h, player[0], Reason.FIXED_AIM);
            linkTracker(h);
        }).thenExecuteAfter(POWERED_PING, () -> {
            reason(h, player[0], Reason.NO_TARGET);
            walker(h, EntityType.ZOMBIE, X, 4, Z + 8);
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring(), "It should have found the zombie")).thenExecute(() -> {
            reason(h, player[0], Reason.NONE);
            var menu = (SweepTurretMenu) player[0].containerMenu;
            h.assertTrue(menu.drawnWatts() == 80_000 && menu.neededWatts() == 80_000, "It fires on 80 kW: " + menu.drawnWatts() + " of " + menu.neededWatts());
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_boot", timeoutTicks = 600)
    public static void theBootIsDueOnce(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            var turret = place(h);
            var player = viewer(h);
            h.assertTrue(turret.bootDue(), "Due after placing");
            open(h, player).clickMenuButton(player, SweepTurretMenu.BOOTED);
            h.assertTrue(!turret.bootDue(), "Seen once, it is done");
            bank(h, JOULES);
            turret.setArmed(true);
        }).thenExecuteAfter(PAID, () -> {
            h.assertTrue(status(h) == SweepTurretBlock.Status.WATCHING && !turret(h).bootDue(), "Arming does not bring it back");
            turret(h).setArmed(false);
        }).thenExecuteAfter(PAID, () -> {
            turret(h).setArmed(true);
            edit(h, tag -> {});
        }).thenExecuteAfter(PAID, () -> {
            h.assertTrue(status(h) == SweepTurretBlock.Status.WATCHING && !turret(h).bootDue(), "nor does disarming, nor a reload");
            storage(h).setItem(0, ItemStack.EMPTY);
        }).thenExecuteAfter(2 * PAID, () -> {
            h.assertTrue(status(h) == SweepTurretBlock.Status.NO_POWER && !turret(h).bootDue(), "Refused, it has nothing to boot on");
            storage(h).setItem(0, PowerCellItem.charged(JOULES));
        }).thenExecuteAfter(PAID, () -> {
            h.assertTrue(turret(h).bootDue(), "Paid again, it boots");
            edit(h, tag -> {});
            h.assertTrue(turret(h).bootDue(), "and a reload keeps it due");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_wreck_screen", timeoutTicks = 100)
    public static void aWreckHasNoScreen(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            var player = viewer(h);
            open(h, player);
            edit(h, tag -> tag.putInt("wear", BarrelWear.WRECKED));
            player.tick();
            h.assertTrue(player.containerMenu == player.inventoryMenu, "The screen closes when the gun is lost");
            use(h, player);
            h.assertTrue(player.containerMenu == player.inventoryMenu, "and a wreck opens none");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_binder", timeoutTicks = 100)
    public static void aBinderDoesNotOpenIt(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            var player = viewer(h);
            for (var hand : InteractionHand.values()) {
                player.setItemInHand(hand, new ItemStack(ModItems.CONDUIT_BINDER.get()));
                use(h, player);
                h.assertTrue(player.containerMenu == player.inventoryMenu, "A Binder links it, " + hand);
                player.setItemInHand(hand, ItemStack.EMPTY);
            }
            open(h, player);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_dial", timeoutTicks = 200)
    public static void theDialCountsFromWhereItFaces(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            walker(h, EntityType.ZOMBIE, X, 4, Z + 10);
        }).thenExecuteAfter(POWERED_PING + 2, () -> {
            var view = turret(h).view();
            h.assertTrue(view.dots().size() == 1 && view.target() == 0, "One dot, and it is the target: " + view);
            h.assertTrue(Math.abs(view.dots().get(0).bearingDegrees()) < 15 && Math.abs(view.dots().get(0).distance() - 10) < 1.5, "Ten blocks dead ahead: " + view);
            turret(h).turn(6);
        }).thenExecuteAfter(1, () -> {
            var view = turret(h).view();
            h.assertTrue(view.dots().size() == 1 && view.target() == -1, "Turned to the west it still shows the zombie, but as no target: " + view);
            h.assertTrue(Math.abs(view.dots().get(0).bearingDegrees() + 90) < 15, "off to its left: " + view);
        }).thenSucceed());
    }

    private record Settings(boolean armed, TurretTargeting mode, float yaw, boolean cutoff, boolean boot) {
        static Settings of(GameTestHelper h) {
            var turret = turret(h);
            return new Settings(turret.armed(), turret.mode(), turret.facingYaw(), turret.cutoff(), turret.bootDue());
        }
    }

    private static SweepTurretMenu open(GameTestHelper h, ServerPlayer player) {
        use(h, player);
        h.assertTrue(player.containerMenu instanceof SweepTurretMenu, "An empty hand opens the screen");
        return (SweepTurretMenu) player.containerMenu;
    }

    private static void press(GameTestHelper h, SweepTurretMenu menu, ServerPlayer player, int id, Settings expected) {
        h.assertTrue(menu.clickMenuButton(player, id), "Button " + id + " answers");
        h.assertTrue(Settings.of(h).equals(expected), "Button " + id + " changes only its own setting: " + Settings.of(h) + ", not " + expected);
        menu.broadcastChanges();
        h.assertTrue(menu.armed() == expected.armed && menu.mode() == expected.mode && menu.facing() == Math.floorMod((int) expected.yaw, 360)
                && menu.cutoff() == expected.cutoff && menu.bootDue() == expected.boot, "and the screen shows it");
    }

    private static void reason(GameTestHelper h, ServerPlayer player, Reason expected) {
        player.containerMenu.broadcastChanges();
        var menu = (SweepTurretMenu) player.containerMenu;
        h.assertTrue(menu.reason() == expected, "It isn't firing because " + expected + ", not " + menu.reason());
    }
}
