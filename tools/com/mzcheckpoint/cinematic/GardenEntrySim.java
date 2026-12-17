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
        check(total >= 38f && total <= 46f, "duracion nominal " + total);
        check(GardenEntryTimeline.CROUCH_AT_S > GardenEntryTimeline.CUT2_S && GardenEntryTimeline.CROUCH_AT_S < GardenEntryTimeline.CUT3_S, "se agacha al final del segundo plano");
        check(GardenEntryTimeline.WHITE_START_S < GardenEntryTimeline.SCENE_S && GardenEntryTimeline.IMPACT_S < GardenEntryTimeline.WHITE_START_S, "golpe, luego la luz, luego el blanco");
        check(GardenEntryTimeline.CUT2_S < GardenEntryTimeline.CUT3_S && GardenEntryTimeline.CUT3_S < GardenEntryTimeline.CUT4_S && GardenEntryTimeline.CUT4_S < GardenEntryTimeline.FALL_S, "cuatro planos en orden");
        float prevB = 0f;
        for (float b : GardenEntryTimeline.BEATS) { check(b > prevB && b >= GardenEntryTimeline.WAKE_PENDANT_S && b < GardenEntryTimeline.IMPACT_S, "latido en orden y antes del golpe " + b); prevB = b; }
        for (int i = 2; i < GardenEntryTimeline.BEATS.length; i++)
            check(GardenEntryTimeline.BEATS[i] - GardenEntryTimeline.BEATS[i - 1] < GardenEntryTimeline.BEATS[i - 1] - GardenEntryTimeline.BEATS[i - 2] + 1e-4f, "los latidos se aceleran");
        // every cut lands on a heartbeat (within one frame at 30 fps) or right after it
        for (float cut : GardenEntryTimeline.CUTS) {
            float near = 99f; for (float b : GardenEntryTimeline.BEATS) near = Math.min(near, Math.abs(b - cut));
            check(near < 0.45f || cut < GardenEntryTimeline.WAKE_PENDANT_S + 0.01f, "el corte " + cut + " cae cerca de un latido: " + near);
        }
        check(GardenEntryTimeline.flash(GardenEntryTimeline.CUT2_S + 0.01f) > 0.9f && GardenEntryTimeline.flash(GardenEntryTimeline.CUT2_S + 0.7f) == 0f && GardenEntryTimeline.flash(1f) == 0f, "destello en cada corte");

        // the camera: continuous inside a shot (max step per 1/60 s), allowed to jump only on a cut; never under the floor or inside the body
        double[] c = new double[3], g = new double[3], pc = null;
        double maxStep = 0, minUp = 9, minDist = 9; float maxRot = 0; float prevYaw = 0, prevPitch = 0; boolean first = true; int prevShot = 1;
        for (int i = 0; i <= 32 * 60; i++) {
            float t = i / 60f;
            GardenEntryTimeline.shot(t, c, g);
            float yawD = ViewMath.yawTo(c[0], c[1], g[0], g[1]), pitchD = ViewMath.pitchTo(c[0], c[2], c[1], g[0], g[2], g[1]);
            int sh = GardenEntryTimeline.shotAt(t);
            if (pc != null && sh == prevShot) maxStep = Math.max(maxStep, Math.sqrt(Math.pow(c[0] - pc[0], 2) + Math.pow(c[1] - pc[1], 2) + Math.pow(c[2] - pc[2], 2)));
            if (!first && sh == prevShot) maxRot = Math.max(maxRot, Math.max(Math.abs(ViewMath.angleDiff(prevYaw, yawD)), Math.abs(pitchD - prevPitch)));
            first = false; prevYaw = yawD; prevPitch = pitchD; prevShot = sh;
            minUp = Math.min(minUp, c[2]);
            minDist = Math.min(minDist, Math.hypot(c[0] - 0.12, c[1]));
            pc = new double[] {c[0], c[1], c[2]};
        }
        check(maxStep < 0.06, "la camara no salta dentro de un plano: paso max " + maxStep + " bloques por 1/60 s");
        check(maxRot < 2.2f, "la rotacion no salta dentro de un plano: " + maxRot + " grados por 1/60 s");
        check(minUp > 0.1, "la camara no baja del piso: " + minUp);
        check(minDist > 0.85, "la camara no se mete en el cuerpo: " + minDist);
        GardenEntryTimeline.shot(0f, c, g);
        check(c[0] < -2.5 && c[2] < 0.6, "arranca bajo y atras del hombro");
        GardenEntryTimeline.shot(GardenEntryTimeline.CUT2_S + 0.01f, c, g);
        check(c[0] > 0.5 && Math.hypot(c[0] - 0.12, c[1]) < 1.7, "el segundo plano es de frente y cerca del pecho");
        GardenEntryTimeline.shot(GardenEntryTimeline.SCENE_S, c, g);
        check(c[2] < 0.35, "termina a ras del piso: " + c[2]);

        // light: nothing before the pendant wakes, full cover only at the end, no black anywhere (all values are light)
        check(GardenEntryTimeline.chestGlow(5f) == 0f && GardenEntryTimeline.chestGlow(GardenEntryTimeline.WAKE_PENDANT_S + 9f) > 0.85f && GardenEntryTimeline.chestGlow(9f) < 0.6f, "el colgante se enciende de a poco");
        check(GardenEntryTimeline.disc(GardenEntryTimeline.WHITE_START_S) == 0f, "el disco nace en WHITE_START");
        check(GardenEntryTimeline.disc(GardenEntryTimeline.SCENE_S) >= 1.05f, "el disco cubre la pantalla al final de la escena");
        float pd = 0f; boolean mono = true;
        for (int i = 0; i <= 1500; i++) { float d = GardenEntryTimeline.disc(GardenEntryTimeline.WHITE_START_S + i / 1000f); if (d < pd - 1e-6f) mono = false; pd = d; }
        check(mono, "el disco solo crece");
        check(GardenEntryTimeline.headDroop(0f) == 0f && GardenEntryTimeline.headDroop(18f) > 40f, "la cabeza cae");

        // OPEN: ends on the seat's own view exactly; the hole only grows; no jumps
        check(GardenEntryTimeline.hole(0f) == 0f && GardenEntryTimeline.hole(GardenEntryTimeline.IRIS_S) >= 1.05f, "el iris abre de 0 a pantalla completa");
        check(GardenEntryTimeline.openPitch(GardenEntryTimeline.OPEN_S) == 0f && GardenEntryTimeline.openDy(GardenEntryTimeline.OPEN_S) == 0.0
            && GardenEntryTimeline.openPush(GardenEntryTimeline.OPEN_S) == 0.0 && GardenEntryTimeline.openPush(0f) == 0.0, "OPEN termina en la vista exacta del asiento");
        float ph = 0f; double stepP = 0; float prev = GardenEntryTimeline.openPitch(0f); float prevHole = 0f; boolean holeMono = true;
        for (int i = 1; i <= 8000; i++) {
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
