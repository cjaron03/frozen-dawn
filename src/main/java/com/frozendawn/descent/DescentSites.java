package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.data.DescentSiteState;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * The descent as known space (Ruling 7): every recorded descent box, world-generated or dev-placed, in the overworld.
 * Nothing the world spawns appears inside one; eggs, spawners, commands and breeding still work.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class DescentSites {
    /**
     * The spawns the world makes on its own. Triggered spawns are here too: breaking the house's packed ice must not
     * let Frostmites out.
     */
    private static final Set<MobSpawnType> WORLD_SPAWNS = EnumSet.of(MobSpawnType.NATURAL,
            MobSpawnType.CHUNK_GENERATION, MobSpawnType.PATROL, MobSpawnType.EVENT, MobSpawnType.TRIGGERED);

    private DescentSites() {
    }

    /**
     * True inside any recorded descent box; always false outside the overworld, and off the server thread, where the
     * saved state is not safe to read: only a chunk still generating asks from there, and none holds a descent box.
     */
    public static boolean contains(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD || !level.getServer().isSameThread()) return false;
        for (BoundingBox box : DescentSiteState.get(level.getServer()).boxes()) if (box.isInside(pos)) return true;
        return false;
    }

    /** The vanilla spawners' position check: natural, chunk-generation and patrol spawns. */
    @SubscribeEvent
    public static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (refused(event.getLevel().getLevel(), event.getSpawnType(), event.getX(), event.getY(), event.getZ()))
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    /**
     * Every mod spawner under {@code world/} creates its mob through {@code EntityType.create}, which fires this event
     * and returns null when it is cancelled, so cancelling here refuses them all.
     */
    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (refused(event.getLevel().getLevel(), event.getSpawnType(), event.getX(), event.getY(), event.getZ()))
            event.setSpawnCancelled(true);
    }

    private static boolean refused(ServerLevel level, MobSpawnType type, double x, double y, double z) {
        return WORLD_SPAWNS.contains(type) && contains(level, BlockPos.containing(x, y, z));
    }
}
