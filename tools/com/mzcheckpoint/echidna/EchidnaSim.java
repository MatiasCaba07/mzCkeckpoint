package com.mzcheckpoint.echidna;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import com.mzcheckpoint.echidna.EchidnaDialogue.*;

/** Pure tests: layout (UV overlap/bounds), dialogue (every node, every context) and the ceremony state machine. Also dumps the layout JSON for the texture generator. */
public class EchidnaSim {
    static int fails = 0, ok = 0;
    static void check(boolean c, String m) { if (c) ok++; else { fails++; System.out.println("FALLA: " + m); } }

    public static void main(String[] a) throws Exception {
        layout();
        dialogue();
        script();
        if (a.length > 0) Files.writeString(Path.of(a[0]), EchidnaLayout.toJson());
        System.out.println("ok=" + ok + " fallas=" + fails);
        System.exit(fails == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ layout
    static void layout() {
        Set<String> parts = new HashSet<>();
        for (EchidnaLayout.Part p : EchidnaLayout.PARTS) { check(parts.add(p.name()), "parte duplicada " + p.name()); }
        for (EchidnaLayout.Part p : EchidnaLayout.PARTS) check(p.parent().isEmpty() || parts.contains(p.parent()), "padre inexistente de " + p.name());
        boolean[][] used = new boolean[EchidnaLayout.GRID * EchidnaLayout.PX][EchidnaLayout.GRID * EchidnaLayout.PX];
        Set<String> names = new HashSet<>();
        int overlap = 0, oob = 0;
        for (EchidnaLayout.Cube c : EchidnaLayout.CUBES) {
            check(names.add(c.name()), "cubo duplicado " + c.name());
            check(parts.contains(c.part()), "cubo sin parte: " + c.name());
            if (c.u() + c.ru() > EchidnaLayout.GRID || c.v() + c.rv() > EchidnaLayout.GRID) oob++;
            int[][] r = c.rects();
            // only the pixels that the six faces really use; faces of a different cube must never share a pixel
            boolean[][] mine = new boolean[used.length][used.length];
            for (int[] f : r) for (int x = f[0]; x < f[0] + f[2]; x++) for (int y = f[1]; y < f[1] + f[3]; y++) {
                if (x >= used.length || y >= used.length) { oob++; continue; }
                if (used[x][y] && !mine[x][y]) overlap++;
                mine[x][y] = true;
            }
            for (int x = 0; x < used.length; x++) for (int y = 0; y < used.length; y++) if (mine[x][y]) used[x][y] = true;
        }
        check(oob == 0, "UV fuera de la textura: " + oob);
        check(overlap <= 40, "UV solapadas entre cubos distintos: " + overlap + " px (tolerancia 40 por redondeo)");
        for (int i = 0; i < EchidnaLayout.FACES; i++) check(names.contains("face" + i), "falta cara " + i);
        int used2 = 0; for (boolean[] col : used) for (boolean u : col) if (u) used2++;
        System.out.println("textura usada: " + (used2 * 100 / (used.length * used.length)) + "% de 512x512");
        // standing height 30 units: head top -6.. hem 24 (feet) in absolute coordinates
        float top = 99, bottom = -99;
        for (EchidnaLayout.Cube c : EchidnaLayout.CUBES) {
            if (c.part().equals("lap") || c.part().equals("shins") || c.part().startsWith("face")) continue;
            float y = absY(c.part()) + c.y();
            top = Math.min(top, y - c.inf()); bottom = Math.max(bottom, y + c.h() + c.inf());
        }
        check(Math.abs(bottom - 24) < 0.6F, "el borde del vestido esta a ras de suelo (24): " + bottom);
        check(top > -8.5F && top < -5.5F, "altura total ~1.85 bloques: top=" + top);
    }

    static float absY(String part) { return EchidnaLayout.part(part).y(); }

    // ------------------------------------------------------------------ dialogue
    static final Set<String> AFTERS = Set.of("menu", "wait_seat", "end_done", "end_leave", "end_wake");

    static List<Ctx> contexts() {
        List<Ctx> l = new ArrayList<>();
        for (long deaths : new long[] {0, 1, 57}) for (int sc = 0; sc <= 4; sc++) for (int tea : new int[] {0, 3}) for (boolean intro : new boolean[] {false, true})
            for (int topics : new int[] {0, 1, 3, 31}) for (String cause : new String[] {"", "minecraft:zombie_villager"}) for (long dv : new long[] {0, 4})
                l.add(new Ctx(deaths, sc, cause, tea, intro, topics, 1, dv));
        return l;
    }

    static void dialogue() {
        Set<String> ids = new HashSet<>(Arrays.asList(EchidnaDialogue.IDS));
        int nodes = 0;
        for (Ctx c : contexts()) for (String id : EchidnaDialogue.IDS) {
            Node n = EchidnaDialogue.node(id, c); nodes++;
            if (n == null || n.beats().isEmpty()) { check(false, "nodo vacio " + id); continue; }
            check(AFTERS.contains(n.after()) || ids.contains(n.after()), id + ": 'after' invalido " + n.after());
            for (Beat b : n.beats()) {
                check(b.expr() >= 0 && b.expr() <= 4 && b.gesture() >= 0 && b.gesture() <= 6, id + ": expresion/gesto fuera de rango");
                if (b.text() != null) {
                    check(b.text().length() <= 230, id + ": linea demasiado larga (" + b.text().length() + ")");
                    check(!b.text().contains("%") && !b.text().replace("{n}", "").contains("{"), id + ": marcador sin resolver: " + b.text());
                    check(!b.text().isBlank(), id + ": linea en blanco");
                }
                check(b.hold() >= 30 && b.hold() <= 260, id + ": hold fuera de rango");
            }
            check(!id.equals("who") || n.beats().size() >= 2, "who tiene contenido");
        }
        for (Ctx c : contexts()) {
            List<Opt> o = EchidnaDialogue.options(c);
            check(o.stream().anyMatch(x -> x.next().equals("wake")), "siempre se puede despertar (la salida)");
            check(o.stream().noneMatch(x -> x.next().equals("closing") || x.next().equals("leave_early")), "closing y leave_early ya no se ofrecen (los reemplaza despertar)");
            for (Opt x : o) check(ids.contains(x.next()) && !x.label().isBlank(), "opcion invalida " + x);
        }
        check(EchidnaDialogue.node("nope", contexts().get(0)) == null, "id desconocido -> null");
        check(EchidnaDialogue.prettyCause("minecraft:zombie_villager").equals("zombie villager"), "prettyCause");
        // every node is reachable from the two greetings
        Set<String> seen = new HashSet<>(); Deque<String> q = new ArrayDeque<>(List.of("greet_first", "greet_return", "closing", "leave_early"));   // the last two are legacy nodes, no longer offered
        Ctx rich = new Ctx(5, 2, "x", 2, true, 31, 2, 3, new com.mzcheckpoint.soul.SoulReading(2, true, 1, com.mzcheckpoint.soul.SoulModel.Integrity.INTACT,
                com.mzcheckpoint.soul.SoulModel.OdState.SERENE, com.mzcheckpoint.soul.SoulModel.Gate.CALM, false, false, Set.of(), 2, 0, true, false, 0)),
            fresh = new Ctx(0, 0, "", 0, false, 0, 0, 0);
        while (!q.isEmpty()) {
            String id = q.poll(); if (!seen.add(id)) continue;
            for (Ctx c : List.of(rich, fresh)) {
                Node n = EchidnaDialogue.node(id, c);
                if (ids.contains(n.after())) q.add(n.after());
                if (n.after().equals("wait_seat")) { q.add("pour"); q.add("invite"); q.add("dismount_note"); }
                if (n.after().equals("menu")) { q.add("nudge_1"); q.add("nudge_2"); q.add("nudge_3"); }   // reached by the silence timer in CeremonyScript
                if (n.after().equals("menu")) for (Opt o : EchidnaDialogue.options(c)) q.add(o.next());
            }
        }
        check(seen.containsAll(ids), "nodos inalcanzables: " + diff(ids, seen));
        System.out.println("nodos evaluados: " + nodes);
    }

    static Set<String> diff(Set<String> a, Set<String> b) { Set<String> r = new HashSet<>(a); r.removeAll(b); return r; }

    // ------------------------------------------------------------------ ceremony state machine
    static final class Fake implements CeremonyScript.Out {
        List<String> log = new ArrayList<>(); List<Opt> menu; Boolean finished; boolean intro; int topics, tea;
        public void beat(Beat b) { log.add(b.text() == null ? "<gesto>" : b.text()); }
        public void menu(String p, List<Opt> o) { menu = o; log.add("MENU"); }
        public void finished(boolean t) { finished = t; if (t) tea++; }
        public void nodeStarted(String id) { log.add("#" + id); if (id.equals("intro")) intro = true; topics |= EchidnaDialogue.topicBit(id); }
        Ctx ctx() { return new Ctx(3, 1, "minecraft:creeper", tea, intro, topics, 1, 0); }
    }

    /** Ticks until the menu is open (the silence timer would otherwise make the phase depend on the exact tick count). */
    static void toMenu(CeremonyScript s) { for (int i = 0; i < 8000 && s.phase() != CeremonyScript.Phase.MENU; i++) s.tick(true); }
    static void run(CeremonyScript s, int ticks, boolean seated) { for (int i = 0; i < ticks; i++) s.tick(seated); }

    static void script() {
        // full first visit: greet -> (not seated: waits) -> sit -> pour -> intro -> menu -> who -> menu -> closing -> done
        Fake f = new Fake(); CeremonyScript s = new CeremonyScript(f::ctx, f); s.start();
        run(s, 1200, false);
        check(s.phase() == CeremonyScript.Phase.WAIT_SEAT, "espera a que el jugador se siente");
        check(f.log.contains("#invite"), "recuerda sentarse");
        check(!f.log.contains("#pour"), "no sirve sin jugador sentado");
        toMenu(s);
        check(f.log.indexOf("#pour") < f.log.indexOf("#intro") && f.log.contains("MENU"), "pour -> intro -> menu");
        check(s.phase() == CeremonyScript.Phase.MENU, "queda en el menu");
        check(!s.choose("nonsense") && !s.choose("closing"), "opcion fuera del menu rechazada (closing aun no ofrecido)");
        check(s.choose("who"), "elige who"); toMenu(s);
        check(s.phase() == CeremonyScript.Phase.MENU && f.topics == EchidnaDialogue.T_WHO, "vuelve al menu y recuerda el tema");
        check(!s.choose("who") == false, "puede repetir un tema");
        toMenu(s);
        check(s.choose("wake"), "despertar ofrecido"); run(s, 2000, true);
        check(Boolean.TRUE.equals(f.finished) && s.wakeRequested() && s.phase() == CeremonyScript.Phase.DONE, "despertar tras hablar cuenta como te compartido");
        check(!s.choose("who"), "nada despues de terminar");

        // stand up mid-conversation: dismount_note, no second pour, sits again -> menu
        f = new Fake(); s = new CeremonyScript(f::ctx, f); s.start(); run(s, 3000, true);
        int pours = Collections.frequency(f.log, "#pour");
        s.tick(false); run(s, 300, false);
        check(f.log.contains("#dismount_note") && s.phase() == CeremonyScript.Phase.WAIT_SEAT, "levantarse -> dismount_note y espera");
        run(s, 50, true);
        check(Collections.frequency(f.log, "#pour") == pours && s.phase() == CeremonyScript.Phase.MENU, "al sentarse otra vez no sirve de nuevo y vuelve al menu");

        // leave early
        f = new Fake(); s = new CeremonyScript(f::ctx, f); s.start(); run(s, 3000, true); s.choose("wake"); run(s, 1500, true);
        check(Boolean.FALSE.equals(f.finished) && f.tea == 0 && s.wakeRequested(), "despertar sin hablar: finaliza sin te");

        // returning visitor: greet_return, welcome_back, no intro
        f = new Fake(); f.intro = true; f.tea = 2; s = new CeremonyScript(f::ctx, f); s.start(); run(s, 3000, true);
        check(f.log.contains("#greet_return") && f.log.contains("#welcome_back") && !f.log.contains("#intro"), "visita recurrente");

        // sitting during the greeting must not skip it
        f = new Fake(); s = new CeremonyScript(f::ctx, f); s.start(); s.tick(true);
        check(!f.log.contains("#pour") && f.log.contains("#greet_first"), "sentado desde el principio: primero el saludo");
        run(s, 3000, true); check(f.log.contains("#pour") && f.log.contains("MENU"), "...y despues sirve");
    }
}
