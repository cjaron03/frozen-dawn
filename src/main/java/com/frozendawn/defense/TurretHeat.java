package com.frozendawn.defense;

/** A Sweep Turret's heat, where 1 is the limit, and the lockout that follows it with the cutoff on. */
public record TurretHeat(double heat, int lockout) {
    public static final TurretHeat COOL = new TurretHeat(0, 0);
    /** Ticks of fire to the limit at 10 C or warmer, and in vacuum; and at -200 C or colder. */
    public static final int WARM_TICKS = 160, COLD_TICKS = 400;
    private static final double WARM = 10, COLD = -200;
    /** Counted down by 2 a tick in air and 1 in vacuum: 6 seconds or 12. */
    private static final int LOCKOUT = 240;
    /** So that adding 1 / n, n times, reaches the limit. */
    private static final double EPSILON = 1e-9;

    /** How many ticks it can fire from cold: longer in colder air, twice as long on one radiator, three times on two. */
    public static int fireTicks(double celsius, boolean vacuum, int radiators) {
        double cold = vacuum ? 0 : Math.clamp((WARM - celsius) / (WARM - COLD), 0, 1);
        return (int) Math.round(WARM_TICKS + cold * (COLD_TICKS - WARM_TICKS)) * (1 + Math.clamp(radiators, 0, 2));
    }

    public TurretHeat fire(int fireTicks, boolean cutoff) {
        return overheated() ? this : new TurretHeat(heat + 1.0 / fireTicks, 0).checked(cutoff);
    }

    /** A tick of not firing. */
    public TurretHeat rest(boolean vacuum, boolean cutoff) {
        if (overheated()) {
            int left = lockout - (vacuum ? 1 : 2);
            return left > 0 ? new TurretHeat(heat, left) : COOL;
        }
        if (cutoff && pastLimit()) return checked(true);
        return new TurretHeat(Math.max(0, heat - (vacuum ? 1.0 / 320 : 1.0 / 160)), 0);
    }

    private TurretHeat checked(boolean cutoff) { return cutoff && pastLimit() ? new TurretHeat(heat, LOCKOUT) : this; }

    /** Locked out until it cools. */
    public boolean overheated() { return lockout > 0; }

    /** At the limit or over it, where firing on wears the barrel. */
    public boolean pastLimit() { return heat >= 1 - EPSILON; }
}
