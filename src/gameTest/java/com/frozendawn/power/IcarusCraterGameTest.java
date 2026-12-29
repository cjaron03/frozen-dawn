package com.frozendawn.power;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestReporting;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.world.IcarusCrater;
import com.frozendawn.radiation.RadiationField;
import com.frozendawn.world.IcarusCraterData;
import com.frozendawn.world.IcarusCraterHazards;
import com.frozendawn.world.IcarusDetonation;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;

/** The Icarus crater: carved chunk by chunk under a time budget, saved between chunks, and ringed by thawed ground.
 * Every test has sky access, so the framework's barrier ceiling does not count as the surface. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IcarusCraterGameTest {
    @BeforeBatch(batch = "icarus_crater")
    public static void report(ServerLevel level) { GameTestReporting.installReporter(level); }

    private static final BlockPos CENTER = new BlockPos(10, 10, 10);
    private static final int TOP = 9;

    /** Stone to y 9 on a bedrock floor, with obsidian, a filled chest and a bedrock block inside the crater's reach. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 200, skyAccess = true)
    public static void icarusCraterCarvesBoundedSmallRadiusAndKeepsBedrock(GameTestHelper h) {
        h.runAfterDelay(1, () -> {
            var l = h.getLevel();
            for (int x = 0; x <= 20; x++) for (int z = 0; z <= 20; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.BEDROCK);
                for (int y = 2; y <= TOP; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
            }
            h.setBlock(new BlockPos(12, 8, 10), Blocks.OBSIDIAN);
            h.setBlock(new BlockPos(10, 8, 12), Blocks.CHEST);
            ((Container) l.getBlockEntity(h.absolutePos(new BlockPos(10, 8, 12)))).setItem(0, new ItemStack(Items.DIAMOND, 5));
            h.setBlock(new BlockPos(10, 8, 10), Blocks.BEDROCK);
            var core = h.absolutePos(CENTER);
            IcarusCraterData.get(l).queue(core, 8, 42L);
            h.succeedWhen(() -> {
                h.assertTrue(IcarusCraterData.get(l).jobs().stream().noneMatch(j -> j.center().equals(core)), "The crater job is finished");
                boolean magma = false, glassed = false;
                for (int x = 0; x <= 20; x++) for (int z = 0; z <= 20; z++) {
                    double d = Math.hypot(x - CENTER.getX(), z - CENTER.getZ());
                    for (int y = 2; y <= TOP; y++) {
                        var at = new BlockPos(x, y, z); var state = l.getBlockState(h.absolutePos(at));
                        if (state.is(Blocks.MAGMA_BLOCK)) magma = true;
                        if (state.is(Blocks.TINTED_GLASS)) glassed = true;
                        // The floor sits at least four below the surface, so the top three layers inside 0.9r are gone.
                        if (d <= 0.9 * 8 && y >= TOP - 2 && !at.equals(new BlockPos(10, 8, 10)))
                            h.assertTrue(state.isAir() || state.is(Blocks.FIRE), "Inside the crater at " + at + " found " + state);
                        if (d > 8) h.assertTrue(state.is(Blocks.STONE), "Outside the crater at " + at + " found " + state);
                    }
                }
                h.assertTrue(l.getBlockState(h.absolutePos(new BlockPos(10, 8, 10))).is(Blocks.BEDROCK), "Bedrock inside the crater stays");
                for (int x = 0; x <= 20; x++) for (int z = 0; z <= 20; z++)
                    h.assertTrue(l.getBlockState(h.absolutePos(new BlockPos(x, 1, z))).is(Blocks.BEDROCK), "The bedrock floor stays");
                h.assertTrue(magma, "The crater floor has magma");
                h.assertTrue(glassed, "The crater floor is fused to glass in places");
                h.assertTrue(l.getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(30)).isEmpty(), "Nothing dropped");
            });
        });
    }

    /** The carve writes chunk sections directly and catches each chunk up afterwards: a deep crater's heightmap sits on
     * its floor and sky light reaches the floor. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 200, skyAccess = true)
    public static void icarusCraterLeavesHeightmapAndSkyLightOnTheFloor(GameTestHelper h) {
        h.runAfterDelay(1, () -> {
            var l = h.getLevel();
            for (int x = 0; x <= 20; x++) for (int z = 0; z <= 20; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.BEDROCK);
                for (int y = 2; y <= 14; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
            }
            var data = new IcarusCraterData();
            data.queue(h.absolutePos(new BlockPos(10, 4, 10)), 8, 5L);
            IcarusCrater.run(l, data, Long.MAX_VALUE);
            h.assertTrue(data.jobs().isEmpty(), "The crater is carved in one unlimited run");
            int y = 14;
            while (y > 2 && l.getBlockState(h.absolutePos(new BlockPos(10, y - 1, 10))).isAir()) y--;
            h.assertTrue(y < 12, "The centre column is cut deep, lowest air at y " + y);
            var floor = h.absolutePos(new BlockPos(10, y, 10));
            for (var type : new Heightmap.Types[] {Heightmap.Types.WORLD_SURFACE, Heightmap.Types.MOTION_BLOCKING,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR})
                h.assertValueEqual(l.getHeight(type, floor.getX(), floor.getZ()), floor.getY(), type + " height at the centre");
            settleLight(h, floor);
            h.succeedWhen(() -> h.assertValueEqual(l.getBrightness(LightLayer.SKY, floor), 15, "sky light just above the crater floor"));
        });
    }

    /** A container still holding an ORSA document survives the crater, here the satellite's black box with the only Transponder
     * Schematic, standing on a heap of volcanic ash so it does not float; an ordinary chest beside it is carved away. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 40, skyAccess = true)
    public static void icarusCraterBuriesStoryBlocksInAsh(GameTestHelper h) {
        h.runAfterDelay(1, () -> {
            var l = h.getLevel();
            for (int x = 0; x <= 20; x++) for (int z = 0; z <= 20; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.BEDROCK);
                for (int y = 2; y <= 14; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
            }
            var blackBox = new BlockPos(10, 12, 13); var plain = new BlockPos(7, 12, 10);
            h.setBlock(blackBox, Blocks.CHEST); h.setBlock(plain, Blocks.CHEST);
            ((Container) h.getBlockEntity(blackBox)).setItem(0, new ItemStack(com.frozendawn.init.ModItems.TRANSPONDER_SCHEMATIC.get()));
            ((Container) h.getBlockEntity(plain)).setItem(0, new ItemStack(Items.DIAMOND));
            var data = new IcarusCraterData();
            data.queue(h.absolutePos(new BlockPos(10, 4, 10)), 8, 5L);
            IcarusCrater.run(l, data, Long.MAX_VALUE);
            h.assertTrue(data.jobs().isEmpty(), "The crater is carved in one unlimited run");
            h.assertBlockPresent(Blocks.CHEST, blackBox);
            h.assertTrue(((Container) h.getBlockEntity(blackBox)).getItem(0).is(com.frozendawn.init.ModItems.TRANSPONDER_SCHEMATIC.get()),
                    "The black box keeps its schematic");
            h.assertBlockPresent(Blocks.AIR, plain);
            var ash = com.frozendawn.init.ModBlocks.VOLCANIC_ASH.get();
            h.assertBlockPresent(ash, blackBox.below());
            h.assertBlockPresent(ash, blackBox.below(4));
            h.assertBlockPresent(ash, blackBox.east());
            h.assertTrue(!l.getBlockState(h.absolutePos(blackBox.above())).isFaceSturdy(l, h.absolutePos(blackBox.above()), net.minecraft.core.Direction.DOWN),
                    "Nothing solid lies on the black box, so it still opens");
            h.succeed();
        });
    }

    /** Light updates run on another thread in real time, and the gate can burn through a whole timeout of ticks before they
     * finish. This holds the tick until the ones already queued for the chunk are done. */
    private static void settleLight(GameTestHelper h, BlockPos pos) {
        var level = h.getLevel();
        var engine = level.getChunkSource().getLightEngine();
        var done = engine.waitForPendingTasks(pos.getX() >> 4, pos.getZ() >> 4).orTimeout(5, java.util.concurrent.TimeUnit.SECONDS);
        level.getServer().managedBlock(() -> { engine.tryScheduleUpdate(); return done.isDone(); });
        // Joining a timed-out wait would throw past the test runner and take the whole server down.
        if (done.isCompletedExceptionally()) h.fail("The light engine did not settle within 5 seconds");
    }

    /** Carving away a light source takes its light with it: the sections are written directly, so the light engine must be
     * told, or the crater keeps glowing where a lava pool or a lamp used to be. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 100, skyAccess = true)
    public static void icarusCraterTakesCarvedLightAway(GameTestHelper h) {
        var l = h.getLevel(); var lamp = new BlockPos(10, 13, 10);
        var data = new IcarusCraterData();
        h.startSequence().thenExecute(() -> {
            for (int x = 0; x <= 20; x++) for (int z = 0; z <= 20; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.BEDROCK);
                for (int y = 2; y <= 14; y++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
            }
            h.setBlock(lamp, Blocks.GLOWSTONE); h.setBlock(lamp.below(), Blocks.AIR);
            settleLight(h, h.absolutePos(lamp));
        }).thenWaitUntil(() -> h.assertTrue(l.getBrightness(LightLayer.BLOCK, h.absolutePos(lamp.below())) >= 13, "The glowstone lights the pocket under it first"))
        .thenExecute(() -> {
            data.queue(h.absolutePos(new BlockPos(10, 4, 10)), 8, 5L);
            IcarusCrater.run(l, data, Long.MAX_VALUE);
            h.assertBlockPresent(Blocks.AIR, lamp);
            settleLight(h, h.absolutePos(lamp));
        }).thenWaitUntil(() -> {
            h.assertValueEqual(l.getBrightness(LightLayer.BLOCK, h.absolutePos(lamp)), 0, "block light where the glowstone was");
            h.assertValueEqual(l.getBrightness(LightLayer.BLOCK, h.absolutePos(lamp.below())), 0, "block light in the pocket under it");
        }).thenSucceed();
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 40, skyAccess = true)
    public static void icarusCraterRespectsTheBudget(GameTestHelper h) {
        h.runAfterDelay(1, () -> {
            var l = h.getLevel(); var data = new IcarusCraterData();
            data.queue(h.absolutePos(CENTER), 8, 1L);
            int before = data.jobs().get(0).pending().size();
            h.assertTrue(before > 1, "A radius 8 crater with its melt ring spans more than one chunk, got " + before);
            // The budget is checked after every column: one deep chunk near the centre took 180 ms in the full-load run.
            h.assertValueEqual(IcarusCrater.run(l, data, 0), 1, "columns carved in one tick with no budget");
            h.assertValueEqual(data.jobs().get(0).pending().size(), before, "a chunk stays pending until its last column");
            int ticks = 1;
            while (data.jobs().get(0).pending().size() == before && ticks < 1000) { IcarusCrater.run(l, data, 0); ticks++; }
            h.assertValueEqual(ticks, IcarusCrater.COLUMNS, "no-budget ticks to finish the first chunk");
            h.succeed();
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 40, skyAccess = true)
    public static void icarusCraterResumesFromSavedData(GameTestHelper h) {
        h.runAfterDelay(1, () -> {
            var l = h.getLevel(); var data = new IcarusCraterData();
            data.queue(h.absolutePos(CENTER), 8, 7L);
            IcarusCrater.run(l, data, 0);
            var job = data.jobs().get(0);
            var loaded = IcarusCraterData.load(data.save(new CompoundTag(), l.registryAccess()), l.registryAccess());
            h.assertValueEqual(loaded.jobs().size(), 1, "jobs after a reload");
            var again = loaded.jobs().get(0);
            h.assertValueEqual(again.pending(), job.pending(), "pending chunks after a reload");
            h.assertTrue(job.columns().size() == 1 && job.columns().values().iterator().nextInt() == 1, "One column of the first chunk is done, got " + job.columns());
            h.assertValueEqual(again.columns(), job.columns(), "column cursors after a reload");
            h.assertTrue(again.center().equals(job.center()) && again.radius() == job.radius() && again.seed() == job.seed(), "The job's centre, radius and seed survive");
            h.succeed();
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 40, skyAccess = true)
    public static void icarusCraterSkipsUnloadedChunksUntilLoaded(GameTestHelper h) {
        h.runAfterDelay(1, () -> {
            var l = h.getLevel(); var data = new IcarusCraterData();
            data.queue(h.absolutePos(CENTER), 2, 3L);
            var near = new ChunkPos(h.absolutePos(CENTER));
            long far = ChunkPos.asLong(near.x + 60_000, near.z + 60_000);
            h.assertTrue(!l.hasChunk(near.x + 60_000, near.z + 60_000), "The far chunk is not loaded");
            data.jobs().get(0).pending().add(far);
            for (int tick = 0; tick < 10; tick++) IcarusCrater.run(l, data, IcarusCrater.BUDGET_NANOS);
            h.assertValueEqual(data.jobs().size(), 1, "jobs while a chunk is unloaded");
            h.assertValueEqual(data.jobs().get(0).pending(), new LongOpenHashSet(new long[] {far}), "only the unloaded chunk is pending");
            h.succeed();
        });
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 200, skyAccess = true)
    public static void icarusMeltRingThawsSnowAndIce(GameTestHelper h) {
        h.runAfterDelay(1, () -> {
            var l = h.getLevel();
            for (int x = 0; x <= 20; x++) for (int z = 0; z <= 20; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            // Radius 4: the melt ring runs from about 4 to 6.
            h.setBlock(new BlockPos(15, 2, 10), Blocks.SNOW_BLOCK);
            h.setBlock(new BlockPos(15, 3, 10), Blocks.SNOW);
            h.setBlock(new BlockPos(10, 2, 15), Blocks.PACKED_ICE);
            h.setBlock(new BlockPos(5, 2, 10), Blocks.ICE);
            h.setBlock(new BlockPos(10, 2, 5), Blocks.POWDER_SNOW);
            h.setBlock(new BlockPos(18, 2, 10), Blocks.SNOW_BLOCK);
            var core = h.absolutePos(new BlockPos(10, 3, 10));
            IcarusCraterData.get(l).queue(core, 4, 11L);
            h.succeedWhen(() -> {
                h.assertTrue(IcarusCraterData.get(l).jobs().stream().noneMatch(j -> j.center().equals(core)), "The crater job is finished");
                h.assertBlockPresent(Blocks.AIR, new BlockPos(15, 2, 10));
                h.assertBlockPresent(Blocks.AIR, new BlockPos(15, 3, 10));
                h.assertBlockPresent(Blocks.WATER, new BlockPos(10, 2, 15));
                h.assertBlockPresent(Blocks.WATER, new BlockPos(5, 2, 10));
                h.assertBlockPresent(Blocks.AIR, new BlockPos(10, 2, 5));
                h.assertBlockPresent(Blocks.SNOW_BLOCK, new BlockPos(18, 2, 10));
            });
        });
    }

    /** After the blast the bowl is radioactive and its floor burns: a survival player in it takes a dose rate, a cow on
     * the floor is hurt, an item catches fire, and a creative player or one above the rim is spared. A fresh ServerPlayer
     * is spawn-protected, so the cow stands in for a survival player's burns. */
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "icarus_crater", timeoutTicks = 40, skyAccess = true)
    public static void icarusCraterBowlIsRadioactiveAndItsFloorBurns(GameTestHelper h) {
        h.runAfterDelay(1, () -> {
            var l = h.getLevel(); var core = h.absolutePos(new BlockPos(10, 4, 10));
            IcarusDetonation.detonate(l, core, 8, java.util.Set.of());
            h.assertTrue(IcarusCraterData.get(l).sites().stream().anyMatch(s -> s.center().equals(core) && s.blastTick() == l.getGameTime()),
                    "The detonation leaves a crater site stamped with its tick");
            var inside = IcarusGameTest.player(h, h.absolutePos(new BlockPos(12, 4, 10)), GameType.SURVIVAL);
            var creative = IcarusGameTest.player(h, h.absolutePos(new BlockPos(8, 4, 10)), GameType.CREATIVE);
            var above = IcarusGameTest.player(h, h.absolutePos(new BlockPos(10, 14, 10)), GameType.SURVIVAL);
            var item = new ItemEntity(l, core.getX() + 0.5, core.getY(), core.getZ() + 2.5, new ItemStack(Items.STICK));
            l.addFreshEntity(item);
            var cow = h.spawn(net.minecraft.world.entity.EntityType.COW, new BlockPos(10, 4, 8));
            try {
                h.assertTrue(RadiationField.rate(inside) > 2, "Dose rate near the centre of a fresh crater, got " + RadiationField.rate(inside));
                h.assertTrue(RadiationField.rate(above) < 0.05, "No crater dose above the rim, got " + RadiationField.rate(above));
                inside.setOnGround(true); creative.setOnGround(true); item.setOnGround(true); cow.setOnGround(true);
                IcarusCraterHazards.second(l);
                h.assertTrue(cow.getHealth() < cow.getMaxHealth() && cow.isOnFire(), "The hot floor burns a cow on it");
                h.assertTrue(creative.getHealth() == creative.getMaxHealth() && !creative.isOnFire(), "A creative player is spared");
                h.assertTrue(item.isOnFire(), "An item on the hot floor catches fire");
                h.succeed();
            } finally { inside.discard(); creative.discard(); above.discard(); item.discard(); cow.discard(); }
        });
    }
}
