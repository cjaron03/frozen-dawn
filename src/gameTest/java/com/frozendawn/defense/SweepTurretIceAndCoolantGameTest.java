package com.frozendawn.defense;

import static com.frozendawn.defense.SweepTurretBoltsGameTest.at;
import static com.frozendawn.defense.SweepTurretBoltsGameTest.count;
import static com.frozendawn.defense.SweepTurretBoltsGameTest.hits;
import static com.frozendawn.defense.SweepTurretBoltsGameTest.placeAt;
import static com.frozendawn.defense.SweepTurretBoltsGameTest.tough;
import static com.frozendawn.defense.SweepTurretGameTest.AT;
import static com.frozendawn.defense.SweepTurretGameTest.X;
import static com.frozendawn.defense.SweepTurretGameTest.Z;
import static com.frozendawn.defense.SweepTurretGameTest.armed;
import static com.frozendawn.defense.SweepTurretGameTest.bank;
import static com.frozendawn.defense.SweepTurretGameTest.breakIt;
import static com.frozendawn.defense.SweepTurretGameTest.link;
import static com.frozendawn.defense.SweepTurretGameTest.turret;
import static com.frozendawn.defense.SweepTurretGameTest.wall;
import static com.frozendawn.defense.TrackerFixtures.ready;
import static com.frozendawn.defense.TrackerFixtures.still;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.PowerStorageBlockEntity;
import com.frozendawn.block.ReactorRadiatorBlock;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.item.PowerCellItem;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the sweep turret's bolts do to the ground they cross, and what coolant does for the gun. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SweepTurretIceAndCoolantGameTest {
    private SweepTurretIceAndCoolantGameTest() {}

    private static final int JOULES = 500_000;
    /** The one block of {@code wall} in a level bolt's way. */
    private static final BlockPos STRUCK = new BlockPos(AT.getX(), AT.getY(), 6);

    // ---------------------------------------------------------------- ice

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_ice_wall", timeoutTicks = 300)
    public static void itShootsThroughYourIceWall(GameTestHelper h) {
        iceWall(h, new GameProfile(UUID.randomUUID(), "turret_owner"));
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_command", timeoutTicks = 300)
    public static void aCommandPlacedTurretStillFires(GameTestHelper h) { iceWall(h, null); }

    private static void iceWall(GameTestHelper h, GameProfile owner) {
        var hits = hits(h);
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            if (owner != null) turret(h).placedBy(owner);
            h.assertTrue(turret(h).placer().isPresent() == (owner != null), "Placed by " + owner);
            bank(h, JOULES);
            wall(h, Blocks.ICE);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 7));
        }).thenWaitUntil(() -> h.assertTrue(count(hits, body[0]) > 3, "Hurt through the ice")
        ).thenExecute(() -> {
            for (int x = 5; x <= 15; x++) for (int y = 3; y <= 7; y++) {
                var pos = new BlockPos(x, y, 6);
                h.assertBlockPresent(pos.equals(STRUCK) ? Blocks.AIR : Blocks.ICE, pos);
            }
        }).thenSucceed());
    }

    /** Each gun shoots at its own block for 60 ticks. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_burns_nothing", timeoutTicks = 200)
    public static void itBurnsNothingElse(GameTestHelper h) {
        Block[] blocks = {Blocks.OAK_PLANKS, Blocks.WHITE_WOOL, Blocks.PACKED_ICE, Blocks.STONE, Blocks.CAMPFIRE, Blocks.TNT};
        ready(h, s -> s.thenExecute(() -> {
            for (int i = 0; i < blocks.length; i++) {
                var gun = placeAt(h, new BlockPos(3 + 3 * i, 4, 2));
                h.setBlock(new BlockPos(3 + 3 * i, 4, 6), blocks[i] == Blocks.CAMPFIRE
                        ? blocks[i].defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false) : blocks[i].defaultBlockState());
                var bolts = new TurretBolts();
                for (int tick = 0; tick < 60; tick++) {
                    // Low enough to strike a campfire.
                    if (tick % TurretBolts.EVERY == 0) bolts.shoot(gun.muzzle(), new Vec3(0, -0.15, 1), SweepAim.RANGE, TurretBolts.DAMAGE);
                    bolts.tick(h.getLevel(), gun);
                }
            }
        }).thenExecuteAfter(20, () -> {
            for (int i = 0; i < blocks.length; i++) h.assertBlockPresent(blocks[i], new BlockPos(3 + 3 * i, 4, 6));
            h.assertBlockProperty(new BlockPos(15, 4, 6), net.minecraft.world.level.block.CampfireBlock.LIT, false);
            for (var pos : BlockPos.betweenClosed(new BlockPos(0, 3, 0), new BlockPos(20, 8, 10)))
                h.assertTrue(!h.getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE), "Nothing is on fire at " + pos);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_protected", timeoutTicks = 300)
    public static void protectedGroundIsNotMelted(GameTestHelper h) {
        var hits = hits(h);
        var owner = new GameProfile(UUID.randomUUID(), "turret_owner");
        int[] asked = {0};
        listen(h, event -> {
            if (!event.getPlayer().getUUID().equals(owner.getId())) return;
            asked[0]++;
            event.setCanceled(true);
        });
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h).placedBy(owner);
            bank(h, JOULES);
            wall(h, Blocks.ICE);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 2));
        }).thenWaitUntil(() -> h.assertTrue(count(hits, body[0]) > 5, "A target in the open is hurt")
        ).thenExecute(() -> {
            h.assertTrue(asked[0] == 1, "Asked in the placer's name, and not again for a second: " + asked[0]);
            h.assertBlockPresent(Blocks.ICE, STRUCK);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_refusal", timeoutTicks = 100)
    public static void aRefusedTurretDoesNotStopAnotherActor(GameTestHelper h) {
        var stranger = new GameProfile(UUID.randomUUID(), "turret_stranger");
        listen(h, event -> { if (event.getPlayer().getUUID().equals(stranger.getId())) event.setCanceled(true); });
        h.setBlock(STRUCK, Blocks.ICE);
        var level = h.getLevel();
        var pos = h.absolutePos(STRUCK);
        long now = level.getGameTime();
        h.assertTrue(!LashWorldEffects.melt(level, FakePlayerFactory.get(level, stranger), pos, now), "Refused to the stranger");
        h.assertTrue(LashWorldEffects.melt(level, FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "turret_owner")), pos, now),
                "The owner still may, in the same second");
        h.succeed();
    }

    // ---------------------------------------------------------------- coolant

    /** Three turrets alike but for their radiators, with none, one and two. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_radiators", skyAccess = true, timeoutTicks = 400)
    public static void radiatorsBuyTime(GameTestHelper h) {
        int[] fired = new int[3];
        double[] heat = new double[3];
        ready(h, s -> s.thenExecute(() -> {
            for (int i = 0; i < 3; i++) {
                var at = new BlockPos(4 + 6 * i, 4, 2);
                placeAt(h, at).setArmed(true);
                h.setBlock(at.west(2), ModBlocks.BATTERY_BANK.get());
                ((PowerStorageBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at.west(2)))).setItem(0, PowerCellItem.charged(JOULES));
                link(h, at.west(2), at);
                h.setBlock(at.north(), ModBlocks.COOLANT_PORT.get());
                for (int r = 0; r < i; r++) radiator(h, at.north(), at.offset(2 * r - 1, 0, -2), ModBlocks.REACTOR_RADIATOR.get());
                tough(still(h, EntityType.ZOMBIE, at.getX() + 0.5, 4, 7.5));
            }
        }).thenWaitUntil(() -> {
            for (int i = 0; i < 3; i++) {
                var gun = at(h, new BlockPos(4 + 6 * i, 4, 2));
                if (gun.isFiring() && ++fired[i] == 80) heat[i] = gun.heat().heat();
            }
            for (int i = 0; i < 3; i++) h.assertTrue(heat[i] > 0, "80 ticks of fire each");
        }).thenExecute(() -> {
            h.assertTrue(Math.abs(heat[1] - heat[0] / 2) < 0.01, "One radiator halves it: " + heat[1] + " of " + heat[0]);
            h.assertTrue(Math.abs(heat[2] - heat[0] / 3) < 0.01, "Two leave a third: " + heat[2] + " of " + heat[0]);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_buried", skyAccess = true, timeoutTicks = 100)
    public static void aBuriedOrHotRadiatorDoesNotCount(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            var port = AT.north();
            var plain = new BlockPos(5, 4, 5);
            placeAt(h, AT);
            h.setBlock(port, ModBlocks.COOLANT_PORT.get());
            radiator(h, port, new BlockPos(15, 4, 5), ModBlocks.HIGH_TEMPERATURE_RADIATOR.get());
            h.assertTrue(radiators(h, AT) == 0, "A High-Temperature radiator is not for this");
            radiator(h, port, plain, ModBlocks.REACTOR_RADIATOR.get());
            h.assertTrue(radiators(h, AT) == 1, "A CFU-7 in the open is");
            for (var face : Direction.values()) h.setBlock(plain.relative(face), Blocks.STONE);
            h.assertTrue(radiators(h, AT) == 0, "until it is buried");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_glow", skyAccess = true, timeoutTicks = 400)
    public static void radiatorsGlowOnlyWhileItFires(GameTestHelper h) {
        var plain = new BlockPos(5, 4, 5);
        Mob[] body = {null};
        Consumer<Boolean> glows = hot -> h.assertTrue(h.getBlockState(plain).getValue(ReactorRadiatorBlock.HOT) == hot, "Glowing: " + hot);
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            h.setBlock(AT.north(), ModBlocks.COOLANT_PORT.get());
            radiator(h, AT.north(), plain, ModBlocks.REACTOR_RADIATOR.get());
        }).thenExecuteAfter(45, () -> {
            glows.accept(false);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 5));
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring(), "It fires")
        ).thenExecute(() -> {
            glows.accept(true);
            body[0].discard();
        }).thenExecuteAfter(3, () -> {
            glows.accept(false);
            tough(still(h, EntityType.ZOMBIE, X, 4, Z + 5));
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring(), "It fires again")
        ).thenExecute(() -> {
            glows.accept(true);
            breakIt(h);
            glows.accept(false);
        }).thenSucceed());
    }

    /** The glow is saved with the radiator, so a world closed mid-fire must put it out when it opens again. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_glow_reload", skyAccess = true, timeoutTicks = 400)
    public static void aReloadMidFirePutsItsRadiatorsOut(GameTestHelper h) {
        var plain = new BlockPos(5, 4, 5);
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            h.setBlock(AT.north(), ModBlocks.COOLANT_PORT.get());
            radiator(h, AT.north(), plain, ModBlocks.REACTOR_RADIATOR.get());
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 5));
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring() && h.getBlockState(plain).getValue(ReactorRadiatorBlock.HOT), "It fires, cooled")
        ).thenExecute(() -> {
            var level = h.getLevel();
            var at = h.absolutePos(AT);
            var saved = turret(h).saveWithFullMetadata(level.registryAccess());
            body[0].discard();
            level.removeBlockEntity(at);
            h.setBlock(plain, h.getBlockState(plain).setValue(ReactorRadiatorBlock.HOT, true));
            level.setBlockEntity(BlockEntity.loadStatic(at, level.getBlockState(at), saved, level.registryAccess()));
        }).thenExecuteAfter(5, () -> h.assertTrue(!h.getBlockState(plain).getValue(ReactorRadiatorBlock.HOT), "Put out after the reload")
        ).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_one_port", skyAccess = true, timeoutTicks = 100)
    public static void onePortCoolsOneTurret(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            var port = AT.east();
            var other = port.east();
            placeAt(h, other);
            placeAt(h, AT);
            h.setBlock(port, ModBlocks.COOLANT_PORT.get());
            radiator(h, port, new BlockPos(5, 4, 5), ModBlocks.REACTOR_RADIATOR.get());
            h.assertTrue(radiators(h, AT) == 1 && radiators(h, other) == 0, "The first in position order gets it");
            h.setBlock(AT, Blocks.AIR);
            h.assertTrue(radiators(h, other) == 1, "and the next one once that is gone");
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    private static int radiators(GameTestHelper h, BlockPos turret) { return TurretCoolant.radiators(h.getLevel(), h.absolutePos(turret)).size(); }

    private static void radiator(GameTestHelper h, BlockPos port, BlockPos at, Block block) {
        h.setBlock(at, block);
        link(h, port, at);
    }

    /** Hears block breaks until the test ends. */
    private static void listen(GameTestHelper h, Consumer<BlockEvent.BreakEvent> heard) {
        NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, heard);
        h.testInfo.addListener(new GameTestListener() {
            public void testStructureLoaded(GameTestInfo info) { }
            public void testPassed(GameTestInfo info, GameTestRunner runner) { NeoForge.EVENT_BUS.unregister(heard); }
            public void testFailed(GameTestInfo info, GameTestRunner runner) { NeoForge.EVENT_BUS.unregister(heard); }
            public void testAddedForRerun(GameTestInfo old, GameTestInfo next, GameTestRunner runner) { }
        });
    }
}
