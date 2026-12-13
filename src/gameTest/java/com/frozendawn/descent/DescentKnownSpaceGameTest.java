package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.data.ApocalypseState;
import com.frozendawn.data.DescentSiteState;
import com.frozendawn.gametest.GameTestReporting;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.network.RoomRecoveryPayload;
import com.frozendawn.world.BlockFreezer;
import com.frozendawn.world.ChunkCatchUpManager;
import com.frozendawn.world.RoomAtmosphere;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The descent as known space (Ruling 7): the room system, world spawns and the cold leave every recorded descent box
 * alone. Each test places the stack in open air far from the grid, records its boxes in the world's
 * {@link DescentSiteState} and forgets them afterwards.
 */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescentKnownSpaceGameTest {
    @BeforeBatch(batch = "descent_known")
    public static void report(ServerLevel level) {
        GameTestReporting.installReporter(level);
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_known", timeoutTicks = 2000)
    public static void theDescentShowsNoSealNotice(GameTestHelper h) {
        inPlacedStack(h, 0, (level, origins) -> {
            List<RoomRecoveryPayload.Stage> stages = new ArrayList<>();
            ServerPlayer player = noticeListener(level, stages);
            try {
                for (String id : List.of("site", "house_1816", "chamber_zero")) {
                    BlockPos stand = stand(origins, id);
                    h.assertTrue(RoomAtmosphere.isPassage(level, stand, level.getBlockState(stand)), id + " stands on open air at " + stand);
                    player.setPos(stand.getCenter());
                    for (int i = 0; i < 4; i++) {
                        RoomAtmosphere.hasAir(level, stand);
                        RoomAtmosphere.view(level, stand);
                    }
                    RoomAtmosphere.Geometry geometry = RoomAtmosphere.inspect(level, stand);
                    h.assertTrue(geometry.seal() == RoomAtmosphere.Seal.OPEN, id + " scans as open ground: " + geometry.seal()
                            + " exceeded=" + geometry.exceededBounds());
                    h.assertTrue(RoomAtmosphere.view(level, stand) == null, id + " holds no room");
                }
                h.assertTrue(stages.isEmpty(), "no seal notice reaches a player in the descent: " + stages);
            } finally {
                level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            }
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_known", timeoutTicks = 2000)
    public static void nothingSpawnsInTheDescent(GameTestHelper h) {
        inPlacedStack(h, 1, (level, origins) -> {
            FakePlayer user = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "descent_egg"));
            for (DescentLayout.Piece piece : DescentLayout.pieces()) {
                BlockPos stand = stand(origins, piece.id());
                for (MobSpawnType refused : List.of(MobSpawnType.NATURAL, MobSpawnType.CHUNK_GENERATION, MobSpawnType.PATROL,
                        MobSpawnType.EVENT)) {
                    h.assertTrue(positionCheck(level, stand, refused) == MobSpawnEvent.PositionCheck.Result.FAIL,
                            "a " + refused + " spawn is refused on " + piece.id() + "'s floor");
                }
                Zombie event = EntityType.ZOMBIE.create(level, null, stand, MobSpawnType.EVENT, true, false);
                h.assertTrue(event == null, "a mod spawner's event spawn is cancelled on " + piece.id() + "'s floor");
                for (MobSpawnType allowed : List.of(MobSpawnType.SPAWNER, MobSpawnType.SPAWN_EGG, MobSpawnType.COMMAND,
                        MobSpawnType.BREEDING)) {
                    h.assertTrue(positionCheck(level, stand, allowed) != MobSpawnEvent.PositionCheck.Result.FAIL,
                            "a " + allowed + " spawn is not refused on " + piece.id() + "'s floor");
                }
            }
            BlockPos outside = stand(origins, "site").offset(64, 0, 0);
            h.assertTrue(positionCheck(level, outside, MobSpawnType.NATURAL) != MobSpawnEvent.PositionCheck.Result.FAIL,
                    "a natural spawn outside the descent is not refused");
            Zombie control = EntityType.ZOMBIE.create(level, null, outside, MobSpawnType.EVENT, true, false);
            h.assertTrue(control != null, "an event spawn outside the descent is not cancelled");
            control.discard();

            BlockPos egg = stand(origins, "chamber_zero");
            user.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ZOMBIE_SPAWN_EGG));
            var used = user.getMainHandItem().useOn(new UseOnContext(user, InteractionHand.MAIN_HAND,
                    new BlockHitResult(egg.below().getCenter(), Direction.UP, egg.below(), false)));
            var near = level.getEntities((Entity) null, new AABB(egg).inflate(4), e -> !(e instanceof FakePlayer));
            h.assertTrue(near.stream().anyMatch(e -> e instanceof Zombie), "a spawn egg used in chamber zero still spawns a zombie: "
                    + used + " on " + level.getBlockState(egg.below()) + ", near " + near);
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_known", timeoutTicks = 2000)
    public static void theColdLeavesTheDescentAlone(GameTestHelper h) {
        inPlacedStack(h, 2, (level, origins) -> {
            List<BoundingBox> boxes = DescentSitePlacement.boxes(origins);
            Map<BlockPos, BlockState> placed = new HashMap<>();
            for (BoundingBox b : boxes)
                for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()))
                    placed.put(p.immutable(), level.getBlockState(p));

            ApocalypseState last = lastPhase(level);
            Set<ChunkPos> chunks = new HashSet<>();
            for (BoundingBox b : boxes)
                for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++)
                    for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) chunks.add(new ChunkPos(x, z));
            for (ChunkPos c : chunks) ChunkCatchUpManager.catchUpForTest(level, last, c);
            List<String> afterCatchUp = changed(level, placed);

            BoundingBox stack = DescentLayout.box(origins.getFirst());
            BlockPos centre = stack.getCenter();
            int radius = Math.max(stack.getXSpan(), stack.getZSpan()) / 2 + 1;
            RandomSource random = RandomSource.create(0x44455343L);
            for (int i = 0; i < 400; i++)
                BlockFreezer.tickRegion(level, last.getPhase(), last.getProgress(), random, centre, radius);
            List<String> afterFreezer = changed(level, placed);

            h.assertTrue(afterCatchUp.isEmpty() && afterFreezer.isEmpty(), "every block stays as placed: catch-up changed "
                    + afterCatchUp.size() + " " + afterCatchUp.stream().limit(4).toList() + ", then the freezer "
                    + afterFreezer.size() + " " + afterFreezer.stream().limit(4).toList());
        });
    }

    /** The review: a Resonant's concealed spawn never picks the descent's own walls. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_known", timeoutTicks = 2000)
    public static void noResonantHidesInTheDescent(GameTestHelper h) {
        inPlacedStack(h, 3, (level, origins) -> {
            BlockPos near = stand(origins, "chamber_zero");
            int found = 0;
            for (int i = 0; i < 200; i++) {
                BlockPos spot = com.frozendawn.entity.ResonantPhaseController.findConcealedSpawn(level, near);
                if (spot == null) continue;
                found++;
                h.assertTrue(!DescentSites.contains(level, spot), "a Resonant hides in the descent's wall at " + spot);
            }
            com.frozendawn.FrozenDawn.LOGGER.info("noResonantHidesInTheDescent: {} spots outside the descent", found);
        });
    }

    /** The review: the vacuum stage leaves the descent's candles and campfires lit. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_known", timeoutTicks = 2000)
    public static void theVacuumLeavesTheDescentsFlamesLit(GameTestHelper h) {
        inPlacedStack(h, 4, (level, origins) -> {
            var apocalypse = com.frozendawn.data.ApocalypseState.get(level.getServer());
            long original = apocalypse.getApocalypseTicks();
            try {
                apocalypse.setApocalypseTicks((long) (apocalypse.getTotalDays() * 24000L * .90), level.getServer());
                h.assertTrue(com.frozendawn.world.CombustionAtmosphere.isVacuum(level), "the vacuum stage");
                int flames = 0;
                for (BoundingBox box : DescentSitePlacement.boxes(origins))
                    for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                        BlockState state = level.getBlockState(p);
                        if (!com.frozendawn.world.VacuumFlames.isOrdinaryFlame(state)) continue;
                        flames++;
                        h.assertTrue(com.frozendawn.world.VacuumFlames.normalize(level, p, state) == state,
                                "the flame at " + p.immutable() + " stays lit: " + state);
                    }
                h.assertTrue(flames > 0, "the descent holds lit flames");
            } finally {
                apocalypse.setApocalypseTicks(original, level.getServer());
            }
        });
    }

    /** The review: off the server thread (a chunk-generation spawn), the descent's state is not read; no box is there. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent_known", timeoutTicks = 2000)
    public static void theDescentIsReadOnlyOnTheServerThread(GameTestHelper h) {
        inPlacedStack(h, 5, (level, origins) -> {
            BlockPos inside = stand(origins, "site");
            h.assertTrue(DescentSites.contains(level, inside), "inside, on the server thread");
            boolean offThread = java.util.concurrent.CompletableFuture.supplyAsync(() -> DescentSites.contains(level, inside)).join();
            h.assertTrue(!offThread, "off the server thread the state is not read");
        });
    }

    /**
     * Places the stack in open air at a lane's corner, caps the site's ceiling hole (no shaft here), records its boxes
     * as the world's known space, runs {@code body} in one tick, then forgets and clears it.
     */
    private static void inPlacedStack(GameTestHelper h, int lane, StackBody body) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        int y = DescentSitePlan.candidate(0, BlockPos.ZERO, 0, level.getMinBuildHeight()).getY();
        BlockPos top = new BlockPos(origin.getX() + 6144 + 512 * lane, y, origin.getZ() - 6144);
        BoundingBox stack = DescentLayout.box(top);
        Set<ChunkPos> chunks = new HashSet<>();
        for (int x = (stack.minX() >> 4) - 1; x <= (stack.maxX() >> 4) + 1; x++)
            for (int z = (stack.minZ() >> 4) - 1; z <= (stack.maxZ() >> 4) + 1; z++) chunks.add(new ChunkPos(x, z));
        for (ChunkPos c : chunks) {
            level.setChunkForced(c.x, c.z, true);
            level.getChunk(c.x, c.z);
        }
        h.startSequence()
                .thenWaitUntil(() -> {
                    for (ChunkPos c : chunks)
                        h.assertTrue(level.hasChunk(c.x, c.z) && level.areEntitiesLoaded(c.toLong()), "waiting for " + c);
                })
                .thenExecute(() -> {
                    DescentSiteState state = DescentSiteState.get(level.getServer());
                    List<BlockPos> origins = DescentPlacer.place(level, top);
                    List<BoundingBox> boxes = DescentSitePlacement.boxes(origins);
                    BlockPos cap = top.offset(DescentLayout.SHAFT).above();
                    state.record(boxes);
                    try {
                        level.setBlock(cap, Blocks.STONE.defaultBlockState(), 2);
                        body.run(level, origins);
                    } finally {
                        state.forgetForTest(boxes);
                        level.setBlock(cap, Blocks.AIR.defaultBlockState(), 2 | 16);
                        DescentPlacementGameTest.clear(level, origins);
                        for (ChunkPos c : chunks) level.setChunkForced(c.x, c.z, false);
                    }
                })
                .thenSucceed();
    }

    private interface StackBody {
        void run(ServerLevel level, List<BlockPos> origins);
    }

    /** A piece's entry, the top of its stair: a cell a player stands in. */
    private static BlockPos stand(List<BlockPos> origins, String id) {
        List<DescentLayout.Piece> pieces = DescentLayout.pieces();
        for (int i = 0; i < pieces.size(); i++)
            if (pieces.get(i).id().equals(id)) return origins.get(i).offset(pieces.get(i).entry());
        throw new IllegalArgumentException(id);
    }

    private static MobSpawnEvent.PositionCheck.Result positionCheck(ServerLevel level, BlockPos pos, MobSpawnType type) {
        Zombie zombie = new Zombie(level);
        zombie.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        var event = new MobSpawnEvent.PositionCheck(zombie, level, type, null);
        NeoForge.EVENT_BUS.post(event);
        return event.getResult();
    }

    /** A detached state at the last day, so the world's own clock is untouched. */
    private static ApocalypseState lastPhase(ServerLevel level) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("apocalypseTicks", ApocalypseState.get(level.getServer()).getTotalDays() * 24000L);
        tag.putBoolean("initialized", true);
        return ApocalypseState.load(tag, level.registryAccess());
    }

    private static List<String> changed(ServerLevel level, Map<BlockPos, BlockState> placed) {
        List<String> out = new ArrayList<>();
        placed.forEach((p, s) -> {
            BlockState now = level.getBlockState(p);
            if (!now.equals(s)) out.add(p.toShortString() + " " + s.getBlock() + "->" + now.getBlock());
        });
        return out;
    }

    /** A player whose connection records room notices instead of sending them (as in RoomThermalGameTest). */
    private static ServerPlayer noticeListener(ServerLevel level, List<RoomRecoveryPayload.Stage> stages) {
        var player = new FakePlayer(level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "descent_notice"));
        player.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player,
                net.minecraft.server.network.CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) {
                if (packet instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket custom
                        && custom.payload() instanceof RoomRecoveryPayload recovery) stages.add(recovery.stage());
            }
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet,
                                       net.minecraft.network.PacketSendListener listener) {
                send(packet);
            }
        };
        level.addNewPlayer(player);
        return player;
    }

    private DescentKnownSpaceGameTest() {
    }
}
