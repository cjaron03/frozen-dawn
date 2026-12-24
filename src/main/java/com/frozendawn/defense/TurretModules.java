package com.frozendawn.defense;

/**
 * What a Sweep Turret is fitted with: a tier from 0 (none) to 2 for each kind of module. Two kinds fit at
 * most, and only one of them at tier II.
 */
public record TurretModules(int beam, int sensors, int mount) {
    public static final TurretModules NONE = new TurretModules(0, 0, 0);
    public static final int MAX_TIER = 2;
    private static final int BASE_WATTS = 40_000;
    private static final int WATTS_PER_TIER = 10_000;

    public boolean valid() {
        return inRange(beam) && inRange(sensors) && inRange(mount)
                && count(1) <= 2 && count(MAX_TIER) <= 1;
    }

    private static boolean inRange(int tier) { return tier >= 0 && tier <= MAX_TIER; }

    /** How many kinds are fitted at this tier or higher. */
    private int count(int tier) { return (beam >= tier ? 1 : 0) + (sensors >= tier ? 1 : 0) + (mount >= tier ? 1 : 0); }

    /** Per bolt. */
    public float damage() { return TurretBolts.DAMAGE + .3F * beam; }

    /** Lash cuts each bolt sears for. */
    public int searCuts() { return beam == MAX_TIER ? 3 : 1; }

    /** The longest burn its bolts build: Seared I, or as deep as the Lash with Beam II. */
    public int searCap() { return beam == MAX_TIER ? Sear.MAX_TICKS : Sear.SEARED_II_AT - 1; }

    /** Whether it sees and shoots through packed ice. */
    public boolean meltsPackedIce() { return beam == MAX_TIER; }

    public double range() { return sensors > 0 ? 20 : SweepAim.RANGE; }

    /** How long it remembers a target that has stopped moving. */
    public int holdTicks() { return sensors == MAX_TIER ? 200 : 0; }

    /** Degrees to either side of the way it faces. */
    public double halfArc() { return SweepAim.HALF_ARC * (1 << mount); }

    /** What it asks for while firing. */
    public int fireWatts() { return BASE_WATTS + WATTS_PER_TIER * (beam + sensors + mount); }
}
