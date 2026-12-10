package com.mzcheckpoint.cinematic;

import com.mzcheckpoint.cinematic.RbdTimeline.Tier;

/** Offline checks of the Return by Death timeline. */
public final class RbdSim {
    static int ok, fails;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }

    public static void main(String[] a) {
        check(RbdTimeline.tier(true, false) == Tier.LOOP && RbdTimeline.tier(true, true) == Tier.LOOP, "bucle manda");
        check(RbdTimeline.tier(false, true) == Tier.FULL && RbdTimeline.tier(false, false) == Tier.SHORT, "niveles");
        check(RbdTimeline.totalS(Tier.SHORT) <= 4f, "corta <= 4 s: " + RbdTimeline.totalS(Tier.SHORT));
        check(RbdTimeline.totalS(Tier.FULL) <= 11f && RbdTimeline.totalS(Tier.LOOP) <= 14f, "largas acotadas");
        for (Tier t : Tier.values()) {
            check(RbdTimeline.totalS(t) + RbdTimeline.VOID_MAX_S < RbdTimeline.HARD_MAX_S, t + ": hay margen antes del limite duro");
            for (float b : RbdTimeline.beats(t)) check(b > 0 && b < RbdTimeline.deathS(t), t + ": latido dentro de la muerte");
            check(RbdTimeline.black(t, RbdTimeline.deathS(t)) == 1f, t + ": la muerte termina en negro");
            check(RbdTimeline.grey(t, 0f) == 0f && RbdTimeline.reach(t, 0f) == 0f && RbdTimeline.black(t, 0f) == 0f, t + ": el primer instante es el mundo intacto");
            check(RbdTimeline.headPitch(t, RbdTimeline.returnS(t)) == 0f, t + ": la camara vuelve exacta");
            check(RbdTimeline.aperture(t, RbdTimeline.returnS(t)) == 1f && RbdTimeline.returnVignette(t, RbdTimeline.returnS(t)) == 0f, t + ": imagen limpia al devolver el control");
            float prev = RbdTimeline.headPitch(t, 0f), worst = 0f;
            for (int i = 1; i <= 300; i++) { float v = RbdTimeline.headPitch(t, i / 100f); worst = Math.max(worst, Math.abs(v - prev)); prev = v; }
            check(worst < 2f, t + ": sin saltos de camara (" + worst + ")");
        }
        check(RbdTimeline.reach(Tier.SHORT, 1.0f) == 0f, "la corta no muestra manos");
        check(RbdTimeline.aperture(Tier.SHORT, 0f) == 1f, "la corta vuelve con corte seco");
        check(RbdTimeline.memoryIndex(Tier.FULL, 0f, 7) == 0 && RbdTimeline.memoryIndex(Tier.LOOP, 0f, 12) == 11, "el bucle recuerda al reves");
        check(RbdTimeline.memoryIndex(Tier.FULL, 99f, 7) == 6 && RbdTimeline.memoryIndex(Tier.LOOP, 99f, 12) == 0, "indices acotados");
        check(RbdTimeline.memoryIndex(Tier.FULL, 1f, 0) == -1 && RbdTimeline.memoryAlpha(Tier.FULL, 1f, 0) == 0f, "sin capturas no hay recuerdos");
        System.out.println(ok + " OK, " + fails + " fallos");
        if (fails > 0) System.exit(1);
    }
}
