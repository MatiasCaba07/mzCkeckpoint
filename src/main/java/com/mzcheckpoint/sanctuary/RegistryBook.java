package com.mzcheckpoint.sanctuary;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.mzcheckpoint.divergence.DivergenceRules;
import com.mzcheckpoint.memory.MemoryKeys;
import com.mzcheckpoint.witch.WitchModel;

/**
 * Registro de Memorias del atril (pure Java, no Minecraft classes): what each chapter of the book SAYS.
 *
 * Everything comes from a {@link SanctuarySnapshot} (a read-only copy of the player's own MemoryBook). Nothing is invented:
 * a chapter with nothing real to show says so. The client only lays these rows out and draws them
 * ({@link RegistryPager} + SanctuaryScreen).
 */
public final class RegistryBook {
    private RegistryBook() {}

    public enum Category {
        CYCLES("Ciclos", "Ciclos", "Cada regreso deja su huella."),
        DEATHS("Muertes", "Muertes", "Lo que te llevó, y dónde."),
        MEMORIES("Recuerdos", "Recuerdos", "Lo que tu mente conserva."),
        DECISIONS("Decisiones", "Decisiones", "Caminos que elegiste recorrer."),
        DIVERGENCES("Divergencias", "Divergencias", "Donde un ciclo se apartó de otro."),
        SECRETS("Secretos", "Secretos", "Lo que solo tú conoces."),
        PLACES("Lugares", "Lugares", "Sitios que ya has pisado."),
        WITCH("Presencia de la Bruja", "La Bruja", "Un olor que no se va.");

        public final String title, tab, epigraph;
        Category(String title, String tab, String epigraph) { this.title = title; this.tab = tab; this.epigraph = epigraph; }
    }

    /**
     * TITLE (2 lines: name + rule) | EPIGRAPH | HEAD (section) | CYCLE (head with a node on the temporal spine; tag 0 death, 1 open, 2 alternative line)
     * TEXT | NOTE (dim) | GOLD | DEATH | GRID (text = divergence point id) | METER (text = scent 0..1000) | GAP
     */
    public enum Style { TITLE, EPIGRAPH, HEAD, CYCLE, TEXT, NOTE, GOLD, DEATH, GRID, METER, GAP }

    public record Row(Style style, String text, boolean spine, int tag) {}

    private static Row row(Style st, String t) { return new Row(st, t, false, 0); }
    private static Row spine(Style st, String t) { return new Row(st, t, true, 0); }

    public static List<Row> rows(Category c, SanctuarySnapshot s) {
        List<Row> r = new ArrayList<>();
        if (c == null) return r;
        if (s == null) s = new SanctuarySnapshot();
        r.add(row(Style.TITLE, c.title));
        r.add(row(Style.EPIGRAPH, c.epigraph));
        r.add(row(Style.GAP, ""));
        try {
            switch (c) {
                case CYCLES -> cycles(r, s);
                case DEATHS -> deaths(r, s);
                case MEMORIES -> memories(r, s);
                case DECISIONS -> decisions(r, s);
                case DIVERGENCES -> divergences(r, s);
                case SECRETS -> secrets(r, s);
                case PLACES -> places(r, s);
                case WITCH -> witch(r, s);
            }
        } catch (RuntimeException e) {
            r.add(row(Style.NOTE, "Esta página está dañada y no se puede leer."));
        }
        return r;
    }

    // ------------------------------------------------------------------ helpers

    static String times(int n) { return n + (n == 1 ? " vez" : " veces"); }

    /** Spanish name for the common vanilla damage ids; anything else keeps the generic readable label. */
    public static String causeLabel(String id) {
        if (id == null || id.isEmpty()) return "Causa desconocida";
        return switch (id) {
            case "fall" -> "Caída";
            case "drown" -> "Ahogamiento";
            case "lava" -> "Lava";
            case "inFire", "onFire" -> "Fuego";
            case "explosion", "explosion.player" -> "Explosión";
            case "starve" -> "Hambre";
            case "outOfWorld" -> "El vacío";
            case "mob", "mobProjectile" -> "Ataque de una criatura";
            case "player" -> "Ataque de un jugador";
            case "arrow" -> "Flecha";
            case "magic", "indirectMagic" -> "Magia";
            case "wither" -> "Descomposición";
            case "cactus" -> "Cactus";
            case "freeze" -> "Congelación";
            case "lightningBolt" -> "Rayo";
            case "generic", "genericKill" -> "Causa desconocida";
            default -> MemoryKeys.label(id);
        };
    }

    private static List<SanctuarySnapshot.CycleView> newestFirst(SanctuarySnapshot s) {
        List<SanctuarySnapshot.CycleView> l = new ArrayList<>(s.cycles);
        l.sort(Comparator.comparingInt(SanctuarySnapshot.CycleView::id).reversed());
        return l;
    }

    private static List<SanctuarySnapshot.DecisionView> decisionsNewestFirst(SanctuarySnapshot s) {
        List<SanctuarySnapshot.DecisionView> l = new ArrayList<>(s.decisions);
        l.sort(Comparator.comparingInt(SanctuarySnapshot.DecisionView::cycle).reversed());
        return l;
    }

    private static List<SanctuarySnapshot.MemoryView> memoriesOf(SanctuarySnapshot s, java.util.function.Predicate<SanctuarySnapshot.MemoryView> f) {
        List<SanctuarySnapshot.MemoryView> l = new ArrayList<>();
        for (SanctuarySnapshot.MemoryView m : s.memories) if (f.test(m)) l.add(m);
        l.sort(Comparator.comparingInt(SanctuarySnapshot.MemoryView::lastCycle).reversed().thenComparing(SanctuarySnapshot.MemoryView::label));
        return l;
    }

    private static boolean isSecret(SanctuarySnapshot.MemoryView m) { return m.key().startsWith(SanctuaryModel.SECRET_PREFIX); }
    private static boolean isWitch(SanctuarySnapshot.MemoryView m) { return m.type().equals("EVENT") && m.key().startsWith("witch:"); }

    private static void note(List<Row> r, String t) { r.add(row(Style.NOTE, t)); }

    // ------------------------------------------------------------------ chapters

    private static void cycles(List<Row> r, SanctuarySnapshot s) {
        r.add(row(Style.TEXT, "Ciclo actual: " + s.currentCycle));
        r.add(row(Style.TEXT, "Ciclos vividos: " + s.cyclesStarted));
        r.add(row(Style.TEXT, "Muertes: " + s.deaths));
        r.add(row(Style.TEXT, "Checkpoints usados: " + s.checkpointsUsed));
        r.add(row(Style.GAP, ""));
        if (s.cycles.isEmpty()) { note(r, "Todavía no hay ciclos que recordar."); return; }
        for (SanctuarySnapshot.CycleView c : newestFirst(s)) {
            r.add(new Row(Style.CYCLE, "Ciclo " + c.id(), true, c.open() ? 1 : c.diverged() ? 2 : 0));
            if (c.diverged()) r.add(spine(Style.GOLD, "Línea alternativa"));
            r.add(spine(c.open() ? Style.TEXT : Style.DEATH, SanctuaryText.resultLabel(c.result())));
            if (!c.open()) r.add(spine(Style.NOTE, "Duración: " + SanctuaryModel.duration(c.durationMs())));
            r.add(spine(Style.NOTE, "Comenzó en " + SanctuaryText.where(c.startDim(), c.sx(), c.sy(), c.sz())));
            if (!c.open()) r.add(spine(Style.NOTE, "Terminó en " + SanctuaryText.where(c.endDim(), c.ex(), c.ey(), c.ez())));
            r.add(spine(Style.GAP, ""));
        }
        if (s.cyclesStarted > s.cycles.size())
            note(r, "El libro solo guarda a la vista los últimos " + s.cycles.size() + " ciclos.");
    }

    private static void deaths(List<Row> r, SanctuarySnapshot s) {
        r.add(row(Style.TEXT, "Muertes: " + s.deaths));
        List<SanctuarySnapshot.CycleView> dead = new ArrayList<>();
        for (SanctuarySnapshot.CycleView c : newestFirst(s)) if (c.result().equals("DEATH")) dead.add(c);
        List<SanctuarySnapshot.MemoryView> causes = memoriesOf(s, m -> m.type().equals("DEATH"));
        causes.sort(Comparator.comparingInt(SanctuarySnapshot.MemoryView::seen).reversed());
        if (s.deaths == 0 && dead.isEmpty() && causes.isEmpty()) {
            r.add(row(Style.GAP, ""));
            note(r, "Todavía no has muerto.");
            return;
        }
        if (!causes.isEmpty()) {
            r.add(row(Style.GAP, ""));
            r.add(row(Style.HEAD, "Causas conocidas"));
            for (SanctuarySnapshot.MemoryView m : causes) r.add(row(Style.TEXT, causeLabel(m.key()) + " - " + times(m.seen())));
        }
        if (!dead.isEmpty()) {
            r.add(row(Style.GAP, ""));
            r.add(row(Style.HEAD, "Muertes recientes"));
            for (SanctuarySnapshot.CycleView c : dead) {
                r.add(row(Style.DEATH, "Ciclo " + c.id() + ": " + causeLabel(c.cause())));
                r.add(row(Style.NOTE, "tras " + SanctuaryModel.duration(c.durationMs()) + ", en " + SanctuaryText.where(c.endDim(), c.ex(), c.ey(), c.ez())));
            }
        }
    }

    private static void memories(List<Row> r, SanctuarySnapshot s) {
        String[] types = {"CREATURE", "ITEM", "EVENT"};
        String[] titles = {"Criaturas", "Objetos", "Sucesos"};
        boolean any = false;
        for (int i = 0; i < types.length; i++) {
            final String type = types[i];
            List<SanctuarySnapshot.MemoryView> g = memoriesOf(s, m -> m.type().equals(type) && !isSecret(m) && !isWitch(m));
            if (g.isEmpty()) continue;
            any = true;
            r.add(row(Style.HEAD, titles[i] + " (" + g.size() + ")"));
            for (SanctuarySnapshot.MemoryView m : g) {
                r.add(row(Style.TEXT, m.label()));
                r.add(row(Style.NOTE, "ciclo " + m.firstCycle() + (m.lastCycle() != m.firstCycle() ? " a " + m.lastCycle() : "") + " - " + times(m.seen())));
            }
            r.add(row(Style.GAP, ""));
        }
        if (!any) note(r, "Todavía no recuerdas nada más.");
    }

    private static void decisions(List<Row> r, SanctuarySnapshot s) {
        if (s.decisions.isEmpty()) { note(r, "Aún no has tomado ninguna decisión que el mundo recuerde."); return; }
        boolean heads = false;
        for (DivergenceRules.Point p : DivergenceRules.all()) {
            boolean any = false;
            for (DivergenceRules.Option o : p.options()) if (s.count(p.id(), o.id()) > 0) any = true;
            if (!any) continue;
            if (!heads) { r.add(row(Style.HEAD, "Lo que has elegido")); heads = true; }
            r.add(row(Style.TEXT, p.label()));
            for (DivergenceRules.Option o : p.options()) {
                int n = s.count(p.id(), o.id());
                if (n > 0) r.add(row(Style.NOTE, "· " + o.label() + ": " + times(n)));
            }
        }
        r.add(row(Style.GAP, ""));
        r.add(row(Style.HEAD, "Registro"));
        for (SanctuarySnapshot.DecisionView d : decisionsNewestFirst(s)) {
            String base = "Ciclo " + d.cycle() + ": " + SanctuaryText.pointLabel(d.point()) + " - " + SanctuaryText.optionLabel(d.point(), d.option());
            switch (d.kind()) {
                case "CHANGED" -> r.add(row(Style.GOLD, base + " (distinto)"));
                case "SAME" -> r.add(row(Style.TEXT, base + " (igual)"));
                default -> r.add(row(Style.TEXT, base));
            }
        }
    }

    private static void divergences(List<Row> r, SanctuarySnapshot s) {
        r.add(row(Style.TEXT, "Divergencias: " + s.divergences));
        r.add(row(Style.NOTE, "Una divergencia nace cuando eliges distinto que la vez anterior."));
        r.add(row(Style.GAP, ""));
        for (DivergenceRules.Point p : DivergenceRules.all()) {
            r.add(row(Style.HEAD, p.label()));
            if (!s.cycles.isEmpty()) r.add(row(Style.GRID, p.id()));   // right under the heading: the pager keeps them together
            for (DivergenceRules.Option o : p.options()) {
                int n = s.count(p.id(), o.id());
                r.add(row(n > 0 ? Style.TEXT : Style.NOTE, "· " + (n > 0 ? o.label() + ": " + times(n) : "???")));
            }
            r.add(s.hasSecret(p.id()) ? row(Style.GOLD, "Conoces ambos destinos") : row(Style.NOTE, "Un destino todavía te es desconocido"));
            r.add(row(Style.GAP, ""));
        }
        List<SanctuarySnapshot.DecisionView> changed = new ArrayList<>();
        for (SanctuarySnapshot.DecisionView d : decisionsNewestFirst(s)) if (d.kind().equals("CHANGED")) changed.add(d);
        r.add(row(Style.HEAD, "Desvíos"));
        if (changed.isEmpty()) { note(r, "Todavía no te has apartado de tu propio camino."); return; }
        for (SanctuarySnapshot.DecisionView d : changed) {
            r.add(row(Style.GOLD, "Ciclo " + d.cycle() + ": " + SanctuaryText.pointLabel(d.point())));
            String before = previousOption(s, d);
            r.add(row(Style.NOTE, (before == null ? "" : "antes: " + SanctuaryText.optionLabel(d.point(), before) + " - ")
                + "ahora: " + SanctuaryText.optionLabel(d.point(), d.option())));
        }
    }

    /** The option chosen at the same point in the closest EARLIER cycle that is still in the snapshot, or null. */
    static String previousOption(SanctuarySnapshot s, SanctuarySnapshot.DecisionView d) {
        String found = null;
        int best = -1;
        for (SanctuarySnapshot.DecisionView o : s.decisions)
            if (o.point().equals(d.point()) && o.cycle() < d.cycle() && o.cycle() > best) { best = o.cycle(); found = o.option(); }
        return found;
    }

    private static void secrets(List<Row> r, SanctuarySnapshot s) {
        int total = DivergenceRules.all().size(), known = 0;
        for (DivergenceRules.Point p : DivergenceRules.all()) {
            if (!s.hasSecret(p.id())) continue;
            known++;
            r.add(row(Style.GOLD, "Conoces ambos destinos"));
            r.add(row(Style.TEXT, p.label()));
            StringBuilder sb = new StringBuilder("Viste: ");
            for (int i = 0; i < p.options().size(); i++) { if (i > 0) sb.append(" y "); sb.append(p.options().get(i).label()); }
            r.add(row(Style.NOTE, sb.toString()));
            r.add(row(Style.GAP, ""));
        }
        if (known == 0) note(r, "Todavía no has descubierto ningún secreto.");
        else r.add(row(Style.TEXT, "Secretos descubiertos: " + known));
        if (total - known > 0) {
            r.add(row(Style.GAP, ""));
            for (int i = 0; i < total - known; i++) r.add(row(Style.NOTE, "??? Un destino que aún no conoces"));
        }
    }

    private static void places(List<Row> r, SanctuarySnapshot s) {
        String[] prefix = {"dim:", "biome:", "pos:"};
        String[] titles = {"Dimensiones", "Biomas", "Donde caíste"};
        boolean any = false;
        for (int i = 0; i < prefix.length; i++) {
            final String pre = prefix[i];
            List<SanctuarySnapshot.MemoryView> g = memoriesOf(s, m -> m.type().equals("PLACE") && m.key().startsWith(pre));
            if (g.isEmpty()) continue;
            any = true;
            r.add(row(Style.HEAD, titles[i] + " (" + g.size() + ")"));
            for (SanctuarySnapshot.MemoryView m : g) {
                if (pre.equals("pos:")) {
                    r.add(row(Style.DEATH, "Ciclo " + m.firstCycle()));
                    r.add(row(Style.NOTE, SanctuaryText.where(m.dim(), m.x(), m.y(), m.z())));
                } else {
                    r.add(row(Style.TEXT, m.label()));
                    r.add(row(Style.NOTE, "desde el ciclo " + m.firstCycle() + (m.hasPos() ? " - " + SanctuaryText.where(m.dim(), m.x(), m.y(), m.z()) : "")));
                }
            }
            r.add(row(Style.GAP, ""));
        }
        List<SanctuarySnapshot.MemoryView> other = memoriesOf(s, m -> m.type().equals("PLACE")
            && !m.key().startsWith("dim:") && !m.key().startsWith("biome:") && !m.key().startsWith("pos:"));
        if (!other.isEmpty()) {
            any = true;
            r.add(row(Style.HEAD, "Otros lugares (" + other.size() + ")"));
            for (SanctuarySnapshot.MemoryView m : other) r.add(row(Style.TEXT, m.label()));
        }
        if (!any) note(r, "Todavía no recuerdas ningún lugar.");
    }

    public static String levelText(int level) {
        return switch (level) {
            case 0 -> "Nada te sigue.";
            case 1 -> "Un rastro leve se pega a tu ropa.";
            case 2 -> "El olor se vuelve difícil de ignorar.";
            case 3 -> "Algo te precede dondequiera que vayas.";
            default -> "Ya no puedes ocultarlo.";
        };
    }

    private static void witch(List<Row> r, SanctuarySnapshot s) {
        int level = WitchModel.levelOf(s.scent);
        r.add(row(Style.HEAD, "Olor de la Bruja"));
        r.add(row(Style.METER, Integer.toString(Math.max(0, Math.min(1000, s.scent)))));
        r.add(row(Style.TEXT, "Nivel " + level + " de " + (WitchModel.LEVEL_AT.length - 1)));
        r.add(row(Style.NOTE, levelText(level)));
        r.add(row(Style.NOTE, "Crece con cada muerte y se disipa mientras vives."));
        r.add(row(Style.GAP, ""));
        r.add(row(Style.HEAD, "Lo que has percibido"));
        List<SanctuarySnapshot.MemoryView> ev = memoriesOf(s, RegistryBook::isWitch);
        if (ev.isEmpty()) {
            note(r, level == 0 ? "La Bruja aún no se ha manifestado." : "Aún no has percibido ninguna señal.");
            return;
        }
        for (SanctuarySnapshot.MemoryView m : ev) {
            r.add(row(Style.TEXT, SanctuaryText.eventLabel(m.key())));
            r.add(row(Style.NOTE, "ciclo " + m.firstCycle() + (m.lastCycle() != m.firstCycle() ? " a " + m.lastCycle() : "") + " - " + times(m.seen())));
        }
    }
}
