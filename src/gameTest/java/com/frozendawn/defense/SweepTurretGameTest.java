package com.frozendawn.defense;

import static com.frozendawn.defense.TrackerFixtures.*;
import static com.frozendawn.defense.WallTrackerGameTest.POWERED_PING;
import static com.frozendawn.defense.WallTrackerGameTest.placeTracker;
import static com.frozendawn.defense.WallTrackerGameTest.power;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.block.PowerStorageBlockEntity;
import com.frozendawn.block.SweepTurretBlock;
import com.frozendawn.block.SweepTurretBlockEntity;
import com.frozendawn.block.WallTrackerBlockEntity;
import com.frozendawn.entity.ArchitectEntity;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.init.ModDataComponents;
import com.frozendawn.init.ModEntities;
import com.frozendawn.init.ModItems;
import com.frozendawn.item.PowerCellItem;
import com.frozendawn.power.PowerLinkRules;
import com.frozendawn.power.PowerNetworks;
import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sweep turret in the world: what it aims at, what it draws, and what it keeps. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SweepTurretGameTest {
    private SweepTurretGameTest() {}

    /** The turret stands here, facing south down the length of the room, with its tracker two blocks to the east. */
    static final BlockPos AT = new BlockPos(10, 4, 2), TRACKER = new BlockPos(12, 4, 2);
    static final double X = 10.5, Z = 2.5;
    /** Long enough for a grid allocation, the turret's first paid tick and the lamp after it. */
    static final int PAID = 43;

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_placing", timeoutTicks = 200)
    public static void aPlacedTurretIsOff(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            var player = viewer(h);
            var turret = placeByHand(h, player, new ItemStack(ModItems.SWEEP_TURRET.get()));
            h.assertTrue(turret.facingYaw() == 0, "It faces away from whoever placed it: " + turret.facingYaw());
            h.assertTrue(turret.placer().map(GameProfile::getId).filter(player.getUUID()::equals).isPresent(), "It knows its placer");
            h.assertTrue(!turret.armed() && turret.cutoff() && status(h) == SweepTurretBlock.Status.OFF, "Placed off, cutoff on");
            h.assertTrue(!turret.wantsPower() && turret.demandWatts() == 0, "and draws nothing");
            use(h, player);
            h.assertTrue(!turret.armed(), "An empty hand alone does not arm it");
            player.setShiftKeyDown(true);
            use(h, player);
            h.assertTrue(turret.armed() && turret.wantsPower() && turret.demandWatts() == 25_000, "Sneaking arms it: " + turret.demandWatts());
            use(h, player);
            h.assertTrue(!turret.armed() && turret.demandWatts() == 0, "and disarms it");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_sees", timeoutTicks = 300)
    public static void itTargetsWhatItsTrackerSees(GameTestHelper h) {
        Mob[] zombie = {null};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            zombie[0] = walker(h, EntityType.ZOMBIE, 13, 4, Z + 10);
        }).thenExecuteAfter(POWERED_PING + 2, () -> {
            h.assertTrue(!turret(h).fixedAim() && turret(h).targets().equals(List.of(zombie[0])), "It targets the walker: " + turret(h).targets());
            PowerNetworks.clear(h.getLevel(), h.absolutePos(TRACKER));
        }).thenExecuteAfter(3, () ->
                h.assertTrue(turret(h).fixedAim() && turret(h).targets().isEmpty(), "Without the link it is blind to it")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_still", timeoutTicks = 300)
    public static void aStillMobIsDropped(GameTestHelper h) {
        Mob[] zombie = {null};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            zombie[0] = still(h, EntityType.ZOMBIE, 13, 4, Z + 10);
        }).thenExecuteFor(POWERED_PING + 2, () -> zombie[0].setDeltaMovement((h.getTick() / 10) % 2 == 0 ? 0.2 : -0.2, 0, 0)
        ).thenExecute(() -> {
            h.assertTrue(turret(h).targets().contains(zombie[0]), "A target while it walks");
            zombie[0].setDeltaMovement(Vec3.ZERO);
        }).thenExecuteAfter(42, () -> h.assertTrue(turret(h).targets().isEmpty(), "Dropped at the ping after it stops")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_badge", timeoutTicks = 300)
    public static void itIgnoresTheBadge(GameTestHelper h) {
        ServerPlayer[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            player[0] = pacer(h, 11, Z + 8, 250);
            player[0].getInventory().setItem(5, new ItemStack(ModItems.ORSA_ID_BADGE.get()));
        }).thenExecuteAfter(POWERED_PING + 2, () -> {
            h.assertTrue(tracker(h).seen().contains(player[0]), "The tracker sees them");
            h.assertTrue(turret(h).targets().isEmpty(), "but the badge spares them");
            player[0].getInventory().setItem(5, ItemStack.EMPTY);
        }).thenExecuteAfter(2, () -> h.assertTrue(turret(h).targets().contains(player[0]), "Without it they are a target")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_peaceful", timeoutTicks = 300)
    public static void peacefulArchitectsAreSpared(GameTestHelper h) {
        ArchitectEntity[] architect = {null};
        Mob[] zombie = {null};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            architect[0] = walker(h, ModEntities.ARCHITECT.get(), 8, 4, Z + 7);
            zombie[0] = walker(h, EntityType.ZOMBIE, 13, 4, Z + 11);
        }).thenIdle(POWERED_PING
        // Early in the tracker's cycle, so the next ping does not drop the Architect for standing still.
        ).thenWaitUntil(() -> h.assertTrue(h.getLevel().getGameTime() % TrackerScan.PING_TICKS == 5, "Just pinged")
        ).thenExecute(() -> {
            h.assertTrue(architect[0].isStunnable() && turret(h).targets().contains(architect[0]), "A hostile one is a target");
            architect[0].setNoAi(true);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(tracker(h).seen().contains(architect[0]), "The tracker still has it");
            h.assertTrue(turret(h).targets().equals(List.of(zombie[0])), "Only the zombie behind it is left: " + turret(h).targets());
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_sight", timeoutTicks = 300)
    public static void stoneBlocksIceDoesNot(GameTestHelper h) {
        Mob[] zombie = {null};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            wall(h, Blocks.STONE);
            zombie[0] = walker(h, EntityType.ZOMBIE, 10, 4, Z + 9);
        }).thenExecuteAfter(POWERED_PING + 2, () -> {
            h.assertTrue(tracker(h).seen().contains(zombie[0]) && turret(h).targets().isEmpty(), "Not through stone");
            wall(h, Blocks.ICE);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).targets().contains(zombie[0]), "Through ice");
            wall(h, Blocks.PACKED_ICE);
        }).thenExecuteAfter(2, () -> h.assertTrue(turret(h).targets().isEmpty(), "Not through packed ice")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_line", timeoutTicks = 300)
    public static void withoutATrackerItHoldsOneLine(GameTestHelper h) {
        Mob[] zombie = {null, null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            cores(h, AT);
            zombie[0] = still(h, EntityType.ZOMBIE, X, 4, Z + 11);
            // Ten degrees off the line, and nearer.
            zombie[1] = still(h, EntityType.ZOMBIE, X + 8 * Math.tan(Math.toRadians(10)), 4, Z + 8);
        }).thenExecuteAfter(PAID, () -> {
            h.assertTrue(turret(h).fixedAim() && turret(h).targets().equals(List.of(zombie[0])), "Only what stands on its line: " + turret(h).targets());
            h.setBlock(new BlockPos(10, 4, 6), Blocks.STONE);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).targets().isEmpty(), "A block ends the line");
            h.setBlock(new BlockPos(10, 4, 6), Blocks.AIR);
        }).thenWaitUntil(() -> h.assertTrue(turret(h).targets().equals(List.of(zombie[0])), "The line is clear again")
        ).thenExecute(() -> linkTracker(h)
        ).thenExecuteAfter(2, () -> {
            h.assertTrue(!tracker(h).powered(), "Not paid for yet");
            h.assertTrue(turret(h).fixedAim() && turret(h).targets().contains(zombie[0]), "An unpaid tracker counts as none");
        }).thenExecuteAfter(POWERED_PING, () ->
                h.assertTrue(!turret(h).fixedAim() && turret(h).targets().isEmpty(), "A paid one takes over, and sees no mover")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_tripwire", timeoutTicks = 200)
    public static void theLineIsATripwireForAll(GameTestHelper h) {
        ServerPlayer[] player = {null};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            cores(h, AT);
            player[0] = player(h, X, Z + 8);
            player[0].getInventory().setItem(5, new ItemStack(ModItems.ORSA_ID_BADGE.get()));
        }).thenExecuteAfter(PAID, () -> {
            h.assertTrue(turret(h).targets().contains(player[0]), "The badge does not spare them on the line");
            player[0].setGameMode(GameType.CREATIVE);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).targets().isEmpty(), "A creative player does not trip it");
            player[0].setGameMode(GameType.SPECTATOR);
        }).thenExecuteAfter(2, () -> h.assertTrue(turret(h).targets().isEmpty(), "nor a spectator")).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_turning", timeoutTicks = 300)
    public static void turningMovesTheArc(GameTestHelper h) {
        Mob[] zombie = {null};
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            // Eight blocks off at 56 to 63 degrees west of south, which is clockwise from above.
            zombie[0] = walker(h, EntityType.ZOMBIE, X - 7.93, 4, Z + 4);
        }).thenExecuteAfter(POWERED_PING + 2, () -> {
            h.assertTrue(tracker(h).seen().contains(zombie[0]) && turret(h).targets().isEmpty(), "Outside the arc");
            h.assertTrue(turret(h).turn(1) && turret(h).turn(1) && turret(h).facingYaw() == 30, "Two steps right: " + turret(h).facingYaw());
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(turret(h).targets().contains(zombie[0]), "Inside it now");
            var wall = new BlockPos(16, 6, 10);
            h.setBlock(wall.north(), Blocks.STONE);
            h.setBlock(wall, ModBlocks.SWEEP_TURRET.get().defaultBlockState()
                    .setValue(SweepTurretBlock.FACE, AttachFace.WALL).setValue(SweepTurretBlock.FACING, Direction.SOUTH));
            var hung = (SweepTurretBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(wall));
            h.assertTrue(hung.turn(1) && hung.turn(1) && hung.turn(1) && hung.facingYaw() == 45, "Three steps on a wall");
            h.assertTrue(!hung.turn(1) && hung.facingYaw() == 45, "and not a fourth");
            h.assertTrue(hung.turn(-1) && hung.facingYaw() == 30, "but back again");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_power", timeoutTicks = 300)
    public static void itAsksForEightyKilowatts(GameTestHelper h) {
        int[] joules = {0};
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            bank(h, 2_000_000);
        }).thenExecuteAfter(PAID, () -> {
            h.assertTrue(status(h) == SweepTurretBlock.Status.WATCHING && turret(h).demandWatts() == 25_000, "Watching on 25 kW");
        }).thenWaitUntil(() -> onTick(h, 5)
        ).thenExecute(() -> still(h, EntityType.ZOMBIE, X, 4, Z + 8).setInvulnerable(true)
        ).thenWaitUntil(() -> onTick(h, 19)
        ).thenExecute(() -> {
            h.assertTrue(!turret(h).targets().isEmpty() && turret(h).demandWatts() == 80_000, "It asks for 80 kW");
            h.assertTrue(!turret(h).isFiring(), "and waits for it");
        }).thenWaitUntil(() -> onTick(h, 0)
        ).thenExecute(() -> joules[0] = storage(h).storedJoules()
        ).thenExecuteAfter(20, () -> {
            h.assertTrue(joules[0] - storage(h).storedJoules() == 80_000, "The second took 80 kJ: " + (joules[0] - storage(h).storedJoules()));
            h.assertTrue(turret(h).isFiring() && status(h) == SweepTurretBlock.Status.FIRING, "and it fires");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_refused", timeoutTicks = 400)
    public static void aRefusedTurretStarvesNothing(GameTestHelper h) {
        Mob[] zombie = {null};
        var states = new ArrayList<SweepTurretBlock.Status>();
        var light = new BlockPos(12, 4, 4);
        var heater = new BlockPos(8, 4, 4);
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            h.setBlock(light, ModBlocks.PANEL_LIGHT.get());
            h.setBlock(heater, ModBlocks.RESISTIVE_HEATER.get());
            // Iced wire beside it, so the heater has work to do.
            h.setBlock(heater.west(2), ModBlocks.ARC_FENCE_WIRE.get().defaultBlockState().setValue(ArcFenceWireBlock.ICE, ArcFenceWireBlock.MAX_ICE));
            link(h, AT, light);
            link(h, AT, heater);
        }).thenWaitUntil(() -> h.assertTrue(status(h) == SweepTurretBlock.Status.WATCHING, "Watching")
        ).thenExecute(() -> zombie[0] = walker(h, EntityType.ZOMBIE, 11, 4, Z + 8)
        ).thenExecuteFor(140, () -> {
            var now = status(h);
            if (states.isEmpty() || states.getLast() != now) states.add(now);
            h.assertTrue(!turret(h).isFiring(), "It never fires on 40 kW");
        }).thenExecute(() -> {
            h.assertTrue(states.equals(List.of(SweepTurretBlock.Status.WATCHING, SweepTurretBlock.Status.NO_POWER)), "Its lamp changes once: " + states);
            h.assertTrue(turret(h).targets().contains(zombie[0]) && turret(h).demandWatts() == 80_000, "It holds its aim and keeps asking");
            for (var fed : List.of(TRACKER, light, heater))
                h.assertTrue(PowerNetworks.powered(h.getLevel(), h.absolutePos(fed)), "Still fed: " + h.getBlockState(fed));
        }).thenSucceed());
    }

    /** With charge for the turret or for the tracker but not both, the tracker is served, though its position sorts later. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_last", timeoutTicks = 300)
    public static void itIsServedLast(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            tracked(h);
            var bank = AT.north(2);
            h.setBlock(bank, ModBlocks.BATTERY_BANK.get());
            link(h, bank, AT);
            walker(h, EntityType.ZOMBIE, 11, 4, Z + 8);
        }).thenExecuteAfter(POWERED_PING + 2, () -> h.assertTrue(turret(h).demandWatts() == 80_000, "Asking")
        ).thenWaitUntil(() -> onTick(h, 18)
        ).thenExecute(() -> ((PowerStorageBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(AT.north(2)))).setItem(0, PowerCellItem.charged(40_500))
        ).thenExecuteAfter(6, () -> {
            h.assertTrue(tracker(h).powered(), "The tracker is paid for");
            h.assertTrue(!turret(h).isFiring() && status(h) == SweepTurretBlock.Status.NO_POWER, "The turret goes without");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "sweep_turret_placing", timeoutTicks = 100)
    public static void anUnloadedTrackerIsIgnored(GameTestHelper h) {
        var level = h.getLevel();
        // A chunk corner far out of any test's reach: nothing has loaded it.
        var far = new BlockPos(28_000_000 - (h.absolutePos(BlockPos.ZERO).getX() & 0xFFF0), 80, 28_000_000);
        h.assertTrue(!level.hasChunk(far.getX() >> 4, far.getZ() >> 4), "The far chunk starts unloaded");
        h.assertTrue(SweepTurretBlockEntity.trackers(level, far, List.of(far, far.east(3), far.west(3)), SweepAim.RANGE).isEmpty(), "No tracker there");
        for (int dx = -1; dx <= 1; dx++)
            h.assertTrue(!level.hasChunk((far.getX() >> 4) + dx, far.getZ() >> 4), "and looking loaded no chunk");
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_placing", timeoutTicks = 100)
    public static void scrapRepairsTheBarrel(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            var player = player(h, X, 6);
            var scrap = new ItemStack(ModItems.SUPERCONDUCTING_COIL_SCRAP.get(), 8);
            player.setItemInHand(InteractionHand.MAIN_HAND, scrap);
            edit(h, tag -> tag.putInt("wear", BarrelWear.WRECKED / 2));
            use(h, player);
            h.assertTrue(BarrelWear.percent(turret(h).wear()) == 75 && scrap.getCount() == 7, "One scrap, a quarter back: " + turret(h).wear());
            use(h, player);
            h.assertTrue(turret(h).wear() == 0 && scrap.getCount() == 6, "Whole again");
            use(h, player);
            h.assertTrue(turret(h).wear() == 0 && scrap.getCount() == 6, "A whole barrel takes none");
            edit(h, tag -> tag.putInt("wear", BarrelWear.WRECKED));
            use(h, player);
            h.assertTrue(turret(h).wear() == BarrelWear.WRECKED && scrap.getCount() == 6, "nor does a wreck");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_placing", timeoutTicks = 200)
    public static void aWornTurretStaysWorn(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            place(h);
            edit(h, tag -> tag.putInt("wear", 130));
        }).thenExecuteAfter(2, () -> {
            var dropped = breakIt(h);
            h.assertTrue(dropped.size() == 1 && dropped.getFirst().getOrDefault(ModDataComponents.BARREL_WEAR.get(), 0) == 130, "It drops itself, worn: " + dropped);
            var again = placeByHand(h, player(h, X, 1), dropped.getFirst());
            h.assertTrue(again.wear() == 130, "and is worn when placed again: " + again.wear());
            edit(h, tag -> tag.putInt("wear", 0));
        }).thenExecuteAfter(2, () -> {
            var dropped = breakIt(h);
            h.assertTrue(dropped.size() == 1 && ItemStack.isSameItemSameComponents(dropped.getFirst(), new ItemStack(ModItems.SWEEP_TURRET.get())),
                    "An unworn one drops as new, so it stacks");
            place(h);
            edit(h, tag -> tag.putInt("wear", BarrelWear.WRECKED));
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(status(h) == SweepTurretBlock.Status.WRECKED, "A wreck");
            h.assertTrue(breakIt(h).isEmpty(), "drops nothing");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "sweep_turret_saving", timeoutTicks = 200)
    public static void aSavedTurretKeepsItsSettings(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            armed(h);
            cores(h, AT);
            still(h, EntityType.ZOMBIE, X, 4, Z + 8);
        }).thenExecuteAfter(PAID, () -> {
            h.assertTrue(!turret(h).targets().isEmpty(), "It has a target");
            var placer = new GameProfile(UUID.randomUUID(), "turret_placer");
            turret(h).placedBy(placer);
            turret(h).setCutoff(false);
            turret(h).setMode(TurretTargeting.BIGGEST);
            turret(h).turn(-2);
            edit(h, tag -> {
                tag.putDouble("heat", 0.5);
                tag.putInt("lockout", 90);
                tag.putInt("wear", 40);
                tag.putInt("kills", 7);
            });
            var access = h.getLevel().registryAccess();
            var saved = turret(h).saveWithFullMetadata(access);
            var again = new SweepTurretBlockEntity(h.absolutePos(AT), turret(h).getBlockState());
            again.loadWithComponents(saved, access);
            h.assertTrue(again.heat().equals(new TurretHeat(0.5, 90)) && again.wear() == 40 && again.kills() == 7, "Heat, lockout, wear and kills");
            h.assertTrue(again.armed() && !again.cutoff() && again.mode() == TurretTargeting.BIGGEST && again.facingYaw() == -30, "Settings: " + again.facingYaw());
            h.assertTrue(again.placer().equals(java.util.Optional.of(placer)), "Placer: " + again.placer());
            h.assertTrue(again.targets().isEmpty() && !again.isFiring(), "No target comes back with it");
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    /** A turret on stone, facing south, as a command would place it. */
    static SweepTurretBlockEntity place(GameTestHelper h) {
        h.setBlock(AT.below(), Blocks.STONE);
        h.setBlock(AT, ModBlocks.SWEEP_TURRET.get().defaultBlockState()
                .setValue(SweepTurretBlock.FACE, AttachFace.FLOOR).setValue(SweepTurretBlock.FACING, Direction.SOUTH));
        return turret(h);
    }

    static SweepTurretBlockEntity armed(GameTestHelper h) {
        var turret = place(h);
        turret.setArmed(true);
        return turret;
    }

    /** An armed turret on a full core, with a tracker on its network. */
    static void tracked(GameTestHelper h) {
        armed(h);
        cores(h, AT);
        linkTracker(h);
    }

    static void linkTracker(GameTestHelper h) {
        placeTracker(h, TRACKER);
        link(h, AT, TRACKER);
    }

    static void link(GameTestHelper h, BlockPos a, BlockPos b) {
        var result = PowerNetworks.link(h.getLevel(), h.absolutePos(a), h.absolutePos(b));
        h.assertTrue(result == PowerLinkRules.Result.OK, "Linked: " + result);
    }

    /** Two Geothermal Cores, 40 kW: enough to watch on, not to fire. */
    static void cores(GameTestHelper h, BlockPos at) {
        power(h, h.absolutePos(at), 100);
        var second = at.west(4);
        h.setBlock(second, ModBlocks.GEOTHERMAL_CORE.get());
        ((com.frozendawn.block.GeothermalCoreBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(second))).setPowerShare(100);
        link(h, second, at);
    }

    /** A bank two blocks west, the turret's only supply, its charge spread over as many cells as it takes. */
    static void bank(GameTestHelper h, int joules) { bank(h, AT, joules); }

    static void bank(GameTestHelper h, BlockPos turret, int joules) {
        var at = turret.west(2);
        h.setBlock(at, ModBlocks.BATTERY_BANK.get());
        var storage = (PowerStorageBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(at));
        for (int slot = 0; slot == 0 || slot * PowerCellItem.CAPACITY_JOULES < joules; slot++)
            storage.setItem(slot, PowerCellItem.charged(Math.min(PowerCellItem.CAPACITY_JOULES, joules - slot * PowerCellItem.CAPACITY_JOULES)));
        link(h, at, turret);
    }

    static PowerStorageBlockEntity storage(GameTestHelper h) {
        return (PowerStorageBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(AT.west(2)));
    }

    static SweepTurretBlockEntity turret(GameTestHelper h) {
        return (SweepTurretBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(AT));
    }

    static WallTrackerBlockEntity tracker(GameTestHelper h) {
        return WallTrackerGameTest.entity(h, h.absolutePos(TRACKER));
    }

    static SweepTurretBlock.Status status(GameTestHelper h) { return h.getBlockState(AT).getValue(SweepTurretBlock.STATUS); }

    /** Holds a wait until the game clock stands this many ticks past a grid allocation. */
    static void onTick(GameTestHelper h, int tick) {
        h.assertTrue(h.getLevel().getGameTime() % 20 == tick, "Tick " + tick + " of the grid's second");
    }

    /** A wall across the arc, four blocks ahead. */
    static void wall(GameTestHelper h, Block block) {
        for (int x = 5; x <= 15; x++) for (int y = 3; y <= 7; y++) h.setBlock(new BlockPos(x, y, 6), block);
    }

    /** A player beside the turret whose connection can carry a menu: NeoForge asks its channel what the client understands. */
    static ServerPlayer viewer(GameTestHelper h) {
        var player = player(h, X, 1);
        var channel = new EmbeddedChannel();
        var connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override public Channel channel() { return channel; }
        };
        player.connection = new ServerGamePacketListenerImpl(player.server, connection, player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
            @Override public void send(Packet<?> packet) {}
            @Override public void send(Packet<?> packet, PacketSendListener listener) {}
            @Override public void send(CustomPacketPayload payload) {}
        };
        return player;
    }

    static void use(GameTestHelper h, ServerPlayer player) {
        var pos = h.absolutePos(AT);
        player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
    }

    /** Places the stack on the stone at the turret's spot, the player looking south. */
    static SweepTurretBlockEntity placeByHand(GameTestHelper h, ServerPlayer player, ItemStack stack) {
        h.setBlock(AT.below(), Blocks.STONE);
        var floor = h.absolutePos(AT.below());
        player.setYRot(0);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, h.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(floor.getCenter().add(0, 0.5, 0), Direction.UP, floor, false));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(turret(h) != null, "The turret is placed");
        return turret(h);
    }

    /** Changes what the turret saved and loads it back. */
    static void edit(GameTestHelper h, Consumer<CompoundTag> change) {
        var access = h.getLevel().registryAccess();
        var tag = turret(h).saveWithFullMetadata(access);
        change.accept(tag);
        turret(h).loadWithComponents(tag, access);
    }

    /** Breaks the turret and picks up every turret that lies there. */
    static List<ItemStack> breakIt(GameTestHelper h) {
        var pos = h.absolutePos(AT);
        h.getLevel().destroyBlock(pos, true);
        var out = new ArrayList<ItemStack>();
        for (var item : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3), e -> e.getItem().is(ModItems.SWEEP_TURRET.get()))) {
            out.add(item.getItem());
            item.discard();
        }
        return out;
    }
}
