package com.mzcheckpoint.weapon.flail;

import com.mzcheckpoint.weapon.whip.WhipRope.Hit;
import com.mzcheckpoint.weapon.whip.WhipRope.Solid;
import com.mzcheckpoint.weapon.whip.WhipRope.V;
import java.util.List;

public final class FlailSim {
    static int ok, bad;
    static void check(String what, boolean v) { if (v) ok++; else { bad++; System.out.println("FALLA: " + what); } }

    static final Solid AIR = (a, b) -> null;
    static final Solid FLOOR = (a, b) -> {
        if (a.y() < 0 || b.y() >= 0) return null;
        return new Hit(a.add(b.sub(a).scale(a.y() / (a.y() - b.y()))), V.UP);
    };
    /** Wall at z = 2. */
    static final Solid WALL = (a, b) -> {
        if (a.z() > 2 || b.z() <= 2) return null;
        return new Hit(a.add(b.sub(a).scale((2 - a.z()) / (b.z() - a.z()))), new V(0, 0, -1));
    };

    public static void main(String[] args) {
        V hand = new V(0, 1.2, 0), fwd = new V(0, 0, 1);
        Flail f = new Flail(hand.add(new V(0, -1, 0)));
        for (int i = 0; i < 80; i++) { f.step(hand, FLOOR, List.of()); f.stepChain(hand, FLOOR); }
        check("en reposo cuelga sobre el suelo", f.pos.y() >= 0.2 && f.pos.sub(hand).length() <= 5.01);

        f.swing(fwd, false, 20);
        check("primero recoge", f.reeling() && !f.canSwing());
        double far = 0, max = 0;
        for (int i = 0; i < 30; i++) {
            f.step(hand, AIR, List.of());
            far = Math.max(far, f.pos.z());
            max = Math.max(max, f.pos.sub(hand).length());
            f.stepChain(hand, AIR);
        }
        check("el lanzamiento llega a más de 4 bloques", far > 4);
        check("nunca supera la cadena", max <= 5.01);
        check("la cadena une mano y cabeza", f.chain[0].sub(hand).length() < 1e-9 && f.chain[15].sub(f.pos).length() < 1e-9);
        check("vuelve a estar lista", f.canSwing());

        f = new Flail(hand);
        f.swing(fwd, true, 20);
        boolean left = false, right = false, behind = false;
        int ticks = 0;
        while (f.swingTicks > 0 && ticks < 200) {
            f.step(hand, AIR, List.of());
            ticks++;
            left |= f.pos.x() < -3; right |= f.pos.x() > 3; behind |= f.pos.z() < -3;
            if (f.pos.sub(hand).length() > 5.01) check("giro dentro de la cadena", false);
        }
        check("el giro da la vuelta completa y termina", left && right && behind && !f.spinning && ticks < 80);

        f = new Flail(hand);
        f.swing(fwd, true, 20);
        check("se encola una sola vuelta más", f.queueSpin() && !f.queueSpin());
        int turns = 0, total = 0;
        while (f.swingTicks > 0 && total < 300) { f.step(hand, AIR, List.of()); total++; if (f.takeNewTurn()) turns++; }
        check("la vuelta encolada se ejecuta", turns == 1 && total > ticks);

        f = new Flail(hand);
        f.swing(fwd, false, 20);
        double impact = 0;
        for (int i = 0; i < 12; i++) { f.step(hand, WALL, List.of()); impact = Math.max(impact, f.blockImpact); }
        check("una pared corta el golpe", impact > 0.35 && f.swingTicks == 0 && f.pos.z() <= 2.0);

        f = new Flail(hand);
        f.swing(fwd, false, 20);
        Flail.Box body = new Flail.Box(new V(-0.3, 0, 2.5), new V(0.3, 1.9, 3.1));
        double deepest = 0;
        for (int i = 0; i < 14; i++) { f.step(hand, AIR, List.of(body)); deepest = Math.max(deepest, f.pos.z()); }
        check("rebota contra un cuerpo", deepest < 3.0);

        check("daño del giro entre 10 y 35", new Flail(hand).spinDamage() == 10);
        check("bono por cercanía", Flail.closeness(0, 0) == 5 && Flail.closeness(5, 0) == -5 && Flail.closeness(0, 2) == 10);

        System.out.println(bad == 0 ? ok + "/" + ok + " comprobaciones OK" : bad + " FALLOS");
        if (bad > 0) System.exit(1);
    }
}
