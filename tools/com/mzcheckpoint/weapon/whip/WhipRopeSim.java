package com.mzcheckpoint.weapon.whip;

import com.mzcheckpoint.weapon.whip.WhipRope.Hit;
import com.mzcheckpoint.weapon.whip.WhipRope.V;

public final class WhipRopeSim {
    static int ok, bad;
    static void check(String what, boolean v) { if (v) ok++; else { bad++; System.out.println("FALLA: " + what); } }

    static final WhipRope.Solid AIR = (a, b) -> null;
    /** Infinite floor at y = 0. */
    static final WhipRope.Solid FLOOR = (a, b) -> {
        if (a.y() < 0 || b.y() >= 0) return null;
        double t = a.y() / (a.y() - b.y());
        return new Hit(a.add(b.sub(a).scale(t)), V.UP);
    };

    static boolean sane(WhipRope r, V hand, double max) {
        for (V p : r.pos) if (!Double.isFinite(p.x() + p.y() + p.z()) || p.sub(hand).length() > max) return false;
        return true;
    }

    public static void main(String[] args) {
        V hand = new V(0, 1.2, 0), fwd = new V(0, 0, 1);
        WhipRope r = new WhipRope(hand, FLOOR);
        for (int i = 0; i < 100; i++) r.step(hand, fwd, null, FLOOR);
        check("en reposo no se estira", sane(r, hand, WhipRope.IDLE_LENGTH + 0.05));
        boolean above = true;
        for (V p : r.pos) above &= p.y() > -0.01;
        check("no atraviesa el suelo", above);
        check("listo en reposo", r.ready());

        r.crack(fwd, fwd, false, 10);
        check("latigazo en curso", !r.ready() && r.crackTicks == WhipRope.CRACK_TICKS);
        double reach = 0;
        while (r.crackTicks > 0) { r.step(hand, fwd, null, AIR); reach = Math.max(reach, r.pos[15].z()); check("latigazo estable", sane(r, hand, 4.05)); }
        check("la punta llega lejos hacia adelante", reach > 3.0);
        while (r.cooldown > 0) r.step(hand, fwd, null, AIR);
        check("vuelve a estar listo", r.ready());

        double minX = 0, maxX = 0;
        r.crack(fwd, fwd, true, 10);
        while (r.crackTicks > 0) { r.step(hand, fwd, null, AIR); minX = Math.min(minX, r.pos[15].x()); maxX = Math.max(maxX, r.pos[15].x()); }
        check("el barrido cruza de lado a lado", minX < -1.0 && maxX > 1.0);
        for (int i = 0; i < 20; i++) r.step(hand, fwd, null, AIR);

        V point = new V(0, 3, 4);
        r.grapple(hand, point, fwd, 0, true);
        int pullTicks = 0;
        while (r.grappleTicks > 0) {
            r.step(hand, fwd, null, AIR);
            if (r.grappleTicks == WhipRope.PULL_AT_REMAINING) pullTicks++;
        }
        check("el tirón ocurre una sola vez", pullTicks == 1);
        r = new WhipRope(hand, AIR);
        r.grapple(hand, point, fwd, 0, true);
        for (int i = 0; i < 8; i++) r.step(hand, fwd, null, AIR);
        check("la punta queda en el bloque", r.pos[15].sub(point).length() < 0.01);

        V mob = new V(0, 1, 3);
        r = new WhipRope(hand, AIR);
        r.grapple(hand, mob, fwd, 0.45, true);
        for (int i = 0; i < 8; i++) r.step(hand, fwd, mob, AIR);
        check("envuelve al objetivo", r.pos[15].sub(mob.add(new V(0, 0, 0.45))).length() < 0.6 && sane(r, hand, 7));

        r = new WhipRope(hand, AIR);
        r.crack(V.UP, fwd, false, 1);
        for (int i = 0; i < 6; i++) r.step(hand, fwd, null, AIR);
        check("mirar al cielo no rompe nada", sane(r, hand, 4.05));

        check("daño 30 % en la base y 100 % en la punta", Math.abs(WhipRope.damageFraction(0) - 0.3) < 1e-9 && Math.abs(WhipRope.damageFraction(15) - 1) < 1e-9);
        check("tirón con tope", Math.abs(WhipRope.pull(new V(100, 0, 0), 0.28).x() - 1.45) < 1e-9);
        check("tirón nulo sin distancia", WhipRope.pull(V.ZERO, 0).length() == 0);

        System.out.println(bad == 0 ? ok + "/" + ok + " comprobaciones OK" : bad + " FALLOS");
        if (bad > 0) System.exit(1);
    }
}
