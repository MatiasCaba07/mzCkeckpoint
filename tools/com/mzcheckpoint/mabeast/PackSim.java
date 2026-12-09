package com.mzcheckpoint.mabeast;

import java.util.*;

import com.mzcheckpoint.mabeast.PackLogic.*;

/** Pure tests of PackLogic: leader brain, election, reinforcement pacing and caps, retreat despawn. Run: javac MabeastRules PackLogic PackSim. */
public class PackSim {
    static int ok = 0, fails = 0;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }
    static UUID u(long n) { return new UUID(0, n); }

    public static void main(String[] a) {
        // ---- leader brain
        check(PackLogic.next(LeaderState.OBSERVE, 20, 0, 0, true) == LeaderState.OBSERVE, "observa a distancia");
        check(PackLogic.next(LeaderState.OBSERVE, 9.9, 0, 0, true) == LeaderState.FLEE, "huye si el jugador se acerca (<10)");
        check(PackLogic.next(LeaderState.OBSERVE, 10, 0, 0, true) == LeaderState.OBSERVE, "justo en el umbral aun observa");
        check(PackLogic.next(LeaderState.FLEE, 12, 0, 0, true) == LeaderState.FLEE, "sigue huyendo hasta distancia segura");
        check(PackLogic.next(LeaderState.FLEE, 18, 0, 0, true) == LeaderState.OBSERVE, "recupera distancia -> observa");
        check(PackLogic.next(LeaderState.FLEE, 4, PackLogic.CORNER_NO_ROUTE, 0, false) == LeaderState.DESPERATE, "sin ruta tras varios intentos -> desesperado");
        check(PackLogic.next(LeaderState.FLEE, 4, PackLogic.CORNER_NO_ROUTE - 1, 0, false) == LeaderState.FLEE, "uno o dos fallos no bastan");
        check(PackLogic.next(LeaderState.FLEE, 5, 0, PackLogic.CORNER_CLOSE_TICKS, true) == LeaderState.DESPERATE, "jugador pegado y sin ganar distancia -> desesperado");
        check(PackLogic.next(LeaderState.FLEE, 9, 0, PackLogic.CORNER_CLOSE_TICKS, true) == LeaderState.FLEE, "a 9 bloques (>6) el tiempo cerca no acorrala");
        check(PackLogic.next(LeaderState.OBSERVE, 30, 99, 999, false) == LeaderState.OBSERVE, "los contadores no importan si no esta huyendo");
        check(PackLogic.next(LeaderState.DESPERATE, 5, 0, 0, true) == LeaderState.DESPERATE, "desesperado sigue peleando si el jugador esta encima");
        check(PackLogic.next(LeaderState.DESPERATE, 20, 0, 0, false) == LeaderState.DESPERATE, "lejos pero sin ruta: aun desesperado");
        check(PackLogic.next(LeaderState.DESPERATE, 20, 0, 0, true) == LeaderState.OBSERVE, "escapo con ruta libre -> vuelve a observar");
        // a hit alone never makes him desperate: the brain has no 'was hit' input; walk a full chase to prove it
        LeaderState s = LeaderState.OBSERVE; int noRoute = 0, close = 0; double d = 20;
        for (int t = 0; t < 200; t++) { d -= 0.2; s = PackLogic.next(s, d, noRoute, close, true); if (s == LeaderState.FLEE) { d += 0.35; } }
        check(s != LeaderState.DESPERATE, "perseguido en campo abierto ganando distancia nunca se acorrala");
        // cornered chase: the player stays on top of him
        s = LeaderState.OBSERVE; close = 0; noRoute = 0; d = 8; int desperateAt = -1;
        for (int t = 0; t < 400 && desperateAt < 0; t++) { s = PackLogic.next(s, d, noRoute, close, false); if (s == LeaderState.FLEE) close += 5; if (s == LeaderState.DESPERATE) desperateAt = t; d = 5; }
        check(desperateAt >= 0 && desperateAt <= 30, "acorralado entra en desesperado en <= 30 decisiones: " + desperateAt);
        // ---- election: exactly one leader per group
        List<UUID> g = List.of(u(5), u(2), u(9), u(7));
        int leaders = 0; for (UUID me : g) { List<UUID> others = new ArrayList<>(g); others.remove(me); if (PackLogic.elect(me, false, others) == Election.BECOME_LEADER) leaders++; }
        check(leaders == 1, "un unico lider por grupo sin lider: " + leaders);
        for (UUID me : g) check(PackLogic.elect(me, true, g) == Election.JOIN, "si hay lider cerca, se unen");
        check(PackLogic.elect(u(1), false, List.of()) == Election.WAIT, "un lobo solo no forma manada");
        check(PackLogic.mustAbdicate(u(9), List.of(u(2))) && !PackLogic.mustAbdicate(u(2), List.of(u(9))), "de dos lideres cerca abdica el de UUID mayor");
        check(!PackLogic.mustAbdicate(u(2), List.of()), "un lider solo no abdica");
        // ---- reinforcements: pacing and caps over a long hunt
        int alive = 0, calls = 0, maxAlive = 0; int since = 0; int near = 4;
        for (int t = 0; t < 20 * 60 * 10; t++) {
            since++;
            if (t % 900 == 0 && alive > 0) { alive--; near--; }            // the player kills one every 45 s
            if (PackLogic.reinforceDue(since, alive, near)) { int n = PackLogic.reinforceCount(alive, near); alive += n; near += n; since = 0; calls++; }
            maxAlive = Math.max(maxAlive, alive);
        }
        check(maxAlive <= PackLogic.MAX_REINFORCEMENTS, "nunca mas de 8 refuerzos vivos: " + maxAlive);
        check(calls >= 10 && calls <= 24, "llamadas cada ~25 s durante 10 min (con bajas): " + calls);
        check(!PackLogic.reinforceDue(PackLogic.REINFORCE_INTERVAL - 1, 0, 0), "no antes del cooldown");
        check(!PackLogic.reinforceDue(9999, PackLogic.MAX_REINFORCEMENTS, 0), "tope de refuerzos");
        check(!PackLogic.reinforceDue(9999, 0, PackLogic.NEAR_CAP), "tope de poblacion cerca del jugador (incluye los naturales)");
        check(PackLogic.reinforceCount(7, 0) == 1 && PackLogic.reinforceCount(0, PackLogic.NEAR_CAP - 1) == 1 && PackLogic.reinforceCount(8, 0) == 0, "el lote respeta ambos topes");
        // ---- retreat despawn
        check(!PackLogic.mayDespawn(39.9, false, 999), "no despawnea a menos de 40 bloques");
        check(!PackLogic.mayDespawn(60, true, 999), "nunca mientras un jugador lo ve");
        check(!PackLogic.mayDespawn(60, false, 59), "hace falta ~3 s fuera de vista");
        check(PackLogic.mayDespawn(40, false, 60), "lejos + 3 s oculto -> despawn controlado");
        check(PackLogic.RETREAT_HIDDEN_TICKS == 60 && PackLogic.RETREAT_DISTANCE == 40, "valores de referencia del encargo");
        check(PackLogic.FLEE_TRIGGER == 10 && PackLogic.FLEE_MIN == 25 && PackLogic.FLEE_MAX == 30 && PackLogic.REINFORCE_INTERVAL == 500 && PackLogic.SPAWN_MIN == 18 && PackLogic.SPAWN_MAX == 28, "constantes del encargo");
        System.out.println("PackSim: ok=" + ok + " fallas=" + fails);
        System.exit(fails == 0 ? 0 : 1);
    }
}
