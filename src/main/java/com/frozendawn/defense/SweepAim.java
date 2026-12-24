package com.frozendawn.defense;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where a Sweep Turret can point, and where it must point to hit something that moves. Yaw is Minecraft's: 0 is south. */
public final class SweepAim {
    public static final double RANGE = 16, HALF_ARC = 45;
    /** However wide the arc is sideways, the barrel tips this far up or down and no further. */
    public static final double MAX_PITCH = 45;
    /** Blocks a bolt flies in a tick. */
    public static final double BOLT_SPEED = 2;

    private SweepAim() {}

    /** The bearing from one point to another. */
    public static float yaw(Vec3 from, Vec3 to) { return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z)); }

    /** Degrees above level from one point to another. */
    public static float up(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(to.y - from.y, Math.hypot(to.x - from.x, to.z - from.z)));
    }

    public static boolean inArc(Vec3 muzzle, float facingYaw, Vec3 point, double range, double halfArc) {
        return muzzle.distanceToSqr(point) <= range * range && Math.abs(up(muzzle, point)) <= MAX_PITCH
                && Math.abs(Mth.wrapDegrees(yaw(muzzle, point) - facingYaw)) <= halfArc;
    }

    /** Where to aim so a bolt meets a body now at {@code at} that moves {@code perTick}; the body itself if none can. */
    public static Vec3 lead(Vec3 muzzle, Vec3 at, Vec3 perTick) {
        // The bolt has flown BOLT_SPEED * t when the body is at + perTick * t: a quadratic in t.
        var gap = at.subtract(muzzle);
        double a = BOLT_SPEED * BOLT_SPEED - perTick.lengthSqr(), b = gap.dot(perTick);
        if (a <= 0) return at;
        double t = (b + Math.sqrt(b * b + a * gap.lengthSqr())) / a;
        return at.add(perTick.scale(t));
    }
}
