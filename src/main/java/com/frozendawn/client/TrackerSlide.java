package com.frozendawn.client;

/**
 * How far one held tracker's screen is out of its sleeve, and what is on it (mockup D, approved 2026-12-22). Switched
 * on, it slides out, boots and scans; pulled out already on, it does the same once it is up in the hand; switched off,
 * it snaps shut. Times are in ticks, partial ticks included.
 */
final class TrackerSlide {
    enum Face { DARK, BOOT, LIVE, NO_POWER }

    /** A tracker just pulled out is given this long to come up before it opens, so the holder sees it happen. */
    static final double RAISE_TICKS = 4;
    static final double OPEN_TICKS = 6.4, SHUT_TICKS = 3.6;
    /** The boot starts while the screen is still coming out. */
    static final double BOOT_DELAY = 4, BOOT_TICKS = 24;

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

    /** 0 shut, 1 open, and a little past 1 as it snaps out. */
    double open(double time) {
        double t = Math.clamp((time - since) / (on ? OPEN_TICKS : SHUT_TICKS), 0, 1), left = t - 1;
        // Out, it overshoots and settles; in, it starts fast and stops dead.
        return on ? from + (1 - from) * (1 + 2.2 * left * left * left + 1.2 * left * left) : from * -(left * left * left);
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
