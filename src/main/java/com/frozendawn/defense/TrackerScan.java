package com.frozendawn.defense;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The ORSA proximity trackers' scan: entity snapshots in, blips out. Pure, so the server (power, redstone,
 * advancements) and the client (screen, beep) see the same blips from the same ping.
 */
public final class TrackerScan {
    public static final int PING_TICKS = 40;
    /** Moving means at least this far since the last tick. A strolling iron golem, among the slowest, covers 0.0486. */
    public static final double MIN_MOVE = 0.045;
    /** Bigger than a rabbit: width times height above this, unless the mover always counts. */
    public static final double MIN_SIZE = 0.2;
    /** Off level means more than this many blocks above or below the scan's origin. */
    public static final double LEVEL_BAND = 2;
    /** Snow noise appears this near and this far. */
    public static final double NOISE_NEAR = 4, NOISE_FAR = 24;

    private TrackerScan() {}

    public enum Height { LEVEL, ABOVE, BELOW }

    /** One entity this tick. {@code alwaysCounts} is set for item and falling-block entities only. */
    public record Mover(Vec3 pos, Vec3 lastPos, double width, double height, boolean alwaysCounts) {}

    /**
     * One dot on the screen. {@code bearingDegrees} is measured from the facing, positive to the holder's right
     * (from north, clockwise, with no facing). {@code mover} indexes the scanned list, or is -1 for noise.
     */
    public record Blip(double distance, double bearingDegrees, Height height, int mover) {
        public boolean noise() { return mover < 0; }
    }

    public static boolean isPing(long gameTime) {
        return gameTime % PING_TICKS == 0;
    }

    /** Snow noise: random bearings within the arc (all round at 360), 4 to 24 blocks out, level. Never a mover. */
    public static List<Blip> noise(RandomSource random, int count, double arcDegrees) {
        double half = Math.min(arcDegrees, 360) / 2;
        var out = new ArrayList<Blip>(count);
        for (int i = 0; i < count; i++)
            out.add(new Blip(NOISE_NEAR + random.nextDouble() * (NOISE_FAR - NOISE_NEAR), (random.nextDouble() * 2 - 1) * half, Height.LEVEL, -1));
        out.sort(Comparator.comparingDouble(Blip::distance));
        return out;
    }

    /**
     * The stillpoint glitch: whether this ping drops the mover with this key, at even odds. Keyed by ping and mover, not
     * by list order, so the holder's screen and the server's count drop the same blips.
     */
    public static boolean dropped(long pingIndex, long moverKey) {
        long z = pingIndex * 0x9E3779B97F4A7C15L + moverKey;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return ((z ^ (z >>> 31)) & 1) == 0;
    }

    /** Degrees from the facing to a position, positive to the right; from north, clockwise, with no level facing. */
    public static double bearing(Vec3 origin, @Nullable Vec3 facing, Vec3 pos) {
        double fx = 0, fz = -1;
        if (facing != null && facing.x * facing.x + facing.z * facing.z > 1e-12) {
            double len = Math.sqrt(facing.x * facing.x + facing.z * facing.z);
            fx = facing.x / len;
            fz = facing.z / len;
        }
        double dx = pos.x - origin.x, dz = pos.z - origin.z;
        // To the right of a facing (fx, fz) is (-fz, fx): facing south, west is on the right.
        return Math.toDegrees(Math.atan2(dx * -fz + dz * fx, dx * fx + dz * fz));
    }

    public static Height height(Vec3 origin, Vec3 pos) {
        double dy = pos.y - origin.y;
        return dy > LEVEL_BAND ? Height.ABOVE : dy < -LEVEL_BAND ? Height.BELOW : Height.LEVEL;
    }

    /** Moving movers within range and the arc, nearest first. A null facing scans all round. */
    public static List<Blip> blips(List<Mover> movers, Vec3 origin, @Nullable Vec3 facing, double arcDegrees,
            double range) {
        boolean all = facing == null || arcDegrees >= 360;
        var out = new ArrayList<Blip>();
        for (int i = 0; i < movers.size(); i++) {
            Mover m = movers.get(i);
            if (m.pos.distanceToSqr(m.lastPos) < MIN_MOVE * MIN_MOVE - 1e-12) continue;
            if (!m.alwaysCounts && m.width * m.height <= MIN_SIZE) continue;
            double distance = m.pos.distanceTo(origin);
            if (distance > range) continue;
            double bearing = bearing(origin, facing, m.pos);
            if (!all && Math.abs(bearing) > arcDegrees / 2) continue;
            out.add(new Blip(distance, bearing, height(origin, m.pos), i));
        }
        out.sort(Comparator.comparingDouble(Blip::distance));
        return out;
    }

}
