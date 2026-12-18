package com.frozendawn.defense;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * The Arc Fence's spans, with no level access. A span is the wire joined through faces, up and down included,
 * without passing through a post; its posts are the posts touching it. A span is live when one of its posts was
 * paid on the last grid allocation, no wire in it is shorted, and it holds at most {@link #MAX_WIRES} wires.
 */
public final class ArcFenceSpans {
    /** The most wire a live span may hold: 8 long and 2 high, say. Posts set the spacing. */
    public static final int MAX_WIRES = 16;
    /** The search stops at this many wires; a span that reaches it is dead. */
    public static final int CAP = 64;

    public record Span(Set<BlockPos> wires, Set<BlockPos> posts, boolean capped) {
    }

    private ArcFenceSpans() {
    }

    /** The span holding the wire at start. Wires and posts are the positions holding each block. */
    public static Span find(Set<BlockPos> wires, Set<BlockPos> posts, BlockPos start, int cap) {
        return find(wires::contains, posts::contains, start, cap);
    }

    /** As {@link #find(Set, Set, BlockPos, int)}, asking about each position only when the search reaches it. */
    public static Span find(Predicate<BlockPos> isWire, Predicate<BlockPos> isPost, BlockPos start, int cap) {
        Set<BlockPos> found = new HashSet<>();
        Set<BlockPos> touching = new HashSet<>();
        if (!isWire.test(start)) {
            return new Span(Set.of(), Set.of(), false);
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        start = start.immutable();
        found.add(start);
        queue.add(start);
        boolean capped = false;
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos next = pos.relative(d);
                if (isPost.test(next)) {
                    touching.add(next);
                } else if (!found.contains(next) && isWire.test(next)) {
                    if (found.size() >= cap) {
                        capped = true;
                        continue;
                    }
                    found.add(next);
                    queue.add(next);
                }
            }
        }
        return new Span(Set.copyOf(found), Set.copyOf(touching), capped);
    }

    public static boolean live(Span span, Predicate<BlockPos> paidPost, Predicate<BlockPos> shortedWire) {
        if (span.capped() || span.wires().isEmpty() || span.wires().size() > MAX_WIRES) {
            return false;
        }
        if (span.posts().stream().noneMatch(paidPost)) {
            return false;
        }
        return span.wires().stream().noneMatch(shortedWire);
    }
}
