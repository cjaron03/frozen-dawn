package com.frozendawn.defense;

import static com.frozendawn.defense.ArcFenceGameTest.FIRST_LIVE;
import static com.frozendawn.defense.ArcFenceGameTest.Y;
import static com.frozendawn.defense.ArcFenceGameTest.Z;
import static com.frozendawn.defense.ArcFenceGameTest.fence;
import static com.frozendawn.defense.ArcFenceGameTest.live;
import static com.frozendawn.defense.ArcFenceGameTest.post;
import static com.frozendawn.defense.ArcFenceGameTest.ready;
import static com.frozendawn.defense.ArcFenceGameTest.supply;
import static com.frozendawn.defense.ArcFenceShockGameTest.floor;
import static com.frozendawn.defense.ArcFenceShockGameTest.vulnerable;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFenceGateBlock;
import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.init.ModItems;
import com.frozendawn.power.PowerNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Arc Fence Gate: Ruling 7 of docs/base-defense-plan.md. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcFenceGateGameTest {
    /** The gate's column in every fixture here, and the middle of it. */
    static final int GATE = 4;
    static final Vec3 INSIDE = new Vec3(GATE + 0.5, Y, Z + 0.5);

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_gate", timeoutTicks = 300)
    public static void aGateCarriesTheSpan(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 6);
            gate(h, GATE, Z);
            supply(h, h.absolutePos(new BlockPos(4, Y, 8)), 10, post(h, 2));  // one post bound, the gate not
            // 14 wires and a gate make 16; one wire more is too long.
            for (int row = 12; row <= 14; row += 2) {
                int last = row == 12 ? 17 : 18;
                for (int x = 2; x < last; x++) h.setBlock(new BlockPos(x, Y, row), ModBlocks.ARC_FENCE_WIRE.get());
                h.setBlock(new BlockPos(1, Y, row), ModBlocks.ARC_FENCE_POST.get());
                h.setBlock(new BlockPos(last, Y, row), ModBlocks.ARC_FENCE_POST.get());
                gate(h, 9, row);
                supply(h, h.absolutePos(new BlockPos(5, Y + 3, row)), 10, h.absolutePos(new BlockPos(1, Y, row)));
            }
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 3) && live(h, 5), "Wire on both sides of the gate is live");
            h.assertTrue(live(h, GATE) && h.getBlockState(new BlockPos(GATE, Y + 1, Z)).getValue(ArcFenceWireBlock.LIVE), "and both of its halves");
            h.assertTrue(h.getBlockState(new BlockPos(3, Y, Z)).getValue(ArcFenceWireBlock.EAST), "The wire reaches the gate");
            h.assertTrue(h.getBlockState(new BlockPos(2, Y, 12)).getValue(ArcFenceWireBlock.LIVE), "Fourteen wires and a gate are sixteen");
            h.assertTrue(!h.getBlockState(new BlockPos(2, Y, 14)).getValue(ArcFenceWireBlock.LIVE), "Fifteen and a gate are too many");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_gate", timeoutTicks = 300)
    public static void itOpensForABadge(GameTestHelper h) {
        ServerPlayer[] player = {null};
        ready(h, s -> s.thenExecute(() -> poweredGate(h)).thenExecuteAfter(FIRST_LIVE, () -> {
            player[0] = TrackerFixtures.player(h, INSIDE.x, INSIDE.z + 2);
            vulnerable(player[0]);
        }).thenExecuteFor(20, () -> h.assertTrue(!open(h), "Shut to a player without a badge")).thenExecute(() -> {
            h.assertTrue(player[0].getHealth() == player[0].getMaxHealth(), "Two blocks off, no shock");
            player[0].setPos(h.absoluteVec(INSIDE.add(0, 0, 1 / 16.0 + 0.31)));
        }).thenExecuteAfter(3, () -> {
            h.assertTrue(player[0].getHealth() < player[0].getMaxHealth(), "The shut gate shocks on contact");
            player[0].setPos(h.absoluteVec(INSIDE.add(0, 0, 2)));
            player[0].getInventory().setItem(20, new ItemStack(ModItems.ORSA_ID_BADGE.get()));
        }).thenExecuteAfter(6, () -> h.assertTrue(open(h), "Open to a badge anywhere in the inventory")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_gate", timeoutTicks = 300)
    public static void openItIsSafeAndTheRestIsLive(GameTestHelper h) {
        ServerPlayer[] player = {null};
        Zombie[] zombie = {null};
        ready(h, s -> s.thenExecute(() -> poweredGate(h)).thenExecuteAfter(FIRST_LIVE, () -> player[0] = carrier(h, 2))
                .thenExecuteAfter(6, () -> {
                    h.assertTrue(open(h), "Open");
                    vulnerable(player[0]);
                    player[0].setPos(h.absoluteVec(INSIDE));
                    zombie[0] = TrackerFixtures.still(h, EntityType.HUSK, GATE + 2.5, Y, Z + 9 / 16.0 + 0.31);
                }).thenExecuteAfter(12, () -> {
                    h.assertTrue(player[0].getHealth() == player[0].getMaxHealth(), "Safe in the open gate");
                    h.assertTrue(live(h, GATE) && live(h, GATE + 2), "The span stays live through it");
                    h.assertTrue(zombie[0].getHealth() < zombie[0].getMaxHealth(), "and still shocks two blocks along");
                    player[0].move(MoverType.SELF, new Vec3(0.5, 0, 0));
                }).thenExecuteAfter(12, () -> {
                    h.assertTrue(player[0].getHealth() == player[0].getMaxHealth(), "Safe pressed to one side of the open gate");
                    player[0].move(MoverType.SELF, new Vec3(-1, 0, 0));
                }).thenExecuteAfter(12, () -> h.assertTrue(player[0].getHealth() == player[0].getMaxHealth(), "and to the other"))
                .thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_gate", timeoutTicks = 300)
    public static void itClosesAfterASecond(GameTestHelper h) {
        ServerPlayer[] player = {null};
        long[] left = {0}, shut = {0};
        ready(h, s -> s.thenExecute(() -> poweredGate(h)).thenExecuteAfter(FIRST_LIVE, () -> player[0] = carrier(h, 2))
                .thenExecuteAfter(6, () -> {
                    h.assertTrue(open(h), "Open");
                    player[0].setPos(h.absoluteVec(INSIDE.add(0, 0, 8)));
                    left[0] = h.getTick();
                }).thenExecuteFor(30, () -> {
                    if (!open(h) && shut[0] == 0) shut[0] = h.getTick() - left[0];
                }).thenExecute(() -> h.assertTrue(shut[0] >= 20 && shut[0] <= 25, "Shut 20 to 25 ticks after, not " + shut[0]))
                .thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_gate", timeoutTicks = 300)
    public static void theGateNeverClosesOnABody(GameTestHelper h) {
        ServerPlayer[] player = {null};
        Mob[] body = {null};
        ready(h, s -> s.thenExecute(() -> poweredGate(h)).thenExecuteAfter(FIRST_LIVE, () -> player[0] = carrier(h, 2))
                .thenExecuteAfter(6, () -> {
                    h.assertTrue(open(h), "Open");
                    // Not a hostile mob: the live wire beside the gate would arc to it and throw it out.
                    body[0] = TrackerFixtures.still(h, EntityType.VILLAGER, INSIDE.x, INSIDE.y, INSIDE.z);
                    player[0].setPos(h.absoluteVec(INSIDE.add(0, 0, 8)));
                }).thenExecuteFor(50, () -> h.assertTrue(open(h), "Held open by the villager in it"))
                .thenExecute(() -> body[0].discard())
                .thenExecuteAfter(7, () -> h.assertTrue(!open(h), "Shut once it is gone")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_gate", timeoutTicks = 300)
    public static void anUnpaidGateWorksByHand(GameTestHelper h) {
        ServerPlayer[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 7);
            floor(h);
            gate(h, GATE, Z);
            player[0] = carrier(h, 2);
        }).thenExecuteAfter(10, () -> {
            h.assertTrue(!open(h), "Unpaid, a badge does nothing");
            use(h, player[0], Y + 1);
            h.assertTrue(open(h), "An empty hand on the upper half opens it");
        }).thenExecuteAfter(30, () -> {
            h.assertTrue(open(h), "and it stays as it was left");
            player[0].setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            use(h, player[0], Y);
            h.assertTrue(open(h), "A full hand does nothing");
            player[0].setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(h, player[0], Y);
            h.assertTrue(!open(h), "An empty hand on the lower half shuts it");
            player[0].getInventory().clearContent();
            supply(h, h.absolutePos(new BlockPos(9, Y, 10)), 10, post(h, 2), post(h, GATE));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            use(h, player[0], Y);
            h.assertTrue(!open(h), "Paid, a hand does nothing");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_gate", timeoutTicks = 300)
    public static void aBinderLinksTheGateByItsUpperHalf(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 6);
            gate(h, GATE, Z);
            var player = TrackerFixtures.player(h, INSIDE.x, INSIDE.z + 2);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.CONDUIT_BINDER.get()));
            var post = post(h, 2);
            player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                    new BlockHitResult(post.getCenter(), Direction.SOUTH, post, false));
            use(h, player, Y + 1);
            h.assertTrue(!open(h), "The Binder does not swing the gate");
        }).thenExecuteAfter(FIRST_LIVE, () -> h.assertTrue(PowerNetworks.component(h.getLevel(), post(h, 2)).contains(post(h, GATE)),
                "The lower half, which holds the load, is linked")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_gate", timeoutTicks = 300)
    public static void breakingEitherHalfDropsOne(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            floor(h);
            var player = TrackerFixtures.player(h, 6.5, 11.5);
            for (int upper = 0; upper <= 1; upper++) {
                gate(h, GATE, Z);
                player.setGameMode(GameType.SURVIVAL);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
                h.assertTrue(player.gameMode.destroyBlock(h.absolutePos(new BlockPos(GATE, Y + upper, Z))), "Broken");
                gone(h, 1, "a pickaxe on half " + upper);
                gate(h, GATE, Z);
                player.setGameMode(GameType.CREATIVE);
                player.gameMode.destroyBlock(h.absolutePos(new BlockPos(GATE, Y + upper, Z)));
                gone(h, 0, "a creative hand on half " + upper);
            }
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    /** A shut gate across the x axis at (x, Y, z). */
    static void gate(GameTestHelper h, int x, int z) {
        var state = ModBlocks.ARC_FENCE_GATE.get().defaultBlockState().setValue(ArcFenceGateBlock.FACING, Direction.SOUTH);
        h.setBlock(new BlockPos(x, Y, z), state);
        h.setBlock(new BlockPos(x, Y + 1, z), state.setValue(ArcFenceGateBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Posts at x 2 and 7, wire between them and the gate at x 4, all paid. */
    static void poweredGate(GameTestHelper h) {
        fence(h, 2, 7);
        floor(h);
        gate(h, GATE, Z);
        supply(h, h.absolutePos(new BlockPos(9, Y, 10)), 20, post(h, 2), post(h, 7), post(h, GATE));
    }

    /** A survival player with a badge, this far south of the gate. */
    static ServerPlayer carrier(GameTestHelper h, double south) {
        var player = TrackerFixtures.player(h, INSIDE.x, INSIDE.z + south);
        player.getInventory().setItem(20, new ItemStack(ModItems.ORSA_ID_BADGE.get()));
        return player;
    }

    static boolean open(GameTestHelper h) {
        var lower = h.getBlockState(new BlockPos(GATE, Y, Z)).getValue(ArcFenceGateBlock.OPEN);
        h.assertTrue(h.getBlockState(new BlockPos(GATE, Y + 1, Z)).getValue(ArcFenceGateBlock.OPEN) == lower, "The halves agree");
        return lower;
    }

    private static void use(GameTestHelper h, ServerPlayer player, int y) {
        var pos = h.absolutePos(new BlockPos(GATE, y, Z));
        player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.SOUTH, pos, false));
    }

    /** Both halves are gone and this many gates lie there; picks them up. */
    private static void gone(GameTestHelper h, int drops, String how) {
        for (int y = Y; y <= Y + 1; y++) h.assertTrue(h.getBlockState(new BlockPos(GATE, y, Z)).isAir(), "Both halves go: " + how);
        var items = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(post(h, GATE)).inflate(3),
                i -> i.getItem().is(ModItems.ARC_FENCE_GATE.get()));
        h.assertTrue(items.stream().mapToInt(i -> i.getItem().getCount()).sum() == drops, drops + " dropped by " + how + ", not " + items.size());
        items.forEach(ItemEntity::discard);
    }
}
