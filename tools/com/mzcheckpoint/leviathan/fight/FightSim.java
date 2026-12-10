package com.mzcheckpoint.leviathan.fight;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Pure checks of the attack framework: planner odds and memory, durations, response window, state encoding/corruption/recovery. No Minecraft. */
public final class FightSim {
    static int n, bad;
    static void ok(boolean c, String m) { n++; if (!c) { bad++; System.out.println("FALLA: " + m); } }

    /** Same table as the stage-1 attacks (parity with the old machine). */
    static List<AttackDef> defs() {
        List<AttackDef> l = new ArrayList<>();
        l.add(AttackDef.of("charge").weight(Role.ORIGINAL, 1, 1, 3).weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 4).weight(Role.CLONE_B, 2, 2, 2).far(1.5).build());
        l.add(AttackDef.of("bite").weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 1).far(0.5).build());
        l.add(AttackDef.of("sky_beam").weight(Role.ORIGINAL, 1, 3, 3).above(0.3).build());
        l.add(AttackDef.of("flyby").weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2).weight(Role.CLONE_A, 2, 2, 1).weight(Role.CLONE_B, 2, 2, 3).far(1.5).build());
        l.add(AttackDef.of("low").weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 3).build());
        return l;
    }

    public static void main(String[] a) throws Exception {
        List<AttackDef> d = defs();
        // memory: never the same twice in a row, many samples
        Random r = new Random(7); AttackPlanner.Memory m = new AttackPlanner.Memory(); String prev = "";
        int[] cnt = new int[d.size()]; boolean rep = false;
        for (int i = 0; i < 20000; i++) {
            AttackDef x = AttackPlanner.pick(d, new AttackPlanner.Situation(1, Role.ORIGINAL, 50, 0), m, r);
            if (x == null) { ok(false, "phase 1 devuelve null"); break; }
            if (x.id.equals(prev)) rep = true; prev = x.id; m.remember(x.id); cnt[d.indexOf(x)]++;
        }
        ok(!rep, "repite el mismo ataque dos veces seguidas");
        ok(cnt[4] == 0, "fase 1 no debe usar 'low' (peso 0)");
        ok(cnt[0] > 0 && cnt[1] > 0 && cnt[2] > 0 && cnt[3] > 0, "fase 1 usa los 4 ataques");
        // phase 2 original: only the beam, but never twice in a row -> after one it returns null (caller waits), never another attack
        m = new AttackPlanner.Memory();
        AttackDef o = AttackPlanner.pick(d, new AttackPlanner.Situation(2, Role.ORIGINAL, 50, 0), m, r);
        ok(o != null && o.id.equals("sky_beam") || o == null, "fase 2 original solo puede usar sky_beam");
        m = new AttackPlanner.Memory(); m.remember("sky_beam"); m.remember("sky_beam");
        AttackDef again = AttackPlanner.pick(d, new AttackPlanner.Situation(2, Role.ORIGINAL, 50, 0), m, r);
        ok(again != null && again.id.equals("sky_beam"), "fase 2: la original repite el rayo (unica opcion) en vez de quedarse sin atacar");
        ok(AttackPlanner.pick(d, new AttackPlanner.Situation(2, Role.CLONE_A, 50, 0), m, r) != null, "clon A siempre tiene ataque");
        // clone: beam is never allowed
        boolean beam = false; m = new AttackPlanner.Memory();
        for (int i = 0; i < 5000; i++) { AttackDef x = AttackPlanner.pick(d, new AttackPlanner.Situation(2, i % 2 == 0 ? Role.CLONE_A : Role.CLONE_B, 40, 0), m, r); if (x != null) { if (x.id.equals("sky_beam")) beam = true; m.remember(x.id); } }
        ok(!beam, "un clon uso el rayo");
        // far bias: charge more likely, bite less
        int[] near = new int[2], far = new int[2];
        for (int i = 0; i < 40000; i++) {
            AttackDef x = AttackPlanner.pick(d, new AttackPlanner.Situation(1, Role.ORIGINAL, 10, 0), new AttackPlanner.Memory(), r); if (x.id.equals("charge")) near[0]++; if (x.id.equals("bite")) near[1]++;
            x = AttackPlanner.pick(d, new AttackPlanner.Situation(1, Role.ORIGINAL, 150, 0), new AttackPlanner.Memory(), r); if (x.id.equals("charge")) far[0]++; if (x.id.equals("bite")) far[1]++;
        }
        ok(far[0] > near[0] * 1.2 && far[1] < near[1] * 0.7, "sesgo de distancia lejana");
        // player high above: beam damped
        int hi = 0, lo = 0;
        for (int i = 0; i < 40000; i++) {
            if (AttackPlanner.pick(d, new AttackPlanner.Situation(1, Role.ORIGINAL, 10, 20), new AttackPlanner.Memory(), r).id.equals("sky_beam")) hi++;
            if (AttackPlanner.pick(d, new AttackPlanner.Situation(1, Role.ORIGINAL, 10, 0), new AttackPlanner.Memory(), r).id.equals("sky_beam")) lo++;
        }
        ok(hi < lo * 0.6, "rayo atenuado con el jugador muy arriba");
        // last2 damping
        m = new AttackPlanner.Memory(); m.remember("charge"); m.remember("bite");
        int c2 = 0; for (int i = 0; i < 30000; i++) if (AttackPlanner.pick(d, new AttackPlanner.Situation(1, Role.ORIGINAL, 10, 0), m, r).id.equals("charge")) c2++;
        double f2 = c2 / 30000.0; ok(f2 > 0.17 && f2 < 0.22, "el penultimo ataque se atenua (x0.4): esperado 1.2/6.2=0.194, obtenido " + f2);
        ok(AttackPlanner.pick(new ArrayList<>(), new AttackPlanner.Situation(1, Role.ORIGINAL, 0, 0), new AttackPlanner.Memory(), r) == null, "lista vacia -> null");
        ok(d.get(0).weight(Role.ORIGINAL, 0) == 0 && d.get(0).weight(Role.ORIGINAL, 6) == 0, "fase fuera de rango -> peso 0");

        // timings and response window
        AttackDef t = AttackDef.of("test").telegraph(50, 0.7).recovery(70, 45).window(10, 30, 1.25).build();
        ok(t.telegraphLen(false) == 50 && t.telegraphLen(true) == 35, "telegraph normal/agresivo");
        ok(t.recoveryLen(false) == 70 && t.recoveryLen(true) == 45, "recuperacion normal/agresiva");
        ok(!t.inWindow(9) && t.inWindow(10) && t.inWindow(29) && !t.inWindow(30), "ventana de respuesta [10,30)");
        ok(AttackDef.of("beam").telegraph(70, 1.0).build().telegraphLen(true) == 70, "el rayo mantiene su aviso aun herida");
        boolean threw = false; try { AttackDef.of("Mal Id"); } catch (IllegalArgumentException e) { threw = true; } ok(threw, "id invalido rechazado");

        // state encode / parse
        EncounterState s = new EncounterState(); s.setPhase(3); s.setMemory("charge", "sky_beam"); UUID u = UUID.randomUUID(); s.setOriginal(u);
        EncounterState p = EncounterState.parseStrict(s.encode());
        ok(p != null && p.phase() == 3 && p.last().equals("charge") && p.last2().equals("sky_beam") && u.equals(p.original()), "ida y vuelta del estado");
        EncounterState f = EncounterState.parseStrict(new EncounterState().encode());
        ok(f != null && f.phase() == 1 && f.original() == null && f.last().isEmpty(), "estado vacio valido");
        String enc = s.encode();
        ok(EncounterState.parseStrict(enc.replace("phase=3", "phase=4")) == null, "CRC detecta cambio");
        ok(EncounterState.parseStrict(enc.substring(0, enc.length() - 6)) == null, "CRC detecta truncado");
        ok(EncounterState.parseStrict("") == null && EncounterState.parseStrict(null) == null && EncounterState.parseStrict("basura\n") == null, "basura rechazada");
        ok(EncounterState.parseStrict(enc + enc) == null, "duplicado rechazado");
        boolean t2 = false; try { new EncounterState().setPhase(6); } catch (IllegalArgumentException e) { t2 = true; } ok(t2, "fase 6 rechazada");

        // store: fresh, ok, backup recovery, corrupt
        Path dir = Files.createTempDirectory("enc");
        ok(EncounterStore.load(dir).status() == EncounterStore.Status.FRESH, "sin archivos -> FRESH");
        EncounterStore.save(dir, s);
        ok(EncounterStore.load(dir).status() == EncounterStore.Status.OK && EncounterStore.load(dir).state().phase() == 3, "guardar y leer");
        EncounterState s2 = new EncounterState(); s2.setPhase(4); EncounterStore.save(dir, s2);
        ok(Files.exists(dir.resolve(EncounterStore.BAK)), "se crea el respaldo");
        Files.writeString(dir.resolve(EncounterStore.MAIN), "corrupto");
        EncounterStore.Loaded l = EncounterStore.load(dir);
        ok(l.status() == EncounterStore.Status.RECOVERED && l.state().phase() == 3, "recupera del respaldo valido (fase previa)");
        ok(Files.exists(dir.resolve("encounter.txt.corrupt-1")), "el archivo corrupto se conserva");
        Files.writeString(dir.resolve(EncounterStore.BAK), "x");
        ok(EncounterStore.load(dir).status() == EncounterStore.Status.CORRUPT && EncounterStore.load(dir).state().phase() == 1, "todo corrupto -> estado nuevo, sin bloquear");
        ok(!Files.exists(dir.resolve(EncounterStore.TMP)), "no queda .tmp");

        System.out.println((bad == 0 ? "OK " : "FALLO ") + n + " comprobaciones, " + bad + " fallos");
        if (bad != 0) System.exit(1);
    }
}
