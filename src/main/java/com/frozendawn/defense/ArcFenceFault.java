package com.frozendawn.defense;

import net.minecraft.util.StringRepresentable;

/** Why a span is not live, as its posts' insulators show it. */
public enum ArcFenceFault implements StringRepresentable {
    NONE, NO_POWER, WET, ICED, TOO_LONG;

    private static final ArcFenceFault[] WORST_FIRST = {TOO_LONG, WET, ICED, NO_POWER, NONE};

    /** The one of the two to show: too long, then wet, then iced, then no power. */
    public ArcFenceFault or(ArcFenceFault other) {
        for (var fault : WORST_FIRST) if (this == fault || other == fault) return fault;
        return NONE;
    }

    @Override public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
