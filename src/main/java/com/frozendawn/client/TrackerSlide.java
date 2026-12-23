package com.frozendawn.client;

/**
 * How far one held tracker's screen is out of its sleeve, and what is on it (mockup D, approved 2026-12-22). Switched
 * on, it slides out, boots and scans; pulled out already on, it does the same once it is up in the hand; switched off,
 * it snaps shut. Times are in ticks, partial ticks included.
 */
final class TrackerSlide {
    enum Face { DARK, BOOT, LIVE, NO_POWER }

    /** A tracker just pulled out is given this long to come up before it opens, so the holder sees it happen. */
    static final double RAISE_TICKS = 8;
    /** Slow enough to watch: the first pass opened in a third of a second and was barely seen (owner, 2026-12-22). */
    static final double OPEN_TICKS = 18, SHUT_TICKS = 9;
    /** The boot starts as the screen comes to rest. */
    static final double BOOT_DELAY = 15, BOOT_TICKS = 24;
    /** The share of the opening spent travelling; the rest is the click past open and back. */
    private static final double TRAVEL = 0.84, CLICK = 0.04;

    private boolean on, powered;
    /** When the slide last changed direction and how far out it was then; when a charge last reached the open screen. */
    private double since, from, lit;

    TrackerSlide(double time, boolean on, boolean powered) {
        this.on = on;
        this.powered = powered;
        since = time + RAISE_TICKS;
        lit = since;
    }

    void update(double time, boolean on, boolean powered) {
        if (on != this.on) {
            from = open(time);
            since = time;
        }
        if (on && powered && !(this.on && this.powered)) lit = time;
        this.on = on;
        this.powered = powered;
    }

    /** 0 shut, 1 open, and a little past 1 as it clicks into place. */
    double open(double time) {
        double t = Math.clamp((time - since) / (on ? OPEN_TICKS : SHUT_TICKS), 0, 1);
        // In, it gathers speed and stops dead.
        if (!on) return from * (1 - t * t);
        double out = Math.min(t / TRAVEL, 1), past = Math.max(0, (t - TRAVEL) / (1 - TRAVEL));
        return from + (1 - from) * (out * out * (3 - 2 * out) + CLICK * Math.sin(Math.PI * past));
    }

    /** Ticks into the ORSA boot; negative before it starts. */
    double bootTick(double time) {
        return time - Math.max(since + BOOT_DELAY, lit);
    }

    Face face(double time) {
        if (!on || time < since + BOOT_DELAY) return Face.DARK;
        if (!powered) return Face.NO_POWER;
        return bootTick(time) < BOOT_TICKS ? Face.BOOT : Face.LIVE;
    }
}
