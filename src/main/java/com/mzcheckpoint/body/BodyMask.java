package com.mzcheckpoint.body;

/** Mask of lost parts that is sent to clients for drawing: bit i = {@link BodyPart#ordinal()} is lost. Pure logic. */
public final class BodyMask {
    private BodyMask() {}

    public static int lost(BodyState s) {
        int m = 0;
        for (BodyPart p : BodyPart.all()) if (s.isLost(p)) m |= 1 << p.ordinal();
        return m;
    }

    public static boolean has(int mask, BodyPart p) { return (mask & (1 << p.ordinal())) != 0; }
}
