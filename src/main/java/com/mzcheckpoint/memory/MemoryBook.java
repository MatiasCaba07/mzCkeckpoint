package com.mzcheckpoint.memory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * All the memories of one player in one world. Pure logic (no Minecraft classes), single-threaded (server thread).
 *
 * Everything is bounded so the file can never grow without limit:
 *  - detailed cycles: the newest {@link #MAX_CYCLES}; older ones fall off but still count in the totals;
 *  - memories: at most {@link #MAX_MEMORIES}, unique per (type, key), so nothing is stored twice;
 *  - events per cycle: at most {@link #MAX_EVENTS_PER_CYCLE}, unique inside the cycle;
 *  - every string is truncated to {@link #MAX_STR}.
 */
public final class MemoryBook {
    public static final int MAX_CYCLES = 100;
    public static final int MAX_MEMORIES = 1000;
    public static final int MAX_EVENTS_PER_CYCLE = 24;
    public static final int MAX_STR = 96;
    public static final int MAX_SCENT = 1000;
    public static final int MAX_DECISIONS = 400;
    public static final int MAX_FLAGS = 200;

    private final ArrayDeque<CycleRecord> cycles = new ArrayDeque<>();
    private final LinkedHashMap<String, MemoryEntry> memories = new LinkedHashMap<>();
    private int nextCycleId = 1;
    private long deaths, cyclesStarted, checkpointsUsed;
    private int scentSediment, scentFresh;   // see witch/ScentModel
    private final ArrayDeque<Decision> decisions = new ArrayDeque<>();
    private final LinkedHashSet<String> flags = new LinkedHashSet<>();
    private long divergences;
    private boolean dirty;

    public static String clip(String s) {
        if (s == null) return "";
        return s.length() <= MAX_STR ? s : s.substring(0, MAX_STR);
    }

    // ------------------------------------------------------------------ cycles

    public CycleRecord current() {
        CycleRecord last = cycles.peekLast();
        return last != null && last.isOpen() ? last : null;
    }

    /**
     * Starts a new cycle. {@code viaCheckpoint} is true when the player came back from a death (counts as a
     * checkpoint use). A cycle still open is closed as RESET first, so there is never more than one open.
     */
    public CycleRecord beginCycle(long now, String dim, int x, int y, int z, boolean viaCheckpoint) {
        CycleRecord open = current();
        if (open != null) close(open, CycleResult.RESET, now, dim, x, y, z, "");
        CycleRecord c = new CycleRecord(nextCycleId++);
        c.startMs = now;
        c.startDim = clip(dim);
        c.startX = x; c.startY = y; c.startZ = z;
        cycles.addLast(c);
        trimCycles();
        cyclesStarted++;
        if (viaCheckpoint) checkpointsUsed++;
        dirty = true;
        return c;
    }

    /** Ends the open cycle because the player died. If none is open (first run) one is created so no death is lost. */
    public CycleRecord endCycleByDeath(long now, String dim, int x, int y, int z, String cause) {
        CycleRecord c = current();
        if (c == null) {
            c = new CycleRecord(nextCycleId++);
            c.startMs = now;
            c.startDim = clip(dim);
            c.startX = x; c.startY = y; c.startZ = z;
            cycles.addLast(c);
            trimCycles();
            cyclesStarted++;
        }
        close(c, CycleResult.DEATH, now, dim, x, y, z, cause);
        deaths++;
        dirty = true;
        return c;
    }

    private void close(CycleRecord c, CycleResult r, long now, String dim, int x, int y, int z, String cause) {
        c.result = r;
        c.endMs = now;
        c.endDim = clip(dim);
        c.endX = x; c.endY = y; c.endZ = z;
        c.cause = clip(cause);
    }

    private void trimCycles() {
        while (cycles.size() > MAX_CYCLES) cycles.pollFirst();
    }

    // ------------------------------------------------------------------ memories

    /** @return true only if this is a NEW memory (never stored before). Repeats just refresh {@code lastCycle}/{@code seen}. */
    public boolean learn(MemoryType type, String key, String label, String dim, int x, int y, int z, boolean hasPos) {
        if (type == null || key == null || key.isEmpty()) return false;
        key = clip(key);
        String id = type.name() + ":" + key;
        int cyc = currentCycleId();
        MemoryEntry e = memories.get(id);
        if (e != null) {
            if (e.lastCycle != cyc) dirty = true;
            e.lastCycle = cyc;
            if (e.seen < Integer.MAX_VALUE) e.seen++;
            return false;
        }
        if (memories.size() >= MAX_MEMORIES) return false;
        e = new MemoryEntry(type, key, clip(label == null || label.isEmpty() ? key : label));
        e.firstCycle = e.lastCycle = cyc;
        e.seen = 1;
        if (hasPos) { e.hasPos = true; e.dim = clip(dim); e.x = x; e.y = y; e.z = z; }
        memories.put(id, e);
        CycleRecord c = current();
        if (c != null) c.newMemories++;
        dirty = true;
        return true;
    }

    /** Registers something that happened in the current cycle. @return true if it was recorded (new in this cycle, room left). */
    public boolean recordEvent(String eventId) {
        CycleRecord c = current();
        if (c == null || eventId == null || eventId.isEmpty()) return false;
        eventId = clip(eventId);
        if (c.events.size() >= MAX_EVENTS_PER_CYCLE || c.events.contains(eventId)) return false;
        c.events.add(eventId);
        dirty = true;
        return true;
    }

    public int currentCycleId() {
        CycleRecord c = current();
        return c == null ? nextCycleId : c.id;
    }

    // ------------------------------------------------------------------ decisions (stage 4)

    public enum DecisionKind {
        FIRST, SAME, CHANGED;
        static DecisionKind parse(String s) {
            for (DecisionKind k : values()) if (k.name().equals(s)) return k;
            return FIRST;
        }
    }

    /** What the player chose at a divergence point in one cycle. */
    public static final class Decision {
        public final int cycle;
        public final String point, option;
        public final DecisionKind kind;
        Decision(int cycle, String point, String option, DecisionKind kind) {
            this.cycle = cycle; this.point = point; this.option = option; this.kind = kind;
        }
    }

    public record DecisionResult(DecisionKind kind, String previous) {}

    public boolean decidedThisCycle(String point) {
        CycleRecord c = current();
        if (c == null) return false;
        for (Decision d : decisions) if (d.cycle == c.id && d.point.equals(point)) return true;
        return false;
    }

    /** The option chosen at {@code point} in the most recent EARLIER cycle, or null. */
    public String previousOption(String point) {
        int cur = currentCycleId();
        String found = null;
        int best = -1;
        for (Decision d : decisions) if (d.point.equals(point) && d.cycle < cur && d.cycle > best) { best = d.cycle; found = d.option; }
        return found;
    }

    /**
     * Registers the choice of this cycle. One decision per point per cycle: a second call in the same cycle,
     * or a call with no open cycle, returns null and changes nothing.
     */
    public DecisionResult decide(String point, String option, String label) {
        CycleRecord c = current();
        if (c == null || point == null || option == null || point.isEmpty() || option.isEmpty()) return null;
        point = clip(point); option = clip(option);
        if (decidedThisCycle(point)) return null;
        String prev = previousOption(point);
        DecisionKind kind = prev == null ? DecisionKind.FIRST : prev.equals(option) ? DecisionKind.SAME : DecisionKind.CHANGED;
        decisions.addLast(new Decision(c.id, point, option, kind));
        while (decisions.size() > MAX_DECISIONS) decisions.pollFirst();
        if (kind == DecisionKind.CHANGED) divergences++;
        addFlag("path:" + point + ":" + option);
        recordEvent("decision:" + point + ":" + option);
        learn(MemoryType.DECISION, point + ":" + option, label, null, 0, 0, 0, false);
        dirty = true;
        return new DecisionResult(kind, prev);
    }

    public Collection<Decision> decisions() { return Collections.unmodifiableCollection(decisions); }
    public long divergences() { return divergences; }
    public boolean hasFlag(String f) { return flags.contains(f); }
    public Collection<String> flags() { return Collections.unmodifiableCollection(flags); }

    /** @return true if the flag is new (and there was room for it). */
    public boolean addFlag(String f) {
        if (f == null || f.isEmpty()) return false;
        f = clip(f);
        if (flags.contains(f) || flags.size() >= MAX_FLAGS) return false;
        flags.add(f);
        dirty = true;
        return true;
    }

    /** The most recent cycle that ended in a death, before the one that is open now. */
    public CycleRecord previousDeath() {
        CycleRecord found = null;
        for (CycleRecord c : cycles) if (c.result == CycleResult.DEATH) found = c;
        return found;
    }

    // ------------------------------------------------------------------ witch's scent (stage 3)

    /** Total scent 0..1000 (sediment + fresh), the value every other system reads. */
    public int scent() { return com.mzcheckpoint.witch.ScentModel.total(scentSediment, scentFresh); }
    public int scentSediment() { return scentSediment; }
    public int scentFresh() { return scentFresh; }

    /** Positive adds fresh scent; negative only removes fresh scent (the sediment of past returns stays). */
    public void addScent(int delta) {
        setScentLayers(com.mzcheckpoint.witch.ScentModel.add(scentSediment, scentFresh, delta));
    }

    /** Debug: total = value, keeping as much sediment as possible. */
    public void setScent(int value) { setScentLayers(com.mzcheckpoint.witch.ScentModel.setTotal(scentSediment, value)); }

    /** A return by death adds to both layers. */
    public void addScentOnDeath() { setScentLayers(com.mzcheckpoint.witch.ScentModel.onDeath(scentSediment, scentFresh)); }

    /** One minute of life: the fresh layer thins out. */
    public void decayScentMinute() {
        setScentLayers(new int[] {scentSediment, com.mzcheckpoint.witch.ScentModel.decayFreshMinute(scentFresh)});
    }

    private void setScentLayers(int[] sf) {
        int s = com.mzcheckpoint.witch.ScentModel.clampSediment(sf[0]);
        int f = com.mzcheckpoint.witch.ScentModel.clampFresh(s, sf[1]);
        if (s != scentSediment || f != scentFresh) { scentSediment = s; scentFresh = f; dirty = true; }
    }

    // ------------------------------------------------------------------ read access / state

    public Collection<CycleRecord> cycles() { return Collections.unmodifiableCollection(cycles); }
    public Collection<MemoryEntry> memories() { return Collections.unmodifiableCollection(memories.values()); }
    public MemoryEntry memory(MemoryType t, String key) { return memories.get(t.name() + ":" + clip(key)); }
    public int memoryCount(MemoryType t) {
        int n = 0;
        for (MemoryEntry e : memories.values()) if (e.type == t) n++;
        return n;
    }
    public long deaths() { return deaths; }
    public long cyclesStarted() { return cyclesStarted; }
    public long checkpointsUsed() { return checkpointsUsed; }
    public int nextCycleId() { return nextCycleId; }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    // ------------------------------------------------------------------ used by the codec (already-validated data)

    void restore(int nextCycleId, long deaths, long cyclesStarted, long checkpointsUsed) {
        this.nextCycleId = Math.max(1, nextCycleId);
        this.deaths = Math.max(0, deaths);
        this.cyclesStarted = Math.max(0, cyclesStarted);
        this.checkpointsUsed = Math.max(0, checkpointsUsed);
    }

    void restoreDecision(Decision d) {
        if (decisions.size() < MAX_DECISIONS) decisions.addLast(d);
    }

    void restoreFlag(String f) { if (flags.size() < MAX_FLAGS && !f.isEmpty()) flags.add(MemoryBook.clip(f)); }

    void restoreDivergences(long v) { this.divergences = Math.max(0, v); }

    Decision newDecision(int cycle, String point, String option, DecisionKind kind) {
        return new Decision(cycle, clip(point), clip(option), kind);
    }

    /** Old single-number save (ZCM1 "w" record without "w2"): split into layers by the deaths already suffered. */
    void restoreScent(int v) {
        int[] sf = com.mzcheckpoint.witch.ScentModel.migrate(v, deaths);
        scentSediment = sf[0]; scentFresh = sf[1];
    }

    void restoreScentLayers(int sediment, int fresh) {
        scentSediment = com.mzcheckpoint.witch.ScentModel.clampSediment(sediment);
        scentFresh = com.mzcheckpoint.witch.ScentModel.clampFresh(scentSediment, fresh);
    }

    void restoreCycle(CycleRecord c) {
        // keep ids strictly increasing and unique even if the file was edited by hand
        CycleRecord last = cycles.peekLast();
        if (last != null && c.id <= last.id) return;
        cycles.addLast(c);
        if (c.id >= nextCycleId) nextCycleId = c.id + 1;
    }

    void restoreMemory(MemoryEntry e) {
        if (memories.size() < MAX_MEMORIES) memories.putIfAbsent(e.id(), e);
    }

    /** Called once after loading: guarantees the invariants (bounds, a single open cycle). */
    void finishRestore() {
        trimCycles();
        List<CycleRecord> open = new ArrayList<>();
        for (CycleRecord c : cycles) if (c.isOpen()) open.add(c);
        for (int i = 0; i < open.size() - 1; i++) open.get(i).result = CycleResult.RESET; // only the newest stays open
        CycleRecord last = cycles.peekLast();
        for (Iterator<CycleRecord> it = cycles.iterator(); it.hasNext();) {
            CycleRecord c = it.next();
            if (c.isOpen() && c != last) c.result = CycleResult.RESET;
        }
        dirty = false;
    }
}
