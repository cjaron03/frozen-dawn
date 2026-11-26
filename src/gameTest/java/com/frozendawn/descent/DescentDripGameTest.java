package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestPlayers;
import com.frozendawn.gametest.GameTestReporting;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.init.ModSounds;
import com.frozendawn.data.ReturnedHearthSavedData;
import com.frozendawn.lore.PayoffState;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Chamber zero's drip: it plays only for a listener, never stacks its clip, and grants the advancement up close. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescentDripGameTest {
    private static final String ADVANCEMENT = "to_you_200000_years_ago";
    private static final BlockPos DRIP = new BlockPos(1, 3, 4);

    // One batch each: a neighbouring test's players could otherwise stand within a drip's 8 blocks.
    @BeforeBatch(batch = "descent_drip_listen")
    public static void reportListen(ServerLevel level) {
        GameTestReporting.installReporter(level);
    }

    @BeforeBatch(batch = "descent_drip_enter")
    public static void reportEnter(ServerLevel level) {
        GameTestReporting.installReporter(level);
    }

    private static boolean firedBefore, turnedBefore, eligibleBefore, erasedBefore;

    @BeforeBatch(batch = "descent_drip_death")
    public static void reportDeath(ServerLevel level) {
        GameTestReporting.installReporter(level);
        var server = level.getServer();
        firedBefore = PayoffState.fired(server);
        turnedBefore = PayoffState.terminusTurned(server);
        eligibleBefore = PayoffState.eligible(server);
        erasedBefore = ReturnedHearthSavedData.get(server).maeveErased();
    }

    @AfterBatch(batch = "descent_drip_death")
    public static void restoreDeath(ServerLevel level) {
        var server = level.getServer();
        PayoffState.setForTest(server, firedBefore);
        PayoffState.setTerminusTurnedForTest(server, turnedBefore);
        PayoffState.setEligibleForTest(server, eligibleBefore);
        ReturnedHearthSavedData.get(server).setMaeveErasedForDebug(erasedBefore, server.overworld().getGameTime());
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_drip_listen", timeoutTicks = 40)
    public static void theDripPlaysOnlyForAListener(GameTestHelper h) {
        DescentDripBlockEntity drip = drip(h);
        List<SoundEvent> heard = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> ear = listen(h, heard);
        try {
            h.assertTrue(!drip.check(h.getLevel()), "with no one within 8 blocks the drip is silent");
            player(h, 7, GameType.SURVIVAL);
            h.assertTrue(drip.check(h.getLevel()), "a player 7 blocks away starts the clip");
            h.assertTrue(!drip.check(h.getLevel()), "a second check inside the clip starts none");
            h.assertTrue(heard.size() == 1, "one icicle clip: " + heard.size());
        } finally {
            NeoForge.EVENT_BUS.unregister(ear);
        }
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_drip_enter", timeoutTicks = 40)
    public static void enteringChamberZeroGrantsTheAdvancement(GameTestHelper h) {
        DescentDripBlockEntity drip = drip(h);
        ServerPlayer near = player(h, 5, GameType.SURVIVAL);
        ServerPlayer far = player(h, 7, GameType.SURVIVAL);
        ServerPlayer spectator = player(h, 2, GameType.SPECTATOR);
        drip.check(h.getLevel());
        h.assertTrue(earned(near), "a player 5 blocks from the drip has reached chamber zero");
        h.assertTrue(!earned(far), "a player 7 blocks away has not");
        h.assertTrue(!earned(spectator), "a spectator never earns it");
        h.succeed();
    }

    /** The CH-18 death fires the payoff, far from any drip, and grants nothing of the descent's. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_drip_death", timeoutTicks = 40)
    public static void theDeathNeverGrantsIt(GameTestHelper h) {
        var server = h.getLevel().getServer();
        PayoffState.setForTest(server, false);
        ReturnedHearthSavedData.get(server).setMaeveErasedForDebug(true, server.overworld().getGameTime());
        ServerPlayer player = player(h, 0, GameType.SURVIVAL);
        player.hurt(player.level().damageSources().genericKill(), Float.MAX_VALUE);
        h.assertTrue(PayoffState.fired(server), "the death fired the payoff");
        h.assertTrue(!earned(player), "the CH-18 death does not grant the descent's advancement");
        h.succeed();
    }

    private static DescentDripBlockEntity drip(GameTestHelper h) {
        h.setBlock(DRIP.above(), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(DRIP, ModBlocks.DESCENT_DRIP.get());
        return (DescentDripBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(DRIP));
    }

    /** A real player {@code blocks} east of the drip, at its height: FakePlayer ignores advancements. */
    private static ServerPlayer player(GameTestHelper h, int blocks, GameType mode) {
        ServerLevel level = h.getLevel();
        var profile = new GameProfile(UUID.randomUUID(), "descent_" + blocks);
        var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        player.connection = new FakePlayer(level, profile).connection;
        Vec3 at = h.absolutePos(DRIP).getCenter().add(blocks, -0.5, 0);
        player.setPos(at);
        player.setGameMode(mode);
        return GameTestPlayers.join(h, player);
    }

    private static boolean earned(ServerPlayer player) {
        var holder = player.getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, ADVANCEMENT));
        if (holder == null) throw new AssertionError("no advancement " + ADVANCEMENT);
        return player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static Consumer<PlayLevelSoundEvent.AtPosition> listen(GameTestHelper h, List<SoundEvent> heard) {
        Vec3 at = h.absolutePos(DRIP).getCenter();
        Consumer<PlayLevelSoundEvent.AtPosition> listener = e -> {
            if (e.getLevel() == h.getLevel() && e.getSound() != null && e.getSound().value() == ModSounds.DESCENT_ICICLE.value()
                    && e.getPosition().distanceToSqr(at) < 4) {
                heard.add(e.getSound().value());
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        return listener;
    }

    private DescentDripGameTest() {
    }
}
