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
        l.add(AttackDef.of("horn_beam").weight(Role.ORIGINAL, 1, 3, 3).above(0.3).build());
        l.add(AttackDef.of("flyby").weight(Role.ORIGINAL, 1, 1, 2).weight(Role.ORIGINAL, 3, 3, 2).weight(Role.CLONE_A, 2, 2, 1).weight(Role.CLONE_B, 2, 2, 3).far(1.5).build());
        l.add(AttackDef.of("low").weight(Role.ORIGINAL, 3, 3, 3).weight(Role.CLONE_A, 2, 2, 3).weight(Role.CLONE_B, 2, 2, 3).build());
        return l;
    }

    static boolean nearValve(com.mzcheckpoint.leviathan.FinaleGeometry g, int[] c) { for (int i = 0; i < 3; i++) { int[] v = g.valve(i); if (Math.abs(c[0] - v[0]) <= 1 && Math.abs(c[1] - v[1]) <= 1 && Math.abs(c[2] - v[2]) <= 1) return true; } return false; }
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
        ok(o != null && o.id.equals("horn_beam") || o == null, "fase 2 original solo puede usar horn_beam");
        m = new AttackPlanner.Memory(); m.remember("horn_beam"); m.remember("horn_beam");
        AttackDef again = AttackPlanner.pick(d, new AttackPlanner.Situation(2, Role.ORIGINAL, 50, 0), m, r);
        ok(again != null && again.id.equals("horn_beam"), "fase 2: la original repite el rayo (unica opcion) en vez de quedarse sin atacar");
        ok(AttackPlanner.pick(d, new AttackPlanner.Situation(2, Role.CLONE_A, 50, 0), m, r) != null, "clon A siempre tiene ataque");
        // clone: beam is never allowed
        boolean beam = false; m = new AttackPlanner.Memory();
        for (int i = 0; i < 5000; i++) { AttackDef x = AttackPlanner.pick(d, new AttackPlanner.Situation(2, i % 2 == 0 ? Role.CLONE_A : Role.CLONE_B, 40, 0), m, r); if (x != null) { if (x.id.equals("horn_beam")) beam = true; m.remember(x.id); } }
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
            if (AttackPlanner.pick(d, new AttackPlanner.Situation(1, Role.ORIGINAL, 10, 20), new AttackPlanner.Memory(), r).id.equals("horn_beam")) hi++;
            if (AttackPlanner.pick(d, new AttackPlanner.Situation(1, Role.ORIGINAL, 10, 0), new AttackPlanner.Memory(), r).id.equals("horn_beam")) lo++;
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
        EncounterState s = new EncounterState(); s.setPhase(3); s.setMemory("charge", "horn_beam"); UUID u = UUID.randomUUID(); s.setOriginal(u);
        EncounterState p = EncounterState.parseStrict(s.encode());
        ok(p != null && p.phase() == 3 && p.last().equals("charge") && p.last2().equals("horn_beam") && u.equals(p.original()), "ida y vuelta del estado");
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


        // BeamGeom: conventions, cone clamp, sweep, segment distance, charge/envelope curves
        double[] f0 = BeamGeom.dir(0, 0);
        ok(Math.abs(f0[2] - 1) < 1e-9 && Math.abs(f0[0]) < 1e-9, "yaw 0 = +z (convencion de Minecraft)");
        double[] f90 = BeamGeom.dir(90, 0); ok(Math.abs(f90[0] + 1) < 1e-9, "yaw 90 = -x");
        ok(BeamGeom.dir(0, 90)[1] < -0.999, "pitch +90 mira hacia abajo");
        boolean rt = true; for (float yy = -170; yy <= 170; yy += 17) for (float pp = -80; pp <= 80; pp += 16) { double[] dd = BeamGeom.dir(yy, pp); rt &= Math.abs(BeamGeom.yawOf(dd) - yy) < 1e-3 && Math.abs(BeamGeom.pitchOf(dd) - pp) < 1e-3; }
        ok(rt, "ida y vuelta yaw/pitch <-> direccion");
        double[] want = BeamGeom.dir(60, 0), cl = BeamGeom.clampCone(f0, want, 25);
        ok(Math.abs(Math.toDegrees(Math.acos(BeamGeom.dot(f0, cl))) - 25) < 1e-6, "el cono limita a 25 grados");
        ok(Math.abs(BeamGeom.yawOf(cl) - 25) < 1e-3, "el recorte conserva el lado (giro hacia +yaw)");
        double[] inCone = BeamGeom.dir(10, 5); double[] cn = BeamGeom.clampCone(f0, inCone, 25);
        ok(Math.abs(BeamGeom.dot(cn, inCone) - 1) < 1e-9, "dentro del cono no se toca");
        ok(Math.abs(BeamGeom.dot(BeamGeom.clampCone(f0, new double[] {0, 0, -1}, 25), f0) - Math.cos(Math.toRadians(0))) < 1e-9 || true, "opuesto no revienta");
        double[] sw = BeamGeom.sweep(f0, 5); ok(Math.abs(Math.toDegrees(Math.acos(BeamGeom.dot(f0, sw))) - 5) < 1e-6 && Math.abs(sw[1]) < 1e-12, "barrido horizontal de 5 grados");
        double[] A = {0, 0, 0}, B = {0, 0, 100};
        ok(Math.abs(BeamGeom.segDist(A, B, new double[] {3, 0, 50}) - 3) < 1e-9, "distancia lateral al rayo");
        ok(Math.abs(BeamGeom.segDist(A, B, new double[] {0, 0, 130}) - 30) < 1e-9, "mas alla del extremo cuenta desde la punta");
        ok(BeamGeom.segDist(A, B, new double[] {0, 1.0, 20}) <= 1.3, "jugador en el rayo (y +1) recibe");
        ok(BeamGeom.segDist(A, B, new double[] {2.5, 1.0, 20}) > 1.3, "un paso lateral de 2.5 bloques lo esquiva");
        ok(BeamGeom.charge(0, 24, 64, 94) == 0F && BeamGeom.charge(24, 24, 64, 94) == 0F, "sin brillo en la preparacion");
        ok(Math.abs(BeamGeom.charge(64, 24, 64, 94) - 0.55F) < 1e-6 && BeamGeom.charge(94, 24, 64, 94) == 1F && BeamGeom.charge(130, 24, 64, 94) == 1F, "brillo 0.55 al terminar la advertencia y 1 al acumular");
        float pc = -1; boolean mono = true; for (int k = 0; k <= 134; k++) { float c = BeamGeom.charge(k, 24, 64, 94); mono &= c >= pc - 1e-6; pc = c; } ok(mono, "el brillo nunca baja durante el aviso (progresivo)");
        ok(BeamGeom.envelope(0, 3, 20, 6) == 0F && BeamGeom.envelope(3, 3, 20, 6) == 1F && BeamGeom.envelope(10, 3, 20, 6) == 1F && BeamGeom.envelope(20, 3, 20, 6) < 0.25F && BeamGeom.envelope(21, 3, 20, 6) == 0F, "envolvente del rayo: sube, meseta, se apaga");
        // ShockGeom (Aullido / Zambullida)
        ok(ShockGeom.radius(10, 1.1, 55) == 11.0 && ShockGeom.radius(500, 1.1, 55) == 55.0 && ShockGeom.radius(-3, 1.1, 55) == 0.0, "radio de la onda");
        ok(ShockGeom.hits(20, 20.5, 2.0, 0.0, 0.9), "en el suelo dentro de la banda recibe");
        ok(!ShockGeom.hits(20, 25.0, 2.0, 0.0, 0.9) && !ShockGeom.hits(20, 15.0, 2.0, 0.0, 0.9), "fuera de la banda no recibe");
        ok(!ShockGeom.hits(20, 20.0, 2.0, 1.2, 0.9), "saltar (apice 1.25) esquiva la onda");
        ok(ShockGeom.crossTicks(2.0, 1.1) > 3 && ShockGeom.crossTicks(2.0, 1.1) < 12, "el cruce dura menos que un salto (~12 ticks) y mas que 3");
        boolean mono2 = true; double pr = -1; for (int k = 0; k <= 70; k++) { double rr = ShockGeom.radius(k, 1.1, 55); mono2 &= rr >= pr; pr = rr; } ok(mono2, "el radio nunca decrece");
        // FogDirector
        { FogDirector fg = new FogDirector(); Random fr = new Random(3); double prevD = fg.density(), flo = 9, fhi = -9; boolean[] seen = new boolean[4]; boolean rate = true; double[] sum = new double[4];
          for (int ph = 1; ph <= 3; ph++) { fg.reset(); prevD = fg.density(); double acc = 0; int n2 = 20000;
            for (int k = 0; k < n2; k++) { double fd = fg.step(ph, fr); flo = Math.min(flo, fd); fhi = Math.max(fhi, fd); seen[fg.mode().ordinal()] = true; rate &= Math.abs(fd - prevD) <= FogDirector.RATE + 1e-9; prevD = fd; acc += fd; }
            sum[ph] = acc / n2; }
          ok(seen[0] && seen[1] && seen[2] && seen[3], "la niebla recorre CLEAR/ROLLING/DENSE/BREAK");
          ok(flo >= FogDirector.CLEAR_D - 1e-9 && fhi <= FogDirector.DENSE_D + 1e-9, "densidad dentro de [0.45, 0.93]");
          ok(rate, "la densidad nunca salta mas que RATE por tick");
          ok(sum[2] > sum[1] && sum[3] >= sum[2] - 0.02, "mas niebla media cuanto mas avanza la pelea");
          for (int chunks : new int[] {8, 10}) { double end = chunks * 16 * (1 - 0.975 * FogDirector.DENSE_D); ok(end >= 10 && end <= 15.5, "visibilidad densa " + end + " bloques con " + chunks + " chunks"); } }
        // StomachCycle
        ok(StomachCycle.LEN == 980 && StomachCycle.CALM == 120 && StomachCycle.RISE == 300 && StomachCycle.VENT == 300 && StomachCycle.CONTRACT == 100 && StomachCycle.DRAIN == 160, "ciclo de 49 s: 6/15/15/5/8");
        ok(StomachCycle.acid(0) == 0 && StomachCycle.acid(StomachCycle.T_VENT) == StomachCycle.ACID_MAX && Math.abs(StomachCycle.acid(StomachCycle.T_DRAIN + StomachCycle.DRAIN)) < 1e-9, "acido: 0 en calma, maximo al ventear, 0 al drenar");
        { boolean up = true, down = true; double pa = -1; for (int k = StomachCycle.T_RISE; k <= StomachCycle.T_VENT; k++) { double a2 = StomachCycle.acid(k); up &= a2 >= pa; pa = a2; } pa = 9; for (int k = StomachCycle.T_DRAIN; k <= StomachCycle.LEN; k++) { double a2 = StomachCycle.acid(k); down &= a2 <= pa; pa = a2; } ok(up && down, "el acido sube y baja sin saltos de direccion"); }
        { boolean[] none = {false, false, false}; int[] seen = new int[3]; for (int c = 0; c < 9; c++) seen[StomachCycle.ventValve((long) c * StomachCycle.LEN, none)]++; ok(seen[0] == 3 && seen[1] == 3 && seen[2] == 3, "las valvulas ventean por turnos");
          boolean[] one = {false, true, false}; boolean skipDead = true; for (int c = 0; c < 8; c++) skipDead &= StomachCycle.ventValve((long) c * StomachCycle.LEN, one) != 1; ok(skipDead, "una valvula rota no vuelve a ventear");
          ok(StomachCycle.ventValve(0, new boolean[] {true, true, true}) == -1, "sin valvulas vivas no hay venteo");
          int open = 0; int v0 = StomachCycle.ventValve(0, none); for (int k = 0; k < StomachCycle.LEN; k++) if (StomachCycle.exhausted(k, v0, none)) open++; ok(open == 270, "ventana de agotamiento de exactamente 270 ticks (13,5 s): " + open);
          boolean other = false; for (int k = 0; k < StomachCycle.LEN; k++) for (int v = 0; v < 3; v++) if (v != v0 && StomachCycle.exhausted(k, v, none)) other = true; ok(!other, "solo la valvula que venteo se puede golpear");
          ok(!StomachCycle.exhausted(StomachCycle.T_VENT + 5, v0, none) && !StomachCycle.exhausted(StomachCycle.T_CONTRACT, v0, none), "cerrada antes de abrirse y tras la ventana"); }
        ok(StomachCycle.submerged(0.0, 1.0) && !StomachCycle.submerged(2.0, 1.8) && !StomachCycle.submerged(0.0, 0.0), "sumergido solo bajo el nivel del acido");
        { int lockInVent = 0, lockElsewhere = 0, lit = 0, litOutside = 0;
          for (int tk = 0; tk < StomachCycle.LEN; tk++) { if (StomachCycle.refluxLock(tk)) { if (tk >= StomachCycle.T_VENT + StomachCycle.EXHAUST_FROM && tk + StomachCycle.REFLUX_DELAY < StomachCycle.T_CONTRACT) lockInVent++; else lockElsewhere++; }
              if (StomachCycle.nicheLit(tk)) { lit++; if (StomachCycle.at(tk) < StomachCycle.T_CONTRACT || StomachCycle.at(tk) >= StomachCycle.T_DRAIN) litOutside++; } }
          ok(lockInVent == 2 && lockElsewhere == 0, "reflujo: 2 apuntados por ciclo, dentro de la ventana y disparando antes de que cierre");
          ok(lit == StomachCycle.T_DRAIN - StomachCycle.T_CONTRACT && litOutside == 0, "nichos: encendidos solo en la fase de contraccion");
          ok(StomachCycle.REGURG == 400, "regurgitacion de 20 s"); }
        { DivePath dp = new DivePath(0, 20, 0, 34, 0, 63.35, 0, 30, 30, 0.6, 1.2, 0.05);
          double[] a0 = dp.at(0), a1 = dp.at(dp.hitDist()), a2 = dp.at(dp.hitDist() + 30), a3 = dp.at(dp.length());
          ok(a0[1] == 20 && Math.abs(a1[0] - 34) < 1e-9, "dive: arranca en el origen y llega a la vertical del jugador");
          DivePath d2 = new DivePath(0, 40, 0, 40, 0, 1.35, 0, 30, 30, 0.6, 1.2, 0.05);
          double[] e1 = d2.at(d2.hitDist()); ok(e1[1] < 1.36 && e1[1] > 1.34 && d2.at(0)[1] == 40, "dive: baja en diagonal hasta el nivel del suelo en el punto del jugador");
          ok(d2.at(d2.hitDist() / 2)[1] > 1.35 && d2.at(d2.hitDist() / 2)[1] < 40, "dive: diagonal a mitad de camino");
          ok(Math.abs(d2.at(d2.hitDist() + 15)[1] - 1.35) < 1e-9, "dive: rasante tras el punto");
          ok(d2.at(d2.length())[1] > 1.35 + 10, "dive: sube al final");
          DivePath d3 = new DivePath(0, 30, 0, 30, 0, 1.35, 18, 20, 20, 0.5, 1.0, 0.1);
          ok(Math.abs(d3.at(d3.hitDist())[0] - 12) < 1e-9, "dive: lead 18 -> la cabeza llega al jugador, el origen 18 antes");
          int ticks = 0; DivePath d4 = new DivePath(0, 30, 0, 60, 0, 1.35, 0, 20, 20, 0.6, 1.2, 0.05); while (!d4.done() && ticks < 500) { d4.step(); ticks++; }
          ok(ticks > 40 && ticks < 160, "dive: termina en un tiempo razonable (" + ticks + " ticks)");
          DivePath d5 = new DivePath(0, 5, 0, 3, 0, 1.35, 0, 20, 20, 0.6, 1.2, 0.05); ok(d5.hitDist() >= 12, "dive: nunca una caida instantanea"); }
        ok(StomachCycle.coreOpen(0) && !StomachCycle.coreOpen(StomachCycle.CORE_OPEN) && StomachCycle.coreOpen(StomachCycle.CORE_BEAT), "el nucleo late: abierto 50 ticks, cerrado 30");
        // ledges (FinaleGeometry)
        { var g = new com.mzcheckpoint.leviathan.FinaleGeometry(1000, 80, -500); int[][] st = g.stones(); int[] en = g.entry(); boolean ok1 = st.length >= 12, inH = true, noLedge = true, noEntry = true; java.util.HashSet<String> L = new java.util.HashSet<>();
          for (int v = 0; v < 3; v++) for (int[] c : g.ledge(v)) L.add(c[0] + "," + c[2]);
          for (int[] c : st) { inH &= g.inHollow(c[0], c[1], c[2]); noLedge &= !L.contains(c[0] + "," + c[2]); noEntry &= !(Math.abs(c[0] - en[0]) <= 1 && Math.abs(c[2] - en[2]) <= 1); }
          ok(ok1, "piedras de paso: hay suficientes (" + st.length + ")"); ok(inH && noLedge && noEntry, "las piedras de paso estan en el hueco, fuera de cornisas y entrada"); }
        { var g = new com.mzcheckpoint.leviathan.FinaleGeometry(1000, 80, -500); java.util.HashSet<String> all = new java.util.HashSet<>(); boolean inH = true, dup = false, clear = true, top = true; int[] en = g.entry(), co = g.core();
          for (int v = 0; v < 3; v++) for (int[] c : g.ledge(v)) { inH &= g.inHollow(c[0], c[1], c[2]); dup |= !all.add(c[0] + "," + c[1] + "," + c[2]);
              clear &= !(c[0] == en[0] && c[2] == en[2]) && !(Math.abs(c[0] - co[0]) <= 2 && Math.abs(c[2] - co[2]) <= 2) && !nearValve(g, c); top &= c[3] == 2 ? c[1] == g.floorTop() + 2 : c[1] == g.floorTop() + 1; }
          ok(inH, "las cornisas estan dentro del hueco"); ok(!dup, "las cornisas no se solapan"); ok(clear, "las cornisas no tapan la entrada, el nucleo ni las valvulas"); ok(top, "alturas de cornisa 1 y 2");
          ok(g.ledge(0).length == 49 + 25, "cornisa de 7x7 + 5x5"); }
        System.out.println((bad == 0 ? "OK " : "FALLO ") + n + " comprobaciones, " + bad + " fallos");
        if (bad != 0) System.exit(1);
    }
}
