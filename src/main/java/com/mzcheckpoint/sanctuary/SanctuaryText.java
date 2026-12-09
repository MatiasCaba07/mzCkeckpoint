package com.mzcheckpoint.sanctuary;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.mzcheckpoint.divergence.DivergenceRules;
import com.mzcheckpoint.memory.MemoryKeys;

/** Everything the Sanctuary screen WRITES, as plain data (pure Java, testable). The screen only draws it. */
public final class SanctuaryText {
    private SanctuaryText() {}

    public enum Tone { NORMAL, DIM, GOLD, HEADER, DEATH }
    public record Line(String text, Tone tone) {}

    static final String[] TYPE_ORDER = {"PLACE", "CREATURE", "DEATH", "EVENT", "DECISION", "ITEM"};
    static final String[] TYPE_TITLE = {"Lugares", "Criaturas", "Muertes", "Sucesos", "Decisiones", "Objetos"};

    public static String pointLabel(String id) {
        DivergenceRules.Point p = DivergenceRules.point(id);
        return p == null ? MemoryKeys.label(id) : p.label();
    }

    public static String optionLabel(String point, String option) {
        DivergenceRules.Option o = DivergenceRules.option(point, option);
        return o == null ? MemoryKeys.label(option) : o.label();
    }

    public static String resultLabel(String result) {
        return switch (result == null ? "" : result) {
            case "DEATH" -> "Terminó en muerte";
            case "OPEN" -> "En curso";
            case "RESET" -> "Cerrado sin morir";
            default -> "Desconocido";
        };
    }

    public static String eventLabel(String id) {
        if (id == null) return "";
        if (id.startsWith("decision:")) {
            String[] f = id.split(":", 3);
            if (f.length == 3) return "Decidiste: " + pointLabel(f[1]) + " - " + optionLabel(f[1], f[2]);
        }
        return switch (id) {
            case "witch:whisper" -> "Oíste un susurro";
            case "witch:dark_pulse" -> "La oscuridad pulsó a tu alrededor";
            case "witch:apparition_near" -> "Una sombra apareció cerca";
            case "witch:apparition_visited" -> "Una sombra volvió a un lugar conocido";
            case "witch:message" -> "Sentiste un mensaje en el aire";
            default -> MemoryKeys.label(id.replace(':', '_'));
        };
    }

    static String where(String dim, int x, int y, int z) {
        return (dim == null || dim.isEmpty() ? "?" : MemoryKeys.label(dim)) + " (" + x + ", " + y + ", " + z + ")";
    }

    public static List<Line> cycleLines(SanctuarySnapshot s, SanctuarySnapshot.CycleView c) {
        List<Line> out = new ArrayList<>();
        if (c == null) { out.add(new Line("Sin ciclos todavía.", Tone.DIM)); return out; }
        out.add(new Line("Ciclo " + c.id(), Tone.HEADER));
        if (c.diverged()) out.add(new Line("Línea alternativa", Tone.GOLD));
        out.add(new Line(resultLabel(c.result()), c.open() ? Tone.NORMAL : Tone.DEATH));
        if (!c.open()) out.add(new Line("Duración: " + SanctuaryModel.duration(c.durationMs()), Tone.NORMAL));
        out.add(new Line("Comenzó en " + where(c.startDim(), c.sx(), c.sy(), c.sz()), Tone.DIM));
        if (!c.open()) out.add(new Line("Terminó en " + where(c.endDim(), c.ex(), c.ey(), c.ez()), Tone.DIM));
        if (c.cause() != null && !c.cause().isEmpty()) out.add(new Line("Causa: " + MemoryKeys.label(c.cause()), Tone.NORMAL));
        out.add(new Line("Recuerdos nuevos: " + c.newMemories(), Tone.NORMAL));

        out.add(new Line("Decisiones", Tone.HEADER));
        boolean any = false;
        for (SanctuarySnapshot.DecisionView d : s.decisions) {
            if (d.cycle() != c.id()) continue;
            any = true;
            String base = pointLabel(d.point()) + ": " + optionLabel(d.point(), d.option());
            switch (d.kind()) {
                case "CHANGED" -> out.add(new Line(base + "  (distinto a la vez anterior)", Tone.GOLD));
                case "SAME" -> out.add(new Line(base + "  (igual que antes)", Tone.NORMAL));
                default -> out.add(new Line(base, Tone.NORMAL));
            }
        }
        if (!any) out.add(new Line("Ninguna en este ciclo.", Tone.DIM));

        out.add(new Line("Sucesos", Tone.HEADER));
        boolean ev = false;
        for (String e : c.events()) {
            if (e.startsWith("decision:")) continue;   // already listed above
            ev = true;
            out.add(new Line(eventLabel(e), Tone.NORMAL));
        }
        if (!ev) out.add(new Line("Nada notable.", Tone.DIM));
        return out;
    }

    public static List<Line> memoryLines(SanctuarySnapshot s) {
        List<Line> out = new ArrayList<>();
        for (int t = 0; t < TYPE_ORDER.length; t++) {
            final String type = TYPE_ORDER[t];
            List<SanctuarySnapshot.MemoryView> group = new ArrayList<>();
            for (SanctuarySnapshot.MemoryView m : s.memories) if (m.type().equals(type)) group.add(m);
            if (group.isEmpty()) continue;
            group.sort(Comparator.comparingInt(SanctuarySnapshot.MemoryView::lastCycle).reversed());
            out.add(new Line(TYPE_TITLE[t] + " (" + group.size() + ")", Tone.HEADER));
            for (SanctuarySnapshot.MemoryView m : group) {
                boolean secret = m.key().startsWith(SanctuaryModel.SECRET_PREFIX);
                out.add(new Line((secret ? "* " : "") + m.label(), secret ? Tone.GOLD : Tone.NORMAL));
                String d = "ciclo " + m.firstCycle() + (m.lastCycle() != m.firstCycle() ? " a " + m.lastCycle() : "")
                    + " - visto " + m.seen() + (m.seen() == 1 ? " vez" : " veces");
                if (m.hasPos()) d += " - " + where(m.dim(), m.x(), m.y(), m.z());
                out.add(new Line("   " + d, Tone.DIM));
            }
        }
        if (out.isEmpty()) out.add(new Line("Todavía no recuerdas nada.", Tone.DIM));
        return out;
    }

    /** Grid cell of a divergence point in a cycle: 0 = no decision, 1 = first option, 2 = second option, 3 = another option. */
    public static int cell(SanctuarySnapshot s, int cycle, String point) {
        SanctuarySnapshot.DecisionView d = s.decision(cycle, point);
        if (d == null) return 0;
        DivergenceRules.Point p = DivergenceRules.point(point);
        if (p == null) return 3;
        for (int i = 0; i < p.options().size(); i++) if (p.options().get(i).id().equals(d.option())) return i + 1;
        return 3;
    }

    public static boolean cellChanged(SanctuarySnapshot s, int cycle, String point) {
        SanctuarySnapshot.DecisionView d = s.decision(cycle, point);
        return d != null && d.kind().equals("CHANGED");
    }
}
