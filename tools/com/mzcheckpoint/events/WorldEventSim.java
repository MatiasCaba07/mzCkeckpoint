package com.mzcheckpoint.events;

import java.util.Random;
import java.util.UUID;

import com.mzcheckpoint.events.WorldEventBook.Ctx;
import com.mzcheckpoint.events.WorldEventBook.Kind;

/** javac -d /tmp/e src/main/java/com/mzcheckpoint/events/WorldEventBook.java tools/com/mzcheckpoint/events/WorldEventSim.java && java -cp /tmp/e com.mzcheckpoint.events.WorldEventSim */
public final class WorldEventSim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String w) { checks++; System.out.println((ok ? "  OK   " : "  FAIL ") + w); if (!ok) failures++; }
    static final Random ALWAYS = new Random(0) { public double nextDouble() { return 0; } };
    static final Random NEVER = new Random(0) { public double nextDouble() { return 0.999999; } };
    static Ctx ctx(int lv, boolean night, boolean forest, boolean host, boolean calm, float hp) { return new Ctx(lv, night, forest, host, calm, hp); }

    public static void main(String[] a) {
        UUID p = UUID.randomUUID();
        WorldEventBook b = new WorldEventBook();
        long t = 1_000_000L;
        check(b.decide(p, ctx(1, true, true, false, false, 20F), t, ALWAYS) == null, "con olor 0-1 no pasa nada");
        check(b.decide(p, ctx(2, true, true, true, false, 20F), t, ALWAYS) == null, "no con hostiles cerca");
        check(b.decide(p, ctx(2, true, true, false, false, 7F), t, ALWAYS) == null, "no con poca vida");
        check(b.decide(p, ctx(2, true, true, false, true, 20F), t, ALWAYS) == Kind.WATCHER || b.decide(p, ctx(2, true, true, false, true, 20F), t, ALWAYS) == null, "en calma no hay presagio");
        check(b.decide(p, ctx(2, true, true, false, true, 20F), t, ALWAYS) != Kind.OMEN_HOWL, "en calma nunca presagio");
        check(b.decide(p, ctx(2, false, false, false, false, 20F), t, ALWAYS) == Kind.OMEN_HOWL, "presagio con olor 2 (siempre sale con azar 0)");
        check(b.decide(p, ctx(2, false, false, false, false, 20F), t, NEVER) == null, "sin azar no sale");

        int n = 0; Random r = new Random(5);
        for (int i = 0; i < 100000; i++) if (b.decide(p, ctx(2, false, false, false, false, 20F), t, r) == Kind.OMEN_HOWL) n++;
        int nn = 0; for (int i = 0; i < 100000; i++) if (b.decide(p, ctx(2, true, false, false, false, 20F), t, r) == Kind.OMEN_HOWL) nn++;
        check(n > 600 && n < 1000, "dia nivel 2: ~0.8% (" + n + ")");
        check(nn > 1.7 * n, "de noche el doble (" + nn + ")");

        b.record(p, Kind.OMEN_HOWL, t);
        check(b.decide(p, ctx(4, true, true, false, false, 20F), t + 1000, ALWAYS) == null, "6 min de separacion entre eventos");
        check(b.decide(p, ctx(4, true, true, false, false, 20F), t + WorldEventBook.MIN_GAP, ALWAYS) == Kind.WATCHER, "pasada la separacion, el presagio sigue en enfriamiento: otro tipo");
        check(b.decide(p, ctx(4, true, true, false, false, 20F), t + Kind.OMEN_HOWL.cooldown, ALWAYS) == Kind.OMEN_HOWL, "enfriamiento del presagio 15 min");

        // presupuesto
        WorldEventBook q = new WorldEventBook(); long x = t;
        for (int i = 0; i < WorldEventBook.BUDGET_MAX; i++) { q.record(p, Kind.STALKING_PACK, x); x += 10_000; }
        check(q.decide(p, ctx(4, true, true, false, false, 20F), x + 5_000, ALWAYS) == null, "presupuesto: maximo 4 en dos dias");
        check(q.decide(UUID.randomUUID(), ctx(4, true, true, false, false, 20F), x + 5_000, ALWAYS) != null, "el presupuesto es por jugador");
        check(q.decide(p, ctx(4, true, true, false, false, 20F), t + 30_000 + WorldEventBook.BUDGET_WINDOW + 1, ALWAYS) != null, "el presupuesto se recupera");

        // apariciones de sombra (los sucesos anteriores se registran hace 10 000 ticks: separacion cumplida, enfriamientos vigentes)
        Ctx c2 = ctx(2, true, false, false, false, 20F), c3 = ctx(3, false, false, false, false, 20F), c3n = ctx(3, true, false, false, false, 20F), c4 = ctx(4, false, false, false, false, 20F), c4n = ctx(4, true, false, false, false, 20F);
        WorldEventBook sh = new WorldEventBook(); sh.record(p, Kind.OMEN_HOWL, t - 10_000); sh.record(p, Kind.WATCHER, t - 10_000);
        check(sh.decide(p, c2, t, ALWAYS) == null, "sin olor 3 no hay sombras");
        check(sh.decide(p, c3, t, ALWAYS) == Kind.SHADOW_CROSSING, "olor 3: sombra que cruza");
        check(sh.decide(p, c3, t, NEVER) == null, "sin azar no sale");
        WorldEventBook sh2 = new WorldEventBook(); sh2.record(p, Kind.OMEN_HOWL, t - 10_000); sh2.record(p, Kind.WATCHER, t - 10_000); sh2.record(p, Kind.SHADOW_CROSSING, t - 10_000);
        check(sh2.decide(p, c3, t, ALWAYS) == Kind.DISTANT_SILHOUETTE, "con el cruce en enfriamiento: silueta lejana");
        check(sh2.decide(p, c4, t, ALWAYS) == Kind.DISTANT_SILHOUETTE, "de dia la presencia que desaparece no sale");
        WorldEventBook sh3 = new WorldEventBook(); for (Kind k : new Kind[] {Kind.SHADOW_CROSSING, Kind.DISTANT_SILHOUETTE}) sh3.record(p, k, t - 10_000);
        Ctx c4nCalm = ctx(4, true, false, false, true, 20F), c3nCalm = ctx(3, true, false, false, true, 20F);   // calma: el presagio no compite
        check(sh3.decide(p, c4nCalm, t, ALWAYS) == Kind.VANISHING_PRESENCE, "olor 4 de noche: presencia que desaparece");
        check(sh3.decide(p, c3nCalm, t, ALWAYS) == null, "con olor 3 no");
        check(WorldEventBook.Kind.VANISHING_PRESENCE.cooldown > Kind.DISTANT_SILHOUETTE.cooldown && Kind.DISTANT_SILHOUETTE.cooldown > Kind.SHADOW_CROSSING.cooldown, "cuanto mas raro, mas enfriamiento");
        WorldEventBook sh4 = new WorldEventBook(); sh4.record(p, Kind.SHADOW_CROSSING, t - 1_000);
        check(sh4.decide(p, c4n, t, ALWAYS) == null, "un solo suceso a la vez");
        WorldEventBook sh5 = new WorldEventBook(); sh5.record(p, Kind.OMEN_HOWL, t - 10_000); sh5.record(p, Kind.WATCHER, t - 10_000);
        check(sh5.decide(p, ctx(3, false, false, true, false, 20F), t, ALWAYS) == null && sh5.decide(p, ctx(3, false, false, false, true, 20F), t, ALWAYS) == Kind.SHADOW_CROSSING, "sombras: no con hostiles; la calma de lobos no las afecta");

        // escalada
        WorldEventBook e = new WorldEventBook();
        check(e.escalates(p, ctx(3, true, true, false, false, 20F), t, ALWAYS), "con olor 3 en bosque la manada puede seguir al presagio");
        check(!e.escalates(p, ctx(2, true, true, false, false, 20F), t, ALWAYS), "no con olor 2");
        check(!e.escalates(p, ctx(3, true, false, false, false, 20F), t, ALWAYS), "no fuera del bosque");
        check(!e.escalates(p, ctx(3, true, true, false, true, 20F), t, ALWAYS), "no en calma");
        e.record(p, Kind.STALKING_PACK, t);
        check(!e.escalates(p, ctx(3, true, true, false, false, 20F), t + 10_000, ALWAYS), "enfriamiento de la manada");

        // calma
        WorldEventBook c = new WorldEventBook(); c.calm(100, 100, t);
        check(c.calmAt(150, 150, t + 100) && !c.calmAt(400, 100, t + 100), "calma local (160 bloques)");
        check(!c.calmAt(100, 100, t + WorldEventBook.CALM_TICKS), "la calma dura un dia");

        // Return by Death
        WorldEventBook rb = new WorldEventBook(); rb.record(p, Kind.OMEN_HOWL, 100); rb.record(p, Kind.WATCHER, 900); rb.calm(0, 0, 950);
        check(rb.rewind(p, 500) == 2, "RbD deshace el evento y la calma posteriores al checkpoint");
        check(rb.historyOf(p).size() == 1 && rb.calmCount() == 0, "queda el evento anterior; el lider vuelve a vivir");
        check(rb.rewind(p, 500) == 0, "idempotente");

        // persistencia
        WorldEventBook s = new WorldEventBook(); s.record(p, Kind.STALKING_PACK, 77); s.calm(5, -6, 88);
        WorldEventBook s2 = WorldEventBook.read(s.write());
        check(s2.historyOf(p).size() == 1 && s2.historyOf(p).get(0).kind() == Kind.STALKING_PACK && s2.calmCount() == 1, "roundtrip");
        check(WorldEventBook.read(null).calmCount() == 0 && WorldEventBook.read("xx").calmCount() == 0, "read basura");
        check(WorldEventBook.read("ZWE1\nh\tno\tOMEN_HOWL\t1\nc\ta\tb\n" + s.write().substring(5)).historyOf(p).size() == 1, "lineas corruptas se saltan");
        for (int i = 0; i < 30; i++) s.record(p, Kind.WATCHER, 1000 + i);
        check(s.historyOf(p).size() <= WorldEventBook.MAX_HISTORY, "historial acotado");

        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
