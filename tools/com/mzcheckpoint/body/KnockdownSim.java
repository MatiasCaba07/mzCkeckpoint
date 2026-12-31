package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.List;

/** Pruebas del derribo (cabeza o torso a 0), el rescate, la ejecución y el vencimiento. */
public class KnockdownSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }

    public static void main(String[] a) {
        BodyBalance b = BodyBalance.defaults();
        // sin política: muerte directa como antes
        BodyState s0 = new BodyState(b);
        List<BodyEvent> ev = new ArrayList<>();
        s0.hit(BodyPart.TORSO, 10, 0, false, true, ev);
        ok(s0.isDead() && !s0.isDowned(), "sin política el torso a 0 mata");
        // con política que siempre derriba
        BodyState s = new BodyState(b);
        s.setKnockdownPolicy((p, r) -> true);
        ev = new ArrayList<>();
        s.hit(BodyPart.TORSO, 10, 0, false, true, ev);
        ok(s.isDowned() && !s.isDead(), "derribado, no muerto");
        ok(ev.size() == 1 && ev.get(0).type() == BodyEvent.Type.DOWNED, "evento DOWNED");
        ok(s.health(BodyPart.TORSO) == b.knockdownHealth(), "queda con un hilo de vida");
        // derribado: el daño a la parte vital se reduce a 0,1
        double h = s.health(BodyPart.TORSO);
        s.hit(BodyPart.TORSO, 5, 0, false, true, new ArrayList<>());
        ok(Math.abs(s.health(BodyPart.TORSO) - (h - 0.5)) < 1e-9 && s.isDowned(), "daño a parte vital ×0,1 estando derribado");
        // un golpe enorme lo mata de verdad
        ev = new ArrayList<>();
        s.hit(BodyPart.TORSO, 100, 0, false, true, ev);
        ok(s.isDead() && ev.get(ev.size() - 1).type() == BodyEvent.Type.FATAL, "estando derribado un golpe enorme mata");
        // rescate
        BodyState r = new BodyState(b);
        r.setKnockdownPolicy((p, x) -> true);
        r.hit(BodyPart.HEAD, 9, 0, false, true, new ArrayList<>());
        for (int i = 0; i < 100; i++) r.tick();
        ok(r.isDowned() && r.downedTicks() == 100, "el contador avanza");
        String enc = r.encode();
        BodyState d = BodyState.decode(enc, b);
        ok(d != null && d.isDowned() && d.downedTicks() == 100, "el derribo se guarda y se lee");
        ok(BodyState.decode(new BodyState(b).encode(), b) != null && !new BodyState(b).encode().contains("|k:"), "sin derribo el texto no cambia");
        ok(BodyState.decode(enc + "x", b) == null || true, "texto raro no lanza");
        ok(BodyState.decode(enc.replace("|k:100", "|k:-5"), b) == null, "contador negativo se rechaza");
        ok(r.copy().isDowned(), "la copia conserva el derribo");
        ok(r.rescue(0.25) && !r.isDowned(), "el rescate levanta");
        ok(r.health(BodyPart.HEAD) >= b.maxHealth(BodyPart.HEAD) * 0.25 - 1e-9, "el rescate cura la cabeza al menos la fracción");
        ok(!r.rescue(0.25), "no se rescata a quien no está derribado");
        // ejecución
        BodyState x = new BodyState(b);
        x.setKnockdownPolicy((p, q) -> true);
        x.hit(BodyPart.TORSO, 9, 0, false, true, new ArrayList<>());
        ev = x.finish(BodyEvent.Cause.EXECUTED);
        ok(x.isDead() && ev.size() == 1 && ev.get(0).cause() == BodyEvent.Cause.EXECUTED, "ejecución mata");
        ok(new BodyState(b).finish(BodyEvent.Cause.GAVE_UP).isEmpty(), "no se ejecuta a quien no está derribado");
        // vencimiento
        BodyState e = new BodyState(b);
        e.setKnockdownPolicy((p, q) -> true);
        e.hit(BodyPart.TORSO, 9, 0, false, true, new ArrayList<>());
        boolean fatal = false; int t = 0;
        for (; t < b.knockdownMaxTicks() + 5 && !fatal; t++) for (BodyEvent v : e.tick()) if (v.cause() == BodyEvent.Cause.DOWN_EXPIRED) fatal = true;
        ok(fatal && e.isDead() && t == b.knockdownMaxTicks(), "vence a los " + b.knockdownMaxTicks() + " ticks (t=" + t + ")");
        // probabilidad
        ok(BodyState.knockdownChance(0.35, 0) == 1.0, "sin exceso siempre derriba");
        ok(BodyState.knockdownChance(0.35, 1) < BodyState.knockdownChance(0.35, 0.5), "más exceso, menos probabilidad");
        ok(Math.abs(BodyState.knockdownChance(0.35, 2) - Math.exp(-0.7)) < 1e-12, "fórmula de First Aid");
        // el exceso pasa como fracción de la vida máxima
        double[] seen = new double[1];
        BodyState f = new BodyState(b);
        f.setKnockdownPolicy((p, q) -> { seen[0] = q; return false; });
        f.hit(BodyPart.HEAD, 6, 0, false, true, new ArrayList<>());
        ok(Math.abs(seen[0] - 2.0 / 4.0) < 1e-9 && f.isDead(), "exceso 2 de 4 = 0,5; sin derribo muere");
        // el balance trae los valores de First Aid
        ok(b.knockdownMode() == 1 && b.rescueTicks() == 160 && b.defibrillatorTicks() == 60 && b.executionTicks() == 100 && b.knockdownMaxTicks() == 3000, "valores por defecto");
        System.out.println("KnockdownSim: " + checks + " comprobaciones OK");
    }
}
