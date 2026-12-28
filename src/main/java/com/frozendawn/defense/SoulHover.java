package com.frozendawn.defense;

import java.util.OptionalInt;

/**
 * How far a soul turret's gun has left its box, and where it is going.
 *
 * @param steps fifths of a block out now
 * @param spot  whole blocks out it is going to, or stays at
 * @param quiet ticks since it last had a clear shot from anywhere
 * @param hold  ticks before it may leave again, once it was sent home
 */
public record SoulHover(int steps, int spot, int quiet, int hold) {
    public static final SoulHover HOME = new SoulHover(0, 0, 0, 0);
    /** Blocks it goes out at most. */
    public static final int REACH = 4;
    /** Steps in a block. It moves one a tick, four blocks a second. */
    public static final int STEPS = 5;
    public static final int SETTLE_TICKS = 60;

    public double out() { return steps / (double) STEPS; }

    public boolean moving() { return steps != spot * STEPS; }

    /**
     * @param able       whether it may be out at all
     * @param reach      free blocks in front of its box
     * @param clearSpots bit n is set when it has a clear shot from n blocks out
     */
    public SoulHover tick(boolean able, int reach, int clearSpots) {
        if (!able) return new SoulHover(Math.max(0, steps - 1), 0, 0, steps > 0 || spot > 0 ? SETTLE_TICKS : Math.max(0, hold - 1));
        if (hold > 0) return new SoulHover(Math.max(0, steps - 1), 0, 0, hold - 1);
        int from = Math.min(spot, reach);
        var wanted = wanted(from, clearSpots & (2 << reach) - 1);
        int silent = wanted.isPresent() ? 0 : Math.min(SETTLE_TICKS, quiet + 1);
        int to = wanted.orElse(silent < SETTLE_TICKS ? from : 0);
        return new SoulHover(steps + Integer.signum(to * STEPS - steps), to, silent, 0);
    }

    /** The spot it has while that still works, or else the one nearest its box. */
    public static OptionalInt wanted(int spot, int clearSpots) {
        if ((clearSpots >> spot & 1) != 0) return OptionalInt.of(spot);
        return clearSpots == 0 ? OptionalInt.empty() : OptionalInt.of(Integer.numberOfTrailingZeros(clearSpots));
    }
}
