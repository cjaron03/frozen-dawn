package com.frozendawn.descent;

/**
 * The 2077 slot's rule (CH-18, CH-21): it shows the death line unless Maeve has escaped, in which case it is empty.
 * The line is the death screen's own second line, reused word for word; it is the only text in the descent (CH-44).
 */
public final class DescentSlot {
    /** The one lang key the slot draws. */
    public static final String LINE = "screen.frozendawn.payoff.death_line.2";

    private DescentSlot() {
    }

    public static boolean shows(boolean maeveEscaped) {
        return !maeveEscaped;
    }
}
