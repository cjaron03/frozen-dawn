package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestReporting;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DescentGameTest {
    private static final BlockPos AT = new BlockPos(4, 1, 4);

    @BeforeBatch(batch = "descent")
    public static void report(ServerLevel level) {
        GameTestReporting.installReporter(level);
    }

    /** The crawl's floor holds a player on their belly, and through a one-block drop onto it; off it they may stand. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 20)
    public static void theCrawlFloorHoldsAPlayerOnTheirBelly(GameTestHelper h) {
        h.setBlock(AT, ModBlocks.DESCENT_CRAWL_FLOOR.get());
        h.setBlock(AT.east(2), Blocks.STONE);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        h.assertTrue(crawlsAt(h, player, AT.above()) == Pose.SWIMMING, "on the crawl floor");
        h.assertTrue(crawlsAt(h, player, AT.above(2)) == Pose.SWIMMING, "dropping a block onto it");
        h.assertTrue(crawlsAt(h, player, AT.east(2).above()) == null, "on plain stone the crawl lets go");
        h.assertTrue(crawlsAt(h, h.makeMockPlayer(GameType.SPECTATOR), AT.above()) == null, "a spectator never crawls");
        h.succeed();
    }

    /** Dug into, the crawl's floor gives way to a pickaxe as the stone around it does, and does not give itself away. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 20)
    public static void theCrawlFloorDigsLikeStone(GameTestHelper h) {
        h.setBlock(AT, ModBlocks.DESCENT_CRAWL_FLOOR.get());
        h.setBlock(AT.east(2), Blocks.STONE);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        float floor = h.getBlockState(AT).getDestroyProgress(player, h.getLevel(), h.absolutePos(AT));
        float stone = h.getBlockState(AT.east(2)).getDestroyProgress(player, h.getLevel(), h.absolutePos(AT.east(2)));
        h.assertTrue(Math.abs(floor - stone) < 1e-6F, "an iron pickaxe digs the floor at " + floor + " a tick, stone at " + stone);
        h.succeed();
    }

    private static Pose crawlsAt(GameTestHelper h, Player player, BlockPos feet) {
        player.setPos(h.absolutePos(feet).getBottomCenter());
        DescentCrawl.update(player);
        return player.getForcedPose();
    }

    /** Spamming an instrument never stacks the melody: one clip until the clip has run out. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 400)
    public static void anInstrumentPlaysOnce(GameTestHelper h) {
        DescentEra era = DescentEra.GLACIAL_MAXIMUM;
        h.setBlock(AT, ModBlocks.DESCENT_BONE_FLUTE.get());
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        Ear ear = listen(h);
        h.useBlock(AT, player);
        h.useBlock(AT, player);
        h.runAfterDelay(era.clipTicks() - 2, () -> h.useBlock(AT, player));
        h.runAfterDelay(era.clipTicks() + 2, () -> {
            try {
                h.assertTrue(ear.count(era) == 1, "three uses inside one clip play it once: " + ear.count(era));
                h.useBlock(AT, player);
                h.assertTrue(ear.count(era) == 2, "a use after the clip has run out plays it again: " + ear.count(era));
            } finally {
                ear.close();
            }
            h.succeed();
        });
    }

    /** Breaking a playing instrument and placing another in its spot does not start a second clip over the first. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 400)
    public static void aReplacedInstrumentWaitsForItsClip(GameTestHelper h) {
        DescentEra era = DescentEra.GLACIAL_MAXIMUM;
        h.setBlock(AT, ModBlocks.DESCENT_BONE_FLUTE.get());
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        Ear ear = listen(h);
        h.useBlock(AT, player);
        h.runAfterDelay(10, () -> {
            h.setBlock(AT, Blocks.AIR);
            h.setBlock(AT, ModBlocks.DESCENT_BONE_FLUTE.get());
            h.useBlock(AT, player);
        });
        h.runAfterDelay(era.clipTicks() + 2, () -> {
            try {
                h.assertTrue(ear.count(era) == 1, "a replaced flute stays silent while the first clip plays: " + ear.count(era));
                h.useBlock(AT, player);
                h.assertTrue(ear.count(era) == 2, "once the first clip has run out it plays again: " + ear.count(era));
            } finally {
                ear.close();
            }
            h.succeed();
        });
    }

    /** No redstone plays an instrument: they are not note blocks. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 40)
    public static void instrumentsAreNotNoteBlocks(GameTestHelper h) {
        h.setBlock(AT, ModBlocks.DESCENT_CHURCH_BELL.get());
        Ear ear = listen(h);
        h.setBlock(AT.east(), Blocks.REDSTONE_BLOCK);
        h.setBlock(AT.west(), Blocks.REDSTONE_BLOCK);
        h.setBlock(AT.east(), Blocks.AIR);
        h.runAfterDelay(20, () -> {
            try {
                h.assertTrue(ear.heard.stream().noneMatch(DescentGameTest::isDescent), "a powered instrument stays silent: " + ear.heard);
                h.assertBlockPresent(ModBlocks.DESCENT_CHURCH_BELL.get(), AT);
            } finally {
                ear.close();
            }
            h.succeed();
        });
    }

    /** An instrument saved mid-clip, with its tick lost, frees itself on the first neighbour update. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 40)
    public static void aStuckInstrumentRecovers(GameTestHelper h) {
        h.setBlock(AT, ModBlocks.DESCENT_BONE_FLUTE.get().defaultBlockState().setValue(DescentInstrumentBlock.PLAYING, true));
        h.assertTrue(!h.getLevel().getBlockTicks().hasScheduledTick(h.absolutePos(AT), ModBlocks.DESCENT_BONE_FLUTE.get()),
                "no clip is running");
        h.setBlock(AT.east(), Blocks.STONE);
        h.runAfterDelay(2, () -> {
            h.assertBlockProperty(AT, DescentInstrumentBlock.PLAYING, false);
            h.succeed();
        });
    }

    /** A template turned or mirrored by slice 3 keeps each instrument, figure and slot facing as it was drawn. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 20)
    public static void aRotatedInstrumentKeepsItsFacing(GameTestHelper h) {
        var states = List.of(
                ModBlocks.DESCENT_BONE_FLUTE.get().defaultBlockState().setValue(DescentInstrumentBlock.FACING, Direction.NORTH),
                ModBlocks.DESCENT_SEATED_FIGURE.get().defaultBlockState().setValue(DescentSeatedFigureBlock.FACING, Direction.NORTH),
                ModBlocks.DESCENT_SLOT.get().defaultBlockState().setValue(DescentSlotBlock.FACING, Direction.NORTH));
        for (BlockState state : states) {
            var facing = state.getBlock() instanceof DescentInstrumentBlock ? DescentInstrumentBlock.FACING
                    : state.getBlock() instanceof DescentSeatedFigureBlock ? DescentSeatedFigureBlock.FACING : DescentSlotBlock.FACING;
            h.assertTrue(state.rotate(Rotation.CLOCKWISE_90).getValue(facing) == Direction.EAST, state + " turns clockwise");
            h.assertTrue(state.rotate(Rotation.CLOCKWISE_180).getValue(facing) == Direction.SOUTH, state + " turns about");
            h.assertTrue(state.mirror(Mirror.LEFT_RIGHT).getValue(facing) == Direction.SOUTH, state + " mirrors");
            h.assertTrue(state.mirror(Mirror.FRONT_BACK).getValue(facing) == Direction.NORTH, state + " keeps facing across");
        }
        h.succeed();
    }

    /** A slot saved empty in a world where Maeve has not escaped shows the line again at its next check. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 260)
    public static void aStaleSlotShowsTheLineAgain(GameTestHelper h) {
        h.setBlock(AT.north(), Blocks.STONE);
        h.setBlock(AT, ModBlocks.DESCENT_SLOT.get());
        var slot = (DescentSlotBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(AT));
        var saved = new net.minecraft.nbt.CompoundTag();
        saved.putBoolean("empty", true);
        slot.loadWithComponents(saved, h.getLevel().registryAccess());
        h.assertTrue(slot.isEmpty(), "loaded empty");
        h.succeedWhen(() -> h.assertTrue(!slot.isEmpty(), "the slot's check brings the line back"));
    }

    /** Every motif, the scratches and the portrait load as painting variants and reach the creative tab. */
    @GameTest(template = GameTestTemplates.EMPTY, batch = "descent", timeoutTicks = 20)
    public static void everyDescentPaintingLoads(GameTestHelper h) {
        var stacks = DescentPaintings.creativeStacks(h.getLevel().registryAccess());
        h.assertTrue(stacks.size() == DescentPaintings.IDS.size(),
                "loaded " + stacks.size() + " of " + DescentPaintings.IDS.size() + " descent paintings");
        h.succeed();
    }

    /** Every sound played within two blocks of the instrument while the test listens. */
    private record Ear(List<SoundEvent> heard, Consumer<PlayLevelSoundEvent.AtPosition> listener) {
        long count(DescentEra era) {
            return heard.stream().filter(sound -> sound == era.sound().value()).count();
        }

        void close() {
            NeoForge.EVENT_BUS.unregister(listener);
        }
    }

    private static Ear listen(GameTestHelper h) {
        List<SoundEvent> heard = new ArrayList<>();
        BlockPos at = h.absolutePos(AT);
        Consumer<PlayLevelSoundEvent.AtPosition> listener = e -> {
            if (e.getLevel() == h.getLevel() && e.getSound() != null && e.getPosition().distanceToSqr(at.getCenter()) < 4) {
                heard.add(e.getSound().value());
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        return new Ear(heard, listener);
    }

    private static boolean isDescent(SoundEvent sound) {
        for (DescentEra era : DescentEra.values()) if (era.sound().value() == sound) return true;
        return false;
    }
}
