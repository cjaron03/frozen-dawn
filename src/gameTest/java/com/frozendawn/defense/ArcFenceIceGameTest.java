package com.frozendawn.defense;

import static com.frozendawn.defense.ArcFenceGameTest.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFenceWireBlock;
import com.frozendawn.block.ResistiveHeaterBlock;
import com.frozendawn.block.ResistiveHeaterBlockEntity;
import com.frozendawn.data.ApocalypseState;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import com.frozendawn.world.CombustionAtmosphere;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Arc Fence's icing: Ruling 7 of docs/arc-fence-plan.md. Each test drives the wire's random ticks itself. Snow and
 * vacuum are world-wide, so each test that sets them runs in a batch of its own and puts them back afterwards.
 */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcFenceIceGameTest {
    static final BlockPos WIRE = new BlockPos(4, Y, Z);

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_snow", timeoutTicks = 300)
    public static void snowIcesOpenWire(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            snow(h);
            fence(h, 2, 7);
            supply(h, h.absolutePos(new BlockPos(9, Y, 10)), 10, post(h, 2), post(h, 7));
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 4), "The span is live before the snow takes it");
            for (int i = 1; i <= 3; i++) {
                randomTick(h, WIRE);
                h.assertTrue(ice(h, WIRE) == i, "Random tick " + i + " in snowfall gives ICE " + i + ", not " + ice(h, WIRE));
            }
        }).thenExecuteAfter(3, () -> {
            h.assertTrue(!live(h, 4) && !live(h, 6), "ICE 3 shorts the span: all of it is dead");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_roof", timeoutTicks = 200)
    public static void aRoofKeepsItClear(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            snow(h);
            fence(h, 2, 7);
            for (int x = 1; x <= 8; x++) for (int z = Z - 2; z <= Z + 2; z++) h.setBlock(new BlockPos(x, Y + 3, z), Blocks.STONE);
        }).thenExecuteAfter(10, () -> {
            for (int i = 0; i < 6; i++) randomTick(h, WIRE);
            h.assertTrue(ice(h, WIRE) == 0, "Wire under a roof stays clear: ICE " + ice(h, WIRE));
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_heat", timeoutTicks = 300)
    public static void aHeaterClearsIce(GameTestHelper h) {
        var heater = new BlockPos(4, Y, Z + 3);
        var cold = new BlockPos(10, Y, Z);
        ready(h, s -> s.thenExecute(() -> {
            snow(h);
            fence(h, 2, 7);
            // A second fence far off, with an unpowered heater three blocks from its wire.
            fence(h, 9, 12);
            h.setBlock(heater, ModBlocks.RESISTIVE_HEATER.get().defaultBlockState().setValue(ResistiveHeaterBlock.FACING, Direction.NORTH));
            h.setBlock(cold.south(3), ModBlocks.RESISTIVE_HEATER.get().defaultBlockState().setValue(ResistiveHeaterBlock.FACING, Direction.NORTH));
            supply(h, h.absolutePos(new BlockPos(4, Y, 14)), 10, h.absolutePos(heater));
            setIce(h, WIRE, 3);
            setIce(h, cold, 3);
        }).thenExecuteAfter(45, () -> {
            for (int i = 2; i >= 0; i--) {
                randomTick(h, WIRE);
                h.assertTrue(ice(h, WIRE) == i, "The powered heater lowers ICE by one a tick, to " + i + ", not " + ice(h, WIRE));
            }
            randomTick(h, WIRE);
            h.assertTrue(ice(h, WIRE) == 0, "and holds it at 0 in the snow");
            randomTick(h, cold);
            h.assertTrue(ice(h, cold) == 3, "An unpowered heater does nothing");
            h.assertTrue(ArcFenceWireBlock.HEATER_REACH == 4, "Heater reach is 4 blocks");
            var warm = (ResistiveHeaterBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(heater));
            h.assertTrue(warm.drawWatts() == ResistiveHeaterBlockEntity.DE_ICE_WATTS,
                    "De-icing draws a flat 1 kW from the grid: " + warm.drawWatts());
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_ice", timeoutTicks = 300)
    public static void aPickaxeKnocksIceOff(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            fence(h, 2, 7);
            supply(h, h.absolutePos(new BlockPos(9, Y, 10)), 10, post(h, 2), post(h, 7));
            setIce(h, new BlockPos(3, Y, Z), 3);
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(!live(h, 3), "ICE 3: the span is dead");
            var player = TrackerFixtures.player(h, 3.5, Z + 1.6);
            ArcFenceShockGameTest.vulnerable(player);
            use(h, player, new BlockPos(3, Y, Z), Items.IRON_PICKAXE);
            h.assertTrue(ice(h, new BlockPos(3, Y, Z)) == 0, "A pickaxe knocks ICE 3 to 0");
            h.assertTrue(player.getHealth() == player.getMaxHealth(), "On dead wire the user is not shocked");
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 3), "Clear of ice, the span is live again");
            setIce(h, new BlockPos(5, Y, Z), 2);
            var player = TrackerFixtures.player(h, 5.5, Z + 1.6);
            ArcFenceShockGameTest.vulnerable(player);
            use(h, player, new BlockPos(5, Y, Z), Items.IRON_SHOVEL);
            h.assertTrue(ice(h, new BlockPos(5, Y, Z)) == 0, "A shovel knocks ICE 2 to 0");
            h.assertTrue(player.getHealth() < player.getMaxHealth(), "and on live wire the user is shocked");
        }).thenSucceed());
    }

    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_vacuum", timeoutTicks = 200)
    public static void noIceInVacuum(GameTestHelper h) {
        var level = h.getLevel();
        ready(h, s -> s.thenExecute(() -> {
            snow(h);
            var state = ApocalypseState.get(level.getServer());
            long previous = state.getApocalypseTicks();
            TrackerTouchesGameTest.afterwards(h, () -> state.setApocalypseTicks(previous, level.getServer()));
            state.setApocalypseTicks((long) (state.getTotalDays() * 24000L * .90), level.getServer());
            h.assertTrue(CombustionAtmosphere.isVacuum(level), "Vacuum is forced");
            fence(h, 2, 7);
        }).thenExecuteAfter(2, () -> {
            for (int i = 0; i < 6; i++) randomTick(h, WIRE);
            h.assertTrue(ice(h, WIRE) == 0, "No ice builds in vacuum: ICE " + ice(h, WIRE));
        }).thenSucceed());
    }

    // ---------------------------------------------------------------- fixtures

    /** Snowy plains over the test area and snow falling, both put back when the test ends. */
    static void snow(GameTestHelper h) {
        var level = h.getLevel();
        boolean wasRaining = level.isRaining();
        TrackerTouchesGameTest.afterwards(h, () -> {
            if (!wasRaining) {
                level.setWeatherParameters(0, 0, false, false);
                level.setRainLevel(0);
            }
        });
        var from = h.absolutePos(BlockPos.ZERO);
        var to = h.absolutePos(new BlockPos(20, 15, 20));
        TrackerTouchesGameTest.run(h, "fillbiome " + from.getX() + " " + from.getY() + " " + from.getZ() + " " + to.getX() + " "
                + to.getY() + " " + to.getZ() + " minecraft:snowy_plains");
        level.setWeatherParameters(0, 12_000, true, false);
        level.setRainLevel(1);
    }

    static void randomTick(GameTestHelper h, BlockPos relative) {
        var pos = h.absolutePos(relative);
        h.getLevel().getBlockState(pos).randomTick(h.getLevel(), pos, h.getLevel().getRandom());
    }

    static int ice(GameTestHelper h, BlockPos relative) {
        return h.getBlockState(relative).getValue(ArcFenceWireBlock.ICE);
    }

    static void setIce(GameTestHelper h, BlockPos relative, int ice) {
        var pos = h.absolutePos(relative);
        h.getLevel().setBlock(pos, h.getLevel().getBlockState(pos).setValue(ArcFenceWireBlock.ICE, ice), 3);
    }

    static void use(GameTestHelper h, net.minecraft.server.level.ServerPlayer player, BlockPos relative, net.minecraft.world.item.Item tool) {
        var pos = h.absolutePos(relative);
        var stack = new ItemStack(tool);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(pos.getCenter(), Direction.SOUTH, pos, false);
        h.getLevel().getBlockState(pos).useItemOn(stack, h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }
}
