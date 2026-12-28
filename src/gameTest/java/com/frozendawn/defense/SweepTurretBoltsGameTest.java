package com.frozendawn.defense;

import static com.frozendawn.defense.SweepTurretGameTest.*;
import static com.frozendawn.defense.TrackerFixtures.*;
import static com.frozendawn.defense.WallTrackerGameTest.POWERED_PING;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.data.ApocalypseState;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.init.ModDamageTypes;
import com.frozendawn.init.ModEffects;
import com.frozendawn.init.ModItems;
import com.frozendawn.item.PowerCellItem;
import com.frozendawn.world.CombustionAtmosphere;
import com.frozendawn.world.TemperatureManager;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sweep turret's bolts: what they do to whom, and what firing does to the gun. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SweepTurretBoltsGameTest {
    private SweepTurretBoltsGameTest() {}

    /** Twelve seconds of fire. */
    private static final int JOULES = 2_000_000;
    private static final float BOLT = TurretBolts.DAMAGE;
    /** Still a mover to a tracker, but too slow to dodge a bolt in flight by turning round. */
    private static final double SLOW = 0.06;

    // ---------------------------------------------------------------- damage

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_eight", timeoutTicks = 300)
    public static void itDoesEightASecond(GameTestHelper h) {
        var hits = hits(h);
        Mob[] body = {null};
        int[] before = {0};
        Runnable eight = () -> {
            float dealt = (count(hits, body[0]) - before[0]) * BOLT;
            h.assertTrue(Math.abs(dealt - 8) <= BOLT + 0.01, "Eight in a second, give or take a bolt: " + dealt);
        };
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 15));
        }).thenWaitUntil(() -> h.assertTrue(count(hits, body[0]) > 0, "Hit far off")
        ).thenExecute(() -> before[0] = count(hits, body[0])
        ).thenExecuteAfter(20, () -> {
            eight.run();
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 5));
        }).thenWaitUntil(() -> h.assertTrue(count(hits, body[0]) > 0, "Hit close by")
        ).thenExecute(() -> before[0] = count(hits, body[0])
        ).thenExecuteAfter(20, () -> {
            eight.run();
            for (var hit : hits) h.assertTrue(Math.abs(hit.damage - 1.2F) < 0.001, "A bolt does 1.2: " + hit.damage);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_runner", timeoutTicks = 400)
    public static void itHitsARunner(GameTestHelper h) {
        var hits = hits(h);
        Mob[] zombie = {null};
        int[] leg = {0}, before = {0};
        double[] step = {0};
        ready(h, s -> {
            s.thenExecute(() -> {
                armed(h);
                bank(h, JOULES);
                linkTracker(h);
                zombie[0] = tough(still(h, EntityType.ZOMBIE, 9, 4, Z + 12));
                step[0] = 0.2;
            }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring() && h.relativeVec(zombie[0].position()).x < 9.5, "Firing")
            ).thenExecute(() -> leg[0] = 1
            ).thenExecuteAfter(9, () -> before[0] = count(hits, zombie[0])
            ).thenExecuteAfter(20, () -> {
                float dealt = (count(hits, zombie[0]) - before[0]) * BOLT;
                h.assertTrue(dealt >= 6 - 0.01, "A runner takes most of it: " + dealt);
            }).thenSucceed();
            // Paces until the gun has it, then runs straight across the arc.
            h.startSequence().thenExecuteFor(100_000, () -> {
                if (zombie[0] == null) return;
                double x = h.relativeVec(zombie[0].position()).x;
                if (leg[0] == 1) step[0] = 0.25;
                else if (x > 11) step[0] = -0.2;
                else if (x < 9) step[0] = 0.2;
                zombie[0].setDeltaMovement(step[0], 0, 0);
            });
        });
    }

    /** The balance rule: 40 health, no armour, four to five seconds. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_architect", timeoutTicks = 400)
    public static void anArchitectLastsFourSeconds(GameTestHelper h) {
        var hits = hits(h);
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            body[0] = health(still(h, EntityType.ZOMBIE, X, 4, Z + 6), 40);
        }).thenWaitUntil(() -> h.assertTrue(body[0].isDeadOrDying(), "It dies")
        ).thenExecute(() -> {
            long lasted = h.getTick() - hits.getFirst().tick;
            h.assertTrue(lasted >= 80 && lasted <= 100, "It lasts four to five seconds: " + lasted);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_crowd", timeoutTicks = 400)
    public static void aCrowdSharesTheGun(GameTestHelper h) {
        var hits = hits(h);
        Mob[] body = {null, null, null};
        int[] before = {0, 0, 0};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            linkTracker(h);
            body[0] = tough(walker(h, EntityType.ZOMBIE, 9.5, 4, Z + 4, SLOW));
            body[1] = tough(walker(h, EntityType.ZOMBIE, 5, 4, Z + 7, SLOW));
            body[2] = tough(walker(h, EntityType.ZOMBIE, 14, 4, Z + 7, SLOW));
        }).thenWaitUntil(() -> h.assertTrue(turret(h).targets().size() == 3 && turret(h).isFiring(), "Three in its sights")
        ).thenExecuteAfter(8, () -> {
            for (int i = 0; i < 3; i++) before[i] = count(hits, body[i]);
        }).thenExecuteAfter(72, () -> {
            double[] share = new double[3];
            double all = 0;
            for (int i = 0; i < 3; i++) all += share[i] = count(hits, body[i]) - before[i];
            h.assertTrue(all >= 18, "It keeps its rate: " + all);
            h.assertTrue(Math.abs(share[0] / all - 0.5) <= 0.1, "Half for the nearest: " + share[0] / all);
            for (int i = 1; i < 3; i++) h.assertTrue(Math.abs(share[i] / all - 0.25) <= 0.1, "A quarter each for the rest: " + share[i] / all);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_first_body", timeoutTicks = 200)
    public static void aBoltStopsAtTheFirstBody(GameTestHelper h) {
        var hits = hits(h);
        Mob[] body = {null, null, null, null};
        var bolts = new TurretBolts();
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            // The far one is there first, and both are in reach of the same tick of flight.
            body[1] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 5));
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 4));
            body[2] = tough(still(h, EntityType.ZOMBIE, X + 1.5, 4, Z + 3));
            body[3] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 14));
            h.setBlock(new BlockPos(10, 4, 13), Blocks.STONE);
            bolts.shoot(turret(h).muzzle(), new Vec3(0, 0, 1), TurretModules.NONE);
        }).thenExecuteFor(12, () -> bolts.tick(h.getLevel(), turret(h))
        ).thenExecute(() -> {
            h.assertTrue(count(hits, body[0]) == 1 && hits.size() == 1, "Only the nearest in line is hurt, once: " + hits.size());
            body[0].discard();
            body[1].discard();
            bolts.shoot(turret(h).muzzle(), new Vec3(0, 0, 1), TurretModules.NONE);
        }).thenExecuteFor(12, () -> bolts.tick(h.getLevel(), turret(h))
        ).thenExecute(() -> h.assertTrue(hits.size() == 1, "Nobody behind a wall is hurt: " + hits.size())
        ).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_third", timeoutTicks = 200)
    public static void aThirdTurretAddsNothing(GameTestHelper h) {
        var hits = hits(h);
        Mob[] body = {null, null};
        var guns = new ArrayList<Gun>();
        int[] tick = {0};
        ready(h, s -> s.thenExecute(() -> {
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 6));
            for (int x : new int[]{8, 10, 12}) guns.add(gun(h, new BlockPos(x, 4, 2), body[0]));
            // Behind the first, on the third gun's line and nobody else's.
            var line = guns.get(2);
            var spot = h.relativeVec(line.turret.muzzle().add(line.direction.scale(4 * 2.7)));
            body[1] = tough(still(h, EntityType.ZOMBIE, spot.x, 4, spot.z));
        }).thenExecuteFor(60, () -> {
            for (var gun : guns) gun.fire(h, tick[0]);
            tick[0]++;
        }).thenExecute(() -> {
            int front = count(hits, body[0]), behind = count(hits, body[1]);
            h.assertTrue(Math.abs(front - 40) <= 2, "The damage of two: " + front);
            h.assertTrue(behind >= 15, "The third goes on through: " + behind);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_seared", timeoutTicks = 200)
    public static void itNeverPassesSearedOne(GameTestHelper h) {
        Mob[] body = {null};
        var guns = new ArrayList<Gun>();
        int[] tick = {0};
        ready(h, s -> s.thenExecute(() -> {
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 6));
            for (int x : new int[]{8, 12}) guns.add(gun(h, new BlockPos(x, 4, 2), body[0]));
        }).thenExecuteFor(60, () -> {
            for (var gun : guns) gun.fire(h, tick[0]);
            tick[0]++;
            var seared = body[0].getEffect(ModEffects.SEARED);
            h.assertTrue(tick[0] < 8 || seared != null && seared.getAmplifier() == 0, "Seared I and no deeper: " + seared);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_badge_bolt", timeoutTicks = 400)
    public static void theBadgeDoesNotStopABolt(GameTestHelper h) {
        var hits = hits(h);
        ServerPlayer[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            linkTracker(h);
            player[0] = player(h, X, Z + 2);
            player[0].getInventory().setItem(5, new ItemStack(ModItems.ORSA_ID_BADGE.get()));
            tough(walker(h, EntityType.ZOMBIE, 9.5, 4, Z + 10));
        }).thenWaitUntil(() -> h.assertTrue(count(hits, player[0]) > 0, "The player in the way is hurt")
        ).thenExecute(() -> {
            h.assertTrue(!turret(h).fixedAim() && !turret(h).targets().contains(player[0]), "though it never aimed at them");
            turret(h).setArmed(false);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_shield", timeoutTicks = 200)
    public static void aShieldBlocksHalf(GameTestHelper h) {
        var hits = hits(h);
        ServerPlayer[] player = {null};
        var bolts = new TurretBolts();
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            player[0] = player(h, X, Z + 5);
            player[0].setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        }).thenExecuteAfter(65, () -> { // a new player cannot be hurt for three seconds
            player[0].setYRot(180);
            player[0].setYHeadRot(180);
            player[0].startUsingItem(InteractionHand.OFF_HAND);
            for (int i = 0; i < 6; i++) player[0].doTick();
            player[0].setPos(h.absoluteVec(new Vec3(X, 4, Z + 5))); // those ticks let it fall
            h.assertTrue(player[0].isBlocking(), "The shield is up");
            bolts.shoot(turret(h).muzzle(), new Vec3(0, 0, 1), TurretModules.NONE);
            for (int i = 0; i < 4; i++) bolts.tick(h.getLevel(), turret(h));
            h.assertTrue(hits.size() == 1 && Math.abs(hits.getFirst().damage - 0.6F) < 0.001, "Half gets through from the front: " + hits);
            player[0].setYRot(0);
            player[0].setYHeadRot(0);
            bolts.shoot(turret(h).muzzle(), new Vec3(0, 0, 1), TurretModules.NONE);
            for (int i = 0; i < 4; i++) bolts.tick(h.getLevel(), turret(h));
            h.assertTrue(hits.size() == 2 && Math.abs(hits.get(1).damage - 1.2F) < 0.001, "and all of it from behind: " + hits);
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- the laser and the trigger

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_laser_line", timeoutTicks = 300)
    public static void theLaserComesFirst(GameTestHelper h) { laser(h, false); }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_laser_tracker", timeoutTicks = 400)
    public static void theLaserComesFirstOnATracker(GameTestHelper h) { laser(h, true); }

    /** The body steps into view five ticks before an allocation, so the power is there well before the half second is up. */
    private static void laser(GameTestHelper h, boolean tracked) {
        var hits = hits(h);
        long[] found = {-1};
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            wall(h, Blocks.STONE);
            if (tracked) linkTracker(h);
            body[0] = tough(tracked ? walker(h, EntityType.ZOMBIE, 9.5, 4, Z + 7) : still(h, EntityType.ZOMBIE, X, 4, Z + 7));
        }).thenExecuteAfter(tracked ? POWERED_PING + 2 : PAID, () -> h.assertTrue(turret(h).targets().isEmpty(), "Hidden")
        ).thenWaitUntil(() -> onTick(h, 15)
        ).thenExecute(() -> wall(h, Blocks.AIR)
        ).thenWaitUntil(() -> {
            if (found[0] < 0 && !turret(h).targets().isEmpty()) found[0] = h.getTick();
            h.assertTrue(!hits.isEmpty(), "Hit");
        }).thenExecute(() -> {
            long waited = hits.getFirst().tick - found[0];
            h.assertTrue(waited >= 10 && waited <= 20, "The laser rests on it for half a second: " + waited);
        }).thenSucceed());
    }

    /** A bank with too little for 80 kW recovers while the turret holds its aim: the laser shows before the first bolt. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_laser_recovered", timeoutTicks = 400)
    public static void theLaserComesFirstWhenPowerReturns(GameTestHelper h) {
        var hits = hits(h);
        long[] filled = {0};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, 75_000);
            tough(still(h, EntityType.ZOMBIE, X, 4, Z + 7));
        }).thenExecuteAfter(PAID + 40, () -> h.assertTrue(status(h) == SweepTurretBlock.Status.NO_POWER && hits.isEmpty(), "Dark: " + status(h))
        ).thenWaitUntil(() -> onTick(h, 15)
        ).thenExecute(() -> {
            storage(h).setItem(0, PowerCellItem.charged(PowerCellItem.CAPACITY_JOULES));
            filled[0] = h.getTick();
        }).thenWaitUntil(() -> h.assertTrue(!hits.isEmpty(), "Hit")
        ).thenExecute(() -> {
            // Five ticks to the next allocation, then the half second.
            long waited = hits.getFirst().tick - filled[0];
            h.assertTrue(waited >= 15, "The laser rests on it for half a second: " + waited);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_lost", timeoutTicks = 300)
    public static void aLostTargetStopsTheFire(GameTestHelper h) {
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 7));
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring(), "Firing")
        ).thenExecute(() -> body[0].discard()
        ).thenExecuteAfter(1, () -> h.assertTrue(!turret(h).isFiring() && status(h) == SweepTurretBlock.Status.WATCHING, "It stops at once")
        ).thenWaitUntil(() -> onTick(h, 2)
        ).thenExecute(() -> h.assertTrue(turret(h).demandWatts() == 25_000, "and is back on 25 kW: " + turret(h).demandWatts())).thenSucceed());
    }

    // ---------------------------------------------------------------- heat and wear

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_heat", timeoutTicks = 600)
    public static void itOverheats(GameTestHelper h) {
        var hits = hits(h);
        Mob[] body = {null};
        int[] fired = {0}, before = {0};
        double[] start = {-1};
        ready(h, s -> {
            s.thenExecute(() -> {
                armed(h);
                bank(h, JOULES);
                edit(h, tag -> tag.putDouble("heat", 0.75));
                body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 7));
            }).thenWaitUntil(() -> {
                // It cools until it has power, so the count runs from the heat it opened fire at.
                if (turret(h).isFiring()) {
                    if (fired[0]++ == 0) start[0] = turret(h).heat().heat();
                }
                h.assertTrue(status(h) == SweepTurretBlock.Status.OVERHEATED, "It overheats");
            }).thenExecute(() -> {
                double expected = (1 - start[0]) * fireTicks(h);
                h.assertTrue(Math.abs(fired[0] - expected) <= 3, "It fires as long as the air allows: " + fired[0] + " of " + expected);
                h.assertTrue(turret(h).demandWatts() == 0 && !turret(h).wantsPower() && !turret(h).isFiring(), "Locked out, it draws nothing");
            }).thenExecuteAfter(8, () -> before[0] = hits.size()
            ).thenExecuteAfter(108, () -> {
                h.assertTrue(status(h) == SweepTurretBlock.Status.OVERHEATED, "Locked out for six seconds");
                h.assertTrue(hits.size() == before[0], "with no bolt fired");
                h.assertTrue(turret(h).wear() == 0, "and no harm to the barrel");
            }).thenWaitUntil(() -> h.assertTrue(hits.size() > before[0], "Then it fires again")).thenSucceed();
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_wreck_itself", timeoutTicks = 600)
    public static void withoutTheCutoffItWrecksItself(GameTestHelper h) {
        var hits = hits(h);
        int[] from = {0}, before = {0};
        long[] began = {0};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            turret(h).setCutoff(false);
            tough(still(h, EntityType.ZOMBIE, X, 4, Z + 7));
        }).thenWaitUntil(() -> h.assertTrue(turret(h).isFiring(), "Firing")
        ).thenExecute(() -> {
            edit(h, tag -> { tag.putDouble("heat", 1); tag.putInt("wear", 300); });
            began[0] = h.getTick();
        }).thenExecuteAfter(60, () -> h.assertTrue(turret(h).isFiring() && status(h) == SweepTurretBlock.Status.FIRING, "It fires on past the limit")
        ).thenWaitUntil(() -> h.assertTrue(status(h) == SweepTurretBlock.Status.WRECKED, "It burns out")
        ).thenExecute(() -> {
            long lasted = h.getTick() - began[0];
            // One laser wait and at most one unpaid second come on top of the hundred ticks of wear.
            h.assertTrue(lasted >= 100 && lasted <= 135, "One tick of barrel for each tick of fire: " + lasted);
        }).thenExecuteAfter(10, () -> {
            before[0] = hits.size();
            turret(h).setArmed(true);
            h.assertTrue(!turret(h).armed() && turret(h).demandWatts() == 0 && !turret(h).wantsPower(), "A wreck cannot be armed");
        }).thenExecuteAfter(45, () ->
                h.assertTrue(hits.size() == before[0] && status(h) == SweepTurretBlock.Status.WRECKED, "and never fires again")).thenSucceed());
    }

    // ---------------------------------------------------------------- kills and awards

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_kills", timeoutTicks = 500)
    public static void aBurnDeathCounts(GameTestHelper h) {
        var hits = hits(h);
        Mob[] body = {null, null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, JOULES);
            body[1] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 7));
        }).thenWaitUntil(() -> h.assertTrue(count(hits, body[1]) > 0, "One hit")
        ).thenExecute(() -> body[0] = tough(still(h, EntityType.ZOMBIE, X, 4, Z + 5))
        ).thenWaitUntil(() -> h.assertTrue(count(hits, body[0]) > 0, "Then one in front of it")
        ).thenExecute(() -> turret(h).setArmed(false)
        ).thenExecuteAfter(48, () -> {
            burn(body[0]);
            h.assertTrue(body[0].isDeadOrDying() && turret(h).kills() == 1, "A burn death soon after counts: " + turret(h).kills());
        }).thenExecuteAfter(72, () -> {
            burn(body[1]);
            h.assertTrue(body[1].isDeadOrDying() && turret(h).kills() == 1, "One six seconds later does not: " + turret(h).kills());
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_friendly", timeoutTicks = 300)
    public static void friendlyFireIsAwarded(GameTestHelper h) {
        var hits = hits(h);
        ServerPlayer[] player = {null, null};
        ready(h, s -> s.thenExecute(() -> {
            player[0] = player(h, X, 1);
            player[1] = player(h, X, Z + 7);
            placeByHand(h, player[0], new ItemStack(ModItems.SWEEP_TURRET.get())).setArmed(true);
            bank(h, JOULES);
        }).thenWaitUntil(() -> h.assertTrue(count(hits, player[1]) > 0, "Someone else is hit")
        ).thenExecute(() -> {
            h.assertTrue(!awarded(player[0], "friendly_fire_isnt") && !awarded(player[1], "friendly_fire_isnt"), "That earns nothing");
            player[0].setPos(h.absoluteVec(new Vec3(X, 4, Z + 4)));
        }).thenWaitUntil(() -> h.assertTrue(count(hits, player[0]) > 0, "Its owner is hit")
        ).thenExecute(() -> {
            h.assertTrue(awarded(player[0], "friendly_fire_isnt") && !awarded(player[1], "friendly_fire_isnt"), "Only the owner earns it");
            turret(h).setArmed(false);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_perimeter", timeoutTicks = 300)
    public static void fourTurretsMakeAPerimeter(GameTestHelper h) {
        ServerPlayer[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            player[0] = player(h, X, 1);
            for (int i = 0; i < 4; i++) {
                var turret = placeAt(h, new BlockPos(4 + 3 * i, 4, 4));
                turret.placedBy(player[0].getGameProfile());
                if (i < 3) turret.setArmed(true);
                if (i > 0) link(h, new BlockPos(1 + 3 * i, 4, 4), new BlockPos(4 + 3 * i, 4, 4));
            }
        }).thenExecuteAfter(25, () -> {
            h.assertTrue(!awarded(player[0], "perimeter"), "Three armed are not enough");
            at(h, new BlockPos(13, 4, 4)).setArmed(true);
        }).thenExecuteAfter(25, () -> h.assertTrue(awarded(player[0], "perimeter"), "Four are")).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    record Hit(LivingEntity body, float damage, long tick) {}

    /** Every bolt that lands during this test, as the damage it did. Seared's own damage is left out. */
    static List<Hit> hits(GameTestHelper h) {
        var out = new ArrayList<Hit>();
        Consumer<LivingDamageEvent.Post> listen = event -> {
            if (event.getSource().is(ModDamageTypes.SWEEP_TURRET) && h.getBounds().inflate(1).contains(event.getEntity().position()))
                out.add(new Hit(event.getEntity(), event.getNewDamage(), h.getTick()));
        };
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, listen);
        h.testInfo.addListener(new GameTestListener() {
            public void testStructureLoaded(GameTestInfo info) { }
            public void testPassed(GameTestInfo info, GameTestRunner runner) { NeoForge.EVENT_BUS.unregister(listen); }
            public void testFailed(GameTestInfo info, GameTestRunner runner) { NeoForge.EVENT_BUS.unregister(listen); }
            public void testAddedForRerun(GameTestInfo old, GameTestInfo next, GameTestRunner runner) { }
        });
        return out;
    }

    static int count(List<Hit> hits, LivingEntity body) { return (int) hits.stream().filter(hit -> hit.body == body).count(); }

    static <T extends Mob> T health(T mob, float health) {
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.setHealth(health);
        return mob;
    }

    static <T extends Mob> T tough(T mob) { return health(mob, 1000); }

    static void burn(LivingEntity body) { body.hurt(body.damageSources().source(ModDamageTypes.SEARED), 10_000); }

    /** How long a turret here can fire from cold, worked out from the air in front of it. */
    static int fireTicks(GameTestHelper h) {
        var level = h.getLevel();
        var front = h.absolutePos(AT.south());
        var state = ApocalypseState.get(level.getServer());
        return TurretHeat.fireTicks(TemperatureManager.getTemperatureAt(level, front, state.getCurrentDay(), state.getTotalDays()),
                !CombustionAtmosphere.canBurnAt(level, front), 0);
    }

    static boolean awarded(ServerPlayer player, String name) {
        var holder = player.getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, name));
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    static SweepTurretBlockEntity placeAt(GameTestHelper h, BlockPos at) {
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, ModBlocks.SWEEP_TURRET.get().defaultBlockState()
                .setValue(SweepTurretBlock.FACE, AttachFace.FLOOR).setValue(SweepTurretBlock.FACING, Direction.SOUTH));
        return at(h, at);
    }

    static SweepTurretBlockEntity at(GameTestHelper h, BlockPos at) {
        return (SweepTurretBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
    }

    /** A turret whose bolts the test fires itself, every third tick at one body. */
    record Gun(SweepTurretBlockEntity turret, TurretBolts bolts, Vec3 direction) {
        void fire(GameTestHelper h, int tick) {
            if (tick % TurretBolts.EVERY == 0) bolts.shoot(turret.muzzle(), direction, turret.modules());
            bolts.tick(h.getLevel(), turret);
        }
    }

    static Gun gun(GameTestHelper h, BlockPos at, LivingEntity body) {
        var turret = placeAt(h, at);
        return new Gun(turret, new TurretBolts(), body.getBoundingBox().getCenter().subtract(turret.muzzle()).normalize());
    }
}
