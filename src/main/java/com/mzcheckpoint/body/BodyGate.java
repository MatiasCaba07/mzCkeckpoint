package com.mzcheckpoint.body;

/** Decide si un punto de control puede guardarse con el estado actual del cuerpo. */
public final class BodyGate {
    private BodyGate() {}

    public enum Reason { OK, LOST_LIMB, SUSPENDED }

    public static Reason check(BodyState s, boolean suspended) {
        if (s.anyLost()) return Reason.LOST_LIMB;
        if (suspended) return Reason.SUSPENDED;
        return Reason.OK;
    }

    public static boolean canSave(BodyState s, boolean suspended) { return check(s, suspended) == Reason.OK; }
}
