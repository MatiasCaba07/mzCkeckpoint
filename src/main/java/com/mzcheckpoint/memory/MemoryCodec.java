package com.mzcheckpoint.memory;

/**
 * Text format of a {@link MemoryBook} (one record per line, tab separated, versioned). Chosen over a library
 * so the mod needs no extra dependency and the format can be tested without Minecraft.
 *
 * Reading never throws: a line that cannot be understood is skipped and the rest is kept.
 */
public final class MemoryCodec {
    private MemoryCodec() {}

    public static final String HEADER = "ZCM1";

    public static String write(MemoryBook b) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append(HEADER).append('\n');
        sb.append("n\t").append(b.nextCycleId()).append('\n');
        sb.append("s\t").append(b.deaths()).append('\t').append(b.cyclesStarted()).append('\t').append(b.checkpointsUsed()).append('\n');
        sb.append("w\t").append(b.scent()).append('\n');                       // total: still read by older versions
        sb.append("w2\t").append(b.scentSediment()).append('\t').append(b.scentFresh()).append('\n');   // layers (ignored by older versions)
        sb.append("v\t").append(b.divergences()).append('\n');
        for (MemoryBook.Decision d : b.decisions()) {
            sb.append("d\t").append(d.cycle).append('\t').append(esc(d.point)).append('\t').append(esc(d.option)).append('\t').append(d.kind.name()).append('\n');
        }
        for (String f : b.flags()) sb.append("f\t").append(esc(f)).append('\n');
        for (CycleRecord c : b.cycles()) {
            sb.append("c\t").append(c.id).append('\t').append(c.startMs).append('\t').append(c.endMs).append('\t')
              .append(c.result.name()).append('\t').append(esc(c.startDim)).append('\t')
              .append(c.startX).append('\t').append(c.startY).append('\t').append(c.startZ).append('\t')
              .append(esc(c.endDim)).append('\t')
              .append(c.endX).append('\t').append(c.endY).append('\t').append(c.endZ).append('\t')
              .append(esc(c.cause)).append('\t').append(c.newMemories).append('\n');
            for (String ev : c.events) sb.append("e\t").append(esc(ev)).append('\n');
        }
        for (MemoryEntry e : b.memories()) {
            sb.append("m\t").append(e.type.name()).append('\t').append(esc(e.key)).append('\t').append(esc(e.label)).append('\t')
              .append(e.firstCycle).append('\t').append(e.lastCycle).append('\t').append(e.seen).append('\t')
              .append(e.hasPos ? 1 : 0).append('\t').append(esc(e.dim)).append('\t')
              .append(e.x).append('\t').append(e.y).append('\t').append(e.z).append('\n');
        }
        sb.append("end\n");
        return sb.toString();
    }

    /** @return the book, or null when the text is not a memory file at all (wrong / missing header). */
    public static MemoryBook read(String text) {
        if (text == null) return null;
        String[] lines = text.split("\n", -1);
        if (lines.length == 0 || !HEADER.equals(lines[0].trim())) return null;
        MemoryBook b = new MemoryBook();
        CycleRecord lastCycle = null;
        int legacyScent = -1;
        boolean layered = false;
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.isEmpty()) continue;
            String[] f = line.split("\t", -1);
            try {
                switch (f[0]) {
                    case "n" -> b.restore(Integer.parseInt(f[1]), b.deaths(), b.cyclesStarted(), b.checkpointsUsed());
                    case "s" -> b.restore(b.nextCycleId(), Long.parseLong(f[1]), Long.parseLong(f[2]), Long.parseLong(f[3]));
                    case "w" -> legacyScent = Integer.parseInt(f[1]);
                    case "w2" -> { b.restoreScentLayers(Integer.parseInt(f[1]), Integer.parseInt(f[2])); layered = true; }
                    case "v" -> b.restoreDivergences(Long.parseLong(f[1]));
                    case "d" -> {
                        String point = unesc(f[2]), option = unesc(f[3]);
                        if (!point.isEmpty() && !option.isEmpty())
                            b.restoreDecision(b.newDecision(Integer.parseInt(f[1]), point, option, MemoryBook.DecisionKind.parse(f[4])));
                    }
                    case "f" -> b.restoreFlag(unesc(f[1]));
                    case "c" -> {
                        CycleRecord c = new CycleRecord(Integer.parseInt(f[1]));
                        c.startMs = Long.parseLong(f[2]);
                        c.endMs = Long.parseLong(f[3]);
                        c.result = CycleResult.parse(f[4]);
                        c.startDim = MemoryBook.clip(unesc(f[5]));
                        c.startX = Integer.parseInt(f[6]); c.startY = Integer.parseInt(f[7]); c.startZ = Integer.parseInt(f[8]);
                        c.endDim = MemoryBook.clip(unesc(f[9]));
                        c.endX = Integer.parseInt(f[10]); c.endY = Integer.parseInt(f[11]); c.endZ = Integer.parseInt(f[12]);
                        c.cause = MemoryBook.clip(unesc(f[13]));
                        c.newMemories = Integer.parseInt(f[14]);
                        lastCycle = c;
                        b.restoreCycle(c);
                    }
                    case "e" -> {
                        if (lastCycle != null && lastCycle.events.size() < MemoryBook.MAX_EVENTS_PER_CYCLE) {
                            String ev = MemoryBook.clip(unesc(f[1]));
                            if (!ev.isEmpty() && !lastCycle.events.contains(ev)) lastCycle.events.add(ev);
                        }
                    }
                    case "m" -> {
                        MemoryType t = MemoryType.parse(f[1]);
                        String key = MemoryBook.clip(unesc(f[2]));
                        if (t == null || key.isEmpty()) break;
                        MemoryEntry e = new MemoryEntry(t, key, MemoryBook.clip(unesc(f[3])));
                        e.firstCycle = Integer.parseInt(f[4]); e.lastCycle = Integer.parseInt(f[5]);
                        e.seen = Math.max(1, Integer.parseInt(f[6]));
                        e.hasPos = "1".equals(f[7]);
                        e.dim = MemoryBook.clip(unesc(f[8]));
                        e.x = Integer.parseInt(f[9]); e.y = Integer.parseInt(f[10]); e.z = Integer.parseInt(f[11]);
                        b.restoreMemory(e);
                    }
                    default -> { /* "end" or unknown record: ignore */ }
                }
            } catch (RuntimeException bad) {
                // damaged line: skip it, keep everything else
            }
        }
        if (!layered && legacyScent >= 0) b.restoreScent(legacyScent);   // save from before the two layers
        b.finishRestore();
        return b;
    }

    static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = null;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            String rep = ch == '\\' ? "\\\\" : ch == '\t' ? "\\t" : ch == '\n' ? "\\n" : ch == '\r' ? "\\r" : null;
            if (rep != null && sb == null) { sb = new StringBuilder(s.length() + 8); sb.append(s, 0, i); }
            if (sb != null) { if (rep != null) sb.append(rep); else sb.append(ch); }
        }
        return sb == null ? s : sb.toString();
    }

    static String unesc(String s) {
        if (s.indexOf('\\') < 0) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 't' ? '\t' : n == 'n' ? '\n' : n == 'r' ? '\r' : n);
            } else sb.append(ch);
        }
        return sb.toString();
    }
}
