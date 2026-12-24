package com.frozendawn.defense;

/** A turret barrel's wear, from 0 to a wreck: one step for each tick fired past the heat limit, 20 seconds in all. */
public final class BarrelWear {
    public static final int WRECKED = 400;
    /** What one coil scrap mends. */
    private static final int REPAIR = 100;

    private BarrelWear() {}

    public static int burn(int wear) { return Math.min(WRECKED, wear + 1); }

    /** A wreck stays a wreck. */
    public static int repair(int wear) { return wear >= WRECKED ? WRECKED : Math.max(0, wear - REPAIR); }

    /** Condition left, rounded up, so only a wreck reads 0. */
    public static int percent(int wear) { return Math.ceilDiv((WRECKED - wear) * 100, WRECKED); }

    /** 0 sound, 1 scorched, 2 failing, 3 a wreck. */
    public static int stage(int wear) { return wear >= WRECKED ? 3 : wear >= WRECKED / 2 ? 2 : wear > 0 ? 1 : 0; }
}
