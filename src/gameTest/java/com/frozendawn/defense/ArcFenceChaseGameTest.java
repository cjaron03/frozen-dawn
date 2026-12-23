package com.frozendawn.defense;

import static com.frozendawn.defense.ArcFenceGameTest.*;

import com.frozendawn.FrozenDawn;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Mobs that walk to the Arc Fence by themselves, as in a base under attack. */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcFenceChaseGameTest {
    @GameTest(template = GameTestTemplates.EMPTY_LARGE, batch = "arc_fence_chase", timeoutTicks = 500)
    public static void aZombieChasingThroughTheFenceIsShocked(GameTestHelper h) {
        ready(h, s -> s.thenExecute(() -> {
            for (int x = 0; x < 12; x++) for (int z = 0; z < 14; z++) h.setBlock(new BlockPos(x, Y - 1, z), Blocks.STONE);
            fence(h, 2, 7);
            h.setBlock(new BlockPos(2, Y + 1, Z), ModBlocks.ARC_FENCE_POST.get());
            h.setBlock(new BlockPos(7, Y + 1, Z), ModBlocks.ARC_FENCE_POST.get());
            for (int x = 3; x < 7; x++) h.setBlock(new BlockPos(x, Y + 1, Z), ModBlocks.ARC_FENCE_WIRE.get());
            for (int x : new int[]{0, 1, 8, 9, 10, 11}) for (int y = Y; y < Y + 2; y++) h.setBlock(new BlockPos(x, y, Z), Blocks.STONE);
            supply(h, h.absolutePos(new BlockPos(9, Y, 10)), 50, post(h, 2), post(h, 7), post(h, 2).above(), post(h, 7).above());
        }).thenExecuteAfter(FIRST_LIVE, () -> {
            h.assertTrue(live(h, 4), "The span is live");
            var player = TrackerFixtures.player(h, 4.5, 1.5);
            var zombie = h.spawn(EntityType.ZOMBIE, new Vec3(4.5, Y, 9.5));
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));  // it may be day here
            zombie.setTarget(player);
            var origin = h.absoluteVec(Vec3.ZERO);
            var seen = new StringBuilder();
            float full = zombie.getHealth();
            for (int t = 10; t <= 300; t += 10) h.runAfterDelay(t, () -> seen.append(String.format("%.2f,%.2f/%.0f%s ",
                    zombie.getX() - origin.x, zombie.getZ() - origin.z, zombie.getHealth(), zombie.getTarget() == player ? "" : "?")));
            h.runAfterDelay(301, () -> {
                h.assertTrue(zombie.getHealth() < full, "A zombie held off by live wire is shocked: " + seen);
                h.succeed();
            });
        }));
    }
}
