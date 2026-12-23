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

    /** What one refresh found for a span: why it is not live, and the first wet or iced wire if that is why. */
    public record Result(ArcFenceSpans.Span span, boolean live, boolean intact, ArcFenceFault fault, Optional<BlockPos> at) {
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

    /** WET for a wire waterlogged or touching water through any face, ICED for one iced through or touching ice, else NONE. */
    private static ArcFenceFault shorted(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getFluidState().is(FluidTags.WATER)) {
            return ArcFenceFault.WET;
        }
        boolean iced = state.getBlock() instanceof ArcFenceWireBlock && state.getValue(ArcFenceWireBlock.ICE) >= ArcFenceWireBlock.MAX_ICE;
        for (Direction d : Direction.values()) {
            BlockPos next = pos.relative(d);
            if (!level.isLoaded(next)) {
                continue;
            }
            BlockState neighbor = level.getBlockState(next);
            if (neighbor.getFluidState().is(FluidTags.WATER)) {
                return ArcFenceFault.WET;
            }
            iced |= neighbor.is(SHORTS);
        }
        return iced ? ArcFenceFault.ICED : ArcFenceFault.NONE;
    }

    /**
     * Searches the span holding the wire at pos and writes its LIVE state into every wire in it. When that changes any
     * wire, the span's posts look again at their insulators; and a capped span hands the search on past the cap, so a
     * whole tangle goes dead a step at a time. A span that goes dead raises the alarm of every post on it.
     */
    public static Result refreshSpan(ServerLevel level, BlockPos pos) {
        var span = ArcFenceSpans.find(p -> isWire(level, p), p -> isPost(level, p), pos, ArcFenceSpans.CAP);
        if (span.wires().isEmpty()) {
            return new Result(span, false, false, ArcFenceFault.NONE, Optional.empty());
        }
        var fault = ArcFenceFault.NONE;
        BlockPos at = null;
        if (span.capped() || span.wires().size() > ArcFenceSpans.MAX_WIRES) {
            fault = ArcFenceFault.TOO_LONG;
        } else {
            for (BlockPos wire : span.wires()) {
                var found = shorted(level, wire);
                var worst = fault.or(found);
                if (found != ArcFenceFault.NONE && found == worst && (found != fault || wire.compareTo(at) < 0)) at = wire;
                fault = worst;
            }
        }
        boolean intact = fault == ArcFenceFault.NONE && ArcFenceSpans.live(span, p -> true, p -> false);
        boolean live = intact && ArcFenceSpans.live(span, p -> paid(level, p), p -> false);
        if (intact && !live) fault = ArcFenceFault.NO_POWER;
        var payers = PAYERS.computeIfAbsent(level, l -> new HashMap<>());
        BlockPos payer = live ? span.posts().stream().filter(p -> paid(level, p)).min(Comparator.naturalOrder()).orElse(null) : null;
        boolean changed = false;
        boolean died = false;
        for (BlockPos wire : span.wires()) {
            BlockPos before = payer != null ? payers.put(wire, payer) : payers.remove(wire);
            died |= !live && before != null;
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
        if (died) for (BlockPos post : span.posts()) alarm(level, post);
        return new Result(span, live, intact, fault, Optional.ofNullable(at));
    }

    /** Wire or half a gate is gone from here: if it was live, the post that paid for it sounds the alarm. */
    public static void broken(Level level, BlockPos wire) {
        var payers = PAYERS.get(level);
        BlockPos post = payers == null ? null : payers.remove(wire);
        if (post != null) alarm(level, post);
    }

    /** This post is unloading and pays for nothing now, so wire found dead when it loads again raises no alarm. */
    public static void forget(Level level, BlockPos post) {
        var payers = PAYERS.get(level);
        if (payers != null) payers.values().removeIf(post::equals);
    }

    private static void alarm(Level level, BlockPos post) {
        if (level.isLoaded(post) && level.getBlockEntity(post) instanceof ArcFencePostBlockEntity entity) entity.alarm();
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
