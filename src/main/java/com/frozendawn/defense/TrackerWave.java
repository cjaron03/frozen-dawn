package com.frozendawn.defense;

import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * The handheld tracker's ping wave, by ticks since the ping (owner approval, 2026-12-16): a front leaves the holder and
 * crosses the whole range in {@link #WAVE_TICKS}; each dot lights as the front reaches it, glints, then fades until the
 * next ping. The return beep sounds on the tick the front reaches the nearest dot. Pure, so it can be pinned by tests.
 */
public final class TrackerWave {
    /** The front crosses the range in this many ticks: 32 blocks in 0.8 s. */
    public static final int WAVE_TICKS = 16;
    /** A lit dot glints this long, then dims at {@link #DIM_AFTER} and again at {@link #FAINT_AFTER}. */
    public static final int GLINT_TICKS = 3, DIM_AFTER = 16, FAINT_AFTER = 28;

    private TrackerWave() {}

    /** How a dot shows: not reached yet, then glint, bright, dim and faint. */
    public enum Tone { DARK, GLINT, BRIGHT, DIM, FAINT }

    /** Ticks after the ping when the front reaches this distance. */
    public static double reach(double distance, double range) {
        return distance * WAVE_TICKS / range;
    }

    /** The front's reach as a share of the range, or -1 once it has passed the rim. */
    public static double front(double age) {
        return age < 0 || age > WAVE_TICKS ? -1 : age / WAVE_TICKS;
    }

    public static Tone dot(double age, double distance, double range) {
        double since = age - reach(distance, range);
        if (since < 0) return Tone.DARK;
        return since < GLINT_TICKS ? Tone.GLINT : since < DIM_AFTER ? Tone.BRIGHT : since < FAINT_AFTER ? Tone.DIM : Tone.FAINT;
    }

    /** The whole tick after the ping on which the return beep sounds, or empty with no dot. Trails never count. */
    public static OptionalInt beepTick(List<TrackerDot> dots, double range) {
        var nearest = nearest(dots, Double.MAX_VALUE, range);
        return nearest.isEmpty() ? OptionalInt.empty() : OptionalInt.of((int) Math.ceil(reach(nearest.getAsDouble(), range) - 1e-9));
    }

    /** The readout: the nearest dot, trails aside, the front has reached by this age, or empty while none has. */
    public static OptionalDouble nearestReached(List<TrackerDot> dots, double age, double range) {
        return nearest(dots, age, range);
    }

    private static OptionalDouble nearest(List<TrackerDot> dots, double age, double range) {
        double best = Double.MAX_VALUE;
        for (var dot : dots)
            if (!dot.trail() && dot.distance() < best && reach(dot.distance(), range) <= age) best = dot.distance();
        return best == Double.MAX_VALUE ? OptionalDouble.empty() : OptionalDouble.of(best);
    }
}
