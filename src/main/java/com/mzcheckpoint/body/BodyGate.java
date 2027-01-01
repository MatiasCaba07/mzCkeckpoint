package com.mzcheckpoint.body;

/** Decide si un punto de control puede guardarse con el estado actual del cuerpo (§6.1 / decisión de puerta). */
public final class BodyGate {
    private BodyGate() {}

    public enum Reason { OK, LOST_LIMB, CRITICAL_WINDOW, SUSPENDED, LOW_BLOOD, SEVERE_BLEEDING }

    public static Reason check(BodyState s, boolean suspended) {
        if (s.anyLost()) return Reason.LOST_LIMB;
        if (s.anyWindow()) return Reason.CRITICAL_WINDOW;
        if (suspended) return Reason.SUSPENDED;
        if (s.blood() < s.balance().saveMinBlood()) return Reason.LOW_BLOOD;
        BodyState.Bleeding b = s.bleedingLevel();
        if (b == BodyState.Bleeding.GRAVE || b == BodyState.Bleeding.CRITICO) return Reason.SEVERE_BLEEDING;
        return Reason.OK;
    }

    public static boolean canSave(BodyState s, boolean suspended) { return check(s, suspended) == Reason.OK; }
}
