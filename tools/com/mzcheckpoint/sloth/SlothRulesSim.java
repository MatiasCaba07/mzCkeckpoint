package com.mzcheckpoint.sloth;

import com.mzcheckpoint.weapon.whip.WhipRope.V;
import java.util.UUID;

public final class SlothRulesSim {
    static int ok, bad;
    static void check(String what, boolean v) { if (v) ok++; else { bad++; System.out.println("FALLA: " + what); } }

    public static void main(String[] args) {
        int[] n = new int[3];
        for (int i = 0; i < 100; i++) n[SlothRules.variant(i)]++;
        check("pesos 55/40/5", n[0] == 55 && n[1] == 40 && n[2] == 5);
        int lo = 99, hi = 0;
        for (int i = 0; i < 2000; i++) {
            UUID id = new UUID(i * 7919L, i * 31L + 5);
            int c = SlothRules.handCount(id, SlothRules.UNSEEN_HANDS);
            lo = Math.min(lo, c);
            hi = Math.max(hi, c);
            double s = SlothRules.sekhmetSize(id);
            if (s < 3 || s > 6) check("tamaño de Sekhmet", false);
        }
        check("de 5 a 15 manos", lo == 5 && hi == 15);
        UUID id = new UUID(1, 2);
        check("cantidad estable", SlothRules.handCount(id, 1) == SlothRules.handCount(id, 1) && SlothRules.handCount(id, 0) == 1 && SlothRules.handCount(id, 2) == 2);
        V a = SlothRules.anchor(new V(0, 64, 0), 1.8, 0);
        V t = SlothRules.tip(id, 0, 0, a, 0, 0, 10, false, 0);
        check("providencia apunta donde mira", Math.abs(t.z() - a.z() - 10) < 1e-6 && Math.abs(t.x()) < 1e-6);
        for (int i = 0; i < 15; i++)
            for (double s = 0; s < 5; s += 0.25)
                if (SlothRules.tip(id, 1, i, a, 30, -20, 8, true, s).sub(a).length() > 8.01) check("manos agitadas dentro del alcance", false);
        check("Sekhmet alcanza la mitad", SlothRules.maxDistance(2) == 8);
        check("sin daño con compatibilidad alta", SlothRules.damageInterval(90) == 0 && SlothRules.damageInterval(10) == 20);
        System.out.println(bad == 0 ? ok + "/" + ok + " comprobaciones OK" : bad + " FALLOS");
        if (bad > 0) System.exit(1);
    }
}
