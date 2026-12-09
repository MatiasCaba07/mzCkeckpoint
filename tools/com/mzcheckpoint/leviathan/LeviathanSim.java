package com.mzcheckpoint.leviathan;

import java.util.*;

/**
 * Pure-logic tests for Leviathan stage 1 (no Minecraft): the generated layout against the design brief, and the flight maths.
 * Run:  javac -d /tmp/lev src/main/java/com/mzcheckpoint/leviathan/LeviathanFlight.java src/main/java/com/mzcheckpoint/leviathan/LeviathanLayout.java tools/com/mzcheckpoint/leviathan/LeviathanSim.java
 *       java -cp /tmp/lev com.mzcheckpoint.leviathan.LeviathanSim
 */
public final class LeviathanSim {
    static int ok = 0, bad = 0;
    static void check(boolean c, String what) { if (c) ok++; else { bad++; System.out.println("FALLO: " + what); } }

    /** absolute model-space box of a cube: {x0,x1,y0,y1,z0,z1} */
    static double[] box(LeviathanLayout.Part part, LeviathanLayout.Cube c, Map<String, double[]> piv) {
        double[] o = piv.get(part.name());
        return new double[] {o[0] + c.x(), o[0] + c.x() + c.w(), o[1] + c.y(), o[1] + c.y() + c.h(), o[2] + c.z(), o[2] + c.z() + c.d()};
    }

    public static void main(String[] a) {
        Map<String, double[]> piv = new HashMap<>();
        Map<String, LeviathanLayout.Part> byName = new HashMap<>();
        Set<String> cubeNames = new HashSet<>();
        double xmin = 1e9, xmax = -1e9, ymin = 1e9, ymax = -1e9, zmin = 1e9, zmax = -1e9;
        int cubes = 0;
        for (LeviathanLayout.Part p : LeviathanLayout.PARTS) {
            check(!byName.containsKey(p.name()), "parte duplicada " + p.name());
            byName.put(p.name(), p);
            double[] par = p.parent().isEmpty() ? new double[] {0, 0, 0} : piv.get(p.parent());
            check(par != null, "padre declarado antes que el hijo: " + p.name());
            piv.put(p.name(), new double[] {par[0] + p.px(), par[1] + p.py(), par[2] + p.pz()});
        }
        List<double[]> uvRects = new ArrayList<>();
        for (LeviathanLayout.Part p : LeviathanLayout.PARTS) {
            for (LeviathanLayout.Cube c : p.cubes()) {
                cubes++;
                check(cubeNames.add(c.name()), "cubo duplicado " + c.name());
                check(c.w() > 0 && c.h() > 0 && c.d() > 0, "cubo con volumen " + c.name());
                double[] b = box(p, c, piv);
                xmin = Math.min(xmin, b[0]); xmax = Math.max(xmax, b[1]); ymin = Math.min(ymin, b[2]); ymax = Math.max(ymax, b[3]); zmin = Math.min(zmin, b[4]); zmax = Math.max(zmax, b[5]);
                int u = c.u(), v = c.v(), w = c.w(), h = c.h(), d = c.d();
                int[][] r = {{u + d, v, w, d}, {u + d + w, v, w, d}, {u, v + d, d, h}, {u + d, v + d, w, h}, {u + d + w, v + d, d, h}, {u + 2 * d + w, v + d, w, h}};
                for (int[] q : r) {
                    check(q[0] >= 0 && q[1] >= 0 && q[0] + q[2] <= LeviathanLayout.TEX_W && q[1] + q[3] <= LeviathanLayout.TEX_H, "UV dentro de la textura " + c.name());
                    uvRects.add(new double[] {q[0], q[1], q[0] + q[2], q[1] + q[3]});
                }
            }
        }
        int overlaps = 0;
        for (int i = 0; i < uvRects.size(); i++) for (int j = i + 1; j < uvRects.size(); j++) {
            double[] p = uvRects.get(i), q = uvRects.get(j);
            if (p[0] < q[2] && q[0] < p[2] && p[1] < q[3] && q[1] < p[3]) overlaps++;
        }
        System.out.println("caras con UV solapadas (informativo, el modelo importado las comparte): " + overlaps);

        // ---- imported Hakugei model (units * SCALE / 16 = blocks; rest rotations ignored for these rough bounds). y is DOWN in model space.
        double k = LeviathanLayout.SCALE / 16.0;
        double length = (zmax - zmin) * k, width = (xmax - xmin) * k, height = (ymax - ymin) * k;
        System.out.printf("cubos %d, largo %.2f, ancho total %.2f, alto total %.2f bloques%n", cubes, length, width, height);
        check(length >= 35 && length <= 70, "longitud 35-70 bloques: " + length);
        check(Math.abs(height - LeviathanLayout.HEIGHT_BLOCKS) < 3.5, "HEIGHT_BLOCKS coherente con el modelo: " + height + " vs " + LeviathanLayout.HEIGHT_BLOCKS);
        check(LeviathanLayout.CENTER_BLOCKS > 2 && LeviathanLayout.CENTER_BLOCKS < 10, "centro de giro razonable");
        double[] mb = null;
        for (LeviathanLayout.Cube c : byName.get("torso").cubes()) { double[] b = box(byName.get("torso"), c, piv); if (mb == null || (b[1] - b[0]) > (mb[1] - mb[0])) mb = b; }
        double bw = (mb[1] - mb[0]) * k, bh = (mb[3] - mb[2]) * k;
        System.out.printf("cubo principal del torso: ancho %.2f, alto %.2f bloques%n", bw, bh);
        check(length / bw < 8, "no es una serpiente: largo/ancho " + (length / bw));
        // ---- structure (stable names used by LeviathanModel.setupAnim)
        for (String n : new String[] {"torso", "head", "jaw", "horn", "tail_1", "tail_2", "tail_3", "LeftTopWing", "RightTopWing", "LeftFlipper", "RightFlipper"})
            check(byName.containsKey(n), "parte " + n);
        check(byName.get("jaw").parent().equals("head") && byName.get("horn").parent().equals("head"), "mandibula y cuerno cuelgan de la cabeza");
        check(byName.get("tail_1").parent().equals("torso") && byName.get("tail_2").parent().equals("tail_1") && byName.get("tail_3").parent().equals("tail_2"), "cadena de cola");
        for (LeviathanLayout.Part p : LeviathanLayout.PARTS) check(Float.isFinite(p.rx()) && Float.isFinite(p.ry()) && Float.isFinite(p.rz()) && Math.abs(p.rx()) < 7 && Math.abs(p.ry()) < 7 && Math.abs(p.rz()) < 7, "rotacion en radianes " + p.name());
        int teeth = 0; for (String n : byName.keySet()) if (n.startsWith("Tooth") || n.startsWith("HeadTooth")) teeth++;
        check(teeth >= 40, "dientes: " + teeth);
        double jawLen = 0; for (LeviathanLayout.Cube c : byName.get("jaw").cubes()) jawLen = Math.max(jawLen, c.d());
        double gape = jawLen * Math.sin(0.9076) * k;
        System.out.printf("apertura de la boca al 100%%: %.1f bloques%n", gape);
        check(gape >= 3.0, "la boca abre >= 3 bloques (cabe un jugador)");

        // ---- flight maths
        check(Math.abs(LeviathanFlight.wrap(190) - (-170)) < 1e-4 && Math.abs(LeviathanFlight.wrap(-190) - 170) < 1e-4, "wrap");
        check(Math.abs(LeviathanFlight.approachAngle(170, -170, 1.2F) - 171.2F) < 1e-3, "giro por el camino corto (170 -> -170)");
        check(Math.abs(LeviathanFlight.approachAngle(10, 10.5F, 1.2F) - 10.5F) < 1e-4, "no pasa del objetivo");
        check(Math.abs(LeviathanFlight.yawTo(0, 5)) < 1e-4 && Math.abs(LeviathanFlight.yawTo(5, 0) + 90) < 1e-3 && Math.abs(LeviathanFlight.yawTo(-5, 0) - 90) < 1e-3, "yaw de Minecraft (0=+Z, -90=+X)");
        check(LeviathanFlight.pitchTo(10, 10, 0) < 0 && LeviathanFlight.pitchTo(10, -10, 0) > 0, "pitch negativo = subir");
        double[] d = LeviathanFlight.direction(-90F, 0F);
        check(Math.abs(d[0] - 1) < 1e-6 && Math.abs(d[2]) < 1e-6, "direccion yaw -90 = +X");
        double[] dd = LeviathanFlight.direction(0F, -30F);
        check(dd[1] > 0 && Math.abs(Math.sqrt(dd[0] * dd[0] + dd[1] * dd[1] + dd[2] * dd[2]) - 1) < 1e-9, "direccion unitaria, pitch -30 sube");
        check(LeviathanFlight.targetSpeed(0) == LeviathanFlight.CRUISE && LeviathanFlight.targetSpeed(90) < LeviathanFlight.CRUISE * 0.6 && LeviathanFlight.targetSpeed(500) > 0, "velocidad objetivo");
        Random r = new Random(7);
        double hx = 100, hy = 70, hz = -50;
        boolean allOk = true;
        for (int i = 0; i < 5000; i++) {
            double cx = hx + (r.nextDouble() - 0.5) * 600, cz = hz + (r.nextDouble() - 0.5) * 600;
            double[] w = LeviathanFlight.pickWaypoint(r, cx, 64, cz, hx, hy, hz);
            if (Math.hypot(w[0] - hx, w[2] - hz) > LeviathanFlight.LEASH + 1e-6) allOk = false;
        }
        check(allOk, "los puntos de patrulla respetan la correa de 120 bloques desde casa (5000 pruebas)");
        double[] w0 = LeviathanFlight.pickWaypoint(new Random(1), hx, hy, hz, hx, hy, hz);
        double dist = Math.hypot(w0[0] - hx, w0[2] - hz);
        check(dist >= LeviathanFlight.ORBIT_MIN - 1e-6 && dist <= LeviathanFlight.ORBIT_MAX + 1e-6 && w0[1] >= hy + LeviathanFlight.ALT_MIN && w0[1] <= hy + LeviathanFlight.ALT_MAX, "anillo 28-52 y altura 12-26 sobre la referencia");
        // closed-loop: simulated steering reaches waypoints without exceeding turn/speed limits
        float yaw = 0, pitch = 0; double speed = 0, x = 0, y = 70, z = 0; Random rr = new Random(3);
        double[] wp = LeviathanFlight.pickWaypoint(rr, 0, 64, 0, 0, 64, 0); int reached = 0; float maxTurn = 0; double maxSpeed = 0;
        for (int t = 0; t < 20000; t++) {
            double dx = wp[0] - x, dy = wp[1] - y, dz = wp[2] - z;
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) < 14) { reached++; wp = LeviathanFlight.pickWaypoint(rr, 0, 64, 0, 0, 64, 0); continue; }
            float want = LeviathanFlight.yawTo(dx, dz), ny = LeviathanFlight.approachAngle(yaw, want, LeviathanFlight.MAX_YAW_STEP);
            maxTurn = Math.max(maxTurn, Math.abs(LeviathanFlight.wrap(ny - yaw))); yaw = ny;
            pitch = LeviathanFlight.approach(pitch, Math.max(-18, Math.min(18, LeviathanFlight.pitchTo(dx, dy, dz))), LeviathanFlight.MAX_PITCH_STEP);
            speed = LeviathanFlight.approach((float) speed, (float) LeviathanFlight.targetSpeed(LeviathanFlight.wrap(want - yaw)), (float) LeviathanFlight.ACCEL);
            maxSpeed = Math.max(maxSpeed, speed);
            double[] dir = LeviathanFlight.direction(yaw, pitch);
            x += dir[0] * speed; y += dir[1] * speed; z += dir[2] * speed;
        }
        System.out.printf("simulacion de vuelo: %d puntos alcanzados en 20000 ticks, giro max %.2f grados/tick, velocidad max %.3f b/t%n", reached, maxTurn, maxSpeed);
        check(reached >= 15, "alcanza los puntos de patrulla (" + reached + ")");
        check(maxTurn <= LeviathanFlight.MAX_YAW_STEP + 1e-4 && maxSpeed <= LeviathanFlight.CRUISE + 1e-4, "limites de giro y velocidad");
        check(LeviathanFlight.jaw(0F, 1F) == 0.10F && Math.abs(LeviathanFlight.jaw(1F, 0F) - 0.95F) < 1e-6 && LeviathanFlight.jaw(0.99F, 1F) == 1F, "mandibula: abre rapido, cierra lento, no pasa de 0..1");
        check(Math.abs(LeviathanFlight.bankFor(5F)) == 22F && LeviathanFlight.bankFor(0F) == 0F, "alabeo acotado");

        System.out.println(bad == 0 ? "LeviathanSim: " + ok + " comprobaciones OK" : "LeviathanSim: " + bad + " FALLOS de " + (ok + bad));
        if (bad != 0) System.exit(1);
    }
}
