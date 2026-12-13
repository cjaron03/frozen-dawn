package com.frozendawn.descent;

import com.frozendawn.data.DescentSiteState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The descent as known space: every recorded descent box, world-generated or dev-placed, in the overworld. */
public final class DescentSites {
    private DescentSites() {
    }

    /** True inside any recorded descent box; always false outside the overworld. */
    public static boolean contains(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return false;
        for (BoundingBox box : DescentSiteState.get(level.getServer()).boxes()) if (box.isInside(pos)) return true;
        return false;
    }
}
