package com.mzcheckpoint.realm;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryEntry;
import com.mzcheckpoint.memory.MemoryType;
import com.mzcheckpoint.realm.RealmRules.Phase;

/**
 * One player's own progress through the Sanctuary (pure, bounded). The phase never goes back: once earned, it stays,
 * even if the scent later drops. Text form {@code ZCP1}; reading is lenient and never throws.
 */
public final class RealmProgress {
    public static final int MAX_FLAGS = 200, MAX_STR = 96;

    private Phase phase = Phase.NONE;
    private boolean barrierPassed, gateOpened, hasOrigin, dirty;
    private int gardenVisits, teaCeremonies, ox, oy, oz;
    private String originDim = "";
    private final Set<String> flags = new LinkedHashSet<>();

    // Baseline set by /zerorealm reset. Requirements are counted only from what happened AFTER it (see RealmRules.Stats.of).
    // resets == 0 means "no baseline": everything the MemoryBook holds counts (the behaviour before the command existed).
    private int resets, baseCycle;
    private long baseDeaths, baseDivergences;
    private final Set<String> baseIds = new LinkedHashSet<>();   // place/secret memories of the baseline cycle itself
    public static final int MAX_BASE_IDS = 1000;

    public Phase phase() { return phase; }
    public boolean barrierPassed() { return barrierPassed; }
    public boolean gateOpened() { return gateOpened; }
    public int gardenVisits() { return gardenVisits; }
    public int teaCeremonies() { return teaCeremonies; }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }
    public Collection<String> flags() { return Collections.unmodifiableCollection(flags); }
    public boolean hasFlag(String f) { return flags.contains(f); }

    /** @return the new phase if it advanced, else null. Never goes down. */
    public Phase advanceTo(Phase p) {
        if (p == null || p.ordinal() <= phase.ordinal()) return null;
        phase = p; dirty = true;
        return p;
    }

    /** Crossing the barrier needs WORTHY. @return true if this call opened it. */
    public boolean passBarrier() {
        if (barrierPassed || phase != Phase.WORTHY) return false;
        barrierPassed = true; dirty = true;
        return true;
    }

    public boolean openGate() {
        if (gateOpened || !barrierPassed) return false;
        gateOpened = true; dirty = true;
        return true;
    }

    public void addGardenVisit() { if (gardenVisits < 1_000_000) { gardenVisits++; dirty = true; } }
    public void addTeaCeremony() { if (teaCeremonies < 1_000_000) { teaCeremonies++; dirty = true; } }

    public boolean addFlag(String f) {
        if (f == null || f.isEmpty()) return false;
        f = clip(f.replace('\t', ' ').replace('\n', ' '));
        if (flags.contains(f) || flags.size() >= MAX_FLAGS) return false;
        flags.add(f); dirty = true;
        return true;
    }

    public void setOrigin(String dim, int x, int y, int z) {
        originDim = clip(dim == null ? "" : dim.replace('\t', ' ').replace('\n', ' '));
        ox = x; oy = y; oz = z; hasOrigin = !originDim.isEmpty(); dirty = true;
    }
    public boolean hasOrigin() { return hasOrigin; }

    // ------------------------------------------------------------------ manual reset

    /**
     * Wipes ONLY the Sanctuary progress (phase, barrier, gate, garden visits, tea ceremonies, flags, return point) and
     * records a baseline of the MemoryBook, which is only read, never changed. Afterwards the phase is earned again from
     * what happens from now on, so the old deaths/places/secrets/divergences cannot unlock it again by themselves.
     * (The scent is a current state of another system, not a count, so it is not part of the baseline.)
     */
    public void resetProgress(MemoryBook b) {
        phase = Phase.NONE; barrierPassed = false; gateOpened = false;
        gardenVisits = 0; teaCeremonies = 0; flags.clear();
        hasOrigin = false; originDim = ""; ox = oy = oz = 0;
        baseDeaths = b == null ? 0 : b.deaths();
        baseDivergences = b == null ? 0 : b.divergences();
        baseCycle = b == null ? 0 : b.currentCycleId();
        baseIds.clear();
        if (b != null)
            for (MemoryEntry m : b.memories())
                if (m.firstCycle >= baseCycle && countsForRequirements(m) && baseIds.size() < MAX_BASE_IDS) baseIds.add(m.id());
        if (resets < 1_000_000) resets++;
        dirty = true;
    }

    public static boolean countsForRequirements(MemoryEntry m) {
        return m.type == MemoryType.PLACE || (m.type == MemoryType.EVENT && m.key.startsWith("secret:"));
    }

    public int resets() { return resets; }
    public boolean hasBaseline() { return resets > 0; }
    public long baseDeaths() { return baseDeaths; }
    public long baseDivergences() { return baseDivergences; }
    /** True if this memory already existed when the baseline was taken (so it does not count towards the requirements). */
    public boolean predatesBaseline(MemoryEntry m) {
        return resets > 0 && (m.firstCycle < baseCycle || (m.firstCycle == baseCycle && baseIds.contains(m.id())));
    }
    public String originDim() { return originDim; }
    public int originX() { return ox; }
    public int originY() { return oy; }
    public int originZ() { return oz; }

    private static String clip(String s) { return s.length() <= MAX_STR ? s : s.substring(0, MAX_STR); }

    // ------------------------------------------------------------------ text form

    public String write() {
        StringBuilder sb = new StringBuilder("ZCP1\n");
        sb.append("p\t").append(phase.ordinal()).append('\t').append(barrierPassed ? 1 : 0).append('\t')
          .append(gateOpened ? 1 : 0).append('\t').append(gardenVisits).append('\t').append(teaCeremonies).append('\n');
        if (hasOrigin) sb.append("o\t").append(originDim).append('\t').append(ox).append('\t').append(oy).append('\t').append(oz).append('\n');
        for (String f : flags) sb.append("f\t").append(f).append('\n');
        if (resets > 0) {
            sb.append("b\t").append(resets).append('\t').append(baseDeaths).append('\t').append(baseDivergences).append('\t').append(baseCycle).append('\n');
            for (String id : baseIds) sb.append("bi\t").append(id).append('\n');
        }
        return sb.toString();
    }

    /** @return null when the text is not a ZCP1 file at all. */
    public static RealmProgress read(String text) {
        if (text == null) return null;
        String[] lines = text.split("\n");
        if (lines.length == 0 || !lines[0].trim().equals("ZCP1")) return null;
        RealmProgress r = new RealmProgress();
        for (int i = 1; i < lines.length; i++) {
            try {
                String[] f = lines[i].split("\t", -1);
                switch (f[0]) {
                    case "p" -> {
                        r.phase = Phase.of(Integer.parseInt(f[1])); r.barrierPassed = "1".equals(f[2]) && r.phase == Phase.WORTHY;
                        r.gateOpened = "1".equals(f[3]) && r.barrierPassed;
                        r.gardenVisits = Math.max(0, Integer.parseInt(f[4])); r.teaCeremonies = Math.max(0, Integer.parseInt(f[5]));
                    }
                    case "o" -> { r.originDim = clip(f[1]); r.ox = Integer.parseInt(f[2]); r.oy = Integer.parseInt(f[3]); r.oz = Integer.parseInt(f[4]); r.hasOrigin = !r.originDim.isEmpty(); }
                    case "f" -> { if (r.flags.size() < MAX_FLAGS && f.length > 1 && !f[1].isEmpty()) r.flags.add(clip(f[1])); }
                    case "b" -> {
                        int rs = Integer.parseInt(f[1]);
                        r.resets = Math.max(1, rs); r.baseDeaths = Math.max(0, Long.parseLong(f[2]));
                        r.baseDivergences = Math.max(0, Long.parseLong(f[3])); r.baseCycle = Math.max(0, Integer.parseInt(f[4]));
                    }
                    case "bi" -> { if (r.baseIds.size() < MAX_BASE_IDS && f.length > 1 && !f[1].isEmpty()) r.baseIds.add(clip(f[1])); }
                    default -> { }
                }
            } catch (RuntimeException ignored) { }
        }
        return r;
    }
}
