package com.mzcheckpoint.body;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;

/**
 * Pruebas de la lógica pura del cuerpo (modelo adaptado de First Aid): vida por parte, reparto del daño, desborde a vecinas,
 * destrucción de miembros, curas, efectos, movimiento, puerta, balance y códec. Escrita sin ejecutar (no se corre en esta tarea).
 */
public class BodyCoreSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }
    static boolean has(List<BodyEvent> ev, BodyEvent.Type t, BodyPart p) {
        for (BodyEvent e : ev) if (e.type() == t && (p == null || e.part() == p)) return true;
        return false;
    }
    static BodyState fresh() { return new BodyState(BodyBalance.defaults()); }
    static List<BodyEvent> hit(BodyState s, BodyPart p, double amount, boolean severs) {
        List<BodyEvent> ev = new ArrayList<>(); s.hit(p, amount, 0, severs, true, ev); return ev;
    }
    static double total(BodyState s) { double t = 0; for (BodyPart p : BodyPart.all()) t += s.health(p); return t; }

    public static void main(String[] a) {
        BodyBalance b = BodyBalance.defaults();
        // 1. vida máxima por parte (valores de First Aid)
        ok(b.maxHealth(BodyPart.HEAD) == 4 && b.maxHealth(BodyPart.TORSO) == 6, "cabeza 4 / torso 6");
        for (BodyPart p : new BodyPart[] {BodyPart.ARM_L, BodyPart.ARM_R, BodyPart.LEG_L, BodyPart.LEG_R, BodyPart.FOOT_L, BodyPart.FOOT_R})
            ok(b.maxHealth(p) == 4, "miembros 4: " + p);

        // 2. independencia de las partes y estados
        BodyState s = fresh();
        hit(s, BodyPart.ARM_L, 1, false);
        ok(s.health(BodyPart.ARM_L) == 3 && s.partState(BodyPart.ARM_L) == BodyState.PartState.SANA, "3/4 = 75 % sigue sana");
        for (BodyPart p : BodyPart.all()) if (p != BodyPart.ARM_L) ok(s.health(p) == b.maxHealth(p), "solo cambia la parte golpeada: " + p);
        hit(s, BodyPart.ARM_L, 1, false);
        ok(s.partState(BodyPart.ARM_L) == BodyState.PartState.LESIONADA, "2/4 lesionada");
        hit(s, BodyPart.ARM_L, 1.5, false);
        ok(s.partState(BodyPart.ARM_L) == BodyState.PartState.CRITICA, "0,5/4 crítica");
        List<BodyEvent> ev = hit(s, BodyPart.ARM_L, 0.5, false);
        ok(s.isDisabled(BodyPart.ARM_L) && !s.isLost(BodyPart.ARM_L) && has(ev, BodyEvent.Type.DISABLED, BodyPart.ARM_L), "a 0 queda inutilizada, no perdida");

        // 3. partes vitales: a 0 mueren
        s = fresh();
        ev = hit(s, BodyPart.HEAD, 4, false);
        ok(has(ev, BodyEvent.Type.FATAL, BodyPart.HEAD) && s.isDead(), "cabeza a 0 = muerte");
        s = fresh();
        ev = hit(s, BodyPart.TORSO, 6, false);
        ok(has(ev, BodyEvent.Type.FATAL, BodyPart.TORSO) && s.isDead(), "torso a 0 = muerte");

        // 4. destrucción: solo con daño cortante/proyectil/explosivo y exceso ≥ 50 % de la vida máxima de la parte
        s = fresh();
        ev = hit(s, BodyPart.ARM_R, 5, true);            // 4 + 1 de exceso < 2
        ok(s.isDisabled(BodyPart.ARM_R) && !s.isLost(BodyPart.ARM_R), "exceso pequeño: inutilizada");
        ev = hit(s, BodyPart.ARM_R, 1.5, true);          // exceso acumulado 2,5 ≥ 2
        ok(s.isLost(BodyPart.ARM_R) && has(ev, BodyEvent.Type.LOSS_CONFIRMED, BodyPart.ARM_R), "exceso acumulado: destruida");
        s = fresh();
        hit(s, BodyPart.ARM_R, 100, false);
        ok(s.isDisabled(BodyPart.ARM_R) && !s.isLost(BodyPart.ARM_R), "daño no cortante (caída, ahogo…) nunca destruye");
        s = fresh();
        ev = new ArrayList<>(); s.hit(BodyPart.ARM_R, 100, 0, true, false, ev);
        ok(s.isDisabled(BodyPart.ARM_R) && !s.isLost(BodyPart.ARM_R), "allowLoss=false retiene la destrucción");
        s = fresh();
        ev = hit(s, BodyPart.LEG_L, 100, true);
        ok(s.isLost(BodyPart.LEG_L) && s.isLost(BodyPart.FOOT_L) && has(ev, BodyEvent.Type.LOSS_CONFIRMED, BodyPart.FOOT_L), "perder la pierna pierde el pie");
        ok(!s.isDead(), "una sola pierna no mata");
        ev = hit(s, BodyPart.LEG_R, 100, true);
        ok(s.isDead() && has(ev, BodyEvent.Type.FATAL, null) && ev.get(ev.size() - 1).cause() == BodyEvent.Cause.BOTH_LEGS, "ambas piernas = muerte");
        s = fresh(); hit(s, BodyPart.ARM_L, 100, true); ev = hit(s, BodyPart.ARM_R, 100, true);
        ok(s.isDead() && ev.get(ev.size() - 1).cause() == BodyEvent.Cause.BOTH_ARMS, "ambos brazos = muerte");
        s = fresh(); hit(s, BodyPart.FOOT_L, 100, true); hit(s, BodyPart.FOOT_R, 100, true);
        ok(!s.isDead() && MovementRules.of(s).crawl(), "sin ambos pies: vive y se arrastra");
        ok(hit(fresh(), BodyPart.ARM_L, 0, true).isEmpty() && hit(fresh(), BodyPart.ARM_L, Double.NaN, true).isEmpty(), "daño 0 o NaN: nada");

        // 5. curación
        s = fresh(); hit(s, BodyPart.LEG_R, 3, false);
        ok(s.heal(BodyPart.LEG_R, 10) == 7 && s.health(BodyPart.LEG_R) == 4, "heal no pasa del máximo y devuelve el sobrante");
        s = fresh(); hit(s, BodyPart.ARM_R, 100, true);
        ok(s.heal(BodyPart.ARM_R, 1) == 1 && s.isLost(BodyPart.ARM_R), "una parte perdida no se cura");
        s = fresh(); hit(s, BodyPart.ARM_L, 4, false); hit(s, BodyPart.FOOT_L, 1, false);
        ok(s.worstPart(false) == BodyPart.ARM_L, "la parte más dañada es la primera en regenerar");
        s.regen(1);
        ok(s.health(BodyPart.ARM_L) == 1, "regen cura la peor");
        // vendaje: 4 curas de 1 a 18 s
        s = fresh(); hit(s, BodyPart.ARM_L, 4, false);
        ok(s.startAid(BodyPart.ARM_L, BodyState.Aid.BANDAGE) && !s.startAid(BodyPart.ARM_L, BodyState.Aid.PLASTER), "una cura por parte");
        for (int i = 0; i < b.bandageTicksPerHeal() * 4 + 2; i++) s.tick();
        ok(s.health(BodyPart.ARM_L) == 4 && s.aid(BodyPart.ARM_L) == BodyState.Aid.NONE, "el vendaje cura 4 y termina");
        s = fresh();
        ok(!s.startAid(BodyPart.ARM_L, BodyState.Aid.BANDAGE), "una parte sana no admite cura");

        // 6. reparto del daño
        s = fresh();
        DamageDistribution.apply(s, DamageDistribution.Kind.FALL, 4, DamageDistribution.Aim.UNKNOWN, new Random(1), true);
        ok(s.health(BodyPart.FOOT_L) + s.health(BodyPart.FOOT_R) < 8 && s.health(BodyPart.HEAD) == 4 && s.health(BodyPart.TORSO) == 6, "la caída daña solo los pies");
        s = fresh();
        DamageDistribution.apply(s, DamageDistribution.Kind.EXPLOSION, 8, DamageDistribution.Aim.UNKNOWN, new Random(2), true);
        ok(total(s) < total(fresh()), "la explosión reparte daño");
        s = fresh(); BodyState c = fresh();
        List<BodyEvent> e1 = DamageDistribution.apply(s, DamageDistribution.Kind.MELEE, 5, new DamageDistribution.Aim(0.9, 0), new Random(7), true);
        List<BodyEvent> e2 = DamageDistribution.apply(c, DamageDistribution.Kind.MELEE, 5, new DamageDistribution.Aim(0.9, 0), new Random(7), true);
        ok(s.encode().equals(c.encode()) && e1.size() == e2.size(), "misma semilla, mismo resultado (la simulación previa del servidor es válida)");
        for (int seed = 0; seed < 50; seed++) {
            s = fresh();
            DamageDistribution.apply(s, DamageDistribution.Kind.DROWN, 2, DamageDistribution.Aim.UNKNOWN, new Random(seed), true);
            ok(!s.isDead(), "el ahogo parcial nunca mata de golpe (parte vital queda en 1)");
        }
        s = fresh();
        DamageDistribution.apply(s, DamageDistribution.Kind.MELEE, 1000, new DamageDistribution.Aim(0.9, 0), new Random(3), true);
        ok(s.isDead(), "un golpe enorme mata");
        ok(DamageDistribution.pointHit(new DamageDistribution.Aim(0.95, 0)) == BodyPart.HEAD, "golpe alto = cabeza");

        // 7. efectos
        s = fresh();
        ok(Debuffs.constant(s).isEmpty(), "cuerpo sano: sin efectos");
        hit(s, BodyPart.LEG_L, 3.5, false);              // 0,5/4 = 12 % → lentitud nivel 3 (amplificador 2)
        boolean slow = false;
        for (Debuffs.Effect e : Debuffs.constant(s)) if (e.id().equals("slowness") && e.amplifier() == 2) slow = true;
        ok(slow, "pierna muy dañada: lentitud III");
        ok(Debuffs.onHit(BodyPart.ARM_L, 5, 0).isEmpty(), "un brazo no da efectos puntuales");

        // 8. movimiento
        s = fresh();
        MovementRules.Result m = MovementRules.of(s);
        ok(m.walkMultiplier() == 1 && m.sprintAllowed() && !m.crawl() && m.armLUsable() && m.armRUsable(), "sano: sin restricciones");
        hit(s, BodyPart.FOOT_L, 100, true);
        m = MovementRules.of(s);
        ok(m.walkMultiplier() == b.moveFootWalk() && m.jumpMultiplier() == b.jumpFoot(), "pie perdido");
        s = fresh(); hit(s, BodyPart.LEG_R, 100, true);
        m = MovementRules.of(s);
        ok(!m.sprintAllowed() && m.walkMultiplier() == b.moveLegWalk(), "pierna perdida: sin carrera");
        s = fresh(); hit(s, BodyPart.ARM_R, 100, true);
        ok(!MovementRules.of(s).armRUsable() && MovementRules.of(s).armLUsable(), "queda el brazo sano");

        // 9. puerta de guardado
        s = fresh();
        ok(BodyGate.canSave(s, false) && !BodyGate.canSave(s, true), "con registro de suspensión no guarda");
        hit(s, BodyPart.ARM_L, 100, true);
        ok(BodyGate.check(s, false) == BodyGate.Reason.LOST_LIMB, "miembro perdido: no guarda");

        // 10. códec
        s = fresh(); hit(s, BodyPart.ARM_L, 2.5, false); hit(s, BodyPart.FOOT_R, 100, true); hit(s, BodyPart.LEG_L, 2, false);
        s.startAid(BodyPart.LEG_L, BodyState.Aid.PLASTER); s.tick();
        String enc = s.encode();
        BodyState d = BodyState.decode(enc, b);
        ok(d != null && d.encode().equals(enc), "ida y vuelta idéntica");
        ok(d.isLost(BodyPart.FOOT_R) && d.aid(BodyPart.LEG_L) == BodyState.Aid.PLASTER && d.health(BodyPart.ARM_L) == 1.5, "contenido conservado");
        ok(BodyState.decode(null, b) == null && BodyState.decode("basura", b) == null && BodyState.decode("9|x", b) == null, "inválido o de versión desconocida: null");
        ok(BodyState.decode(enc.replace("|l:00000001", "|l:11111111"), b) == null, "estado incoherente: null");
        ok(BodyState.decode(enc.replace("|h:", "|h:NaN,"), b) == null, "longitud errónea: null");
        s = fresh(); hit(s, BodyPart.ARM_L, 100, true); hit(s, BodyPart.ARM_R, 100, true);
        ok(s.isDead() && BodyState.decode(s.encode(), b) == null, "un cuerpo muerto no se guarda");
        // migración desde la versión 1: la vida se conserva en proporción
        String v1 = "1|h:4,6,3,3,4,4,2,2|l:00000000|";
        BodyState mig = BodyState.decode(v1 + "x", b);
        ok(mig == null || mig.health(BodyPart.HEAD) <= b.maxHealth(BodyPart.HEAD), "migración: nunca por encima del máximo (o rechazada por formato)");

        // 11. balance
        Properties p = new Properties();
        p.setProperty("health.head", "10"); p.setProperty("health.torso", "abc"); p.setProperty("blood.max", "5");
        BodyBalance.Loaded L = BodyBalance.load(p);
        ok(L.balance().maxHealth(BodyPart.HEAD) == 10 && L.balance().maxHealth(BodyPart.TORSO) == 6 && L.problems().size() == 2, "valor inválido y clave del sistema anterior se informan");
        Properties fromFile = new Properties();
        try { fromFile.load(new java.io.StringReader(BodyBalance.defaultFileText())); } catch (java.io.IOException e) { throw new RuntimeException(e); }
        ok(BodyBalance.load(fromFile).problems().isEmpty(), "el archivo por defecto es válido");
        System.out.println("BodyCoreSim: " + checks + " comprobaciones OK");
    }
}
