package com.frozendawn.defense;

import com.frozendawn.gametest.GameTestPlayers;
import com.frozendawn.init.ModDataComponents;
import com.frozendawn.init.ModItems;
import com.frozendawn.item.PowerCellItem;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import com.frozendawn.gametest.GameTestPacing;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Shared set-up for the proximity tracker's GameTests: a holder, and mobs that pace or stand still. */
final class TrackerFixtures {
    private TrackerFixtures() {}

    /** A survival player at (x, 4, z) in the test's frame, looking level at yaw, with a switched-on tracker. */
    static ServerPlayer holder(GameTestHelper h, double x, double z, float yaw, int joules) {
        var player = player(h, x, z);
        var tracker = new ItemStack(ModItems.PROXIMITY_TRACKER.get());
        tracker.set(ModDataComponents.TRACKER_ON.get(), true);
        player.setItemInHand(InteractionHand.MAIN_HAND, tracker);
        if (joules > 0) player.getInventory().setItem(1, PowerCellItem.charged(joules));
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(0);
        return player;
    }

    /** A survival player at (x, 4, z) in the test's frame, empty-handed. */
    static ServerPlayer player(GameTestHelper h, double x, double z) {
        var level = h.getLevel();
        var profile = new GameProfile(UUID.randomUUID(), "tracker_player");
        var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        player.connection = new net.neoforged.neoforge.common.util.FakePlayer(level, profile).connection;
        player.setPos(h.absoluteVec(new Vec3(x, 4, z)));
        player.setGameMode(GameType.SURVIVAL);
        return GameTestPlayers.join(h, player);
    }

    /**
     * A player that paces 0.2 blocks a tick along x for this many ticks, turning every 10. It moves after everything else
     * at the end of each server tick, where a real player's move packets land, so the server never sees it step during
     * a tick. A test's own steps run inside the tick and would not do.
     */
    static ServerPlayer pacer(GameTestHelper h, double x, double z, int ticks) {
        var player = player(h, x, z);
        int[] tick = {0};
        Consumer<ServerTickEvent.Post> step = event -> {
            if (tick[0] < ticks && !player.isRemoved())
                player.setPos(player.getX() + ((tick[0]++ / 10) % 2 == 0 ? 0.2 : -0.2), player.getY(), player.getZ());
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerTickEvent.Post.class, step);
        h.testInfo.addListener(new GameTestListener() {
            public void testStructureLoaded(GameTestInfo info) { }
            public void testPassed(GameTestInfo info, GameTestRunner runner) { NeoForge.EVENT_BUS.unregister(step); }
            public void testFailed(GameTestInfo info, GameTestRunner runner) { NeoForge.EVENT_BUS.unregister(step); }
            public void testAddedForRerun(GameTestInfo old, GameTestInfo next, GameTestRunner runner) { }
        });
        return player;
    }

    /**
     * A floating mob that paces 0.2 blocks a tick along x, turning every 10 ticks, from (x, y, z). It paces on a
     * sequence of its own, which is safe to start from inside another sequence's step; tick-time tasks are not.
     */
    static <T extends Mob> T walker(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        return walker(h, type, x, y, z, 0.2);
    }

    static <T extends Mob> T walker(GameTestHelper h, EntityType<T> type, double x, double y, double z, double speed) {
        T mob = still(h, type, x, y, z);
        long start = h.getTick();
        h.startSequence().thenExecuteFor(100_000,
                () -> mob.setDeltaMovement(((h.getTick() - start) / 10) % 2 == 0 ? speed : -speed, 0, 0));
        return mob;
    }

    /**
     * Runs the body on a fresh sequence once the fixture's chunks have their entities loaded. A block entity placed
     * before then gets no ticker and never pings, and a mob there never moves; a test may run as a server's first batch.
     */
    static void ready(GameTestHelper h, Consumer<GameTestSequence> body) {
        GameTestPacing.whenTicking(h, () -> body.accept(h.startSequence()));
    }

    /** A floating mob that never moves. */
    static <T extends Mob> T still(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, y, z));
        mob.setNoGravity(true);
        mob.setDeltaMovement(Vec3.ZERO);
        return mob;
    }
}
