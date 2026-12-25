package com.mzcheckpoint.map;

import java.util.UUID;

import com.mzcheckpoint.leviathan.FinaleGeometry;
import com.mzcheckpoint.leviathan.FinaleState;
import com.mzcheckpoint.leviathan.FinaleState.Step;
import com.mzcheckpoint.leviathan.LeviathanHitboxes;

/** Automatic tests of the White Whale finale (pure logic, no Minecraft). Run: java -cp build com.mzcheckpoint.map.FinaleSim */
public final class FinaleSim {
    static int ok, fail;
    static void check(boolean c, String what) { if (c) ok++; else { fail++; System.out.println("FALLO: " + what); } }
    static FinaleState reload(FinaleState s) { return FinaleState.decode(s.encode()); }
    static FinaleState at(Step target) { FinaleState s = new FinaleState(); while (s.step() != target) s.advance(Step.values()[s.step().ordinal() + 1]); return s; }

    public static void main(String[] a) {
        // ---- transitions: only the successor, only once
        FinaleState s = new FinaleState();
        check(s.step() == Step.NONE, "empieza en NONE");
        check(!s.advance(Step.WOUNDED) && !s.advance(Step.DONE) && !s.advance(Step.NONE), "no se puede saltar de fase ni volver");
        for (Step t : Step.values()) { if (t == Step.NONE) continue; boolean first = s.advance(t); boolean again = s.advance(t); check(first && !again, "paso " + t + " una sola vez (duplicado rechazado)"); }
        check(s.step() == Step.DONE && !s.advance(Step.DONE), "DONE es final y permanente");

        // ---- phase thresholds are ordered 100 > 60 > 30 > 20 > 5 > 0
        check(0.70F > FinaleState.HP_EYE && FinaleState.HP_EYE > FinaleState.HP_INSIDE && FinaleState.HP_INSIDE > FinaleState.HP_FINAL && FinaleState.HP_FINAL > 0F, "umbrales 70>40>20>10>0");
        check(FinaleState.healthAfterCore(0) == FinaleState.HP_CORE_START && Math.abs(FinaleState.healthAfterValves(3) - FinaleState.HP_CORE_START) < 1e-6 && FinaleState.healthAfterValves(0) == FinaleState.HP_INSIDE, "tres valvulas rotas = 14%, nucleo sin golpes = 14%");
        check(Math.abs(FinaleState.healthAfterCore(FinaleState.CORE_HITS) - FinaleState.HP_FINAL) < 1e-6, "nucleo destruido = exactamente 10%");
        float prev = 1F; boolean mono = true; for (int h = 0; h <= FinaleState.CORE_HITS; h++) { float v = FinaleState.healthAfterCore(h); if (v > prev) mono = false; prev = v; }
        check(mono && FinaleState.healthAfterCore(999) == FinaleState.healthAfterCore(FinaleState.CORE_HITS) && FinaleState.healthAfterCore(-4) == FinaleState.HP_CORE_START, "salud decrece monotona y se acota");

        // ---- eye strike: one method, only in EYE, once
        s = at(Step.EYE);
        check(!s.setEye(0) && !s.setEye(4), "metodo de ojo invalido rechazado");
        check(s.setEye(FinaleState.EYE_RANGED) && !s.setEye(FinaleState.EYE_MELEE) && s.eyeMethod() == FinaleState.EYE_RANGED, "dos jugadores: solo cuenta el primer golpe al ojo");
        s = at(Step.NONE); check(!s.setEye(1), "ojo fuera de EYE ignorado");
        for (int m : new int[] {FinaleState.EYE_RANGED, FinaleState.EYE_MELEE, FinaleState.EYE_ASSISTED}) { FinaleState x = at(Step.EYE); x.setEye(m); x.advance(Step.EYE_HIT); x.advance(Step.WOUNDED); check(reload(x).eyeMethod() == m && reload(x).step() == Step.WOUNDED, "mismo resultado narrativo y persistente para el metodo " + m); }

        // ---- interior: valves then core
        s = at(Step.INSIDE);
        check(!s.coreExposed() && s.hitCore() == 0, "nucleo sellado no recibe dano");
        for (int v = 0; v < 3; v++) { for (int i = 1; i < FinaleState.VALVE_HITS; i++) check(s.hitValve(v) == 1, "golpe " + i + " valvula " + v); check(s.hitValve(v) == 2, "la valvula " + v + " se rompe"); check(s.hitValve(v) == 0, "valvula rota no cuenta de nuevo"); }
        check(s.coreExposed() && s.valvesDead() == 3, "3 valvulas rotas exponen el nucleo");
        check(s.hitValve(7) == 0 && s.hitValve(-1) == 0, "valvula inexistente ignorada");
        FinaleState mid = reload(s);
        check(mid.coreExposed() && mid.step() == Step.INSIDE, "reinicio del servidor con el nucleo expuesto: se conserva");
        int r = 0; for (int i = 0; i < FinaleState.CORE_HITS + 5; i++) r = s.hitCore();
        check(s.coreDead() && s.coreHits() == FinaleState.CORE_HITS && r == 0, "golpes de mas al nucleo no pasan del limite");
        FinaleState t2 = at(Step.INSIDE); for (int v = 0; v < 3; v++) for (int i = 0; i < 5; i++) t2.hitValve(v); int last = 0; for (int i = 0; i < FinaleState.CORE_HITS; i++) last = t2.hitCore(); check(last == 2, "el ultimo golpe destruye el nucleo (resultado 2)");
        FinaleState out = at(Step.WOUNDED); check(out.hitValve(0) == 0 && out.hitCore() == 0, "atacar el interior fuera de la fase INSIDE no hace nada (no se salta la mecanica)");

        // ---- wedge
        s = at(Step.INSIDE); check(!s.grantWedge(), "no hay cuña antes de salir del interior");
        s.advance(Step.EXIT); check(s.grantWedge() && !s.grantWedge() && s.wedgeUsable(), "cuña se otorga una sola vez");
        check(!s.placeWedge(), "no se puede colocar fuera del arbol (paso TREE)");
        s.advance(Step.TREE); FinaleState viaFile = reload(s);
        check(viaFile.wedge() == FinaleState.WEDGE_GIVEN && viaFile.wedgeUsable(), "cuña persiste tras reinicio");
        check(s.placeWedge() && s.step() == Step.OVERLOAD && !s.placeWedge() && !s.wedgeUsable() && s.rootsDone() == FinaleState.ROOTS, "colocar la cuña (salto admin): TREE->OVERLOAD una sola vez");
        { FinaleState f = new FinaleState(); for (Step x : new Step[] {Step.EYE, Step.EYE_HIT, Step.WOUNDED, Step.ENTRY, Step.INSIDE, Step.EXIT, Step.TREE}) f.advance(x);
          f.grantWedge();
          boolean ok = f.placeRoot(2) && !f.placeRoot(2) && f.step() == Step.TREE && f.rootsDone() == 1 && f.rootDone(2) && f.wedgeUsable();
          ok &= f.placeRoot(0) && f.placeRoot(1) && f.step() == Step.TREE && !f.placeRoot(7) && !f.placeRoot(-1);
          ok &= f.placeRoot(3) && f.step() == Step.OVERLOAD && f.wedge() == FinaleState.WEDGE_PLACED && !f.placeRoot(3) && f.rootsDone() == 4;
          check(ok, "4 raices: cada una una sola vez, la cuarta pasa a OVERLOAD");
          FinaleState g2 = FinaleState.decode(f.encode()); check(g2.step() == Step.OVERLOAD && g2.rootsDone() == 4, "persistencia de raices en OVERLOAD");
          FinaleState h = new FinaleState(); for (Step x : new Step[] {Step.EYE, Step.EYE_HIT, Step.WOUNDED, Step.ENTRY, Step.INSIDE, Step.EXIT, Step.TREE}) h.advance(x); h.grantWedge(); h.placeRoot(1); h.placeRoot(3);
          FinaleState h2 = FinaleState.decode(h.encode()); check(h2.step() == Step.TREE && h2.rootDone(1) && h2.rootDone(3) && !h2.rootDone(0) && h2.rootsDone() == 2, "raices parciales sobreviven a guardar/cargar");
          check(FinaleState.decode("v=1\nstep=QTE\neye=3\nwedge=2\ncore=24\nbuilt=true\nvalves=5,5,5\nmembers=\n").step() == Step.OVERLOAD, "partidas viejas con QTE pasan a OVERLOAD"); }
        s.advance(Step.FALL); check(reload(s).wedge() == FinaleState.WEDGE_PLACED && reload(s).step() == Step.FALL, "caida: cuña colocada persiste");

        // ---- persistence of every step + hostile files
        for (Step t : Step.values()) { FinaleState x = at(t); x.addMember(UUID.nameUUIDFromBytes(t.name().getBytes())); check(reload(x).step() == t && reload(x).members().size() == 1, "persistencia paso " + t); }
        check(FinaleState.decode(null).step() == Step.NONE && FinaleState.decode("").step() == Step.NONE && FinaleState.decode("basura\u0000\n=").step() == Step.NONE && FinaleState.decode("step=INEXISTENTE").step() == Step.NONE, "archivo corrupto = NONE (nunca un paso posterior)");
        FinaleState hack = FinaleState.decode("step=WOUNDED\ncore=24\nvalves=5,5,5\nwedge=2\neye=3");
        check(hack.coreHits() == 0 && hack.valvesDead() == 0 && hack.wedge() == 0, "archivo editado a mano no adelanta mecanicas de pasos futuros");
        FinaleState big = FinaleState.decode("step=INSIDE\ncore=99999\nvalves=-3,77,2");
        check(big.coreHits() == FinaleState.CORE_HITS && big.valveDead(1) && !big.valveDead(0), "valores fuera de rango se acotan");
        FinaleState mem = new FinaleState(); for (int i = 0; i < 40; i++) mem.addMember(UUID.randomUUID()); check(mem.members().size() == FinaleState.MAX_MEMBERS, "lista de participantes acotada");
        FinaleState d = at(Step.ENTRY); d.markBuilt(); check(reload(d).built(), "interior construido persiste"); d.clearBuilt(); check(!reload(d).built(), "desmontaje persiste");
        FinaleState dirty = new FinaleState(); dirty.advance(Step.EYE); check(dirty.dirty(), "cambio marca sucio"); dirty.clean(); check(!dirty.dirty(), "guardado limpia"); dirty.advance(Step.EYE); check(!dirty.dirty(), "repeticion no ensucia (sin guardados extra)");
        // disconnect/death: state never depends on who is online
        FinaleState dc = at(Step.INSIDE); String before = dc.encode(); check(FinaleState.decode(before).encode().equals(before), "codificacion estable (ida y vuelta identica)");

        // ---- geometry
        FinaleGeometry g = new FinaleGeometry(270, 250, -1230);
        int[] e = g.entry(), k = g.core();
        check(g.inHollow(e[0], e[1], e[2]) && g.inHollow(e[0], e[1] + 1, e[2]) && g.contains(e[0], e[1], e[2]), "entrada: dos bloques de aire dentro de la camara");
        check(g.inHollow(k[0], k[1] + 2, k[2]) && g.inCore(k[0], k[1], k[2]) && !g.inCore(k[0] + 2, k[1], k[2]), "nucleo dentro de la camara, cluster 3x3x3");
        for (int i = 0; i < 3; i++) { int[] v = g.valve(i); check(g.contains(v[0], v[1], v[2]) && g.valveAt(v[0], v[1], v[2]) == i, "valvula " + i + " identificable");
            for (int j = 0; j < 3; j++) if (i != j) { int[] w = g.valve(j); check(Math.abs(v[0] - w[0]) + Math.abs(v[2] - w[2]) > 20, "valvulas " + i + "/" + j + " separadas"); } }
        check(g.valveAt(k[0], k[1], k[2]) == -1, "el nucleo no es una valvula");
        check(!g.contains(152, 100, -1288) && !g.contains(270, 120, -1230) && !g.contains(-300, 80, -1150), "la camara no cubre el arbol, ni el santuario ni el suelo bajo ella");
        int cnt = 0; for (int x = g.minX(); x <= g.maxX(); x++) for (int y = g.minY(); y <= g.maxY(); y++) for (int z = g.minZ(); z <= g.maxZ(); z++) if (g.inOuter(x, y, z)) cnt++;
        check(cnt > 20000 && cnt < 120000, "tamaño de la camara razonable (" + cnt + " bloques)");
        boolean inStatueBox = g.minX() >= 109 && g.maxX() <= 335 && g.minZ() >= -1350 && g.maxZ() <= -1111 && g.minY() >= 206 && g.maxY() <= 304;
        check(inStatueBox && g.maxX() < 340 && !(g.minX() <= MapTree.X1 && g.maxX() >= MapTree.X0 && g.minZ() <= MapTree.Z1 && g.maxZ() >= MapTree.Z0 && g.minY() <= MapTree.Y1), "camara del mapa: dentro de la caja de la estatua limpiada y fuera de la caja del arbol");
        int hollow = 0, onFloor = 0; for (int x = g.minX(); x <= g.maxX(); x++) for (int z = g.minZ(); z <= g.maxZ(); z++) { if (g.inHollow(x, g.floorTop() + 1, z)) hollow++; if (g.inOuter(x, g.floorTop(), z)) onFloor++; }
        check(hollow > 500 && onFloor >= hollow, "hay suelo bajo todo el hueco");

        // ---- tree geometry constants
        check(MapTree.STUMP_TOP_Y > MapTree.BASE_Y && MapTree.STUMP_TOP_Y < MapTree.TRUNK_TOP_Y, "tocon entre la base y el tronco");

        // ---- eye geometry (derived from the real hitbox slices)
        double min = 1e9, max = -1e9; int heads = 0;
        for (LeviathanHitboxes.Slice sl : LeviathanHitboxes.slices()) if (sl.zone() == LeviathanHitboxes.HEAD) { heads++; min = Math.min(min, sl.cz()); max = Math.max(max, sl.cz()); }
        check(heads >= 3 && max > min, "la cabeza tiene varias secciones para ubicar el ojo (" + heads + ")");
        TreeOwnershipSim.run();
        StoreSim.run();
        ok += TreeOwnershipSim.ok + StoreSim.ok; fail += TreeOwnershipSim.fail + StoreSim.fail;
        System.out.println("FinaleSim: " + ok + " ok, " + fail + " fallos");
        if (fail > 0) System.exit(1);
    }
}
