package com.frozendawn.descent;

import com.frozendawn.FrozenDawn;
import com.frozendawn.data.DescentSiteState;
import com.frozendawn.data.HelionSiteState;
import com.frozendawn.vault.TerminusVaultBuilder;
import com.frozendawn.world.LandmarkBiomeRules;
import com.frozendawn.world.ReactorSitePlacement;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Builds the world's one descent (CH-44, CH-45) on fresh ground, as the landmark placements do: a deterministic
 * candidate from {@link DescentSitePlan}, chunk loads watched for its footprint, and a build on the server tick once
 * every footprint chunk is fresh and loaded. A candidate on explored ground, or one that fails the checks, gives way to
 * the next.
 */
@EventBusSubscriber(modid = FrozenDawn.MOD_ID)
public final class DescentSitePlacement {
    /** Clearance from a Helion hall, either way round, and from any structure piece. */
    /** Five minutes and more of a player nearby in any footprint chunk means someone has lived there, building or digging. */
    private static final long LIVED_IN = 6000;
    public static final int HELION_CLEARANCE = 64, STRUCTURE_CLEARANCE = 8, MIN_COVER = 12;
    private record Load(ChunkPos pos, boolean isNew) {
    }

    private static final Queue<Load> loads = new ConcurrentLinkedQueue<>();

    private DescentSitePlacement() {
    }

    @SubscribeEvent public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != ServerLevel.OVERWORLD) return;
        loads.add(new Load(event.getChunk().getPos(), event.isNewChunk()));
    }

    /** The world's plan, ticked from the server tick with the other landmark placements. */
    public static void tickPlacement(ServerLevel overworld) {
        DescentSiteState state = DescentSiteState.get(overworld.getServer());
        if (state.built()) {
            loads.clear();
            return;
        }
        if (state.origin() == null) state.setOrigin(overworld.getSharedSpawnPos());
        for (Load load; (load = loads.poll()) != null; ) observe(overworld, state, load.pos(), load.isNew());
        if (!overworld.players().isEmpty()) tick(overworld, state);
    }

    /** One chunk load, as {@link DescentSitePlan#onChunk} decides it for the current candidate. */
    public static void observe(ServerLevel level, DescentSiteState state, ChunkPos pos, boolean isNew) {
        BlockPos top = candidate(level, state);
        if (top == null || state.built()) return;
        DescentSitePlan.Progress before = state.progress();
        DescentSitePlan.Progress after = DescentSitePlan.onChunk(before, top, pos, isNew);
        if (after.equals(before)) return;
        if (after.index() != before.index())
            FrozenDawn.LOGGER.info("Descent candidate {} at {} moves on: chunk {} was explored before it", before.index(),
                    top.toShortString(), pos);
        state.setProgress(after);
    }

    /** Builds the current candidate once it is fresh and loaded and passes the checks; otherwise moves on or waits. */
    public static void tick(ServerLevel level, DescentSiteState state) {
        BlockPos top = candidate(level, state);
        if (top == null || state.built() || !DescentSitePlan.ready(state.progress(), top)) return;
        Set<ChunkPos> footprint = DescentSitePlan.footprint(top);
        for (ChunkPos c : footprint) if (!level.hasChunk(c.x, c.z)) return;
        if (occupied(level.players(), top)) return;  // wait until no one is down there
        String why = unsuitable(level, top);
        if (why != null) {
            FrozenDawn.LOGGER.info("Descent candidate {} at {} rejected: {}", state.progress().index(), top.toShortString(), why);
            state.setProgress(new DescentSitePlan.Progress(state.progress().index() + 1, Set.of()));
            return;
        }
        List<BoundingBox> boxes = build(level, top);
        state.record(boxes);
        state.markBuilt(hatch(boxes));
        FrozenDawn.LOGGER.info("Descent placed: site at {}, hatch at {}", top.toShortString(), state.hatch().toShortString());
    }

    /** True while any of {@code players} stands in the stack's box, where a build would close in on them. */
    public static boolean occupied(List<? extends net.minecraft.world.entity.Entity> players, BlockPos top) {
        BoundingBox stack = DescentLayout.box(top).inflatedBy(1);
        for (var player : players) if (stack.isInside(player.blockPosition())) return true;
        return false;
    }

    /** The current candidate's site corner, or null before the plan is made. */
    public static @Nullable BlockPos candidate(ServerLevel level, DescentSiteState state) {
        BlockPos origin = state.origin();
        if (origin == null) return null;
        return DescentSitePlan.candidate(level.getSeed(), origin, state.progress().index(), level.getMinBuildHeight());
    }

    /** Why the stack at {@code top} cannot be built, or null. */
    public static @Nullable String unsuitable(ServerLevel level, BlockPos top) {
        BoundingBox stack = DescentLayout.box(top);
        // Fresh when first loaded, but a player may have built or dug there since (the review, 2026-12-12).
        for (ChunkPos c : DescentSitePlan.footprint(top)) {
            var chunk = level.getChunkSource().getChunkNow(c.x, c.z);
            if (chunk != null && chunk.getInhabitedTime() > LIVED_IN) return "lived in";
        }
        for (BlockPos hall : HelionSiteState.get(level.getServer()).built())
            if (flatDistanceSq(stack, hall.getX(), hall.getZ()) < (long) HELION_CLEARANCE * HELION_CLEARANCE) return "near helion site";
        BlockPos vault = HelionSiteState.get(level.getServer()).vault();
        if (vault != null && flatDistanceSq(stack, vault.getX(), vault.getX() + TerminusVaultBuilder.REACH, vault.getZ())
                < (long) HELION_CLEARANCE * HELION_CLEARANCE) return "near terminus vault";
        int[][] corners = {{stack.minX(), stack.minZ()}, {stack.maxX(), stack.minZ()}, {stack.minX(), stack.maxZ()},
                {stack.maxX(), stack.maxZ()}};
        for (int[] c : corners) {
            var biome = LandmarkBiomeRules.getLandmarkNoiseBiome(level, c[0], c[1]);
            if (!LandmarkBiomeRules.isToleratedLandmarkFootprintBiome(biome))
                return "biome " + biome.unwrapKey().map(k -> k.location().getPath()).orElse("?");
        }
        int siteTop = top.getY() + DescentLayout.pieces().getFirst().size().getY() - 1;
        BlockPos shaft = top.offset(DescentLayout.SHAFT);
        int lowest = level.getHeight(Heightmap.Types.OCEAN_FLOOR, shaft.getX(), shaft.getZ()) - 1;
        for (int x = stack.minX(); x <= stack.maxX() + 3; x += 4)
            for (int z = stack.minZ(); z <= stack.maxZ() + 3; z += 4)
                lowest = Math.min(lowest, level.getHeight(Heightmap.Types.OCEAN_FLOOR, Math.min(x, stack.maxX()),
                        Math.min(z, stack.maxZ())) - 1);
        if (lowest - siteTop < MIN_COVER) return "too shallow";
        BlockPos surface = new BlockPos(shaft.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, shaft.getX(), shaft.getZ()) - 1,
                shaft.getZ());
        if (!level.getFluidState(surface).isEmpty()) return "fluid at the hatch";
        String crowded = ReactorSitePlacement.crowded(level, surface.above());
        if (crowded != null) return crowded;
        BoundingBox clear = stack.inflatedBy(STRUCTURE_CLEARANCE);
        for (ChunkPos c : DescentSitePlan.footprint(top)) {
            for (StructureStart start : level.structureManager().startsForStructure(c, s -> true)) {
                if (start == null || !start.isValid()) continue;
                for (StructurePiece piece : start.getPieces()) {
                    if (piece.getBoundingBox().intersects(clear))
                        return "near " + level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure()).getPath();
                }
            }
        }
        return null;
    }

    /** Places the stack and its shaft at {@code top}, with no checks; returns the pieces' boxes and the shaft's. */
    public static List<BoundingBox> build(ServerLevel level, BlockPos top) {
        List<BoundingBox> boxes = new ArrayList<>(boxes(DescentPlacer.place(level, top)));
        boxes.add(DescentShaft.build(level, top));
        return boxes;
    }

    /**
     * {@code /fd descent here}: builds the world's descent with its hatch at this column, skipping the checks, and
     * records it. Refuses, building nothing, if the world already has one.
     */
    public static boolean here(ServerLevel level, DescentSiteState state, int x, int z) {
        if (state.built()) return false;
        int y = DescentSitePlan.candidate(level.getSeed(), BlockPos.ZERO, 0, level.getMinBuildHeight()).getY();
        List<BoundingBox> boxes = build(level, new BlockPos(x - DescentLayout.SHAFT.getX(), y, z - DescentLayout.SHAFT.getZ()));
        state.record(boxes);
        state.markBuilt(hatch(boxes));
        return true;
    }

    /** The pieces' boxes for a stack placed at these origins. */
    public static List<BoundingBox> boxes(List<BlockPos> origins) {
        List<BoundingBox> out = new ArrayList<>();
        List<DescentLayout.Piece> pieces = DescentLayout.pieces();
        for (int i = 0; i < pieces.size(); i++) {
            BlockPos min = origins.get(i);
            out.add(BoundingBox.fromCorners(min, min.offset(pieces.get(i).size()).offset(-1, -1, -1)));
        }
        return out;
    }

    /** True within {@code clearance} blocks, across the ground, of the planned candidate or any recorded descent. */
    public static boolean nearDescent(ServerLevel level, int x, int z, int clearance) {
        return nearDescentAlong(level, x, x, z, clearance);
    }

    /** As {@link #nearDescent}, for any point of the run from {@code x0} east to {@code x1} at {@code z}. */
    public static boolean nearDescentAlong(ServerLevel level, int x0, int x1, int z, int clearance) {
        DescentSiteState state = DescentSiteState.get(level.getServer());
        long near = (long) clearance * clearance;
        BlockPos top = state.built() ? null : candidate(level, state);
        if (top != null && flatDistanceSq(DescentLayout.box(top), x0, x1, z) < near) return true;
        for (BoundingBox box : state.boxes()) if (flatDistanceSq(box, x0, x1, z) < near) return true;
        return false;
    }

    public static void reset() {
        loads.clear();
    }

    private static BlockPos hatch(List<BoundingBox> boxes) {
        BoundingBox shaft = boxes.getLast();
        return new BlockPos((shaft.minX() + shaft.maxX()) / 2, shaft.maxY(), (shaft.minZ() + shaft.maxZ()) / 2);
    }

    private static long flatDistanceSq(BoundingBox box, int x, int z) {
        return flatDistanceSq(box, x, x, z);
    }

    /** Squared distance across the ground from the box to the nearest point of the run from x0 to x1 at z. */
    private static long flatDistanceSq(BoundingBox box, int x0, int x1, int z) {
        long dx = Math.max(0, Math.max(box.minX() - x1, x0 - box.maxX())), dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
        return dx * dx + dz * dz;
    }
}
