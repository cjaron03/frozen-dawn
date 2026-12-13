package com.frozendawn.descent;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Where the world's one descent goes (CH-44, CH-45), with no world access. Candidate {@code i} lies on a ring 1,000 to
 * 2,000 blocks from the origin (the world spawn when the plan was made), each a golden angle round from the last. A
 * candidate is built only into fresh ground: every chunk of its footprint must have been generated after it was
 * planned. A chunk of the footprint that existed before moves the plan on to the next candidate.
 */
public final class DescentSitePlan {
    /** The candidate being watched, and the chunks of its footprint seen generated since it was planned. */
    public record Progress(int index, Set<ChunkPos> fresh) {
        public Progress {
            fresh = Set.copyOf(fresh);
        }
    }

    /** Chamber zero's floor layer sits this far above the bottom of the world, clear of bedrock. */
    static final int FLOOR_ABOVE_BOTTOM = 6;
    /** The ring, kept a block inside 1,000 to 2,000 so the box's rounded centre stays on it. */
    static final int RING_MIN = 1001, RING_SPAN = 999;
    private static final double GOLDEN_ANGLE = 137.5;

    private DescentSitePlan() {
    }

    /** The site's minimum corner ({@code top}) for candidate {@code i}; the stack is placed unturned. */
    public static BlockPos candidate(long seed, BlockPos origin, int i, int minBuildHeight) {
        double distance = RING_MIN + Math.floorMod(hash(seed ^ 0x4445534345484954L, i), RING_SPAN);
        double degrees = Math.floorMod(hash(seed ^ 0x44455343414E474CL, 0), 360_000) / 1000.0 + i * GOLDEN_ANGLE;
        double a = Math.toRadians(degrees);
        BoundingBox rel = DescentLayout.box(BlockPos.ZERO);
        double cx = (rel.minX() + rel.maxX()) / 2.0, cz = (rel.minZ() + rel.maxZ()) / 2.0;
        int x = (int) Math.round(origin.getX() + distance * Math.cos(a) - cx);
        int z = (int) Math.round(origin.getZ() + distance * Math.sin(a) - cz);
        return new BlockPos(x, minBuildHeight + FLOOR_ABOVE_BOTTOM - rel.minY(), z);
    }

    /** The chunks covering the stack and its shaft's column, with one chunk of margin on every side. */
    public static Set<ChunkPos> footprint(BlockPos top) {
        BoundingBox box = DescentLayout.box(top);
        BlockPos shaft = top.offset(DescentLayout.SHAFT);
        int minX = Math.min(box.minX(), shaft.getX() - 1) >> 4, maxX = Math.max(box.maxX(), shaft.getX() + 1) >> 4;
        int minZ = Math.min(box.minZ(), shaft.getZ() - 1) >> 4, maxZ = Math.max(box.maxZ(), shaft.getZ() + 1) >> 4;
        Set<ChunkPos> out = new HashSet<>();
        for (int x = minX - 1; x <= maxX + 1; x++) for (int z = minZ - 1; z <= maxZ + 1; z++) out.add(new ChunkPos(x, z));
        return out;
    }

    /**
     * One chunk load. Outside the footprint of the candidate at {@code top}, nothing changes. Inside it, a new chunk is
     * fresh, a fresh chunk reloaded stays fresh, and any other chunk existed before the candidate was planned, so the
     * plan moves on to the next candidate with nothing fresh.
     */
    public static Progress onChunk(Progress p, BlockPos top, ChunkPos pos, boolean isNew) {
        if (!footprint(top).contains(pos) || p.fresh().contains(pos)) return p;
        if (!isNew) return new Progress(p.index() + 1, Set.of());
        Set<ChunkPos> fresh = new HashSet<>(p.fresh());
        fresh.add(pos);
        return new Progress(p.index(), fresh);
    }

    /** True once every chunk of the footprint has been seen fresh. */
    public static boolean ready(Progress p, BlockPos top) {
        return p.fresh().containsAll(footprint(top));
    }

    private static long hash(long seed, int i) {
        long h = seed * 6364136223846793005L + i * 1442695040888963407L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return h;
    }
}
