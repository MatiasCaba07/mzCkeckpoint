package com.mzcheckpoint.petelgeuse;

import com.mzcheckpoint.petelgeuse.Move.Kind;
import java.util.ArrayList;
import java.util.List;

/** Repertorio por fase. body: animacion del jefe ("" = ninguna). duration: ticks antes de poder elegir otro ataque. */
public record Attacks(String name, int minPhase, int maxPhase, String body, int duration, Special special, List<Move> moves) {
    public enum Special { NONE, ZIGZAG, ADVANCE, CHARGE, LEAP, CLIMB, FINAL_CHARGE }

    private static Move m(int delay, int hand, Kind k, int windup, int active, float damage, float angle, float spread) {
        return new Move(delay, hand, k, windup, active, 24, damage, angle, spread);
    }

    private static List<Move> rain(int count, int step, Kind k, float damage, float spread) {
        List<Move> l = new ArrayList<>();
        for (int i = 0; i < count; i++) l.add(m(i * step, i % 7, k, 22, k == Kind.CRUSH ? 14 : 8, damage, i * 137f, i == 0 ? 0f : spread));
        return l;
    }

    /** Jaula / dominio: hands manos en anillo con un hueco (ruta segura). */
    private static List<Move> ring(int hands, float radius, int hold) {
        List<Move> l = new ArrayList<>();
        for (int i = 0; i < hands; i++) l.add(m(i * 2, i, Kind.ENCIRCLE, 26, hold, 3f, i * 360f / (hands + 1), radius));
        return l;
    }

    private static List<Move> join(List<Move> a, Move... b) {
        List<Move> l = new ArrayList<>(a);
        l.addAll(List.of(b));
        return l;
    }

    public static final List<Attacks> ALL = List.of(
        // ---- fase I: controlado ----
        new Attacks("perseguidora", 1, 1, "point", 130, Special.NONE, List.of(m(0, 1, Kind.CHASE, 20, 80, 5f, 0, 0))),
        new Attacks("golpe_lateral", 1, 1, "point", 60, Special.NONE, List.of(m(0, 2, Kind.SWEEP, 24, 12, 6f, 90, 0))),
        new Attacks("golpe_descendente", 1, 1, "command", 60, Special.NONE, List.of(m(0, 0, Kind.SLAM, 24, 8, 7f, 0, 0))),
        new Attacks("agarre", 1, 1, "prepare", 80, Special.NONE, List.of(m(0, 3, Kind.GRAB, 24, 10, 3f, 0, 0))),
        new Attacks("empujon", 1, 1, "prepare", 60, Special.NONE, List.of(m(0, 4, Kind.PUSH, 20, 9, 3f, 0, 0))),
        new Attacks("doble_golpe", 1, 1, "command", 80, Special.NONE, List.of(m(0, 1, Kind.SWEEP, 22, 12, 5f, 90, 0), m(20, 2, Kind.SWEEP, 22, 12, 5f, -90, 0))),
        // ---- fase II: locura ----
        new Attacks("cruzado", 2, 2, "laugh_mad", 70, Special.NONE, List.of(m(0, 1, Kind.CROSS, 22, 12, 6f, 90, 0), m(0, 2, Kind.CROSS, 22, 12, 6f, -90, 0))),
        new Attacks("lluvia", 2, 4, "command", 110, Special.NONE, rain(7, 9, Kind.SLAM, 6f, 4f)),
        new Attacks("persecucion_doble", 2, 2, "laugh_mad", 130, Special.NONE, List.of(m(0, 1, Kind.CHASE, 20, 70, 5f, 40, 0), m(14, 2, Kind.CHASE, 20, 70, 5f, -40, 0))),
        new Attacks("emboscada", 2, 4, "point", 80, Special.NONE, List.of(m(0, 0, Kind.THRUST, 22, 9, 4f, 0, 0), m(18, 5, Kind.AMBUSH, 24, 9, 7f, 180, 0))),
        new Attacks("aplastamiento", 2, 3, "command", 90, Special.NONE, List.of(m(0, 0, Kind.CRUSH, 30, 14, 8f, 0, 0), m(2, 3, Kind.CRUSH, 30, 14, 8f, 120, 3), m(4, 4, Kind.CRUSH, 30, 14, 8f, 240, 3))),
        new Attacks("agarre_lanzamiento", 2, 3, "prepare", 100, Special.NONE, List.of(m(0, 3, Kind.GRAB, 22, 10, 3f, 0, 0), m(26, 4, Kind.PUSH, 22, 9, 6f, 90, 0))),
        new Attacks("danza_de_la_locura", 2, 2, "madness_dance", 150, Special.NONE, List.of(m(8, 0, Kind.SWEEP, 22, 12, 5f, 90, 0), m(26, 1, Kind.SLAM, 22, 8, 6f, 0, 0),
            m(44, 2, Kind.SWEEP, 22, 12, 5f, -90, 0), m(62, 3, Kind.THRUST, 20, 9, 5f, 0, 0), m(80, 4, Kind.SLAM, 20, 8, 6f, 0, 0), m(92, 5, Kind.AMBUSH, 22, 9, 6f, 180, 0))),
        // ---- fase III: deformacion ----
        new Attacks("avance_deformado", 3, 3, "rupture", 110, Special.ZIGZAG, List.of(m(20, 1, Kind.SWEEP, 20, 12, 6f, 90, 0), m(50, 2, Kind.SWEEP, 20, 12, 6f, -90, 0))),
        new Attacks("barrido_multiple", 3, 3, "command", 100, Special.NONE, List.of(m(0, 1, Kind.SWEEP, 20, 11, 6f, 90, 0), m(14, 2, Kind.SWEEP, 20, 11, 6f, -90, 0), m(28, 3, Kind.SWEEP, 20, 11, 6f, 90, 0), m(42, 4, Kind.SWEEP, 20, 11, 6f, -90, 0))),
        new Attacks("jaula", 3, 3, "laugh_mad", 130, Special.NONE, join(ring(5, 4f, 60), m(56, 6, Kind.SLAM, 26, 8, 7f, 0, 0))),
        new Attacks("golpe_combinado", 3, 3, "prepare", 90, Special.ADVANCE, List.of(m(6, 1, Kind.THRUST, 22, 9, 6f, 60, 0), m(12, 2, Kind.THRUST, 22, 9, 6f, -60, 0), m(36, 0, Kind.SLAM, 20, 8, 7f, 0, 0))),
        new Attacks("falsa_caida", 3, 3, "false_fall", 100, Special.NONE, List.of(m(12, 5, Kind.AMBUSH, 24, 9, 7f, 180, 0), m(20, 6, Kind.AMBUSH, 24, 9, 7f, 70, 0))),
        new Attacks("ruptura", 3, 3, "rupture", 110, Special.ADVANCE, List.of(m(30, 1, Kind.CROSS, 20, 12, 7f, 90, 0), m(30, 2, Kind.CROSS, 20, 12, 7f, -90, 0), m(52, 0, Kind.CRUSH, 24, 14, 9f, 0, 0))),
        // ---- compartidos ----
        new Attacks("dominio_de_las_manos", 2, 4, "command", 140, Special.NONE, rain(6, 4, Kind.CRUSH, 7f, 7f)),
        new Attacks("mano_acechante", 2, 4, "", 40, Special.NONE, List.of(m(0, 6, Kind.CHASE, 24, 100, 4f, 180, 0))),
        new Attacks("convergencia", 3, 4, "command", 140, Special.NONE, join(ring(5, 6f, 30), m(50, 5, Kind.THRUST, 30, 9, 8f, 30, 0), m(50, 6, Kind.THRUST, 30, 9, 8f, -150, 0))),
        // ---- fase IV: arana ----
        new Attacks("embestida_aracnida", 4, 4, "charge_windup", 70, Special.CHARGE, List.of()),
        new Attacks("salto_depredador", 4, 4, "leap", 70, Special.LEAP, List.of()),
        new Attacks("escalada_y_descenso", 4, 4, "", 130, Special.CLIMB, List.of()),
        new Attacks("red_de_manos", 4, 4, "net", 150, Special.NONE, join(ring(6, 8f, 70), m(40, 6, Kind.CHASE, 24, 60, 5f, 0, 0))),
        new Attacks("persecucion_coordinada", 4, 4, "", 130, Special.ADVANCE, List.of(m(10, 1, Kind.SWEEP, 20, 11, 6f, 90, 0), m(40, 2, Kind.THRUST, 20, 9, 6f, -90, 0), m(70, 3, Kind.AMBUSH, 22, 9, 7f, 180, 0))),
        new Attacks("embestida_final", 4, 4, "charge_windup", 120, Special.FINAL_CHARGE, List.of(m(30, 1, Kind.CROSS, 20, 12, 7f, 90, 0), m(30, 2, Kind.CROSS, 20, 12, 7f, -90, 0)))
    );
}
