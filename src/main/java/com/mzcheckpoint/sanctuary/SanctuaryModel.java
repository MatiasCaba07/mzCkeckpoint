package com.mzcheckpoint.sanctuary;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mzcheckpoint.memory.CycleRecord;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryBook.Decision;
import com.mzcheckpoint.memory.MemoryBook.DecisionKind;
import com.mzcheckpoint.memory.MemoryEntry;
import com.mzcheckpoint.memory.MemoryType;
import com.mzcheckpoint.witch.WitchModel;

/**
 * Stage 5 (pure rules): turns a {@link MemoryBook} into a {@link SanctuarySnapshot} and holds the few rules the
 * screen needs. It only READS the book: it never changes a cycle, a decision or the scent.
 */
public final class SanctuaryModel {
    private SanctuaryModel() {}

    public static final String SECRET_PREFIX = "secret:both:";

    public static int levelOf(int scent) { return WitchModel.levelOf(scent); }

    /** 0..1 amount of visual distortion for a scent value: nothing at level 0, then it grows with the level and the scent. */
    public static float distortion(int scent) {
        int lv = levelOf(scent);
        if (lv <= 0) return 0f;
        float base = lv * 0.2f;                                   // 0.2 .. 0.8 by level
        float fine = Math.max(0, Math.min(1000, scent)) / 1000f; // 0 .. 1 inside the whole range
        return Math.min(1f, base * 0.7f + fine * 0.3f + 0.05f);
    }

    public static SanctuarySnapshot build(MemoryBook b) {
        SanctuarySnapshot s = new SanctuarySnapshot();
        if (b == null) return s;
        s.scent = b.scent();
        s.level = levelOf(s.scent);
        s.deaths = b.deaths();
        s.cyclesStarted = b.cyclesStarted();
        s.checkpointsUsed = b.checkpointsUsed();
        s.divergences = b.divergences();
        CycleRecord cur = b.current();
        s.currentCycle = cur != null ? cur.id : b.nextCycleId();

        Set<Integer> diverged = new HashSet<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        List<Decision> decisions = new ArrayList<>(b.decisions());
        for (Decision d : decisions) {
            if (d.kind == DecisionKind.CHANGED) diverged.add(d.cycle);
            counts.merge(d.point + "\t" + d.option, 1, Integer::sum);
        }

        List<CycleRecord> cycles = new ArrayList<>(b.cycles());
        for (int i = Math.max(0, cycles.size() - SanctuarySnapshot.MAX_CYCLES); i < cycles.size(); i++) {
            CycleRecord c = cycles.get(i);
            List<String> ev = new ArrayList<>(c.events.subList(Math.max(0, c.events.size() - SanctuarySnapshot.MAX_EVENTS), c.events.size()));
            s.cycles.add(new SanctuarySnapshot.CycleView(c.id, c.result.name(), c.startMs, c.endMs, c.startDim, c.endDim,
                c.startX, c.startY, c.startZ, c.endX, c.endY, c.endZ, c.cause, c.newMemories, diverged.contains(c.id), ev));
        }
        for (int i = Math.max(0, decisions.size() - SanctuarySnapshot.MAX_DECISIONS); i < decisions.size(); i++) {
            Decision d = decisions.get(i);
            s.decisions.add(new SanctuarySnapshot.DecisionView(d.cycle, d.point, d.option, d.kind.name()));
        }
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            String[] k = e.getKey().split("\t", 2);
            s.counts.add(new SanctuarySnapshot.PointCount(k[0], k[1], e.getValue()));
        }
        List<MemoryEntry> mem = new ArrayList<>(b.memories());
        for (MemoryEntry m : mem)
            if (m.type == MemoryType.EVENT && m.key.startsWith(SECRET_PREFIX)) s.secrets.add(m.key.substring(SECRET_PREFIX.length()));
        for (int i = Math.max(0, mem.size() - SanctuarySnapshot.MAX_MEMORIES); i < mem.size(); i++) {
            MemoryEntry m = mem.get(i);
            s.memories.add(new SanctuarySnapshot.MemoryView(m.type.name(), m.key, m.label, m.firstCycle, m.lastCycle, m.seen,
                m.hasPos, m.dim, m.x, m.y, m.z));
        }
        fit(s);
        return s;
    }

    /** Drops the oldest memories, then decisions, then cycles until the text form fits in the packet. */
    static void fit(SanctuarySnapshot s) {
        int guard = 0;
        while (s.encode().length() > SanctuarySnapshot.MAX_CHARS && guard++ < 1000) {
            if (s.memories.size() > 10) s.memories.remove(0);
            else if (s.decisions.size() > 10) s.decisions.remove(0);
            else if (s.cycles.size() > 5) s.cycles.remove(0);
            else if (!s.memories.isEmpty()) s.memories.remove(0);
            else if (!s.decisions.isEmpty()) s.decisions.remove(0);
            else if (!s.cycles.isEmpty()) s.cycles.remove(0);
            else break;
        }
    }

    /** "1 min 05 s" / "42 s". */
    public static String duration(long ms) {
        long s = Math.max(0, ms) / 1000;
        return s >= 60 ? (s / 60) + " min " + String.format("%02d", s % 60) + " s" : s + " s";
    }
}
