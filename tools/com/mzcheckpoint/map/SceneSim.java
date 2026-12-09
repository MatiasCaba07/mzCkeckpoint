package com.mzcheckpoint.map;

import java.util.*;
import com.mzcheckpoint.leviathan.SceneBuilder;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.leviathan.SceneScript.Shot;

/** Logic tests of the whale camera scenes (pure maths, NOT a Minecraft test): every scene, many random placements. */
public final class SceneSim {
    static int ok, bad;
    static void check(boolean c, String m) { if (c) ok++; else { bad++; System.out.println("FALLA: " + m); } }
    static double maxSpeed, maxSpeedRel, maxAng;

    public static void main(String[] a) {
        Random r = new Random(7);
        // scene catalogue with expected properties
        Map<String, List<SceneScript>> sc = new LinkedHashMap<>();
        for (int n = 0; n < 60; n++) {
            double px = r.nextDouble() * 400 - 200, py = 60 + r.nextDouble() * 150, pz = r.nextDouble() * 400 - 200, yaw = r.nextDouble() * 360;
            double fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
            double wx = px + fx * (40 + r.nextDouble() * 60), wy = py + 20 + r.nextDouble() * 30, wz = pz + fz * (40 + r.nextDouble() * 60);
            double hx = wx + fx * 20, hy = wy + 6, hz = wz + fz * 20, ex = hx + 2, ey = hy + 3, ez = hz;
            double[][] v = { { px + 14, py + 3, pz }, { px - 14, py + 3, pz + 3 }, { px + 2, py + 3, pz - 15 } };
            double cx = px + 10, cy = py + 8, cz = pz + 12, tx = px + fx * 30, tz = pz + fz * 30, ty = 72;
            add(sc, "intro", SceneBuilder.intro(px, py, pz, yaw, r.nextDouble() - 0.5, r.nextDouble() - 0.5));
            add(sc, "withdraw", SceneBuilder.withdraw(wx, wy, wz, px, py, pz));
            add(sc, "reveal", SceneBuilder.reveal(px + 40, py, pz, 1, 0.3, px, py, pz, yaw, hx, hy, hz, ex, ey, ez));
            for (int k = 0; k < 3; k++) add(sc, "eyeHit" + k, SceneBuilder.eyeHit(k, wx, wy, wz, ex, ey, ez, yaw, px, py, pz));
            add(sc, "wounded", SceneBuilder.wounded(yaw, ex, ey, ez, wx, wy, wz));
            add(sc, "swallow", SceneBuilder.swallow(yaw, wx, wy, wz, hx, hy, hz));
            add(sc, "expulsion", SceneBuilder.expulsion(yaw, wx, wy, wz, hx, hy - 6, hz, px + 40, 73, pz - 20));
            add(sc, "interior", SceneBuilder.interior(px, py, pz, v, cx, cy, cz));
            add(sc, "valve", SceneBuilder.valve(px, py, pz, v[0][0], v[0][1], v[0][2]));
            add(sc, "coreExposed", SceneBuilder.coreExposed(px, py, pz, cx, cy, cz));
            add(sc, "coreDown", SceneBuilder.coreDown(px, py, pz, cx, cy, cz));
            double pyT = 74 + r.nextDouble() * 3;                                  // at the tree the players stand on the ground next to the base (y 72)
            add(sc, "treeIntro", SceneBuilder.treeIntro(tx, ty, tz, 207, wx, wy, wz, px, pyT, pz));
            add(sc, "wedge", SceneBuilder.wedge(tx, ty, tz, px, pyT, pz, wx, wy, wz));
            add(sc, "qteRound", SceneBuilder.qteRound(tx, ty, tz, px, pyT, pz, r.nextFloat()));
            add(sc, "qtePullback", SceneBuilder.qtePullback(tx, ty, tz, 207, px, pyT, pz));
            add(sc, "treeFall", SceneBuilder.treeFall(tx, ty, tz, 207, wx, wy, wz, px, pyT, pz));
        }
        for (var e : sc.entrySet()) for (SceneScript s : e.getValue()) verify(e.getKey(), s, r);
        // fixed expectations
        SceneScript i0 = sc.get("intro").get(0);
        check(i0.total() == 310, "intro dura 310 ticks (LeviathanIntro: SHOT_AT 30 + 310 = 340 <= END 345) y dura " + i0.total());
        check(i0.title.equals("BALLENA BLANCA") && i0.titleAt + i0.titleLen <= i0.total() - 30, "titulo BALLENA BLANCA visible antes del regreso de camara");
        check(sc.get("treeFall").get(0).total() <= SceneScript.MAX_TICKS, "caida dentro del maximo");
        check(sc.get("treeFall").get(0).total() >= 600 && sc.get("treeFall").get(0).total() <= 800, "guion de caida ~720 ticks (12 tomas; FALL_DELAY 140 + colapso ~276; FALL_MIN 600 espera a la muerte)");
        check(sc.get("swallow").get(0).total() == 190, "tragar dura 190 = ENTRY_MIN");
        check(sc.get("coreDown").get(0).total() <= 120, "apagado del nucleo cabe en EXIT_LEN 120");
        check(sc.get("wedge").get(0).total() >= 100 && sc.get("wedge").get(0).total() <= 140, "cuna dura 100-140 (WEDGE_SCENE 90 retrasa el primer aviso; el regreso suave termina con el primer aviso en pantalla)");
        check(sc.get("qtePullback").get(0).total() == 90, "retroceso dura 90 = PULLBACK");
        check(sc.get("reveal").get(0).total() == 300, "revelacion 300 = EYE_OPEN");
        check(sc.get("eyeHit0").get(0).total() <= 200 && sc.get("wounded").get(0).total() == 150, "golpe <= 200 (wounded empieza en el tick 200) + herida 150 <= HIT_LEN 380");
        check(sc.get("qteRound").get(0).total() <= 40, "reaccion de ronda QTE corta (<=40) y sin bloqueo");
        check(sc.get("valve").get(0).total() <= 70, "valvula corta (<=70)");
        // multiplayer: two players get different cameras (per-player scripts) but the same duration
        SceneScript p1 = SceneBuilder.valve(0, 70, 0, 10, 73, 5), p2 = SceneBuilder.valve(20, 70, -9, 10, 73, 5);
        check(p1.total() == p2.total() && p1.shots.get(0).cam[0] != p2.shots.get(0).cam[0], "cada jugador recibe su camara propia, misma duracion");
        // payload clamp safety: scripts never exceed limits
        SceneScript big = new SceneScript(); for (int i = 0; i < 40; i++) big.add(new Shot(900));
        check(big.shots.size() <= SceneScript.MAX_SHOTS && big.total() <= SceneScript.MAX_TICKS, "limites de guion (64 planos, 1200 ticks)");
        blendTest(new Random(11));
        System.out.printf("Velocidad maxima de camara: %.2f bloques/tick (planos absolutos), %.2f (planos relativos a la ballena, geometria aleatoria extrema); giro maximo: %.2f grados/tick%n", maxSpeed, maxSpeedRel, maxAng);
        System.out.println("SceneSim: " + ok + " comprobaciones OK, " + bad + " fallos");
        System.exit(bad == 0 ? 0 : 1);
    }

    /** Hand-back test: from the end pose of every scene, blend to a random player view and check the turn/move speed per tick. */
    static void blendTest(Random r) {
        double worst = 0, worstMove = 0;
        for (int n = 0; n < 3000; n++) {
            double yaw = r.nextDouble() * 360 - 180, pitch = r.nextDouble() * 120 - 60, py = r.nextDouble() * 360 - 180, pp = r.nextDouble() * 120 - 60;
            double[] c = { r.nextDouble() * 200, r.nextDouble() * 200, r.nextDouble() * 200 }, e = { c[0] + r.nextDouble() * 80 - 40, c[1] + r.nextDouble() * 40 - 20, c[2] + r.nextDouble() * 80 - 40 };
            int dur = 40; double[] a = new double[5], b = new double[5];
            for (int t = 1; t <= dur; t++) {
                SceneScript.blend(yaw, pitch, c[0], c[1], c[2], e[0], e[1], e[2], py, pp, SceneScript.smooth((t - 1) / (double) dur), a);
                SceneScript.blend(yaw, pitch, c[0], c[1], c[2], e[0], e[1], e[2], py, pp, SceneScript.smooth(t / (double) dur), b);
                worst = Math.max(worst, Math.max(Math.abs(SceneScript.wrap(b[0] - a[0])), Math.abs(b[1] - a[1])));
                worstMove = Math.max(worstMove, Math.sqrt(Math.pow(b[2] - a[2], 2) + Math.pow(b[3] - a[3], 2) + Math.pow(b[4] - a[4], 2)));
            }
        }
        check(worst <= 8.0, "regreso a la vista del jugador (40 ticks): giro maximo " + worst + " grados/tick");
        System.out.printf("Regreso a la vista: giro maximo %.2f grados/tick, desplazamiento maximo %.2f bloques/tick%n", worst, worstMove);
    }

    static double dirDot(double y1, double p1, double y2, double p2) {
        double a1 = Math.toRadians(y1), b1 = Math.toRadians(p1), a2 = Math.toRadians(y2), b2 = Math.toRadians(p2);
        return (-Math.sin(a1) * Math.cos(b1)) * (-Math.sin(a2) * Math.cos(b2)) + (-Math.sin(b1)) * (-Math.sin(b2)) + (Math.cos(a1) * Math.cos(b1)) * (Math.cos(a2) * Math.cos(b2));
    }

    static void add(Map<String, List<SceneScript>> m, String k, SceneScript s) { m.computeIfAbsent(k, x -> new ArrayList<>()).add(s); }

    static void verify(String name, SceneScript s, Random r) {
        check(!s.shots.isEmpty() && s.shots.size() <= SceneScript.MAX_SHOTS, name + ": numero de planos valido");
        check(s.total() > 0 && s.total() <= SceneScript.MAX_TICKS, name + ": duracion valida " + s.total());
        Shot last = s.shots.get(s.shots.size() - 1);
        check(last.toPlayer || last.fade1 >= 0.99F || name.equals("qtePullback"), name + ": termina devolviendo la vista o en negro");
        for (Shot h : s.shots) check(h.dur >= 10 || h.linear, name + ": plano >= 10 ticks salvo segmentos lineales de paneo");
        // sample every tick with a slowly moving whale (0.6 b/t) for rel shots
        double[] prevCam = null, prevLook = null, o = new double[6], lastPos = null; double lastYaw = 0, lastPitch = 0; double wx = 100, wy = 120, wz = -40; int gt = 0;
        for (int i = 0; i < s.shots.size(); i++) {
            Shot h = s.shots.get(i);
            double[] first = null;
            for (int t = 0; t <= h.dur; t++) {
                SceneScript.pose(h, t, wx + 0.6 * (gt + t), wy, wz, prevCam, prevLook, o);
                for (double d : o) if (Double.isNaN(d) || Double.isInfinite(d)) { check(false, name + ": coordenada no finita"); return; }
                double dist = Math.sqrt(Math.pow(o[0] - o[3], 2) + Math.pow(o[1] - o[4], 2) + Math.pow(o[2] - o[5], 2));
                if (!h.toPlayer) check(dist >= 2.0, name + ": camara no sobre el objetivo (dist " + dist + ")");
                double yaw = SceneScript.yawTo(o[3] - o[0], o[5] - o[2]), pitch = SceneScript.pitchTo(o[3] - o[0], o[4] - o[1], o[5] - o[2]);
                if (lastPos != null && t > 0) {
                    double sp = Math.sqrt(Math.pow(o[0] - lastPos[0], 2) + Math.pow(o[1] - lastPos[1], 2) + Math.pow(o[2] - lastPos[2], 2));
                    double an = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dirDot(yaw, pitch, lastYaw, lastPitch)))));       // true visual rotation (great circle), not the azimuth rate near the zenith
                    if (h.rel) maxSpeedRel = Math.max(maxSpeedRel, sp); else maxSpeed = Math.max(maxSpeed, sp); maxAng = Math.max(maxAng, an);
                    if (!h.rel) check(sp <= 3.5, name + ": velocidad de camara " + sp);
                    check(an <= 9.0, name + ": giro de " + an + " grados en un tick");
                }
                lastPos = o.clone(); lastYaw = yaw; lastPitch = pitch;
                if (t == 0) first = o.clone();
                if (t == h.dur) { prevCam = new double[] { o[0], o[1], o[2] }; prevLook = new double[] { o[3], o[4], o[5] }; }
            }
            if (i + 1 < s.shots.size() && s.shots.get(i + 1).cont) {            // continuity: the next shot starts exactly where this one ended
                double[] n = new double[6]; SceneScript.pose(s.shots.get(i + 1), 0, wx + 0.6 * gt, wy, wz, prevCam, prevLook, n);
                check(Math.abs(n[0] - prevCam[0]) < 1e-9 && Math.abs(n[3] - prevLook[0]) < 1e-9, name + ": continuidad entre planos");
            }
            gt += h.dur; lastPos = null;                                                       // a cut between shots is allowed; motion limits are per shot
        }
    }
}
