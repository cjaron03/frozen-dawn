package com.frozendawn.defense;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArcFenceSpansTest {
    private static Set<BlockPos> line(int x0, int x1, int y) {
        Set<BlockPos> out = new HashSet<>();
        for (int x = x0; x <= x1; x++) out.add(new BlockPos(x, y, 0));
        return out;
    }

    private static ArcFenceSpans.Span find(Set<BlockPos> wires, Set<BlockPos> posts, BlockPos start) {
        return ArcFenceSpans.find(wires, posts, start, ArcFenceSpans.CAP);
    }

    @Test
    void aPostSplitsSpans() {
        BlockPos post = new BlockPos(1, 0, 0);
        Set<BlockPos> wires = Set.of(new BlockPos(0, 0, 0), new BlockPos(2, 0, 0));
        var west = find(wires, Set.of(post), new BlockPos(0, 0, 0));
        var east = find(wires, Set.of(post), new BlockPos(2, 0, 0));
        assertEquals(Set.of(new BlockPos(0, 0, 0)), west.wires());
        assertEquals(Set.of(new BlockPos(2, 0, 0)), east.wires());
        assertEquals(Set.of(post), west.posts());
        assertEquals(Set.of(post), east.posts());
    }

    @Test
    void wireJoinsUpAndDown() {
        Set<BlockPos> wires = new HashSet<>(line(1, 4, 0));
        wires.addAll(line(1, 4, 1));
        Set<BlockPos> posts = Set.of(new BlockPos(0, 0, 0), new BlockPos(0, 1, 0), new BlockPos(5, 0, 0),
                new BlockPos(5, 1, 0));
        var span = find(wires, posts, new BlockPos(1, 0, 0));
        assertEquals(wires, span.wires());
        assertEquals(posts, span.posts());
        assertFalse(span.capped());
    }

    @Test
    void sixteenWiresGoLiveSeventeenDoNot() {
        Set<BlockPos> sixteen = line(1, 16, 0);
        Set<BlockPos> seventeen = line(1, 17, 0);
        var a = find(sixteen, Set.of(new BlockPos(0, 0, 0), new BlockPos(17, 0, 0)), new BlockPos(1, 0, 0));
        var b = find(seventeen, Set.of(new BlockPos(0, 0, 0), new BlockPos(18, 0, 0)), new BlockPos(1, 0, 0));
        assertTrue(ArcFenceSpans.live(a, p -> true, p -> false));
        assertFalse(ArcFenceSpans.live(b, p -> true, p -> false));
    }

    @Test
    void anUnpaidSpanIsDead() {
        var span = find(line(1, 4, 0), Set.of(new BlockPos(0, 0, 0), new BlockPos(5, 0, 0)), new BlockPos(1, 0, 0));
        assertFalse(ArcFenceSpans.live(span, p -> false, p -> false));
        var orphan = find(line(1, 4, 0), Set.of(), new BlockPos(1, 0, 0));
        assertFalse(ArcFenceSpans.live(orphan, p -> true, p -> false), "no post, nothing to pay it");
    }

    @Test
    void oneShortKillsTheSpan() {
        Set<BlockPos> wires = new HashSet<>(line(1, 4, 0));
        wires.addAll(line(6, 9, 0));
        Set<BlockPos> posts = Set.of(new BlockPos(0, 0, 0), new BlockPos(5, 0, 0), new BlockPos(10, 0, 0));
        BlockPos wet = new BlockPos(2, 0, 0);
        var near = find(wires, posts, new BlockPos(1, 0, 0));
        var far = find(wires, posts, new BlockPos(6, 0, 0));
        assertFalse(ArcFenceSpans.live(near, p -> true, wet::equals));
        assertTrue(ArcFenceSpans.live(far, p -> true, wet::equals));
    }

    @Test
    void theSearchStopsAtTheCap() {
        Set<BlockPos> tangle = new HashSet<>();
        for (int x = 0; x < 10; x++) for (int y = 0; y < 10; y++) tangle.add(new BlockPos(x, y, 0));
        var span = find(tangle, Set.of(new BlockPos(-1, 0, 0)), new BlockPos(0, 0, 0));
        assertTrue(span.capped());
        assertTrue(span.wires().size() <= ArcFenceSpans.CAP);
        assertFalse(ArcFenceSpans.live(span, p -> true, p -> false));
    }
}
