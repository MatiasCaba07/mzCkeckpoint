package com.mzcheckpoint.sanctuary;

import java.util.ArrayList;
import java.util.List;

/**
 * A read-only, bounded picture of a player's MemoryBook, made to travel to the client and be drawn by the
 * Sanctuary screen. Pure Java (no Minecraft classes). The text form is a few tab-separated lines; decoding is
 * lenient: a damaged line is skipped, it never throws.
 */
public final class SanctuarySnapshot {
    public static final int MAX_CYCLES = 40, MAX_DECISIONS = 80, MAX_MEMORIES = 150, MAX_EVENTS = 8;
    /** Strings travel with writeUtf(..., 32767): stay clearly below that. */
    public static final int MAX_CHARS = 30000;

    public record CycleView(int id, String result, long startMs, long endMs, String startDim, String endDim,
                            int sx, int sy, int sz, int ex, int ey, int ez, String cause, int newMemories,
                            boolean diverged, List<String> events) {
        public long durationMs() { return endMs > startMs ? endMs - startMs : 0; }
        public boolean open() { return "OPEN".equals(result); }
    }

    public record DecisionView(int cycle, String point, String option, String kind) {}
    public record PointCount(String point, String option, int times) {}
    public record MemoryView(String type, String key, String label, int firstCycle, int lastCycle, int seen,
                             boolean hasPos, String dim, int x, int y, int z) {}

    public int scent, level, currentCycle;
    public long deaths, cyclesStarted, checkpointsUsed, divergences;
    public final List<CycleView> cycles = new ArrayList<>();
    public final List<DecisionView> decisions = new ArrayList<>();
    public final List<PointCount> counts = new ArrayList<>();
    public final List<String> secrets = new ArrayList<>();   // points whose two fates are both known
    public final List<MemoryView> memories = new ArrayList<>();

    public int count(String point, String option) {
        for (PointCount c : counts) if (c.point().equals(point) && c.option().equals(option)) return c.times();
        return 0;
    }

    public boolean hasSecret(String point) { return secrets.contains(point); }

    public CycleView cycle(int id) {
        for (CycleView c : cycles) if (c.id() == id) return c;
        return null;
    }

    public DecisionView decision(int cycle, String point) {
        for (DecisionView d : decisions) if (d.cycle() == cycle && d.point().equals(point)) return d;
        return null;
    }

    // ------------------------------------------------------------------ text form

    static String s(String v) {
        if (v == null) return "";
        return v.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    public String encode() {
        StringBuilder sb = new StringBuilder(2048);
        sb.append("H\t").append(scent).append('\t').append(deaths).append('\t').append(cyclesStarted).append('\t')
          .append(checkpointsUsed).append('\t').append(divergences).append('\t').append(currentCycle).append('\n');
        for (CycleView c : cycles) {
            sb.append("C\t").append(c.id()).append('\t').append(s(c.result())).append('\t').append(c.startMs()).append('\t')
              .append(c.endMs()).append('\t').append(s(c.startDim())).append('\t').append(s(c.endDim())).append('\t')
              .append(c.sx()).append('\t').append(c.sy()).append('\t').append(c.sz()).append('\t')
              .append(c.ex()).append('\t').append(c.ey()).append('\t').append(c.ez()).append('\t')
              .append(s(c.cause())).append('\t').append(c.newMemories()).append('\t').append(c.diverged() ? 1 : 0).append('\t');
            for (int i = 0; i < c.events().size(); i++) { if (i > 0) sb.append('|'); sb.append(s(c.events().get(i)).replace('|', '/')); }
            sb.append('\n');
        }
        for (DecisionView d : decisions)
            sb.append("D\t").append(d.cycle()).append('\t').append(s(d.point())).append('\t').append(s(d.option())).append('\t').append(s(d.kind())).append('\n');
        for (PointCount c : counts)
            sb.append("P\t").append(s(c.point())).append('\t').append(s(c.option())).append('\t').append(c.times()).append('\n');
        for (String p : secrets) sb.append("S\t").append(s(p)).append('\n');
        for (MemoryView m : memories)
            sb.append("M\t").append(s(m.type())).append('\t').append(s(m.key())).append('\t').append(s(m.label())).append('\t')
              .append(m.firstCycle()).append('\t').append(m.lastCycle()).append('\t').append(m.seen()).append('\t')
              .append(m.hasPos() ? 1 : 0).append('\t').append(s(m.dim())).append('\t').append(m.x()).append('\t').append(m.y()).append('\t').append(m.z()).append('\n');
        return sb.toString();
    }

    /** Never throws; an empty or unreadable text gives an empty snapshot. */
    public static SanctuarySnapshot decode(String text) {
        SanctuarySnapshot r = new SanctuarySnapshot();
        if (text == null) return r;
        for (String line : text.split("\n")) {
            try {
                String[] f = line.split("\t", -1);
                if (f.length == 0) continue;
                switch (f[0]) {
                    case "H" -> {
                        r.scent = Integer.parseInt(f[1]); r.deaths = Long.parseLong(f[2]); r.cyclesStarted = Long.parseLong(f[3]);
                        r.checkpointsUsed = Long.parseLong(f[4]); r.divergences = Long.parseLong(f[5]); r.currentCycle = Integer.parseInt(f[6]);
                        r.level = SanctuaryModel.levelOf(r.scent);
                    }
                    case "C" -> {
                        List<String> ev = new ArrayList<>();
                        if (f.length > 16 && !f[16].isEmpty()) for (String e : f[16].split("\\|")) if (!e.isEmpty()) ev.add(e);
                        r.cycles.add(new CycleView(Integer.parseInt(f[1]), f[2], Long.parseLong(f[3]), Long.parseLong(f[4]), f[5], f[6],
                            Integer.parseInt(f[7]), Integer.parseInt(f[8]), Integer.parseInt(f[9]),
                            Integer.parseInt(f[10]), Integer.parseInt(f[11]), Integer.parseInt(f[12]),
                            f[13], Integer.parseInt(f[14]), "1".equals(f[15]), ev));
                    }
                    case "D" -> r.decisions.add(new DecisionView(Integer.parseInt(f[1]), f[2], f[3], f[4]));
                    case "P" -> r.counts.add(new PointCount(f[1], f[2], Integer.parseInt(f[3])));
                    case "S" -> r.secrets.add(f[1]);
                    case "M" -> r.memories.add(new MemoryView(f[1], f[2], f[3], Integer.parseInt(f[4]), Integer.parseInt(f[5]),
                        Integer.parseInt(f[6]), "1".equals(f[7]), f[8], Integer.parseInt(f[9]), Integer.parseInt(f[10]), Integer.parseInt(f[11])));
                    default -> { }
                }
            } catch (RuntimeException ignored) {
                // damaged line: skip it
            }
        }
        return r;
    }
}
