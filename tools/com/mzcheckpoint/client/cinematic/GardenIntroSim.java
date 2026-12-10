package com.mzcheckpoint.client.cinematic;

/**
 * Offline checks of the Garden entry cinematic maths (pure class GardenIntroTimeline).
 *   java -m jdk.compiler/com.sun.tools.javac.Main -d /tmp/gi src/main/java/com/mzcheckpoint/client/cinematic/GardenIntroTimeline.java tools/com/mzcheckpoint/client/cinematic/GardenIntroSim.java
 *   java -cp /tmp/gi com.mzcheckpoint.client.cinematic.GardenIntroSim
 */
public final class GardenIntroSim {
    static int fails, ok;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }
    static final double EYE = 1.62;

    public static void main(String[] a) {
        GardenIntroTimeline.Pose o = new GardenIntroTimeline.Pose(), q = new GardenIntroTimeline.Pose();
        // total nominal duration 7..9 s
        float total = GardenIntroTimeline.FALL_END_S + GardenIntroTimeline.DARK_MIN_S + GardenIntroTimeline.WAKE_S + GardenIntroTimeline.RISE_S + GardenIntroTimeline.REVEAL_S;
        check(total >= 8f && total <= 11f, "duracion total " + total);
        check(GardenIntroTimeline.CONTACT_S >= 0.3f && GardenIntroTimeline.CONTACT_S <= 0.5f, "fase 1 0.3-0.5 s");
        check(GardenIntroTimeline.FALL_S >= 0.8f && GardenIntroTimeline.FALL_S <= 1.2f, "fase 2 0.8-1.2 s");
        check(GardenIntroTimeline.DARK_MIN_S >= 1.5f && GardenIntroTimeline.DARK_MIN_S <= 2.5f, "fase 3 1.5-2.5 s");
        check(GardenIntroTimeline.WAKE_S >= 1f && GardenIntroTimeline.WAKE_S <= 1.5f, "fase 4 1-1.5 s");
        check(GardenIntroTimeline.RISE_S >= 1.5f && GardenIntroTimeline.RISE_S <= 2.5f, "fase 5 1.5-2.5 s");

        // fall: starts on the normal pose, ends low/back/looking up, never past -78 pitch, smooth (no jumps)
        float yaw0 = 201.8f, pitch0 = 3f;
        GardenIntroTimeline.fall(0f, yaw0, pitch0, EYE, o);
        check(Math.abs(o.pitch - pitch0) < 0.01 && Math.abs(o.yaw - yaw0) < 0.01 && o.back == 0 && Math.abs(o.dy) < 1e-9, "caida arranca en la pose normal");
        float maxStepP = 0, maxStepY = 0; double maxStepPos = 0; float minPitch = 999;
        GardenIntroTimeline.Pose prev = null;
        for (int i = 0; i <= 1600; i++) {
            float t = i / 1000f;
            GardenIntroTimeline.fall(t, yaw0, pitch0, EYE, q);
            minPitch = Math.min(minPitch, q.pitch);
            if (prev != null) {
                maxStepP = Math.max(maxStepP, Math.abs(q.pitch - prev.pitch)); maxStepY = Math.max(maxStepY, Math.abs(q.yaw - prev.yaw));
                maxStepPos = Math.max(maxStepPos, Math.abs(q.dy - prev.dy) + Math.abs(q.back - prev.back));
            }
            prev = new GardenIntroTimeline.Pose(); prev.pitch = q.pitch; prev.yaw = q.yaw; prev.dy = q.dy; prev.back = q.back;
        }
        check(minPitch >= -78f, "la caida no llega al cenit (min " + minPitch + ")");
        check(maxStepP < 0.25f && maxStepY < 0.25f, "sin giros bruscos (paso max " + maxStepP + "/" + maxStepY + " grados por ms)");
        check(maxStepPos < 0.004, "sin saltos de posicion (" + maxStepPos + ")");
        GardenIntroTimeline.fall(GardenIntroTimeline.FALL_END_S, yaw0, pitch0, EYE, o);
        check(o.dy < -0.6 && o.back > 0.4 && o.pitch < -45f, "al final cae: baja " + o.dy + ", atras " + o.back + ", pitch " + o.pitch);
        check(Math.abs(o.yaw - yaw0) < 10f, "giro lateral moderado");
        check(GardenIntroTimeline.fallAperture(0.3f) == 1f && GardenIntroTimeline.fallAperture(GardenIntroTimeline.FALL_END_S) < 0.001f, "parpados abiertos al inicio y cerrados al final");

        // wake: low, looking up
        GardenIntroTimeline.wake(0f, 200f, EYE, o);
        check(o.pitch < -75f && o.dy + EYE < 0.4 && o.dy + EYE > 0.2, "despertar: tumbado mirando al cielo");
        check(GardenIntroTimeline.wakeAperture(0f) == 0f && Math.abs(GardenIntroTimeline.wakeAperture(GardenIntroTimeline.WAKE_S) - 1f) < 1e-4, "ojos: de cerrados a abiertos");
        float prevAp = 0; boolean slow = true;
        for (int i = 1; i <= 1350; i++) { float ap = GardenIntroTimeline.wakeAperture(i / 1000f); if (Math.abs(ap - prevAp) > 0.02f) slow = false; prevAp = ap; }
        check(slow, "apertura gradual (sin saltos)");
        // wake -> rise continuity
        GardenIntroTimeline.wake(GardenIntroTimeline.WAKE_S, 200f, EYE, q);
        GardenIntroTimeline.rise(0f, 200f, 5f, EYE, o);
        check(Math.abs(o.dy - q.dy) < 0.02 && Math.abs(o.back - q.back) < 1e-6 && Math.abs(o.pitch - q.pitch) < 1.5f && Math.abs(o.yaw - q.yaw) < 1.5f,
            "continuidad despertar->incorporarse (dy " + (o.dy - q.dy) + ", pitch " + (o.pitch - q.pitch) + ", yaw " + (o.yaw - q.yaw) + ")");

        // rise: ends EXACTLY on the normal pose, monotonic height, never under the ground, no jumps
        float yawF = 201.8f, pitchF = 5.2f;
        GardenIntroTimeline.rise(GardenIntroTimeline.RISE_S, yawF, pitchF, EYE, o);
        check(o.dy == 0 && o.back == 0 && o.side == 0 && o.yaw == yawF && o.pitch == pitchF, "posicion final == ojos normales");
        double lastH = -9; boolean mono = true, floor = true; maxStepP = 0; maxStepPos = 0; prev = null;
        for (int i = 0; i <= 2300; i++) {
            GardenIntroTimeline.rise(i / 1000f, yawF, pitchF, EYE, q);
            double h = EYE + q.dy;
            if (h < lastH - 1e-9) mono = false; lastH = h;
            if (h < 0.25) floor = false;
            if (prev != null) { maxStepP = Math.max(maxStepP, Math.abs(q.pitch - prev.pitch)); maxStepPos = Math.max(maxStepPos, Math.abs(q.dy - prev.dy) + Math.abs(q.back - prev.back)); }
            prev = new GardenIntroTimeline.Pose(); prev.pitch = q.pitch; prev.dy = q.dy; prev.back = q.back;
        }
        check(mono, "la camara solo sube al levantarse"); check(floor, "nunca atraviesa el suelo (h >= 0.25)");
        check(maxStepP < 0.25f && maxStepPos < 0.004, "levantarse continuo (sin teletransportes)");
        GardenIntroTimeline.rise(GardenIntroTimeline.RISE_S - 0.001f, yawF, pitchF, EYE, q);
        check(Math.abs(q.dy) < 0.01 && Math.abs(q.pitch - pitchF) < 0.5f && Math.abs(q.yaw - yawF) < 0.5f, "el ultimo fotograma ya casi coincide con la pose normal");
        // other eye heights (sneak-sized, scaled) still land exactly
        for (double eye : new double[] {1.27, 1.62, 1.8}) { GardenIntroTimeline.rise(2.3f, 0f, 0f, eye, q); check(q.dy == 0, "pose final para ojo " + eye); }

        // facing Echidna from the arrival: (0.5, 5.5) -> chair (2.5, 0.5)
        float y = GardenIntroTimeline.yawTo(0.5, 5.5, 2.5, 0.5);
        double rad = Math.toRadians(y), fx = -Math.sin(rad), fz = Math.cos(rad);
        double dx = 2.0, dz = -5.0, len = Math.hypot(dx, dz);
        check(Math.abs(fx - dx / len) < 1e-6 && Math.abs(fz - dz / len) < 1e-6, "yaw mira hacia la silla de Echidna (" + y + ")");
        check(Math.abs(Math.abs(GardenIntroTimeline.yawTo(0, 0, 0, -1)) - 180f) < 1e-4 && Math.abs(Math.abs(GardenIntroTimeline.yawTo(0, 0, 0, 1))) < 1e-4, "convencion norte=180, sur=0");
        float pt = GardenIntroTimeline.pitchTo(0.5, 130.62, 5.5, 2.5, 130.13, 0.5);
        check(pt > 3f && pt < 8f, "pitch hacia su rostro " + pt);
        // the table pole (0.5, 1.5) does not hide her: distance from the pole to the line of sight > 0.9
        double t = ((0.5 - 0.5) * dx + (1.5 - 5.5) * dz) / (len * len), px = 0.5 + dx * t, pz = 5.5 + dz * t;
        check(Math.hypot(px - 0.5, pz - 1.5) > 0.9, "el mastil no tapa a Echidna");
        // crane shots: start and end exactly on the first-person view, never below the eye, continuous
        double[] eyeP = {0.5, 130.62, 5.5}, table = {0.5, 130.2, 1.5}, p = new double[3], prevP = null; float[] r = new float[2];
        check(GardenIntroTimeline.revealWeight(0f) == 0f && GardenIntroTimeline.revealWeight(GardenIntroTimeline.REVEAL_S) == 0f, "reveal empieza y termina en los ojos");
        GardenIntroTimeline.crane(eyeP, table, 180f, 5f, 0f, 6, 4.5, 3, p, r);
        check(p[0] == eyeP[0] && p[1] == eyeP[1] && p[2] == eyeP[2] && r[0] == 180f && r[1] == 5f, "grua con peso 0 = primera persona");
        double worst = 0, low = 999;
        for (int i2 = 0; i2 <= 600; i2++) {
            GardenIntroTimeline.crane(eyeP, table, 180f, 5f, GardenIntroTimeline.revealWeight(i2 / 200f), 6, 4.5, 3, p, r);
            low = Math.min(low, p[1] - eyeP[1]);
            if (prevP != null) worst = Math.max(worst, Math.hypot(Math.hypot(p[0] - prevP[0], p[1] - prevP[1]), p[2] - prevP[2]));
            prevP = p.clone();
        }
        check(low >= 0 && worst < 0.12, "grua continua y sobre los ojos (paso " + worst + ")");
        check(GardenIntroTimeline.exitWhite(GardenIntroTimeline.EXIT_LIFT_S) == 1f, "la salida llega a blanco total antes del teletransporte");
        check(GardenIntroTimeline.exitAperture(0f) == 0f && Math.abs(GardenIntroTimeline.exitAperture(GardenIntroTimeline.EXIT_WAKE_S) - 1f) < 1e-4f, "los ojos terminan abiertos");
        System.out.println(ok + " OK, " + fails + " fallas  (total " + total + " s)");
        System.exit(fails == 0 ? 0 : 1);
    }
}
