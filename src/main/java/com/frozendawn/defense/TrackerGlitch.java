package com.frozendawn.defense;

import com.frozendawn.block.StillpointCoreBlock;
import com.frozendawn.entity.AggregateEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where a tracker glitches: within 24 blocks of a Stillpoint core or an Aggregate. Read alike on both sides. */
public final class TrackerGlitch {
    public static final int RANGE = 24;

    private TrackerGlitch() {}

    public static boolean near(Level level, Vec3 at) {
        double r2 = (double) RANGE * RANGE;
        if (!level.getEntitiesOfClass(AggregateEntity.class, new AABB(at, at).inflate(RANGE), e -> e.distanceToSqr(at) <= r2).isEmpty())
            return true;
        var centre = BlockPos.containing(at);
        int minY = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(centre.getY() - RANGE));
        int maxY = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(centre.getY() + RANGE));
        var pos = new BlockPos.MutableBlockPos();
        for (int cx = SectionPos.blockToSectionCoord(centre.getX() - RANGE); cx <= SectionPos.blockToSectionCoord(centre.getX() + RANGE); cx++)
            for (int cz = SectionPos.blockToSectionCoord(centre.getZ() - RANGE); cz <= SectionPos.blockToSectionCoord(centre.getZ() + RANGE); cz++) {
                // Only chunks already loaded: the tracker never asks for one.
                if (!level.hasChunk(cx, cz)) continue;
                var chunk = level.getChunk(cx, cz);
                for (int sy = minY; sy <= maxY; sy++) {
                    var section = chunk.getSection(level.getSectionIndexFromSectionY(sy));
                    // The palette rules out almost every section without reading a block.
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.getBlock() instanceof StillpointCoreBlock)) continue;
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        if (!(section.getBlockState(x, y, z).getBlock() instanceof StillpointCoreBlock)) continue;
                        pos.set(SectionPos.sectionToBlockCoord(cx) + x, SectionPos.sectionToBlockCoord(sy) + y, SectionPos.sectionToBlockCoord(cz) + z);
                        if (pos.distToCenterSqr(at) <= r2) return true;
                    }
                }
            }
        return false;
    }
}
