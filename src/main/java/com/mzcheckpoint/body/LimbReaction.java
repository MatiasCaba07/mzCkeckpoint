package com.mzcheckpoint.body;

/**
 * Pure maths of the reaction when a limb comes off (every viewer sees it, about 1.8 s): the torso doubles over, the head drops, and with an arm lost the arm that is
 * left clutches across the chest towards the wound; with a leg or foot lost the remaining leg lifts and the arms open to balance. Only offsets / targets; the model
 * mixin applies them to the parts that still exist.
 */
public final class LimbReaction {
    private LimbReaction() {}

    public static final float DURATION_S = 1.8f;
    public static final int BODY_X = 0, HEAD_X = 1, ARM_X = 2, ARM_IN = 3, ARM_OUT = 4, LEG_X = 5, BODY_Z = 6, HEAD_Z = 7, SIZE = 8;

    /** 0 outside the reaction; a quick rise (first 15 %) and a slow smooth recovery. */
    public static float envelope(float p) {
        if (!(p >= 0f) || p >= 1f) return 0f;
        float k = p < 0.15f ? p / 0.15f : (1f - p) / 0.85f;
        return k * k * (3f - 2f * k);
    }

    /** out (length {@link #SIZE}): body xRot add, head xRot add, remaining-arm xRot (target), inward z magnitude, outward z magnitude (balance), remaining-leg xRot add, body zRot add and head zRot add (signed by the side of the lost part). Radians. */
    public static void compute(BodyPart lost, float e, float[] out) {
        java.util.Arrays.fill(out, 0f);
        float side = lost.side();                                   // right +1, left -1
        if (lost.isArm()) { out[BODY_X] = 0.35f * e; out[HEAD_X] = 0.30f * e; out[ARM_X] = -1.0f * e; out[ARM_IN] = 0.55f * e; out[BODY_Z] = side * 0.14f * e; out[HEAD_Z] = side * 0.18f * e; }   // leans towards the wound
        else { out[BODY_X] = 0.50f * e; out[HEAD_X] = 0.25f * e; out[ARM_OUT] = 0.60f * e; out[LEG_X] = -0.60f * e; out[BODY_Z] = -side * 0.12f * e; out[HEAD_Z] = -side * 0.10f * e; }   // weight onto the good leg
    }
}
