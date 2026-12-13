package com.frozendawn.descent;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

class DescentSitePlanTest {
    private static final BlockPos ORIGIN = new BlockPos(120, 70, -300);
    private static final int MIN_Y = -64;

    @Test void candidatesLieOnTheRing() {
        for (long seed = 0; seed < 200; seed++) {
            for (int i = 0; i < 10; i++) {
                BoundingBox box = DescentLayout.box(DescentSitePlan.candidate(seed * 7919L - 4000, ORIGIN, i, MIN_Y));
                double dx = (box.minX() + box.maxX()) / 2.0 - ORIGIN.getX(), dz = (box.minZ() + box.maxZ()) / 2.0 - ORIGIN.getZ();
                double d = Math.sqrt(dx * dx + dz * dz);
                assertTrue(d >= 1000 && d <= 2000, "seed " + seed + " candidate " + i + " lies " + d + " from the origin");
            }
        }
    }

    @Test void candidatesAreDeterministic() {
        for (int i = 0; i < 10; i++) {
            assertEquals(DescentSitePlan.candidate(42, ORIGIN, i, MIN_Y), DescentSitePlan.candidate(42, ORIGIN, i, MIN_Y));
            assertNotEquals(DescentSitePlan.candidate(42, ORIGIN, i, MIN_Y), DescentSitePlan.candidate(42, ORIGIN, i + 1, MIN_Y));
        }
        assertNotEquals(DescentSitePlan.candidate(42, ORIGIN, 0, MIN_Y), DescentSitePlan.candidate(43, ORIGIN, 0, MIN_Y),
                "another seed, another spot");
    }

    @Test void theStackSitsAboveBedrock() {
        for (int minY : new int[] {-64, 0}) {
            BlockPos top = DescentSitePlan.candidate(7, ORIGIN, 0, minY);
            assertEquals(minY + 6, DescentLayout.origins(top).getLast().getY(), "chamber zero's floor layer");
            assertEquals(minY + 6, DescentLayout.box(top).minY());
        }
        assertEquals(28, DescentSitePlan.candidate(7, ORIGIN, 0, -64).getY(), "the site spans Y 28 to 37 in a standard overworld");
    }

    @Test void theFootprintCoversTheStackAndShaftWithAChunkToSpare() {
        BlockPos top = DescentSitePlan.candidate(3, ORIGIN, 2, MIN_Y);
        Set<ChunkPos> footprint = DescentSitePlan.footprint(top);
        BoundingBox box = DescentLayout.box(top);
        BlockPos shaft = top.offset(DescentLayout.SHAFT);
        for (int x = Math.min(box.minX(), shaft.getX() - 1) - 16; x <= Math.max(box.maxX(), shaft.getX() + 1) + 16; x++)
            for (int z = Math.min(box.minZ(), shaft.getZ() - 1) - 16; z <= Math.max(box.maxZ(), shaft.getZ() + 1) + 16; z++)
                assertTrue(footprint.contains(new ChunkPos(x >> 4, z >> 4)), "covers " + x + ", " + z);
        int spanX = ((box.maxX() + 16) >> 4) - ((box.minX() - 16) >> 4) + 1;
        int spanZ = ((box.maxZ() + 16) >> 4) - ((box.minZ() - 16) >> 4) + 1;
        assertEquals(spanX * spanZ, footprint.size(), "no more than that");
    }

    @Test void aNewChunkCountsAsFresh() {
        BlockPos top = DescentSitePlan.candidate(5, ORIGIN, 0, MIN_Y);
        ChunkPos c = DescentSitePlan.footprint(top).iterator().next();
        var p = DescentSitePlan.onChunk(new DescentSitePlan.Progress(0, Set.of()), top, c, true);
        assertEquals(new DescentSitePlan.Progress(0, Set.of(c)), p);
    }

    @Test void aFreshChunkReloadedStaysFresh() {
        BlockPos top = DescentSitePlan.candidate(5, ORIGIN, 0, MIN_Y);
        ChunkPos c = DescentSitePlan.footprint(top).iterator().next();
        var p = new DescentSitePlan.Progress(0, Set.of(c));
        assertEquals(p, DescentSitePlan.onChunk(p, top, c, false));
    }

    @Test void anOldChunkMovesTheCandidateOn() {
        BlockPos top = DescentSitePlan.candidate(5, ORIGIN, 3, MIN_Y);
        var it = DescentSitePlan.footprint(top).iterator();
        ChunkPos fresh = it.next(), old = it.next();
        var p = DescentSitePlan.onChunk(new DescentSitePlan.Progress(3, Set.of(fresh)), top, old, false);
        assertEquals(new DescentSitePlan.Progress(4, Set.of()), p);
    }

    @Test void aChunkOutsideTheFootprintChangesNothing() {
        BlockPos top = DescentSitePlan.candidate(5, ORIGIN, 0, MIN_Y);
        ChunkPos far = new ChunkPos((top.getX() >> 4) + 40, top.getZ() >> 4);
        var p = new DescentSitePlan.Progress(0, Set.of());
        assertEquals(p, DescentSitePlan.onChunk(p, top, far, true));
        assertEquals(p, DescentSitePlan.onChunk(p, top, far, false));
    }

    @Test void readyOnlyWhenEveryFootprintChunkIsFresh() {
        BlockPos top = DescentSitePlan.candidate(9, ORIGIN, 1, MIN_Y);
        Set<ChunkPos> fresh = new HashSet<>();
        var p = new DescentSitePlan.Progress(1, Set.of());
        for (ChunkPos c : DescentSitePlan.footprint(top)) {
            assertFalse(DescentSitePlan.ready(p, top), "not ready with " + fresh.size() + " fresh");
            p = DescentSitePlan.onChunk(p, top, c, true);
            fresh.add(c);
        }
        assertTrue(DescentSitePlan.ready(p, top));
        assertEquals(fresh, p.fresh());
    }
}
