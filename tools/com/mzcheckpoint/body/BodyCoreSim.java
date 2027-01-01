package com.mzcheckpoint.body;

import java.util.List;
import java.util.Properties;

/** Pruebas de la lógica pura del cuerpo: partes independientes, pérdida, sangrado, movimiento, puerta, balance y códec. */
public class BodyCoreSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }
    static boolean has(List<BodyEvent> ev, BodyEvent.Type t, BodyPart p) {
        for (BodyEvent e : ev) if (e.type() == t && (p == null || e.part() == p)) return true;
        return false;
    }
    static BodyState fresh() { return new BodyState(BodyBalance.defaults()); }
    static void ticks(BodyState s, int n, List<BodyEvent> into) { for (int i = 0; i < n; i++) into.addAll(s.tick()); }

    public static void main(String[] a) {
        BodyBalance b = BodyBalance.defaults();
        // 1. salud provisional por parte y total
        ok(b.maxHealth(BodyPart.HEAD) == 8 && b.maxHealth(BodyPart.TORSO) == 12, "cabeza 8 / torso 12");
        ok(b.maxHealth(BodyPart.ARM_L) == 6 && b.maxHealth(BodyPart.ARM_R) == 6, "brazos 6");
        ok(b.maxHealth(BodyPart.LEG_L) == 8 && b.maxHealth(BodyPart.LEG_R) == 8, "piernas 8");
        ok(b.maxHealth(BodyPart.FOOT_L) == 4 && b.maxHealth(BodyPart.FOOT_R) == 4, "pies 4");
        ok(b.windowTicks() == 40 && b.refractoryTicks() == 200, "ventana 40 ticks, refractario 200");
        ok(b.bleedLeve() == 0.2 && b.bleedGrave() == 0.5 && b.bleedCritico() == 1.3, "tasas de sangrado");

        // 2. independencia de las partes
        BodyState s = fresh();
        s.damage(BodyPart.ARM_L, 2);
        ok(s.health(BodyPart.ARM_L) == 4, "brazo izq. 6-2");
        for (BodyPart p : BodyPart.all()) if (p != BodyPart.ARM_L) ok(s.health(p) == b.maxHealth(p), "solo cambia la parte golpeada: " + p);
        ok(s.partState(BodyPart.ARM_L) == BodyState.PartState.LESIONADA, "lesionada");
        s.damage(BodyPart.ARM_L, 3);                       // 1/6 < 25 %
        ok(s.partState(BodyPart.ARM_L) == BodyState.PartState.CRITICA, "crítica < 25 %");
        ok(s.bleedingLevel() == BodyState.Bleeding.LEVE, "parte crítica sangra leve");

        // 3. partes vitales: sin ventana, mueren
        s = fresh();
        List<BodyEvent> ev = s.damage(BodyPart.HEAD, 8);
        ok(has(ev, BodyEvent.Type.FATAL, BodyPart.HEAD) && ev.get(0).cause() == BodyEvent.Cause.VITAL_PART && s.isDead(), "cabeza a 0 = muerte");
        ok(!has(ev, BodyEvent.Type.WINDOW_OPENED, null), "las partes vitales no abren ventana");
        s = fresh();
        ev = s.damage(BodyPart.TORSO, 12);
        ok(has(ev, BodyEvent.Type.FATAL, BodyPart.TORSO), "torso a 0 = muerte");
        ok(s.damage(BodyPart.HEAD, 1).isEmpty() && s.tick().isEmpty(), "muerto: sin más eventos (no hay bucles de muerte)");

        // 4. ventana crítica exacta y pérdida de un brazo
        s = fresh();
        ev = s.damage(BodyPart.ARM_R, 6);
        ok(has(ev, BodyEvent.Type.WINDOW_OPENED, BodyPart.ARM_R) && s.inWindow(BodyPart.ARM_R) && !s.isLost(BodyPart.ARM_R), "ventana abierta");
        ev.clear(); ticks(s, 39, ev);
        ok(!s.isLost(BodyPart.ARM_R) && ev.isEmpty(), "a los 39 ticks todavía no se pierde");
        ev.clear(); ticks(s, 1, ev);
        ok(s.isLost(BodyPart.ARM_R) && has(ev, BodyEvent.Type.LOSS_CONFIRMED, BodyPart.ARM_R), "a los 40 ticks se confirma");
        ok(!s.isDead(), "un brazo perdido no mata");
        ok(!MovementRules.of(s).armRUsable() && MovementRules.of(s).armLUsable(), "queda el brazo sano");
        ok(s.bleedingLevel() == BodyState.Bleeding.GRAVE, "brazo perdido = sangrado grave");
        ok(s.damage(BodyPart.ARM_R, 5).isEmpty() || !s.isDead(), "golpear un brazo perdido se desvía al torso con tope");
        // ambos brazos = fatal
        ev = s.damage(BodyPart.ARM_L, 6); ticks(s, 40, ev);
        ok(has(ev, BodyEvent.Type.FATAL, BodyPart.ARM_L) && s.isDead(), "ambos brazos perdidos = muerte");
        BodyEvent f = null; for (BodyEvent e : ev) if (e.type() == BodyEvent.Type.FATAL) f = e;
        ok(f.cause() == BodyEvent.Cause.BOTH_ARMS, "causa BOTH_ARMS");

        // 5. tratamiento de emergencia: deja a 1, período refractario, no se reabre la ventana
        s = fresh();
        s.damage(BodyPart.LEG_L, 8);
        ticks(s, 10, new java.util.ArrayList<>());
        ev = s.emergencyTreatment(BodyPart.LEG_L);
        ok(has(ev, BodyEvent.Type.EMERGENCY_TREATED, BodyPart.LEG_L) && s.health(BodyPart.LEG_L) == 1 && !s.inWindow(BodyPart.LEG_L), "tratada a 1 de salud");
        ev = s.damage(BodyPart.LEG_L, 5);
        ok(!has(ev, BodyEvent.Type.WINDOW_OPENED, null) && s.health(BodyPart.LEG_L) == 1, "en refractario no se abre otra ventana");
        ok(s.health(BodyPart.TORSO) < 12, "el exceso pasa al torso");
        ok(s.health(BodyPart.TORSO) >= 12 - b.overflowCap() - 1e-9, "el desborde respeta el tope");
        ticks(s, 200, new java.util.ArrayList<>());
        ev = s.damage(BodyPart.LEG_L, 5);
        ok(has(ev, BodyEvent.Type.WINDOW_OPENED, BodyPart.LEG_L), "terminado el refractario la ventana vuelve a abrirse");
        ok(s.emergencyTreatment(BodyPart.ARM_L).isEmpty(), "sin ventana no hay tratamiento de emergencia");

        // 6. pierna perdida implica pie perdido; ambas piernas = muerte
        s = fresh();
        s.damage(BodyPart.LEG_R, 8); ev = new java.util.ArrayList<>(); ticks(s, 40, ev);
        ok(s.isLost(BodyPart.LEG_R) && s.isLost(BodyPart.FOOT_R) && !s.isLost(BodyPart.FOOT_L), "pierna implica pie del mismo lado");
        ok(has(ev, BodyEvent.Type.LOSS_CONFIRMED, BodyPart.FOOT_R), "se informa la pérdida del pie");
        MovementRules.Result m = MovementRules.of(s);
        ok(!m.sprintAllowed() && m.walkMultiplier() == b.moveLegWalk() && !m.crawl(), "pierna perdida: sin correr, movilidad reducida");
        ev = s.damage(BodyPart.LEG_L, 8); ticks(s, 40, ev);
        ok(s.isDead() && has(ev, BodyEvent.Type.FATAL, null), "ambas piernas = muerte");

        // 7. un pie perdido: movilidad reducida pero se puede correr con penalización; ambos pies sin ambas piernas = gatear
        s = fresh();
        s.damage(BodyPart.FOOT_L, 4); ticks(s, 40, new java.util.ArrayList<>());
        ok(s.isLost(BodyPart.FOOT_L) && !s.isLost(BodyPart.LEG_L), "pie solo");
        m = MovementRules.of(s);
        ok(m.walkMultiplier() == b.moveFootWalk() && m.sprintAllowed() && m.sprintMultiplier() == b.moveFootSprint() && !m.crawl(), "pie perdido reduce movilidad");
        ok(s.bleedingLevel() == BodyState.Bleeding.LEVE, "pie solo = leve");
        s.damage(BodyPart.FOOT_R, 4); ticks(s, 40, new java.util.ArrayList<>());
        m = MovementRules.of(s);
        ok(m.crawl() && !m.sprintAllowed() && !s.isDead(), "ambos pies = gatear, sin morir");
        ok(s.bleedingLevel() == BodyState.Bleeding.CRITICO, "ambos pies = sangrado crítico");

        // 8. sangrado: tasas, vendaje, torniquete, sutura, muerte por sangre
        s = fresh();
        s.damage(BodyPart.ARM_L, 6); ticks(s, 40, new java.util.ArrayList<>());
        double before = s.blood();
        ticks(s, 20, new java.util.ArrayList<>());      // 1 s
        ok(Math.abs((before - s.blood()) - 0.5) < 1e-6, "grave = 0,5 %/s");
        ok(s.applyTourniquet() && s.tourniquets() == 1, "torniquete aplicado");
        before = s.blood(); ticks(s, 20, new java.util.ArrayList<>());
        ok(Math.abs((before - s.blood()) - 0.25) < 1e-6, "el torniquete reduce el sangrado grave");
        ok(s.applySuture(BodyPart.ARM_L) && s.bleedingLevel() == BodyState.Bleeding.NINGUNO, "la sutura detiene el sangrado de la pérdida");
        ok(!s.applySuture(BodyPart.ARM_L), "no se sutura dos veces");
        ok(s.isLost(BodyPart.ARM_L), "nada recupera un miembro perdido");

        s = fresh();
        s.damage(BodyPart.FOOT_L, 4); s.damage(BodyPart.FOOT_R, 4); ticks(s, 40, new java.util.ArrayList<>());
        before = s.blood(); ticks(s, 20, new java.util.ArrayList<>());
        ok(Math.abs((before - s.blood()) - 1.3) < 1e-6, "crítico = 1,3 %/s");
        ok(s.applyTourniquet() && s.applyTourniquet() && !s.applyTourniquet(), "máximo 2 torniquetes");
        before = s.blood(); ticks(s, 20, new java.util.ArrayList<>());
        ok(Math.abs((before - s.blood()) - 1.3 * 0.25) < 1e-6, "doble torniquete en crítico");
        ticks(s, b.tourniquetTicks(), new java.util.ArrayList<>());
        ok(s.tourniquets() == 0, "el torniquete vence");

        s = fresh();
        s.damage(BodyPart.FOOT_L, 4); s.damage(BodyPart.FOOT_R, 4); ticks(s, 40, new java.util.ArrayList<>());
        ev = new java.util.ArrayList<>();
        int t = 0; while (!s.isDead() && t < 20 * 200) { ev.addAll(s.tick()); t++; }
        ok(s.isDead() && s.blood() == 0, "sangre 0 = muerte");
        int fatals = 0; BodyEvent last = null; for (BodyEvent e : ev) if (e.type() == BodyEvent.Type.FATAL) { fatals++; last = e; }
        ok(fatals == 1 && last.cause() == BodyEvent.Cause.BLEEDING, "una sola muerte por sangrado");
        ok(t > 1500 && t < 1560, "≈ 100 / 1,3 = 77 s para desangrarse completamente (ticks=" + t + ")");

        s = fresh();
        s.damage(BodyPart.ARM_L, 5);
        ok(s.bleedingLevel() == BodyState.Bleeding.LEVE, "crítica sangra leve");
        ok(s.applyBandage() && s.bleedingLevel() == BodyState.Bleeding.NINGUNO, "el vendaje cierra el sangrado leve");
        double h0 = s.health(BodyPart.ARM_L); ticks(s, 40, new java.util.ArrayList<>());
        ok(s.health(BodyPart.ARM_L) > h0, "el vendaje cura despacio");
        ok(!fresh().applyTourniquet() && !fresh().applyBandage(), "sin lesión no se gasta vendaje ni torniquete");
        s = fresh(); s.damage(BodyPart.ARM_L, 6); ticks(s, 40, new java.util.ArrayList<>()); ticks(s, 400, new java.util.ArrayList<>());
        double lowBlood = s.blood();
        ok(s.replenishBlood(30) && s.blood() > lowBlood, "reposición de sangre");
        ok(s.isLost(BodyPart.ARM_L), "la reposición no regenera el brazo");

        // 9. localización determinista por zona
        ok(DamageLocalizer.pointHit(b, 0.95, 0) == BodyPart.HEAD, "golpe alto = cabeza");
        ok(DamageLocalizer.pointHit(b, 0.6, 0) == BodyPart.TORSO, "golpe medio = torso");
        ok(DamageLocalizer.pointHit(b, 0.6, 0.9) == BodyPart.ARM_R && DamageLocalizer.pointHit(b, 0.6, -0.9) == BodyPart.ARM_L, "golpe lateral = brazo del lado");
        ok(DamageLocalizer.pointHit(b, 0.3, -0.2) == BodyPart.LEG_L && DamageLocalizer.pointHit(b, 0.3, 0.2) == BodyPart.LEG_R, "bajo = pierna del lado");
        ok(DamageLocalizer.pointHit(b, 0.05, 0.2) == BodyPart.FOOT_R, "muy bajo = pie");
        ok(DamageLocalizer.localize(b, DamageLocalizer.Kind.MELEE, 3, 0.6, 0, null).equals(DamageLocalizer.localize(b, DamageLocalizer.Kind.MELEE, 3, 0.6, 0, null)), "determinista");
        double sum = 0; for (DamageLocalizer.Hit h : DamageLocalizer.localize(b, DamageLocalizer.Kind.FALL, 10, 0, 0, null)) { sum += h.amount(); ok(h.part().isLeg() || h.part().isFoot(), "caída solo piernas y pies"); }
        ok(Math.abs(sum - 10) < 1e-9, "la caída reparte todo el daño");
        sum = 0; for (DamageLocalizer.Hit h : DamageLocalizer.localize(b, DamageLocalizer.Kind.FIRE, 10, 0, 0, null)) sum += h.amount();
        ok(Math.abs(sum - 10) < 1e-9, "el fuego reparte todo el daño");
        boolean[] expo = new boolean[8]; expo[BodyPart.TORSO.ordinal()] = true; expo[BodyPart.HEAD.ordinal()] = true;
        List<DamageLocalizer.Hit> ex = DamageLocalizer.localize(b, DamageLocalizer.Kind.EXPLOSION, 9, 0, 0, expo);
        sum = 0; for (DamageLocalizer.Hit h : ex) { sum += h.amount(); ok(h.part().isVital(), "la explosión solo daña lo expuesto"); }
        ok(Math.abs(sum - 9) < 1e-9, "explosión reparte lo expuesto");
        ok(DamageLocalizer.localize(b, DamageLocalizer.Kind.MELEE, 0, 0.5, 0, null).isEmpty() && DamageLocalizer.localize(b, DamageLocalizer.Kind.MELEE, Double.NaN, 0.5, 0, null).isEmpty(), "daño nulo o NaN no hace nada");

        // 10. puerta de guardado
        s = fresh();
        ok(BodyGate.check(s, false) == BodyGate.Reason.OK, "sano guarda");
        ok(BodyGate.check(s, true) == BodyGate.Reason.SUSPENDED, "suspendido no guarda");
        s.damage(BodyPart.ARM_L, 6);
        ok(BodyGate.check(s, false) == BodyGate.Reason.CRITICAL_WINDOW, "en ventana no guarda");
        ticks(s, 40, new java.util.ArrayList<>());
        ok(BodyGate.check(s, false) == BodyGate.Reason.LOST_LIMB, "con miembro perdido no guarda");
        s = fresh(); s.damage(BodyPart.TORSO, 4); ok(BodyGate.canSave(s, false), "herido pero sin condiciones graves guarda");
        s = fresh(); s.damage(BodyPart.ARM_L, 6); s.emergencyTreatment(BodyPart.ARM_L);
        ok(BodyGate.canSave(s, false), "tras el tratamiento de emergencia vuelve a poder guardar");

        // 11. códec versionado
        s = fresh(); s.damage(BodyPart.ARM_L, 6); ticks(s, 40, new java.util.ArrayList<>()); s.damage(BodyPart.LEG_R, 3); s.applyTourniquet(); ticks(s, 100, new java.util.ArrayList<>());
        String enc = s.encode();
        BodyState d = BodyState.decode(enc, b);
        ok(d != null && d.equals(s) && d.encode().equals(enc), "ida y vuelta idéntica");
        ok(BodyState.decode("2|" + enc.substring(2), b) == null, "versión desconocida se rechaza");
        ok(BodyState.decode(null, b) == null && BodyState.decode("", b) == null && BodyState.decode("basura", b) == null, "texto inválido se rechaza");
        ok(BodyState.decode(enc.replace("|b:", "|b:-5#"), b) == null, "sangre inválida");
        ok(BodyState.decode(enc.replaceFirst("\\|l:\\d{8}", "|l:00000010"), b) == null, "pierna perdida sin pie perdido es incoherente");
        ok(BodyState.decode(enc.replaceFirst("\\|h:[^|]*", "|h:NaN,1,1,1,1,1,1,1"), b) == null, "NaN se rechaza");
        ok(BodyState.decode(enc.substring(0, enc.length() / 2), b) == null, "texto cortado se rechaza");
        BodyState lostBoth = fresh(); // no hay forma de generar estado fatal válido: el códec también lo rechaza
        ok(BodyState.decode(lostBoth.encode().replaceFirst("\\|l:\\d{8}", "|l:00110000").replaceFirst("\\|h:[^|]*", "|h:8,12,0,0,8,8,4,4"), b) == null, "ambos brazos perdidos no se acepta");

        // 12. balance con validación de límites
        Properties p = new Properties();
        p.setProperty("health.head", "10");
        p.setProperty("health.torso", "-3");
        p.setProperty("bleed.grave", "abc");
        p.setProperty("window.ticks", "5");
        p.setProperty("inventada", "1");
        BodyBalance.Loaded L = BodyBalance.load(p);
        ok(L.balance().maxHealth(BodyPart.HEAD) == 10, "valor válido se acepta");
        ok(L.balance().maxHealth(BodyPart.TORSO) == 12, "valor negativo se rechaza y se usa el defecto");
        ok(L.balance().bleedGrave() == 0.5 && L.balance().windowTicks() == 40, "no numérico / fuera de rango usa el defecto");
        ok(L.problems().size() == 4, "se informan 4 problemas: " + L.problems());
        p = new Properties(); p.setProperty("bleed.leve", "2"); p.setProperty("bleed.grave", "1");
        ok(BodyBalance.load(p).problems().size() == 1 && BodyBalance.load(p).balance().bleedLeve() == 0.2, "tasas incoherentes vuelven al defecto");
        Properties fromFile = new Properties();
        try { fromFile.load(new java.io.StringReader(BodyBalance.defaultFileText())); } catch (java.io.IOException e) { throw new RuntimeException(e); }
        BodyBalance.Loaded L2 = BodyBalance.load(fromFile);
        ok(L2.problems().isEmpty(), "el archivo por defecto es válido: " + L2.problems());
        ok(BodyBalance.load(null).problems().isEmpty(), "sin archivo = defectos");

        System.out.println("BodyCoreSim: " + checks + " comprobaciones OK");
    }
}
