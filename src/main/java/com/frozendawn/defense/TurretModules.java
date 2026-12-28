package com.frozendawn.defense;

/**
 * What a Sweep Turret is fitted with: a tier from 0 (none) to 2 for each kind of module, and whether an Architect Soul is in.
 */
public record TurretModules(int beam, int sensors, int mount, boolean soul) {
    public static final TurretModules NONE = new TurretModules(0, 0, 0);
    public static final int MAX_TIER = 2;
    private static final int BASE_WATTS = 80_000;
    private static final int WATTS_PER_TIER = 10_000;
    private static final int SOUL_WATTS = 30_000;

    /** Without a soul. */
    public TurretModules(int beam, int sensors, int mount) { this(beam, sensors, mount, false); }

    public boolean valid() {
        return inRange(beam) && inRange(sensors) && inRange(mount);
    }

    private static boolean inRange(int tier) { return tier >= 0 && tier <= MAX_TIER; }

    /** A soul needs Sensors II to see through. Without them it sleeps, and the turret is an ordinary one. */
    public boolean awake() { return soul && sensors == MAX_TIER; }

    /** Per bolt. */
    public float damage() { return TurretBolts.DAMAGE + .3F * beam; }

    /** Lash cuts each bolt sears for. */
    public int searCuts() { return beam == MAX_TIER ? 3 : 1; }

    /** The longest burn its bolts build: Seared I, or Seared II with Beam II. Only the Lash goes deeper. */
    public int searCap() { return beam == MAX_TIER ? Sear.SEARED_III_AT - 1 : Sear.SEARED_II_AT - 1; }

    /** Whether it sees and shoots through packed ice. */
    public boolean meltsPackedIce() { return beam == MAX_TIER; }

    public double range() { return sensors > 0 ? 20 : SweepAim.RANGE; }

    /** How long it remembers a target that has stopped moving. */
    public int holdTicks() { return sensors == MAX_TIER ? 200 : 0; }

    /** Degrees to either side of the way it faces. */
    public double halfArc() { return SweepAim.HALF_ARC * (1 << mount); }

    /** What it asks for while firing. */
    public int fireWatts() { return BASE_WATTS + WATTS_PER_TIER * (beam + sensors + mount) + (awake() ? SOUL_WATTS : 0); }
}
