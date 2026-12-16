package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.data.DescentSiteState;
import com.frozendawn.data.HelionSiteState;
import com.frozendawn.gametest.GameTestTemplates;
import com.frozendawn.uplink.UplinkRewards;
import com.frozendawn.uplink.UplinkSavedData;
import com.frozendawn.world.HelionSitePlacement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Slice 3's deferred minor: a Helion hall the Uplink promised, or the first hall's Terminus Vault, must not cut through
 * the descent. Each test arms the world's descent and Helion state and restores it after.
 */
@GameTestHolder(FrozenDawn.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HelionDescentClearanceGameTest {
    private static final String BATCH = "descent_helion_clearance";

    @GameTest(template = GameTestTemplates.EMPTY, batch = BATCH, timeoutTicks = 2000)
    public static void aPromisedHallKeepsClearOfTheDescent(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BoundingBox box = descentAt(h, 0);
        int near = box.maxX() + 40, far = box.maxX() + 300, z = (box.minZ() + box.maxZ()) / 2;
        withDescent(level, box, null, () -> {
            List<BlockPos> pillars = new ArrayList<>();
            try {
                pillars.addAll(deepGround(level, near, z));
                pillars.addAll(deepGround(level, far, z));
                h.assertTrue(HelionSitePlacement.promisedHall(level, near, z) == null,
                        "no promised hall 40 blocks from the descent");
                h.assertTrue(HelionSitePlacement.promisedHall(level, far, z) != null,
                        "a promised hall on deep ground 300 blocks off");
            } finally {
                for (BlockPos p : pillars) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        });
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = BATCH)
    public static void theFirstHallKeepsItsVaultClearOfTheDescent(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BoundingBox box = descentAt(h, 1);
        int x = box.minX() - 100, z = (box.minZ() + box.maxZ()) / 2;
        withDescent(level, box, null, () -> {
            h.assertFalse(HelionSitePlacement.clearOfDescent(level, x, z),
                    "the first hall's vault would run into a descent 100 blocks east");
            HelionSiteState.get(level.getServer()).setVaultForTest(new BlockPos(x, 0, z + 5000));
            h.assertTrue(HelionSitePlacement.clearOfDescent(level, x, z),
                    "once a vault stands elsewhere, the hall itself is clear at 100 blocks");
        });
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = BATCH)
    public static void theUplinkPromisesNoHallNearTheDescent(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        int[] chunk = nearestCandidate(level, h.absolutePos(BlockPos.ZERO).offset(12000, 0, 12000));
        h.assertTrue(chunk != null, "a fresh Helion candidate near the anchor");
        int x = (chunk[0] << 4) + 8, z = (chunk[1] << 4) + 8;
        BoundingBox box = new BoundingBox(x + 40, -50, z - 10, x + 60, -20, z + 10);
        withDescent(level, box, null, () -> {
            UplinkSavedData data = UplinkSavedData.get(level.getServer());
            var reveal = UplinkRewards.helionReveal(level, new BlockPos(x, -50, z));
            try {
                h.assertFalse(data.promised(chunk[0], chunk[1]), "the candidate 40 blocks from the descent is not promised");
                h.assertTrue(reveal == null || reveal.chunkX() != chunk[0] || reveal.chunkZ() != chunk[1], "nor plotted");
            } finally {
                if (reveal != null) data.forgetPromiseForTest(reveal.chunkX(), reveal.chunkZ());  // what it promised instead
            }
        });
        h.succeed();
    }

    @GameTest(template = GameTestTemplates.EMPTY, batch = BATCH)
    public static void aDescentKeepsClearOfTheTerminusVault(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        BlockPos hall = new BlockPos(origin.getX() + 6000, -40, origin.getZ() + 6000);
        HelionSiteState halls = HelionSiteState.get(level.getServer());
        BlockPos keptVault = halls.vault();
        try {
            halls.setVaultForTest(hall);
            String near = DescentSitePlacement.unsuitable(level, topWithBoxAt(level, hall.getX() + 90, hall.getZ()));
            h.assertTrue("near terminus vault".equals(near), "a stack 90 blocks east of the vault's hall: " + near);
            String far = DescentSitePlacement.unsuitable(level, topWithBoxAt(level, hall.getX() + 250, hall.getZ()));
            h.assertFalse("near terminus vault".equals(far), "but not one 250 blocks east: " + far);
        } finally {
            halls.setVaultForTest(keptVault);
        }
        h.succeed();
    }

    /** A recorded descent box in empty test space, its own lane per test. */
    private static BoundingBox descentAt(GameTestHelper h, int lane) {
        BlockPos o = h.absolutePos(BlockPos.ZERO);
        int x = o.getX() + 4096 + 1024 * lane, z = o.getZ() + 4096;
        return new BoundingBox(x, -50, z, x + 20, -20, z + 20);
    }

    /** Runs {@code body} with only {@code box} as the world's descent and no planned candidate, then restores both. */
    private static void withDescent(ServerLevel level, BoundingBox box, BlockPos vault, Runnable body) {
        DescentSiteState descent = DescentSiteState.get(level.getServer());
        HelionSiteState halls = HelionSiteState.get(level.getServer());
        BlockPos keptOrigin = descent.origin(), keptVault = halls.vault();
        List<BoundingBox> recorded = List.of(box);
        try {
            descent.setOrigin(null);
            halls.setVaultForTest(vault);
            descent.record(recorded);
            body.run();
        } finally {
            descent.forgetForTest(recorded);
            descent.setOrigin(keptOrigin);
            halls.setVaultForTest(keptVault);
        }
    }

    /** Stone pillars at the points a hall's depth is read from, so the flat test world is deep enough there. */
    private static List<BlockPos> deepGround(ServerLevel level, int x, int z) {
        List<BlockPos> placed = new ArrayList<>();
        int r = HelionSitePlacement.RADIUS;
        for (int ox = -r; ox <= r; ox += r) for (int oz = -r; oz <= r; oz += r)
            for (int y = level.getMinBuildHeight() + 4; y <= 0; y++) {
                BlockPos p = new BlockPos(x + ox, y, z + oz);
                if (level.getBlockState(p).isAir()) {
                    level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
                    placed.add(p);
                }
            }
        return placed;
    }

    /** The seed candidate nearest {@code anchor} that no one has reached or been promised. */
    private static int[] nearestCandidate(ServerLevel level, BlockPos anchor) {
        int regionBlocks = HelionSitePlacement.REGION_SIZE * 16;
        int rx0 = Math.floorDiv(anchor.getX(), regionBlocks), rz0 = Math.floorDiv(anchor.getZ(), regionBlocks);
        var state = HelionSiteState.get(level.getServer());
        var data = UplinkSavedData.get(level.getServer());
        int[] best = null;
        long bestSq = Long.MAX_VALUE;
        for (int rx = rx0 - 2; rx <= rx0 + 2; rx++) for (int rz = rz0 - 2; rz <= rz0 + 2; rz++) {
            int[] c = HelionSitePlacement.siteChunk(level.getSeed(), rx, rz);
            if (c == null || state.isEvaluated(c[0], c[1]) || data.promised(c[0], c[1])) continue;
            long dx = (c[0] << 4) + 8 - anchor.getX(), dz = (c[1] << 4) + 8 - anchor.getZ();
            if (dx * dx + dz * dz < bestSq) {
                bestSq = dx * dx + dz * dz;
                best = c;
            }
        }
        return best;
    }

    /** A stack corner whose box starts at {@code minX} and spans {@code z}. */
    private static BlockPos topWithBoxAt(ServerLevel level, int minX, int z) {
        BlockPos top = DescentSitePlan.candidate(level.getSeed(), BlockPos.ZERO, 0, level.getMinBuildHeight());
        BoundingBox box = DescentLayout.box(top);
        return top.offset(minX - box.minX(), 0, z - (box.minZ() + box.maxZ()) / 2);
    }
}
