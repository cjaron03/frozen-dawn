package com.frozendawn.defense;

import static com.frozendawn.defense.SweepTurretBoltsGameTest.at;
import static com.frozendawn.defense.SweepTurretBoltsGameTest.tough;
import static com.frozendawn.defense.SweepTurretGameTest.*;
import static com.frozendawn.defense.TrackerFixtures.*;
import static com.frozendawn.defense.TurretModulesGameTest.HAND;
import static com.frozendawn.defense.TurretModulesGameTest.fit;
import static com.frozendawn.defense.TurretModulesGameTest.item;
import static com.frozendawn.defense.TurretModulesGameTest.lying;
import static com.frozendawn.defense.TurretModulesGameTest.open;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.block.SweepTurretMenu;
import com.frozendawn.block.TurretModuleSlots;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.init.ModEntities;
import com.frozendawn.init.ModItems;
import com.frozendawn.network.SweepAimPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sweep turret with an Architect Soul in it. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoulTurretGameTest {
    private SoulTurretGameTest() {}

    // ---------------------------------------------------------------- slot

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_slot", timeoutTicks = 100)
    public static void theSlotTakesOneSoul(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            var player = viewer(h);
            var menu = open(h, player);
            player.getInventory().setItem(0, souls(3));
            for (String how : new String[]{"One soul goes in", "and no second one"}) {
                menu.clicked(HAND, 0, ClickType.QUICK_MOVE, player);
                int in = menu.getSlot(TurretModuleSlots.SOUL).getItem().getCount(), left = player.getInventory().countItem(ModItems.ARCHITECT_SOUL.get());
                h.assertTrue(in == 1 && left == 2 && turret(h).modules().soul(), how + ": " + in + " in, " + left + " left");
            }
            for (int click : new int[]{HAND, TurretModuleSlots.SOUL, HAND}) menu.clicked(click, 0, ClickType.PICKUP, player);
            h.assertTrue(menu.getSlot(TurretModuleSlots.SOUL).getItem().getCount() == 1, "nor by click");
            var slots = turret(h).moduleSlots();
            for (int slot = 0; slot < TurretModuleSlots.SIZE; slot++) {
                h.assertTrue(!slots.canPlaceItem(TurretModuleSlots.SOUL, new ItemStack(item(slot))), "The soul's slot takes no module");
                h.assertTrue(!slots.canPlaceItem(slot, souls(1)), "and a module's slot takes no soul");
            }
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_slot_hand", timeoutTicks = 100)
    public static void aSoulInHandOpensTheScreen(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            var player = viewer(h);
            player.setItemInHand(InteractionHand.MAIN_HAND, souls(1));
            open(h, player);
            h.assertTrue(player.getMainHandItem().is(ModItems.ARCHITECT_SOUL.get()), "The soul stays in hand until it is fitted");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_slot_drop", timeoutTicks = 100)
    public static void breakingTheBoxDropsTheSoul(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            soul(turret(h));
            breakIt(h);
            var items = lying(h);
            h.assertTrue(count(items, souls(1)) == 1 && count(items, new ItemStack(item(1))) == 2, "One soul and two Sensors lie there: " + items);
            items.forEach(ItemEntity::discard);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_slot_old", timeoutTicks = 100)
    public static void aTurretSavedWithoutASoulHasNone(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            soul(turret(h));
            edit(h, tag -> h.assertTrue(tag.getCompound("modules").getList("Items", Tag.TAG_COMPOUND).size() == 2, "Both are saved"));
            h.assertTrue(turret(h).modules().equals(new TurretModules(0, 2, 0, true)), "and loaded: " + turret(h).modules());
            fit(turret(h), 1, 2, 1);
            turret(h).moduleSlots().setItem(TurretModuleSlots.SOUL, souls(1));
            edit(h, tag -> tag.getCompound("modules").getList("Items", Tag.TAG_COMPOUND)
                    .removeIf(entry -> ((CompoundTag) entry).getByte("Slot") >= TurretModuleSlots.SIZE));
            h.assertTrue(turret(h).modules().equals(new TurretModules(1, 2, 1)), "An older save has its modules and no soul: " + turret(h).modules());
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- sight

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_sight", timeoutTicks = 300)
    public static void aStillBodyIsSeenWithoutATracker(GameTestHelper h) {
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            awake(h);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 8));
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring() && turret(h).targets().contains(body[0]), "It fires at a body that never moved")
        ).thenExecute(() -> h.assertTrue(!turret(h).fixedAim() && turret(h).drawnWatts() == 130_000,
                "by its own sight, on 130 kW: " + turret(h).drawnWatts())).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_sight_hollow", timeoutTicks = 300)
    public static void aHollowIsAMonster(GameTestHelper h) {
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            awake(h);
            body[0] = still(h, ModEntities.HOLLOW.get(), X, 4, Z + 8);
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring() && turret(h).targets().contains(body[0]), "It fires at a Hollow")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_sight_spares", timeoutTicks = 300)
    public static void itSparesWhateverIsNoMonster(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            awake(h);
            still(h, EntityType.COW, X, 4, Z + 4);
            still(h, EntityType.VILLAGER, X - 2, 4, Z + 6);
            still(h, EntityType.WOLF, X + 2, 4, Z + 6).setTame(true, false);
            still(h, ModEntities.ARCHITECT.get(), X - 3, 4, Z + 9).setNoAi(true);
            player(h, X + 3, Z + 9);
        }).thenIdle(PAID).thenExecuteFor(40, () -> h.assertTrue(!turret(h).fixedAim() && turret(h).targets().isEmpty()
                && turret(h).drawnWatts() == 25_000, "Nobody to shoot: " + turret(h).targets() + ", " + turret(h).drawnWatts())).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_sight_asleep", timeoutTicks = 300)
    public static void aSleepingSoulChangesNothing(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            awake(h);
            turret(h).moduleSlots().setItem(1, new ItemStack(item(1)));
            still(h, EntityType.ZOMBIE, X + 3, 4, Z + 8);
        }).thenIdle(PAID).thenExecuteFor(40, () -> h.assertTrue(turret(h).fixedAim() && turret(h).targets().isEmpty()
                && turret(h).aim().isEmpty(), "Ordinary without Sensors II")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_sight_idle", timeoutTicks = 300)
    public static void itLooksAtWhoeverIsNearest(GameTestHelper h) {
        ServerPlayer[] player = {null};
        Mob[] cow = {null};
        ready(h, s -> s.thenExecute(() -> {
            awake(h);
            player[0] = player(h, X + 2, Z + 4);
            cow[0] = still(h, EntityType.COW, X - 2, 4, Z + 8);
        }).thenIdle(PAID + 5).thenExecute(() -> {
            looksAt(h, player[0]);
            player[0].setGameMode(GameType.CREATIVE);
        }).thenExecuteAfter(6, () -> {
            looksAt(h, player[0]);
            player[0].setGameMode(GameType.SPECTATOR);
        }).thenExecuteAfter(6, () -> looksAt(h, cow[0])).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_sight_badge", timeoutTicks = 300)
    public static void itDoesNotWatchABadge(GameTestHelper h) {
        ServerPlayer[] player = {null};
        Mob[] cow = {null};
        ready(h, s -> s.thenExecute(() -> {
            awake(h);
            player[0] = player(h, X + 2, Z + 4);
            player[0].getInventory().setItem(20, new ItemStack(ModItems.ORSA_ID_BADGE.get()));
        }).thenIdle(PAID + 5).thenExecuteFor(10, () -> h.assertTrue(turret(h).aim().isEmpty(), "Its owner walks about unwatched")
        ).thenExecute(() -> cow[0] = still(h, EntityType.COW, X - 2, 4, Z + 8)
        ).thenExecuteAfter(6, () -> looksAt(h, cow[0])).thenSucceed());
    }

    private static void looksAt(GameTestHelper h, LivingEntity body) {
        h.assertTrue(turret(h).aim().isPresent(), "It looks at somebody");
        var look = turret(h).aim().get();
        float yaw = SweepAim.yaw(turret(h).muzzle(), body.position());
        h.assertTrue(!look.has(SweepAimPayload.LASER) && !look.has(SweepAimPayload.FIRING), "Laser off");
        h.assertTrue(Math.abs(Mth.degreesDifference(look.yaw(), yaw)) < 2, "Turned to them: " + look.yaw() + " for " + yaw);
    }

    // ---------------------------------------------------------------- hover

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_wall", timeoutTicks = 300)
    public static void itRisesOverAWall(GameTestHelper h) {
        double[] last = {0};
        boolean[] early = {false};
        ready(h, s -> outAtTwo(h, s.thenExecute(() -> h.onEachTick(() -> {
            if (turret(h) == null) return;
            early[0] |= turret(h).isFiring() && turret(h).hover() != last[0];
            last[0] = turret(h).hover();
        }))).thenExecuteAfter(20, () -> h.assertTrue(!early[0] && turret(h).hover() == 2, "It never fires on the move")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_side", timeoutTicks = 300)
    public static void itSlidesOutFromAWall(GameTestHelper h) {
        var side = new BlockPos(10, 6, 2);
        Vec3[] from = {null};
        ready(h, s -> s.thenExecute(() -> {
            h.setBlock(side.north(), Blocks.STONE);
            h.setBlock(side, ModBlocks.SWEEP_TURRET.get().defaultBlockState()
                    .setValue(SweepTurretBlock.FACE, AttachFace.WALL).setValue(SweepTurretBlock.FACING, Direction.SOUTH));
            for (int y = 4; y <= 8; y++) for (int z = 2; z <= 5; z++) h.setBlock(new BlockPos(12, y, z), Blocks.STONE);
            var turret = at(h, side);
            turret.setArmed(true);
            soul(turret);
            bank(h, side, 2_000_000);
            from[0] = turret.muzzle();
            tough(still(h, EntityType.ZOMBIE, 15.5, 4, 10.5));
        }).thenWaitUntil(() -> h.assertTrue(at(h, side).isFiring(), "Firing")).thenExecute(() -> {
            var turret = at(h, side);
            h.assertTrue(turret.hover() == 2 && turret.muzzle().distanceTo(from[0].add(0, 0, 2)) < 1e-6,
                    "From two blocks straight out: " + turret.hover() + ", " + turret.muzzle().subtract(from[0]));
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_ceiling", timeoutTicks = 200)
    public static void aCeilingStopsIt(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            behindABarrier(h);
            h.setBlock(AT.above(2), Blocks.STONE);
        }).thenExecuteAfter(100, () -> staysHome(h)).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_snow", timeoutTicks = 300)
    public static void snowAndThinIceDoNotStopIt(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            behindABarrier(h);
            h.setBlock(AT.above(), Blocks.SNOW_BLOCK);
            h.setBlock(AT.above(2), Blocks.ICE);
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring() && turret(h).hover() == 2, "It rises through both: " + turret(h).hover())).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_sealed", timeoutTicks = 200)
    public static void sealedInItIsUnseen(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            awake(h);
            for (var pos : BlockPos.betweenClosed(9, 3, 9, 11, 6, 11))
                if (pos.getX() != 10 || pos.getZ() != 10 || pos.getY() == 3 || pos.getY() == 6) h.setBlock(pos.immutable(), Blocks.STONE);
            tough(still(h, EntityType.ZOMBIE, X, 4, Z + 8));
        }).thenExecuteAfter(100, () -> staysHome(h)).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_off", timeoutTicks = 300)
    public static void itSettlesWhenSwitchedOff(GameTestHelper h) {
        ready(h, s -> comesHome(h, outAtTwo(h, s).thenExecute(() -> turret(h).setArmed(false))).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_unpowered", timeoutTicks = 300)
    public static void itSettlesWithoutPower(GameTestHelper h) {
        ready(h, s -> comesHome(h, outAtTwo(h, s).thenExecute(() -> h.setBlock(AT.west(2), Blocks.AIR))).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_hot", timeoutTicks = 900)
    public static void itSettlesWhenItOverheats(GameTestHelper h) {
        ready(h, s -> comesHome(h, outAtTwo(h, s, 0.75)
                .thenWaitUntil(() -> h.assertTrue(turret(h).heat().overheated(), "It overheats"))).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_quiet", timeoutTicks = 400)
    public static void itSettlesWhenAllIsQuiet(GameTestHelper h) {
        ready(h, s -> outAtTwo(h, s).thenExecute(() -> turret(h).targets().getFirst().discard()
        ).thenExecuteAfter(55, () -> h.assertTrue(turret(h).hover() == 2, "It waits out there: " + turret(h).hover())
        ).thenExecuteAfter(25, () -> h.assertTrue(turret(h).hover() == 0, "then settles: " + turret(h).hover())).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_poor", timeoutTicks = 400)
    public static void aGridThatCannotPayKeepsItHome(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            soul(armed(h));
            cores(h, AT);
            barrier(h, 2);
            tough(still(h, EntityType.ZOMBIE, X, 4, Z + 8));
        }).thenExecuteFor(200, () -> h.assertTrue(turret(h).hover() == 0, "It stays in on 40 kW")
        ).thenExecute(() -> h.assertTrue(turret(h).neededWatts() == 130_000 && turret(h).reason() == SweepTurretMenu.Reason.NO_POWER,
                "and says why: " + turret(h).neededWatts() + ", " + turret(h).reason())).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_soul_out", timeoutTicks = 300)
    public static void pullingTheSoulBringsItHome(GameTestHelper h) { pulling(h, TurretModuleSlots.SOUL, 1); }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_sensors_out", timeoutTicks = 300)
    public static void pullingTheSensorsBringsItHome(GameTestHelper h) { pulling(h, 1, 2); }

    private static void pulling(GameTestHelper h, int slot, int count) {
        ServerPlayer[] player = {null};
        ready(h, s -> comesHome(h, outAtTwo(h, s).thenExecute(() -> {
            player[0] = viewer(h);
            open(h, player[0]).clicked(slot, 0, ClickType.QUICK_MOVE, player[0]);
        })).thenExecute(() -> {
            var kind = slot == TurretModuleSlots.SOUL ? ModItems.ARCHITECT_SOUL.get() : item(slot);
            int held = player[0].getInventory().countItem(kind);
            h.assertTrue(held == count && turret(h).moduleSlots().getItem(slot).isEmpty() && lying(h).isEmpty(), "Each is in hand once: " + held);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_blocked", timeoutTicks = 300)
    public static void aBlockInItsPathSendsItBack(GameTestHelper h) {
        ready(h, s -> outAtTwo(h, s).thenExecute(() -> h.setBlock(AT.above(2), Blocks.STONE)
        ).thenExecuteAfter(1, () -> h.assertTrue(!turret(h).isFiring(), "It holds its fire")
        ).thenExecuteAfter(9, () -> h.assertTrue(turret(h).hover() <= 1, "and backs out: " + turret(h).hover())).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_two", timeoutTicks = 300)
    public static void twoTargetsDoNotMakeItBob(GameTestHelper h) {
        ready(h, s -> outAtTwo(h, s).thenExecute(() -> tough(still(h, EntityType.ZOMBIE, X + 1, 4, Z + 2))
        ).thenExecuteFor(60, () -> h.assertTrue(turret(h).hover() == 2, "It stays: " + turret(h).hover())).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_saved", timeoutTicks = 400)
    public static void itIsNotSaved(GameTestHelper h) {
        ready(h, s -> outAtTwo(h, s).thenExecute(() -> {
            edit(h, tag -> {});
            h.assertTrue(turret(h).hover() == 0, "It loads in its box");
        }).thenWaitUntil(() -> h.assertTrue(turret(h).hover() == 2 && turret(h).isFiring(), "and rises again")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "soul_turret_hover_newcomer", timeoutTicks = 300)
    public static void aNewcomerSeesItOut(GameTestHelper h) {
        ready(h, s -> outAtTwo(h, s).thenExecute(() -> {
            var registries = h.getLevel().registryAccess();
            h.assertTrue(turret(h).getUpdateTag(registries).getInt("hover") == 10, "Whoever comes near is told where the gun is");
            h.assertTrue(!turret(h).saveWithoutMetadata(registries).contains("hover"), "but it is never saved");
        }).thenSucceed());
    }

    private static void staysHome(GameTestHelper h) {
        h.assertTrue(turret(h).hover() == 0 && turret(h).targets().isEmpty() && turret(h).drawnWatts() == 25_000,
                "In its box, on watch: " + turret(h).hover() + ", " + turret(h).targets() + ", " + turret(h).drawnWatts());
    }

    /** Follows a gun two blocks out that has just been given a reason to go home. */
    private static GameTestSequence comesHome(GameTestHelper h, GameTestSequence s) {
        int[] ticks = {0};
        return s.thenExecuteFor(12, () -> {
            if (ticks[0]++ > 0) h.assertTrue(!turret(h).isFiring(), "It holds its fire");
        }).thenExecute(() -> h.assertTrue(turret(h).hover() == 0, "Home: " + turret(h).hover()));
    }

    private static GameTestSequence outAtTwo(GameTestHelper h, GameTestSequence s) { return outAtTwo(h, s, 0); }

    /** Waits until the gun fires over the barrier from two blocks up. */
    private static GameTestSequence outAtTwo(GameTestHelper h, GameTestSequence s, double heat) {
        return s.thenExecute(() -> {
            behindABarrier(h);
            edit(h, tag -> tag.putDouble("heat", heat));
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring() && turret(h).hover() == 2,
                "It fires from two blocks up: " + turret(h).isFiring() + ", " + turret(h).hover()));
    }

    private static void behindABarrier(GameTestHelper h) {
        awake(h);
        barrier(h, 2);
        tough(still(h, EntityType.ZOMBIE, X, 4, Z + 8));
    }

    /** A wall three blocks in front of the turret. */
    private static void barrier(GameTestHelper h, int height) {
        for (int x = 5; x <= 15; x++) for (int y = 4; y < 4 + height; y++) h.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
    }

    // ---------------------------------------------------------------- fixtures

    /** An armed turret with an awake soul, on a full bank and no tracker. */
    private static void awake(GameTestHelper h) {
        soul(armed(h));
        bank(h, 2_000_000);
    }

    static ItemStack souls(int count) { return new ItemStack(ModItems.ARCHITECT_SOUL.get(), count); }

    /** Fits a soul, and the Sensors II that wake it. */
    static void soul(SweepTurretBlockEntity turret) {
        fit(turret, 0, 2, 0);
        turret.moduleSlots().setItem(TurretModuleSlots.SOUL, souls(1));
    }

    private static int count(Iterable<ItemEntity> items, ItemStack kind) {
        int out = 0;
        for (var item : items) if (ItemStack.isSameItem(item.getItem(), kind)) out += item.getItem().getCount();
        return out;
    }
}
