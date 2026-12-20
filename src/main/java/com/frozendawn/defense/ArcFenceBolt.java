package com.frozendawn.defense;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The zap's bolt, the owner's style A (docs/art/arc-fence/mockup-zap.png): it leaves the strand nearest the body and
 * runs to it in a jagged line, redrawn each tick. Shared by the server, which says where it starts, and the client,
 * which draws it.
 */
public final class ArcFenceBolt {
    /** Segments in a bolt. */
    public static final int KINKS = 5;
    /** How far a kink may stand off the straight line, in blocks: 3 texels. */
    public static final double JAG = 3 / 16.0;
    /** The three strands' heights within a block, at the middle of each 1-texel strand. */
    private static final double[] STRANDS = {2.5 / 16, 7.5 / 16, 12.5 / 16};

    private ArcFenceBolt() {}

    /**
     * Where a bolt to the body leaves the wire: the point of the wire's collision boxes (in world space) nearest the
     * body's centre, raised or lowered onto the strand nearest it.
     */
    public static Vec3 origin(List<AABB> wire, Vec3 body) {
        Vec3 best = null;
        double base = 0;
        for (var box : wire) {
            var p = new Vec3(clamp(body.x, box.minX, box.maxX), clamp(body.y, box.minY, box.maxY), clamp(body.z, box.minZ, box.maxZ));
            if (best == null || p.distanceToSqr(body) < best.distanceToSqr(body)) {
                best = p;
                base = Math.floor(box.minY + 1e-9);   // the wire block's floor
            }
        }
        if (best == null) return body;
        double y = base + STRANDS[0];
        for (double strand : STRANDS) if (Math.abs(base + strand - body.y) < Math.abs(y - body.y)) y = base + strand;
        return new Vec3(best.x, y, best.z);
    }

    /** The bolt's points, from and to included; the same seed draws the same bolt. */
    public static List<Vec3> points(Vec3 from, Vec3 to, long seed) {
        var random = new Random(seed);
        var line = to.subtract(from);
        var dir = line.lengthSqr() < 1e-12 ? new Vec3(0, 1, 0) : line.normalize();
        var u = dir.cross(Math.abs(dir.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        var w = dir.cross(u).normalize();
        var points = new ArrayList<Vec3>(KINKS + 1);
        points.add(from);
        for (int i = 1; i < KINKS; i++) {
            double angle = random.nextDouble() * Math.PI * 2, r = JAG * (0.35 + 0.65 * random.nextDouble());
            points.add(from.add(line.scale(i / (double) KINKS)).add(u.scale(r * Math.cos(angle))).add(w.scale(r * Math.sin(angle))));
        }
        points.add(to);
        return points;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
