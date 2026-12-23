package com.frozendawn.defense;

import com.frozendawn.FrozenDawn;
import com.frozendawn.block.ArcFenceGateBlock;
import com.frozendawn.block.ArcFencePostBlock;
import com.frozendawn.block.ArcFencePostBlockEntity;
import com.frozendawn.block.ArcFenceWireBlock;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The Arc Fence's spans in a level: which wire is live, written into each wire's LIVE blockstate. */
public final class ArcFenceGrid {
    /** Blocks that short a span they touch. Water shorts it too, by its fluid. */
    public static final TagKey<Block> SHORTS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(FrozenDawn.MOD_ID, "arc_fence_shorts"));
    /** LIVE and ICE change nothing a neighbor depends on: tell clients, never the neighbors. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Each live wire's paying post, as the last refresh of its span found it, so a shock never searches. */
    private static final Map<Level, Map<BlockPos, BlockPos>> PAYERS = new WeakHashMap<>();

    /** What one refresh found for a span. */
    public record Result(ArcFenceSpans.Span span, boolean live, boolean intact) {
    }

    private ArcFenceGrid() {
    }

    /** Wire, or either half of a gate, which carries a span as a wire does. */
    public static boolean isWire(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        Block block = level.getBlockState(pos).getBlock();
        return block instanceof ArcFenceWireBlock || block instanceof ArcFenceGateBlock;
    }

    public static boolean isPost(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof ArcFencePostBlock;
    }

    public static boolean paid(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ArcFencePostBlockEntity post && post.paid();
    }

    /** A wire touching water or a shorting block through any face, waterlogged, or iced through. */
    public static boolean shorted(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ArcFenceWireBlock && state.getValue(ArcFenceWireBlock.ICE) >= ArcFenceWireBlock.MAX_ICE) {
            return true;
        }
        if (state.getFluidState().is(FluidTags.WATER)) {
            return true;
        }
        for (Direction d : Direction.values()) {
            BlockPos next = pos.relative(d);
            if (!level.isLoaded(next)) {
                continue;
            }
            BlockState neighbor = level.getBlockState(next);
            if (neighbor.getFluidState().is(FluidTags.WATER) || neighbor.is(SHORTS)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Searches the span holding the wire at pos and writes its LIVE state into every wire in it. When that changes any
     * wire, the span's posts look again at their insulators; and a capped span hands the search on past the cap, so a
     * whole tangle goes dead a step at a time.
     */
    public static Result refreshSpan(ServerLevel level, BlockPos pos) {
        var span = ArcFenceSpans.find(p -> isWire(level, p), p -> isPost(level, p), pos, ArcFenceSpans.CAP);
        if (span.wires().isEmpty()) {
            return new Result(span, false, false);
        }
        boolean intact = ArcFenceSpans.live(span, p -> true, p -> shorted(level, p));
        boolean live = intact && ArcFenceSpans.live(span, p -> paid(level, p), p -> false);
        var payers = PAYERS.computeIfAbsent(level, l -> new HashMap<>());
        BlockPos payer = live ? span.posts().stream().filter(p -> paid(level, p)).min(Comparator.naturalOrder()).orElse(null) : null;
        boolean changed = false;
        for (BlockPos wire : span.wires()) {
            if (payer != null) payers.put(wire, payer);
            else payers.remove(wire);
            BlockState state = level.getBlockState(wire);
            if (state.getValue(ArcFenceWireBlock.LIVE) != live) {
                level.setBlock(wire, state.setValue(ArcFenceWireBlock.LIVE, live), QUIET);
                changed = true;
            }
        }
        if (changed) {
            for (BlockPos post : span.posts()) {
                if (level.getBlockEntity(post) instanceof ArcFencePostBlockEntity entity) {
                    entity.lookAgain();
                }
            }
            if (span.capped()) {
                for (BlockPos past : frontier(level, span)) {
                    level.scheduleTick(past, level.getBlockState(past).getBlock(), 1);
                }
            }
        }
        return new Result(span, live, intact);
    }

    /** The post that pays for a shock on this live wire. */
    public static Optional<ArcFencePostBlockEntity> payer(Level level, BlockPos wire) {
        BlockPos post = PAYERS.getOrDefault(level, Map.of()).get(wire);
        return post != null && level.isLoaded(post) && level.getBlockEntity(post) instanceof ArcFencePostBlockEntity entity
                ? Optional.of(entity) : Optional.empty();
    }

    /** The wire just past a capped span's edge. */
    private static Set<BlockPos> frontier(ServerLevel level, ArcFenceSpans.Span span) {
        Set<BlockPos> out = new HashSet<>();
        for (BlockPos wire : span.wires()) {
            for (Direction d : Direction.values()) {
                BlockPos next = wire.relative(d);
                if (!span.wires().contains(next) && isWire(level, next)) {
                    out.add(next);
                }
            }
        }
        return out;
    }

    /** Sets a blockstate without waking the neighbors. */
    public static void setQuietly(Level level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) {
            level.setBlock(pos, state, QUIET);
        }
    }
}
