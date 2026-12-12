package com.mzcheckpoint.cinematic;

/**
 * Offline checks of the Garden entry maths (pure GardenEntryTimeline).
 *   python3 tools/run_pure_tests.py GardenEntry
 */
public final class GardenEntrySim {
    static int fails, ok;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }

    public static void main(String[] a) {
        float total = GardenEntryTimeline.SCENE_S + GardenEntryTimeline.WHITE_MIN_S + GardenEntryTimeline.OPEN_S;
        check(total >= 13f && total <= 16f, "duracion nominal " + total);
        check(GardenEntryTimeline.CROUCH_AT_S < GardenEntryTimeline.BREATH_S, "se agacha antes de girar la camara");
        check(GardenEntryTimeline.WHITE_START_S < GardenEntryTimeline.SCENE_S, "la luz empieza antes del final");
        float prevB = 0f;
        for (float b : GardenEntryTimeline.BEATS) { check(b > prevB && b < GardenEntryTimeline.SCENE_S, "latido en orden y dentro de la escena " + b); prevB = b; }
        for (int i = 2; i < GardenEntryTimeline.BEATS.length; i++)
            check(GardenEntryTimeline.BEATS[i] - GardenEntryTimeline.BEATS[i - 1] < GardenEntryTimeline.BEATS[i - 1] - GardenEntryTimeline.BEATS[i - 2] + 1e-4f, "los latidos se aceleran");

        // the camera: no jumps (max step per 1/60 s), never goes under the floor, never passes through the player's own body
        double[] c = new double[3], g = new double[3], pc = null;
        double maxStep = 0, minUp = 9, minDist = 9; float maxRot = 0; float prevYaw = 0, prevPitch = 0; boolean first = true;
        for (int i = 0; i <= 7600 * 60 / 1000; i++) {
            float t = i / 60f;
            GardenEntryTimeline.shot(t, c, g);
            double yaw = ViewMath.yawTo(c[1] * -1, c[0], g[1] * -1, g[0]), up = c[2];
            float yawD = ViewMath.yawTo(c[0], c[1], g[0], g[1]), pitchD = ViewMath.pitchTo(c[0], c[2], c[1], g[0], g[2], g[1]);
            if (pc != null) maxStep = Math.max(maxStep, Math.sqrt(Math.pow(c[0] - pc[0], 2) + Math.pow(c[1] - pc[1], 2) + Math.pow(c[2] - pc[2], 2)));
            if (!first) maxRot = Math.max(maxRot, Math.max(Math.abs(ViewMath.angleDiff(prevYaw, yawD)), Math.abs(pitchD - prevPitch)));
            first = false; prevYaw = yawD; prevPitch = pitchD;
            minUp = Math.min(minUp, up);
            minDist = Math.min(minDist, Math.hypot(c[0] - 0.12, c[1]));
            pc = new double[] {c[0], c[1], c[2]};
        }
        check(maxStep < 0.06, "la camara no salta: paso max " + maxStep + " bloques por 1/60 s");
        check(maxRot < 1.5f, "la rotacion no salta: " + maxRot + " grados por 1/60 s");
        check(minUp > 0.1, "la camara no baja del piso: " + minUp);
        check(minDist > 1.0, "la camara no se mete en el cuerpo: " + minDist);
        GardenEntryTimeline.shot(0f, c, g);
        check(c[0] < -2.5 && c[1] > 0.3 && c[2] > 1.7, "arranca por encima del hombro, atras y alto");
        GardenEntryTimeline.shot(GardenEntryTimeline.SCENE_S, c, g);
        check(c[2] < 0.35, "termina a ras del piso: " + c[2]);

        // light: nothing before the pendant wakes, full cover only at the end, no black anywhere (all values are light)
        check(GardenEntryTimeline.chestGlow(1.5f) == 0f && GardenEntryTimeline.chestGlow(5.6f) > 0.85f, "el colgante se enciende de a poco");
        check(GardenEntryTimeline.disc(GardenEntryTimeline.WHITE_START_S) == 0f, "el disco nace en WHITE_START");
        check(GardenEntryTimeline.disc(GardenEntryTimeline.SCENE_S) >= 1.05f, "el disco cubre la pantalla al final de la escena");
        float pd = 0f; boolean mono = true;
        for (int i = 0; i <= 1500; i++) { float d = GardenEntryTimeline.disc(GardenEntryTimeline.WHITE_START_S + i / 1000f); if (d < pd - 1e-6f) mono = false; pd = d; }
        check(mono, "el disco solo crece");
        check(GardenEntryTimeline.headDroop(0f) == 0f && GardenEntryTimeline.headDroop(5f) > 39f, "la cabeza cae");

        // OPEN: ends on the seat's own view exactly; the hole only grows; no jumps
        check(GardenEntryTimeline.hole(0f) == 0f && GardenEntryTimeline.hole(GardenEntryTimeline.IRIS_S) >= 1.05f, "el iris abre de 0 a pantalla completa");
        check(GardenEntryTimeline.openPitch(GardenEntryTimeline.OPEN_S) == 0f && GardenEntryTimeline.openDy(GardenEntryTimeline.OPEN_S) == 0.0
            && GardenEntryTimeline.openPush(GardenEntryTimeline.OPEN_S) == 0.0 && GardenEntryTimeline.openPush(0f) == 0.0, "OPEN termina en la vista exacta del asiento");
        float ph = 0f; double stepP = 0; float prev = GardenEntryTimeline.openPitch(0f); float prevHole = 0f; boolean holeMono = true;
        for (int i = 1; i <= 6000; i++) {
            float u = i / 1000f;
            stepP = Math.max(stepP, Math.abs(GardenEntryTimeline.openPitch(u) - prev)); prev = GardenEntryTimeline.openPitch(u);
            float hl = GardenEntryTimeline.hole(u); if (hl < prevHole - 1e-6f) holeMono = false; prevHole = hl;
        }
        check(stepP < 0.25, "el cabeceo no salta: " + stepP + " grados por ms");
        check(holeMono, "el iris solo se abre");
        check(GardenEntryTimeline.openPitch(0f) > 30f, "abre con la cabeza caida");
        check(GardenEntryTimeline.SEAT_YAW == -90f && GardenEntryTimeline.SEAT_PITCH == 8f, "la vista final es la del asiento de la ceremonia");
        System.out.println(ok + " OK, " + fails + " fallos");
        if (fails > 0) System.exit(1);
    }
}
