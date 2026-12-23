package com.frozendawn.defense;

import static com.frozendawn.defense.ArcFenceGameTest.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.entity.ArchitectEntity;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModEntities;
import com.frozendawn.init.ModItems;
import com.frozendawn.power.PowerNetworks;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Arc Fence's shock and the Architect stun: Rulings 5 and 6 of docs/arc-fence-plan.md. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcFenceShockGameTest {
    /** Where a 0.6-wide body stands pressed against the south face of the wire at (4, Y, Z). */
    static final Vec3 AGAINST = new Vec3(4.5, Y, Z + 9 / 16.0 + 0.3 + 0.01);

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 300)
    public static void aLiveWireShocks(GameTestHelper h) {
        Zombie[] zombie = {null};
        double[] health = {0};
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 10))
                .thenExecuteAfter(FIRST_LIVE, () -> {
                    h.assertTrue(live(h, 4), "The span is live");
                    zombie[0] = TrackerFixtures.still(h, EntityType.HUSK, AGAINST.x, AGAINST.y, AGAINST.z);
                    health[0] = zombie[0].getHealth();
                }).thenExecuteAfter(2, () -> {
                    var z = zombie[0];
                    h.assertTrue(Math.abs(health[0] - z.getHealth() - 4) < 1e-4, "4 damage, not " + (health[0] - z.getHealth()));
                    var slow = z.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    h.assertTrue(slow != null && slow.getAmplifier() == 1 && slow.getDuration() > 50 && slow.getDuration() <= 60,
                            "Slowness II for 60 ticks: " + slow);
                    h.assertTrue(z.getZ() > h.absoluteVec(AGAINST).z + 0.1, "Knocked back off the wire, south: " + z.getZ());
                }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 300)
    public static void aDeadWireDoesNot(GameTestHelper h) {
        Zombie[] zombie = {null};
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 7);  // no supply: dead
            floor(h);
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(!live(h, 4), "Unpowered, the span is dead");
            zombie[0] = TrackerFixtures.still(h, EntityType.HUSK, AGAINST.x, AGAINST.y, AGAINST.z);
        }).thenExecuteAfter(20, () -> {
            var z = zombie[0];
            h.assertTrue(z.getHealth() == z.getMaxHealth() && !z.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Dead wire does nothing");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 300)
    public static void aPlayerWithABadgeIsShockedToo(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 10))
                .thenExecuteAfter(FIRST_LIVE, () -> {
                    var player = TrackerFixtures.player(h, AGAINST.x, AGAINST.z);
                    player.getInventory().setItem(0, new ItemStack(ModItems.ORSA_ID_BADGE.get()));
                    vulnerable(player);
                    h.runAfterDelay(3, () -> {
                        h.assertTrue(player.getHealth() <= player.getMaxHealth() - 4 + 1e-4,
                                "The badge makes no difference: " + player.getHealth());
                        h.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and the player is slowed");
                        h.succeed();
                    });
                }));
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 400)
    public static void aPinnedMobIsShockedEveryTenTicks(GameTestHelper h) {
        var core = h.absolutePos(new BlockPos(4, Y, 8));
        Zombie[] zombie = {null};
        // (game time, health, network demand) each tick while pinned and a little after.
        List<long[]> samples = new ArrayList<>();
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 7);
            floor(h);
            // Only the west post is bound: it pays for every shock.
            supply(h, core, 50, post(h, 2));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 4), "The span is live");
            var z = TrackerFixtures.still(h, EntityType.HUSK, AGAINST.x, AGAINST.y, AGAINST.z);
            z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            z.setHealth(100);
            zombie[0] = z;
        }).thenExecuteFor(140, () -> {
            var z = zombie[0];
            if (samples.size() < 100) {
                z.setPos(h.absoluteVec(AGAINST));
                z.setDeltaMovement(Vec3.ZERO);
            }
            samples.add(new long[]{h.getLevel().getGameTime(), (long) Math.round(z.getHealth() * 1000),
                    PowerNetworks.monitorReading(h.getLevel(), core).demandWatts()});
        }).thenExecute(() -> {
            // Shocks seen in the 100 pinned ticks, and in each grid window: a shock at tick t is billed in window (t - 1) / 20.
            int shocks = 0;
            java.util.Map<Long, Integer> byWindow = new java.util.HashMap<>();
            for (int i = 1; i < samples.size(); i++) {
                if (samples.get(i)[1] < samples.get(i - 1)[1]) {
                    if (i < 100) shocks++;
                    byWindow.merge(Math.floorDiv(samples.get(i)[0] - 1, 20), 1, Integer::sum);
                }
            }
            h.assertTrue(shocks == 10, "Ten shocks in 100 pinned ticks, not " + shocks);
            // The allocation at tick T (seen from the tick after) bills the shocks of the window that ends at T.
            int checked = 0;
            for (int i = 1; i < samples.size(); i++) {
                long seen = samples.get(i)[0] - 1;
                if (seen % 20 != 0 || seen <= samples.get(0)[0]) continue;
                long window = Math.floorDiv(seen - 1, 20);
                long want = 500 + 1000L * byWindow.getOrDefault(window, 0);
                h.assertTrue(samples.get(i)[2] == want, "Allocation at " + seen + " should ask " + want + " W, not " + samples.get(i)[2]);
                checked++;
            }
            h.assertTrue(checked >= 5, "Checked the allocations: " + checked);
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 400)
    public static void anArchitectIsStunnedForTwoSeconds(GameTestHelper h) {
        ArchitectEntity[] architect = {null};
        LivingEntity[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            poweredFence(h, 10);
            architect[0] = h.spawn(ModEntities.ARCHITECT.get(), new BlockPos(4, Y, 9));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 4), "The span is live");
            h.assertTrue(ArcFenceWireBlock.shock(h.getLevel(), h.absolutePos(new BlockPos(4, Y, Z)), architect[0]), "It is shocked");
            h.assertTrue(architect[0].isStunned(), "and stunned");
            player[0] = TrackerFixtures.player(h, 4.5, 13.5);
        }).thenExecuteFor(20, () -> h.assertTrue(architect[0].isStunned() && player[0].getHealth() == player[0].getMaxHealth(),
                        "Stunned, it attacks no one"))
                .thenExecute(() -> h.assertTrue(ArcFenceWireBlock.shock(h.getLevel(), h.absolutePos(new BlockPos(4, Y, Z)), architect[0]),
                        "A second shock at tick 20"))
                .thenExecuteAfter(18, () -> h.assertTrue(architect[0].isStunned(), "Still stunned at tick 38"))
                .thenExecuteAfter(4, () -> h.assertTrue(!architect[0].isStunned(), "Free by tick 42: the second shock did not restart it"))
                .thenSucceed());
    }

    /** However it is held on the wire, an Architect gets three seconds in five to act; the damage never rests. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 400)
    public static void aPinnedArchitectGetsFree(GameTestHelper h) {
        ArchitectEntity[] architect = {null};
        long[] start = {0};
        ready(h, s -> s.thenExecute(() -> {
            architect[0] = h.spawn(ModEntities.ARCHITECT.get(), new BlockPos(10, Y, 10));
            start[0] = h.getTick();
        }).thenExecuteFor(112, () -> {
            long tick = h.getTick() - start[0];
            architect[0].setHealth(Math.max(architect[0].getHealth(), 10));  // eleven shocks must not kill it
            float before = architect[0].getHealth();
            if (tick % 10 == 0) {
                h.assertTrue(ArcFenceWireBlock.shock(h.getLevel(), architect[0].blockPosition().north(), architect[0]), "Shocked at tick " + tick);
                h.assertTrue(architect[0].getHealth() < before, "Every shock hurts, tick " + tick);
            }
            if (tick <= 38) h.assertTrue(architect[0].isStunned(), "Stunned at tick " + tick);
            if (tick >= 42 && tick <= 98) h.assertTrue(!architect[0].isStunned(), "Free at tick " + tick);
        }).thenExecute(() -> h.assertTrue(architect[0].isStunned(), "Stunned again by tick 112")).thenSucceed());
    }

    /** The owner's pass: Architects scaffolded over the fence. Live wire arcs to one within a block, touching or not. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 300)
    public static void liveWireArcsToANearbyArchitect(GameTestHelper h) {
        double south = Z + 9 / 16.0, north = Z + 7 / 16.0;
        ArchitectEntity[] near = {null}, far = {null};
        LivingEntity[] husk = {null};
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 10))
                .thenExecuteAfter(FIRST_LIVE, () -> {
                    h.assertTrue(live(h, 4), "The span is live");
                    near[0] = architectAt(h, 3.5, south + 0.8 + 0.3);
                    far[0] = architectAt(h, 4.5, north - 1.5 - 0.3);
                    husk[0] = TrackerFixtures.still(h, EntityType.HUSK, 5.5, Y, south + 0.8 + 0.3);
                }).thenExecuteAfter(3, () -> {
                    h.assertTrue(near[0].getHealth() < near[0].getMaxHealth() && near[0].isStunned(),
                            "An Architect 0.8 blocks off the wire is arced to and stunned");
                    h.assertTrue(far[0].getHealth() == far[0].getMaxHealth() && !far[0].isStunned(),
                            "One 1.5 blocks off is not");
                    h.assertTrue(husk[0].getHealth() == husk[0].getMaxHealth(), "A husk 0.8 blocks off must still touch the wire");
                }).thenSucceed());
    }

    /** The owner's pass: a zombie stood against a post, half a block from the wire, unhurt. Only hostile mobs are arced to. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 300)
    public static void liveWireArcsToAHostileMobCloseBy(GameTestHelper h) {
        double south = Z + 9 / 16.0;
        LivingEntity[] husk = {null}, pig = {null};
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 10))
                .thenExecuteAfter(FIRST_LIVE, () -> {
                    h.assertTrue(live(h, 4), "The span is live");
                    husk[0] = TrackerFixtures.still(h, EntityType.HUSK, 3.5, Y, south + 0.4 + 0.3);
                    pig[0] = TrackerFixtures.still(h, EntityType.PIG, 5.5, Y, south + 0.4 + 0.45);
                }).thenExecuteAfter(3, () -> {
                    h.assertTrue(husk[0].getHealth() < husk[0].getMaxHealth(), "A husk 0.4 blocks off the wire is arced to");
                    h.assertTrue(pig[0].getHealth() == pig[0].getMaxHealth(), "A pig as close must touch the wire");
                }).thenSucceed());
    }

    /** The owner: Architects died to the fence every time. An arc rests for a random while, so some get over; touch does not. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_rest", timeoutTicks = 700)
    public static void theArcRestsBetweenShocksButTouchDoesNot(GameTestHelper h) {
        double south = Z + 9 / 16.0;
        Vec3[] spots = {new Vec3(3.5, Y, south + 0.8 + 0.3), new Vec3(5.5, Y, south + 0.3)};
        ArchitectEntity[] held = {null, null};
        List<List<Integer>> shocks = List.of(new ArrayList<>(), new ArrayList<>());
        int[] tick = {0};
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 50))
                .thenExecuteAfter(FIRST_LIVE, () -> {
                    h.assertTrue(live(h, 4), "The span is live");
                    for (int i = 0; i < 2; i++) held[i] = architectAt(h, spots[i].x, spots[i].z);
                }).thenExecuteFor(500, () -> {
                    tick[0]++;
                    for (int i = 0; i < 2; i++) {
                        if (held[i].getHealth() < held[i].getMaxHealth()) shocks.get(i).add(tick[0]);
                        held[i].setHealth(held[i].getMaxHealth());
                        held[i].setPos(h.absoluteVec(spots[i]));
                        held[i].setDeltaMovement(Vec3.ZERO);
                    }
                }).thenExecute(() -> {
                    var arcs = gaps(shocks.get(0));
                    h.assertTrue(arcs.size() >= 5 && arcs.stream().allMatch(g -> g >= ArcFenceWireBlock.ARC_REST_MIN && g <= ArcFenceWireBlock.ARC_REST_MAX),
                            "An arc rests " + ArcFenceWireBlock.ARC_REST_MIN + " to " + ArcFenceWireBlock.ARC_REST_MAX + " ticks: " + arcs);
                    h.assertTrue(arcs.stream().distinct().count() > 1, "and not the same each time: " + arcs);
                    h.assertTrue(gaps(shocks.get(1)).stream().allMatch(g -> g == ArcFenceWireBlock.SHOCK_GAP) && shocks.get(1).size() > 40,
                            "Touching shocks every 10 ticks: " + shocks.get(1));
                }).thenSucceed());
    }

    private static List<Integer> gaps(List<Integer> ticks) {
        var gaps = new ArrayList<Integer>();
        for (int i = 1; i < ticks.size(); i++) gaps.add(ticks.get(i) - ticks.get(i - 1));
        return gaps;
    }

    /** The review: the arc reaches only Architects the stun would hold, so a Hearth resident near the wire is safe. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 300)
    public static void theArcSparesAHearthResident(GameTestHelper h) {
        double south = Z + 9 / 16.0;
        ArchitectEntity[] resident = {null};
        ready(h, s -> s.thenExecute(() -> poweredFence(h, 10))
                .thenExecuteAfter(FIRST_LIVE, () -> {
                    h.assertTrue(live(h, 4), "The span is live");
                    resident[0] = architectAt(h, 4.5, south + 0.8 + 0.3);
                    resident[0].bindToHearthPopulation(UUID.randomUUID(), resident[0].blockPosition(), 0);
                }).thenExecuteAfter(3, () -> h.assertTrue(resident[0].getHealth() == resident[0].getMaxHealth(),
                        "A Hearth resident 0.8 blocks off the wire is not arced to"))
                .thenSucceed());
    }

    /** The review: no scan of the fence's may load a chunk, as one at the loaded area's edge would every tick. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 100)
    public static void theFenceScansLoadNoChunk(GameTestHelper h) {
        var level = h.getLevel();
        // A chunk corner far out of any test's reach: nothing has loaded it.
        var far = new BlockPos(29_000_000 - (h.absolutePos(BlockPos.ZERO).getX() & 0xFFF0), Y, 29_000_000);
        h.assertTrue(!level.hasChunk(far.getX() >> 4, far.getZ() >> 4), "The far chunk starts unloaded");
        ArcFenceIcing.wantsHeat(level, far);
        ArcFenceIcing.heated(level, far);
        var architect = ModEntities.ARCHITECT.get().create(level);
        architect.moveTo(far.getCenter());
        ArcFenceContact.reach(level, architect, ArcFenceWireBlock.ARC_REACH);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            h.assertTrue(!level.hasChunk((far.getX() >> 4) + dx, (far.getZ() >> 4) + dz), "No scan loaded a chunk round " + far);
        }
        h.succeed();
    }

    static ArchitectEntity architectAt(GameTestHelper h, double x, double z) {
        var architect = ModEntities.ARCHITECT.get().create(h.getLevel());
        architect.moveTo(h.absoluteVec(new Vec3(x, Y, z)));
        h.getLevel().addFreshEntity(architect);
        return architect;
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 300)
    public static void aStunnedArchitectHoldsStill(GameTestHelper h) {
        ArchitectEntity[] architect = {null};
        Vec3[] held = {null};
        LivingEntity[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            floor(h);
            architect[0] = h.spawn(ModEntities.ARCHITECT.get(), new BlockPos(4, Y, 6));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            // A survival player three blocks off: an Architect free to act would close on it.
            player[0] = TrackerFixtures.player(h, 4.5, 9.5);
            architect[0].stunFor(40);
        }).thenExecuteAfter(3, () -> held[0] = architect[0].position())
                .thenExecuteFor(35, () -> still(h, architect[0], held[0], player[0]))
                .thenExecute(() -> h.assertTrue(architect[0].isStunned(), "Stunned at tick 38"))
                .thenExecuteAfter(4, () -> h.assertTrue(!architect[0].isStunned(), "Free at tick 42"))
                .thenExecute(() -> {
                    architect[0].stunFor(400);
                    h.assertTrue(architect[0].isStunned(), "A stun is never longer than 40 ticks");
                }).thenExecuteAfter(42, () -> h.assertTrue(!architect[0].isStunned(), "even when asked for 400"))
                .thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 200)
    public static void theStunIsNotSaved(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            floor(h);
            var architect = h.spawn(ModEntities.ARCHITECT.get(), new BlockPos(4, Y, 9));
            architect.stunFor(40);
            h.assertTrue(architect.isStunned(), "Stunned before the save");
            CompoundTag tag = architect.saveWithoutId(new CompoundTag());
            var loaded = ModEntities.ARCHITECT.get().create(h.getLevel());
            loaded.load(tag);
            h.assertTrue(!loaded.isStunned(), "A reload ends the stun");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_shock", timeoutTicks = 200)
    public static void aNoAiArchitectIsNeverStunned(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            floor(h);
            var lab = h.spawn(ModEntities.ARCHITECT.get(), new BlockPos(3, Y, 9));
            lab.setNoAi(true);
            lab.stunFor(40);
            h.assertTrue(!lab.isStunned(), "A NoAI Architect is never stunned");
            var resident = h.spawn(ModEntities.ARCHITECT.get(), new BlockPos(6, Y, 9));
            resident.bindToHearthPopulation(UUID.randomUUID(), resident.blockPosition(), 0);
            resident.stunFor(40);
            h.assertTrue(!resident.isStunned(), "nor is a Hearth resident");
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    /** Posts at x 2 and 7 with four wires between, both bound to a core at share percent of 20 kW, over a floor. */
    static void poweredFence(GameTestHelper h, int share) {
        fence(h, 2, 7);
        floor(h);
        supply(h, h.absolutePos(new BlockPos(9, Y, 10)), share, post(h, 2), post(h, 7));
    }

    /** A test player is never ticked, so its spawn protection never runs out: end it. */
    static void vulnerable(net.minecraft.server.level.ServerPlayer player) {
        try {
            var field = net.minecraft.server.level.ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            field.setAccessible(true);
            field.setInt(player, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void floor(GameTestHelper h) {
        for (int x = 0; x < 12; x++) for (int z = 0; z < 14; z++) h.setBlock(new BlockPos(x, Y - 1, z), Blocks.STONE);
    }

    /** The stunned Architect stays put and hurts no one. */
    static void still(GameTestHelper h, ArchitectEntity architect, Vec3 at, LivingEntity player) {
        h.assertTrue(architect.isStunned(), "Stunned");
        var moved = architect.position().subtract(at);
        h.assertTrue(moved.horizontalDistance() < 0.05, "A stunned Architect does not move: " + moved);
        h.assertTrue(player.getHealth() == player.getMaxHealth(), "nor attack");
    }
}
