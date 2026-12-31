package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.Random;

/** Pruebas de la medicina pura (dolor, retardos, adicción, adrenalina). */
public class MedSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }

    public static void main(String[] a) {
        BodyBalance b = BodyBalance.defaults();
        Random r = new Random(5);
        BodyState body = new BodyState(b);
        MedState m = new MedState();
        // sano: sin dolor
        m.tick(body, false, false, 0, b, r);
        ok(m.painLevel == 0 && m.chronic == 0, "cuerpo sano sin dolor");
        // herida grande: dolor crónico y agudo
        body.hit(BodyPart.TORSO, 4, 0, false, true, new ArrayList<>());
        m.tick(body, false, false, 0, b, r);
        ok(m.chronic > 0 && m.acute > 0 && m.painLevel >= 2, "una herida da dolor");
        for (int i = 0; i < 200; i++) m.tick(body, false, false, 0, b, r);
        ok(m.acute < 0.01f, "el dolor agudo decae");
        ok(m.painLevel >= 1, "el crónico queda");
        // analgésico: efecto a los 600 ticks (30 s)
        m.queuePainkiller(b);
        boolean fired = false; int t = 0;
        for (; t < 700; t++) if (m.tick(body, false, false, 0, b, r).painkiller) { fired = true; break; }
        ok(fired && t == 599, "el analgésico se activa a los 30 s (tick " + t + ")");
        // morfina: 10 s de retardo, duración 9000-9600, adicción sube
        m.queueMorphine(b, r);
        MedState.Out o = null; t = 0;
        for (; t < 400; t++) { MedState.Out x = m.tick(body, false, false, 0, b, r); if (x.morphineTicks > 0) { o = x; break; } }
        ok(o != null && t == 199, "la morfina se activa a los 10 s");
        ok(o.morphinePain >= 9000 && o.morphinePain <= 9600 && o.morphineTicks <= o.morphinePain && o.morphineTicks >= 1800, "duraciones de morfina");
        ok(m.addiction > 0 && m.addiction <= 7.8f * 1.35f + 0.01f, "la morfina da adicción");
        // inyector: más adicción, adrenalina al máximo
        float before = m.addiction;
        m.registerOpioidUse(true, false, b);
        ok(m.addiction - before >= 20f * 0.55f, "el inyector da mucha adicción");
        m.forceMaxSuppression();
        ok(m.adrenalineLevel() == 5, "adrenalina al máximo");
        for (int i = 0; i < 400; i++) m.tick(body, false, false, 0, b, r);
        ok(m.suppression < 1f, "la adrenalina decae tras mantenerse");
        // la adicción acorta la morfina
        MedState adict = new MedState(); adict.addiction = 100f;
        ok(adict.morphineEffectDuration(9000) == 3600, "adicción total: morfina 40 % más corta");
        MedState nuevo = new MedState();
        ok(nuevo.morphineEffectDuration(9000) == 9000, "sin adicción: duración completa");
        // abstinencia: con adicción alta aparecen episodios
        MedState ab = new MedState(); ab.addiction = 90f;
        BodyState sano = new BodyState(b);
        boolean ep = false;
        for (int i = 0; i < 20000 && !ep; i++) { ab.tick(sano, false, false, 0, b, new Random(i)); ep = ab.episodeActive(); }
        ok(ep && ab.hasFlag(MedState.EP_PAIN), "con mucha adicción hay episodios de abstinencia");
        ok(ab.addictionPainLevel() >= 4, "abstinencia severa duele");
        // sin adicción nunca hay episodios
        MedState lim = new MedState(); boolean any = false;
        for (int i = 0; i < 5000; i++) { lim.tick(sano, false, false, 0, b, r); any |= lim.episodeActive(); }
        ok(!any, "sin adicción no hay abstinencia");
        // persistencia
        MedState d = MedState.decode(ab.encode());
        ok(Math.abs(d.addiction - ab.addiction) < 1e-3, "la adicción se guarda");
        ok(MedState.decode("basura").addiction == 0 && MedState.decode(null).addiction == 0 && MedState.decode("m1|NaN").addiction == 0 && MedState.decode("m1|999").addiction == 0, "texto inválido: sin adicción");
        // adrenalina por amenaza y por ataque respetan el techo
        MedState ad = new MedState();
        for (int i = 0; i < 300; i++) ad.onThreat(3, b);
        ok(ad.suppression > 0 && ad.suppression <= MedState.combatCap(5), "amenaza sube la adrenalina");
        MedState at = new MedState(); at.onAttack(1.0f, b);
        ok(at.suppression > 0.2f, "atacar da adrenalina");
        at.onDamageTaken(5f);
        ok(at.suppression < 0.6f, "el daño la reduce");
        // niveles
        ok(MedState.adrenalineLevelOf(0.19f) == 0 && MedState.adrenalineLevelOf(0.2f) == 1 && MedState.adrenalineLevelOf(0.8f) == 5, "niveles de adrenalina");
        ok(MedState.levelOf(0, 0, 0, 0) == 0 && MedState.levelOf(0.9f, 0, 1, 1) == 5 && MedState.levelOf(0.4f, 0, 0.4f, 0) == 3, "niveles de dolor");
        System.out.println("MedSim: " + checks + " comprobaciones OK");
    }
}
