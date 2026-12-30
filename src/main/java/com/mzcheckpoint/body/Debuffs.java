package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.List;

/**
 * Efectos negativos por parte herida. Tablas de First Aid (data/firstaid/firstaid/debuffs/*.json) reescritas aquí como datos
 * propios: lentitud por piernas y pies, fatiga por brazos, debilidad por torso (constantes: dependen de la fracción de vida de la
 * parte) y ceguera, oscuridad, fatiga y lentitud por golpes en cabeza y torso (puntuales: dependen del golpe).
 * Lógica pura; el servidor aplica los efectos de Minecraft con los identificadores que devuelve.
 */
public final class Debuffs {
    private Debuffs() {}

    /** Efecto de Minecraft (id sin espacio de nombres) con nivel (0 = nivel I) y duración en ticks. */
    public record Effect(String id, int amplifier, int durationTicks) {}

    private record Step(double below, int level) {}      // por debajo de esta fracción de vida: este nivel (1 = nivel I)
    private record Hit(String id, BodyPart part, double damage, double fraction, int ticks) {}

    // constantes: la primera fila cuyo umbral supera a la fracción manda (se prueban de menor a mayor umbral)
    private static final Step[] SLOWNESS_LEGS = {new Step(0.33, 3), new Step(0.6, 2), new Step(0.8, 1)};
    private static final Step[] FATIGUE_ARMS = {new Step(0.25, 3), new Step(0.5, 2), new Step(0.75, 1)};
    private static final Step[] WEAKNESS_BODY = {new Step(0.3, 1)};

    // puntuales: duración mayor de las filas que cumplan (golpe >= umbral de daño, o parte <= umbral de fracción)
    private static final Hit[] ON_HIT = {
        new Hit("blindness", BodyPart.HEAD, 6, 0.1, 30), new Hit("blindness", BodyPart.HEAD, 4, 0.2, 20),
        new Hit("darkness", BodyPart.HEAD, 4, 0.2, 50), new Hit("darkness", BodyPart.HEAD, 2, 0.4, 40),
        new Hit("mining_fatigue", BodyPart.HEAD, 4, 0.2, 60), new Hit("mining_fatigue", BodyPart.HEAD, 2, 0.4, 40),
        new Hit("darkness", BodyPart.TORSO, 4, 0.2, 40),
        new Hit("slowness", BodyPart.TORSO, 4, 0.15, 30), new Hit("slowness", BodyPart.TORSO, 2, 0.35, 20),
    };

    private static int level(Step[] steps, double fraction) {
        for (Step s : steps) if (fraction < s.below) return s.level;
        return 0;
    }

    /** Efectos constantes según el estado actual; el servidor los renueva cada pocos ticks. Una parte perdida cuenta como fracción 0. */
    public static List<Effect> constant(BodyState s) {
        int slow = 0, fatigue = 0, weak = 0;
        for (BodyPart p : BodyPart.all()) {
            double f = s.fraction(p);
            if (p.isLeg() || p.isFoot()) slow = Math.max(slow, level(SLOWNESS_LEGS, f));
            else if (p.isArm()) fatigue = Math.max(fatigue, level(FATIGUE_ARMS, f));
            else if (p == BodyPart.TORSO) weak = Math.max(weak, level(WEAKNESS_BODY, f));
        }
        List<Effect> out = new ArrayList<>(3);
        if (slow > 0) out.add(new Effect("slowness", slow - 1, 60));
        if (fatigue > 0) out.add(new Effect("mining_fatigue", fatigue - 1, 60));
        if (weak > 0) out.add(new Effect("weakness", weak - 1, 60));
        return out;
    }

    /**
     * Efectos puntuales de un golpe a una parte.
     *
     * @param damage   daño recibido por esa parte en este golpe
     * @param fraction fracción de vida de la parte después del golpe
     * @param part     parte golpeada (solo cabeza y torso tienen efectos puntuales)
     */
    public static List<Effect> onHit(BodyPart part, double damage, double fraction) {
        List<Effect> out = new ArrayList<>(2);
        if (!(damage > 0) || Double.isNaN(damage) || Double.isInfinite(damage)) return out;
        for (String id : new String[] {"blindness", "darkness", "mining_fatigue", "slowness"}) {
            int best = -1;
            for (Hit h : ON_HIT) {
                if (!h.id.equals(id) || h.part != part) continue;
                if (damage >= h.damage || (h.fraction > 0 && fraction <= h.fraction)) best = Math.max(best, h.ticks);
            }
            if (best > 0) out.add(new Effect(id, 0, best));
        }
        return out;
    }
}
