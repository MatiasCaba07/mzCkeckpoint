package com.mzcheckpoint.cinematic;

/**
 * Offline checks of the Garden exit maths (pure GardenExitTimeline) and of how it differs from the entry.
 *   python3 tools/run_pure_tests.py GardenExit
 */
public final class GardenExitSim {
    static int fails, ok;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }

    public static void main(String[] a) {
        float total = GardenExitTimeline.WHITE_S + GardenExitTimeline.WHITE_MIN_S + GardenExitTimeline.WAKE_S;
        check(total >= 32f && total <= 40f, "duracion nominal " + total);
        check(GardenExitTimeline.CUP_DOWN_S < GardenExitTimeline.REACH_S && GardenExitTimeline.REACH_S < GardenExitTimeline.CURTSY_S
            && GardenExitTimeline.CURTSY_S < GardenExitTimeline.LIGHT_S && GardenExitTimeline.LIGHT_S < GardenExitTimeline.WHITE_S, "orden: taza, gesto, reverencia, luz, blanco");
        // her reach (68 ticks) is over before her curtsy begins; her curtsy (50 ticks) is over before the white is full
        check(GardenExitTimeline.REACH_S + 68 / 20f <= GardenExitTimeline.CURTSY_S + 0.01f, "el gesto de la mano termina antes de la reverencia");
        check(GardenExitTimeline.CURTSY_S + 50 / 20f <= GardenExitTimeline.WHITE_S, "la reverencia termina antes del blanco total");
        // the player's bow answers hers: starts after hers started, peaks once, is 0 outside
        check(GardenExitTimeline.BOW_FROM_S > GardenExitTimeline.CURTSY_S && GardenExitTimeline.bow(GardenExitTimeline.BOW_PEAK_S) > 0.99f
            && GardenExitTimeline.bow(0f) == 0f && GardenExitTimeline.bow(GardenExitTimeline.BOW_TO_S) == 0f && GardenExitTimeline.bow(9f) == 0f, "la reverencia del jugador responde a la de ella");
        // the seated view is almost still: tiny, smooth motion
        double maxDolly = 0; float maxSway = 0;
        for (int i = 1; i <= 26000; i++) {
            float t = i / 1000f;
            if (Math.abs(t - GardenExitTimeline.CUT_B_S) > 0.01f && Math.abs(t - GardenExitTimeline.CUT_C_S) > 0.01f) maxDolly = Math.max(maxDolly, Math.abs(GardenExitTimeline.dolly(t) - GardenExitTimeline.dolly(t - 0.001f)));
            maxSway = Math.max(maxSway, Math.abs(GardenExitTimeline.swayPitch(t)) + Math.abs(GardenExitTimeline.swayYaw(t)));
        }
        check(maxDolly < 0.0012, "el avance es suave: " + maxDolly + " bloques por ms");
        check(maxSway < 0.5f, "la vista sentada casi no se mueve: " + maxSway + " grados");
        check(GardenExitTimeline.dolly(9.99f) <= 0.7 + 1e-9 && GardenExitTimeline.dolly(25f) <= 1.1 + 1e-9, "avanza como mucho 1,1 bloques");
        check(GardenExitTimeline.shotAt(5f) == 0 && GardenExitTimeline.shotAt(12f) == 1 && GardenExitTimeline.shotAt(20f) == 2, "tres planos");
        check(GardenExitTimeline.REACH_S > GardenExitTimeline.CUT_B_S && GardenExitTimeline.REACH_S + 3.4f < GardenExitTimeline.CUT_C_S, "ella extiende la mano dentro del plano abierto");
        check(GardenExitTimeline.flash(GardenExitTimeline.CUT_B_S + 0.01f) > 0.9f && GardenExitTimeline.flash(5f) == 0f, "destello en cada corte");
        check(GardenExitTimeline.drift(GardenExitTimeline.CUT_B_S) == 0f && GardenExitTimeline.drift(GardenExitTimeline.CUT_C_S) == 1f, "el plano abierto se desplaza despacio");
        // the light: born at LIGHT_S, covers at WHITE_S, grows only
        check(GardenExitTimeline.disc(GardenExitTimeline.LIGHT_S) == 0f && GardenExitTimeline.disc(GardenExitTimeline.WHITE_S) >= 1.05f, "la luz nace en la mesa y cubre al final");
        check(GardenExitTimeline.white(GardenExitTimeline.WHITE_S - 1f) == 0f && GardenExitTimeline.white(GardenExitTimeline.WHITE_S) == 1f, "blanco total justo al final");
        boolean mono = true; float pd = 0f;
        for (int i = 0; i <= 2000; i++) { float d = GardenExitTimeline.disc(GardenExitTimeline.LIGHT_S + i / 1000f); if (d < pd - 1e-6f) mono = false; pd = d; }
        check(mono, "la luz solo crece");
        // wake: lying at first, ends EXACTLY on the normal pose, no jumps
        double eye = 1.62;
        check(Math.abs(GardenExitTimeline.eyeHeight(0f, eye) - GardenExitTimeline.LYING_EYE) < 1e-9, "despierta a ras del piso");
        check(GardenExitTimeline.eyeHeight(GardenExitTimeline.WAKE_S, eye) == eye && GardenExitTimeline.wakePitch(GardenExitTimeline.WAKE_S) == 0f
            && GardenExitTimeline.wakeYaw(GardenExitTimeline.WAKE_S) == 0f && GardenExitTimeline.wakeBack(GardenExitTimeline.WAKE_S) == 0.0, "termina en la pose normal exacta");
        check(GardenExitTimeline.haze(0f) == 1f && GardenExitTimeline.haze(2.2f) < 1e-6f, "la bruma blanca se va en 2,2 s");
        double stepE = 0; float stepP = 0, stepY = 0;
        for (int i = 1; i <= 7000; i++) {
            float w = i / 1000f, p = w - 0.001f;
            stepE = Math.max(stepE, Math.abs(GardenExitTimeline.eyeHeight(w, eye) - GardenExitTimeline.eyeHeight(p, eye)));
            stepY = Math.max(stepY, Math.abs(GardenExitTimeline.wakeYaw(w) - GardenExitTimeline.wakeYaw(p)));
            // the coughs are quick on purpose: only check the pitch after them
            if (w > 3.0f) stepP = Math.max(stepP, Math.abs(GardenExitTimeline.wakePitch(w) - GardenExitTimeline.wakePitch(p)));
        }
        check(stepE < 0.002, "la altura del ojo no salta: " + stepE);
        check(stepY < 0.1f && stepP < 0.1f, "giro y cabeceo suaves: " + stepY + " / " + stepP);
        // it is NOT the entry reversed: other shape of view (fixed seat vs orbit), other cause of the light, other ending
        double[] c = new double[3], g = new double[3];
        GardenEntryTimeline.shot(0f, c, g);
        double entryStart = Math.hypot(c[0], c[1]);
        GardenEntryTimeline.shot(GardenEntryTimeline.SCENE_S, c, g);
        double entryEnd = Math.hypot(c[0], c[1]);
        check(Math.abs(entryStart - entryEnd) > 1.0, "la entrada recorre una orbita de distancia que la salida no hace");
        check(GardenExitTimeline.dolly(25f) < 1.2, "la salida es desde un asiento fijo: avance < 1,2 bloques frente a la orbita de la entrada");
        check(GardenEntryTimeline.disc(GardenEntryTimeline.WHITE_START_S + 0.5f) > 0f && GardenExitTimeline.disc(GardenExitTimeline.LIGHT_S + 0.5f) > 0f, "ambas terminan en luz, no en negro");
        System.out.println(ok + " OK, " + fails + " fallos");
        if (fails > 0) System.exit(1);
    }
}
