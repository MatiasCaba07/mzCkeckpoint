package com.mzcheckpoint.body;

import com.mzcheckpoint.body.enh.NauseaRules;
import com.mzcheckpoint.body.enh.NauseaState;
import com.mzcheckpoint.body.enh.VomitingState;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.random.RandomGenerator;

/** Pruebas de las clases de náuseas y vómitos adaptadas de First Aid Enhanced. */
public class NauseaSim {
    static int checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) throw new AssertionError("FALLA: " + m); }

    public static void main(String[] a) {
        RandomGenerator r = new Random(7);
        ok(NauseaRules.gastric(0) == 0 && NauseaRules.gastric(1) == 1.0F, "gástrica: 0 y 1");
        ok(NauseaRules.degree(0.05F) == 0 && NauseaRules.degree(0.2F) == 1 && NauseaRules.degree(0.5F) == 2 && NauseaRules.degree(0.8F) == 3, "grados");
        ok(NauseaRules.combine(0.5F, 0.5F) > 0.5F && NauseaRules.combine(0.5F, 0.5F) <= 1F, "combinar suma pero sin pasar de 1");
        ok(NauseaRules.external(0) == 0.3F && NauseaRules.external(2) == 0.9F, "externa por amplificador");
        ok(NauseaRules.unit(Float.NaN) == 0, "NaN seguro");
        // sin demanda no hay vómito
        VomitingState v = new VomitingState();
        boolean any = false;
        for (int i = 0; i < 2000; i++) any |= v.tick(0, 0, 0, 0f, true, true, r);
        ok(!any && !v.active(), "sin fuente no vomita");
        // con náusea gástrica fuerte vomita y se frena el movimiento
        int starts = 0; double minFactor = 1; boolean pulse = false;
        for (int i = 0; i < 6000; i++) {
            if (v.tick(0, 0, 0, 0.8f, true, true, r)) starts++;
            minFactor = Math.min(minFactor, v.movementFactor());
            pulse |= v.emitPulse();
        }
        ok(starts >= 1, "con gástrica 0,8 hay vómitos (" + starts + ")");
        ok(minFactor < 0.5 && minFactor >= 0.25 - 1e-9, "el movimiento baja hasta 0,25 (min=" + minFactor + ")");
        ok(pulse, "hay pulsos de expulsión");
        // inconsciente: no empieza
        VomitingState u = new VomitingState();
        boolean s2 = false;
        for (int i = 0; i < 6000; i++) s2 |= u.tick(0, 0, 0, 0.8f, true, false, r);
        ok(!s2, "inconsciente no vomita");
        // deshabilitado limpia
        v.tick(0, 0, 0, 0.8f, false, true, r);
        ok(!v.active() && v.cooldownTicks() == 0 && v.demand() == 0, "deshabilitado limpia");
        // sangre
        VomitingState b = new VomitingState(); boolean blood = false;
        for (int i = 0; i < 2000 && !blood; i++) { b.tick(0, 0.7f, 0, 0f, true, true, r); blood = b.kind() == VomitingState.Kind.BLOOD; }
        ok(blood, "hemorragia interna grave: vómito de sangre");
        // guardar y cargar
        Map<String, Number> m = new HashMap<>();
        VomitingState w = new VomitingState();
        for (int i = 0; i < 3000 && !w.active(); i++) w.tick(0, 0, 0, 0.8f, true, true, r);
        w.save(m);
        VomitingState w2 = new VomitingState(); w2.load(m);
        ok(w2.kind() == w.kind() && w2.remainingTicks() == w.remainingTicks() && w2.cooldownTicks() == w.cooldownTicks(), "guardar/cargar vómito");
        Map<String, Number> bad = new HashMap<>(); bad.put("vomitKind", 99); bad.put("vomitRemainingTicks", Double.NaN);
        new VomitingState().load(bad); ok(true, "datos rotos no lanzan");
        // estado de náusea
        NauseaState n = new NauseaState();
        n.addExternal(0.6F, 100);
        n.tick(0, 0, false, true);
        ok(n.degree() == 2 && n.externalOnly() == false || n.degree() == 2, "externa 0,6 = grado 2");
        for (int i = 0; i < 100; i++) n.tickExternal();
        ok(n.externalTicks() == 0 && n.external() == 0, "la externa vence");
        n.addExternal(0.9F, 50); n.update(0, 0, false, false);
        ok(n.degree() == 0 && n.prodrome() == 0, "inconsciente: sin grado");
        Map<String, Number> nm = new HashMap<>(); n.save(nm); NauseaState n2 = new NauseaState(); n2.load(nm);
        ok(n2.externalTicks() == n.externalTicks(), "guardar/cargar náusea");
        NauseaRules.Visual vis = NauseaRules.visual(0.8f, 0.5f, 0f, 0.5f, 0f, 10f, 1f, 0f);
        ok(Math.abs(vis.yaw()) <= 1.6f && Math.abs(vis.pitch()) <= 2.3f, "visual acotada");
        System.out.println("NauseaSim: " + checks + " comprobaciones OK");
    }
}
