package com.frozendawn.defense;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

/** The dim dots a tracker leaves where its movers stood at the last ping, placed for where the holder is now. Pure. */
public final class TrackerTrails {
    private TrackerTrails() {}

    /** One trail for each last position still within the arc and the range, nearest first. */
    public static List<TrackerDot> dots(Map<Long, Vec3> last, Vec3 origin, Vec3 facing, double arcDegrees, double range) {
        var out = new ArrayList<TrackerDot>(last.size());
        for (var pos : last.values()) {
            double distance = pos.distanceTo(origin), bearing = TrackerScan.bearing(origin, facing, pos);
            if (distance > range || Math.abs(bearing) > arcDegrees / 2) continue;
            out.add(new TrackerDot(distance, bearing, TrackerScan.height(origin, pos), TrackerDot.TRAIL));
        }
        out.sort(Comparator.comparingDouble(TrackerDot::distance));
        return out;
    }
}
