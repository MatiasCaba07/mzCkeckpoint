package com.mzcheckpoint.body;

/** Pruebas de la reacción al perder un miembro (lógica pura). Escrita sin ejecutar. */
public class LimbReactionSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }

    public static void main(String[] a) {
        ok(LimbReaction.envelope(-0.1f) == 0f && LimbReaction.envelope(1f) == 0f && LimbReaction.envelope(2f) == 0f, "fuera de [0,1) no hay reacción");
        ok(LimbReaction.envelope(Float.NaN) == 0f, "NaN no revienta");
        ok(Math.abs(LimbReaction.envelope(0.15f) - 1f) < 1e-5, "pico a los 15 %");
        float prev = 0f;
        for (float p = 0f; p <= 0.15f; p += 0.01f) { float e = LimbReaction.envelope(p); ok(e >= prev - 1e-6, "sube hasta el pico"); prev = e; }
        for (float p = 0.15f; p < 1f; p += 0.01f) { float e = LimbReaction.envelope(p); ok(e <= prev + 1e-6, "baja después del pico"); prev = e; }
        float[] o = new float[LimbReaction.SIZE];
        LimbReaction.compute(BodyPart.ARM_R, 1f, o);
        ok(o[LimbReaction.ARM_X] < 0 && o[LimbReaction.ARM_IN] > 0 && o[LimbReaction.ARM_OUT] == 0 && o[LimbReaction.LEG_X] == 0, "brazo perdido: el otro se cruza al pecho");
        LimbReaction.compute(BodyPart.FOOT_L, 1f, o);
        ok(o[LimbReaction.ARM_OUT] > 0 && o[LimbReaction.LEG_X] < 0 && o[LimbReaction.ARM_IN] == 0, "pie perdido: brazos abiertos y pierna que levanta");
        LimbReaction.compute(BodyPart.ARM_R, 1f, o); float zr = o[LimbReaction.BODY_Z];
        LimbReaction.compute(BodyPart.ARM_L, 1f, o);
        ok(zr > 0 && o[LimbReaction.BODY_Z] < 0, "se inclina hacia el lado de la herida");
        LimbReaction.compute(BodyPart.LEG_R, 0f, o);
        for (float v : o) ok(v == 0f, "sin envolvente no hay desplazamiento");
        System.out.println("LimbReactionSim: " + checks + " comprobaciones OK");
    }
}
