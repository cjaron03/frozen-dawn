package com.frozendawn.data;

import com.frozendawn.FrozenDawn;
import com.frozendawn.descent.DescentSitePlan;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * The world's descent: the ring origin the plan was made from, the candidate being watched and its fresh chunks,
 * whether the world's descent is built and where its hatch is, and the boxes of every descent placed in the world,
 * world-generated or dev-placed. An absent file is a world that has not planned one yet.
 */
public final class DescentSiteState extends SavedData {
    private static final String DATA_NAME = FrozenDawn.MOD_ID + "_descent_site";
    private @Nullable BlockPos origin;
    private int index;
    private final Set<ChunkPos> fresh = new HashSet<>();
    private @Nullable BlockPos hatch;
    private final List<BoundingBox> boxes = new ArrayList<>();
    private List<BoundingBox> boxesView = List.of();

    public static DescentSiteState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(DescentSiteState::new, DescentSiteState::load, DataFixTypes.LEVEL), DATA_NAME);
    }

    public static DescentSiteState load(CompoundTag tag, HolderLookup.Provider registries) {
        var state = new DescentSiteState();
        if (tag.contains("origin")) state.origin = BlockPos.of(tag.getLong("origin"));
        state.index = tag.getInt("index");
        for (long packed : tag.getLongArray("fresh")) state.fresh.add(new ChunkPos(packed));
        if (tag.contains("hatch")) state.hatch = BlockPos.of(tag.getLong("hatch"));
        int[] flat = tag.getIntArray("boxes");
        for (int i = 0; i + 5 < flat.length; i += 6)
            state.boxes.add(new BoundingBox(flat[i], flat[i + 1], flat[i + 2], flat[i + 3], flat[i + 4], flat[i + 5]));
        state.boxesView = List.copyOf(state.boxes);
        return state;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (origin != null) tag.putLong("origin", origin.asLong());
        tag.putInt("index", index);
        tag.putLongArray("fresh", fresh.stream().mapToLong(ChunkPos::toLong).toArray());
        if (hatch != null) tag.putLong("hatch", hatch.asLong());
        int[] flat = new int[boxes.size() * 6];
        for (int i = 0; i < boxes.size(); i++) {
            BoundingBox b = boxes.get(i);
            System.arraycopy(new int[] {b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()}, 0, flat, i * 6, 6);
        }
        tag.putIntArray("boxes", flat);
        return tag;
    }

    /** The world spawn when the plan was first made, or null before then. */
    public @Nullable BlockPos origin() { return origin; }
    public void setOrigin(@Nullable BlockPos origin) { this.origin = origin == null ? null : origin.immutable(); setDirty(); }
    public DescentSitePlan.Progress progress() { return new DescentSitePlan.Progress(index, fresh); }
    public void setProgress(DescentSitePlan.Progress progress) {
        index = progress.index();
        fresh.clear();
        fresh.addAll(progress.fresh());
        setDirty();
    }
    /** True once the world's one descent is built; dev placements never set it. */
    public boolean built() { return hatch != null; }
    public @Nullable BlockPos hatch() { return hatch; }
    public void markBuilt(BlockPos hatch) { this.hatch = hatch.immutable(); setDirty(); }
    /** Every descent box in the world: pieces and shafts. */
    public List<BoundingBox> boxes() { return boxesView; }
    public void record(List<BoundingBox> more) {
        boxes.addAll(more);
        boxesView = List.copyOf(boxes);
        setDirty();
    }
    /** Test only: forgets boxes a test recorded. */
    public void forgetForTest(List<BoundingBox> recorded) {
        boxes.removeAll(recorded);
        boxesView = List.copyOf(boxes);
        setDirty();
    }
}
