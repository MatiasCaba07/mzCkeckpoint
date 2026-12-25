package com.mzcheckpoint.leviathan;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent state machine of the White Whale finale (pure Java, no Minecraft classes: unit-tested by tools/.../FinaleSim).
 * Phases 3-5 of the design: NONE -> EYE (30%: eye-strike window) -> EYE_HIT (impact cinematic) -> WOUNDED (30-20%, normal combat, one eye lost)
 * -> ENTRY (20%: swallowed, interior built) -> INSIDE (20-5%: valves + core) -> EXIT (5%: whale invulnerable, players expelled to the tree)
 * -> TREE (place the wedge at the 4 roots) -> OVERLOAD (the tree overloads: run) -> FALL (tree falls on the whale, 5% -> 0%) -> DONE (whale dead, tree stump forever).
 * Every step can be entered ONLY from its predecessor, exactly once ({@link #advance}); the file survives restarts; unknown/corrupt input = NONE (never a later step).
 */
public final class FinaleState {
    public enum Step { NONE, EYE, EYE_HIT, WOUNDED, ENTRY, INSIDE, EXIT, TREE, OVERLOAD, FALL, DONE }
    /** Old saves call the escape step QTE (the quick-time event was removed): it is the same point of the story. */
    public static Step stepOf(String name) { String n = name == null ? "NONE" : name.trim(); return n.equals("QTE") ? Step.OVERLOAD : Step.valueOf(n); }

    public static final float HP_EYE = 0.40F, HP_INSIDE = 0.20F, HP_FINAL = 0.10F, HP_CORE_START = 0.155F, HP_PER_VALVE = 0.015F;      // phases: 100-70 / 70-40 (clones) / 40-20 (eye, wounded) / 20-10 (interior) / 10-0 (Flugel tree)
    public static final int ROOTS = 4, ALL_ROOTS = (1 << ROOTS) - 1;
    public static final int VALVES = 3, VALVE_HITS = 5, CORE_HITS = 24, MAX_MEMBERS = 16;
    public static final int WEDGE_NONE = 0, WEDGE_GIVEN = 1, WEDGE_PLACED = 2;
    public static final int EYE_NONE = 0, EYE_RANGED = 1, EYE_MELEE = 2, EYE_ASSISTED = 3;

    private Step step = Step.NONE;
    private int eyeMethod = EYE_NONE, wedge = WEDGE_NONE, coreHits, roots;       // roots = bit mask of the tree roots that already hold the wedge
    private final int[] valveHits = new int[VALVES];
    private final Set<UUID> members = new LinkedHashSet<>();
    private boolean built;                       // interior fully built
    private boolean dirty;

    public Step step() { return step; }
    public int eyeMethod() { return eyeMethod; }
    public int wedge() { return wedge; }
    public int roots() { return roots; }
    public boolean rootDone(int i) { return i >= 0 && i < ROOTS && (roots & (1 << i)) != 0; }
    public int rootsDone() { return Integer.bitCount(roots); }
    public int coreHits() { return coreHits; }
    public boolean built() { return built; }
    public boolean dirty() { return dirty; }
    public void markDirty() { dirty = true; }
    public int valveHitsOf(int i) { return i >= 0 && i < VALVES ? valveHits[i] : 0; }
    public void clean() { dirty = false; }
    public List<UUID> members() { return new ArrayList<>(members); }

    /** Legal transition: only the immediate successor, only once. Returns false (and changes nothing) for a repeat or a jump. */
    public boolean advance(Step to) {
        if (to == null || to.ordinal() != step.ordinal() + 1) return false;
        step = to; dirty = true;
        return true;
    }
    public boolean reached(Step s) { return step.ordinal() >= s.ordinal(); }

    public boolean setEye(int method) { if (step != Step.EYE || eyeMethod != EYE_NONE || method < 1 || method > 3) return false; eyeMethod = method; dirty = true; return true; }
    public void markBuilt() { if (!built) { built = true; dirty = true; } }
    public void clearBuilt() { if (built) { built = false; dirty = true; } }
    public void addMember(UUID id) { if (members.size() < MAX_MEMBERS && members.add(id)) dirty = true; }

    // ---- valves (INSIDE): each needs VALVE_HITS hits; the core only opens when all are dead
    public boolean valveDead(int i) { return i >= 0 && i < VALVES && valveHits[i] >= VALVE_HITS; }
    public int valvesDead() { int n = 0; for (int i = 0; i < VALVES; i++) if (valveDead(i)) n++; return n; }
    public boolean coreExposed() { return valvesDead() == VALVES; }
    /** @return 0 = ignored (wrong step / already dead / bad index), 1 = hit counted, 2 = this hit killed the valve. */
    public int hitValve(int i) {
        if (step != Step.INSIDE || i < 0 || i >= VALVES || valveHits[i] >= VALVE_HITS) return 0;
        valveHits[i]++; dirty = true;
        return valveHits[i] >= VALVE_HITS ? 2 : 1;
    }
    /** @return 0 = ignored (wrong step / core sealed / already dead), 1 = hit counted, 2 = this hit destroyed the core. */
    public int hitCore() {
        if (step != Step.INSIDE || !coreExposed() || coreHits >= CORE_HITS) return 0;
        coreHits++; dirty = true;
        return coreHits >= CORE_HITS ? 2 : 1;
    }
    public boolean coreDead() { return coreHits >= CORE_HITS; }
    /** Whale health fraction implied by the core damage: 20% (no hits) down to exactly 5% (core dead). */
    public static float healthAfterCore(int hits) { int h = Math.max(0, Math.min(CORE_HITS, hits)); return HP_CORE_START - (HP_CORE_START - HP_FINAL) * h / CORE_HITS; }
    /** 20% inside; each destroyed valve takes 2 points (20 -> 14%); the core then takes it from 14% to 5%. */
    public static float healthAfterValves(int valvesDead) { return HP_INSIDE - HP_PER_VALVE * Math.max(0, Math.min(VALVES, valvesDead)); }
    /** Valve progress regresses when its exhaust window closes before it broke (never touches a dead valve). @return true when something was reset. */
    public boolean resetValve(int i) { if (step != Step.INSIDE || i < 0 || i >= VALVES || valveHits[i] <= 0 || valveHits[i] >= VALVE_HITS) return false; valveHits[i] = 0; dirty = true; return true; }

    // ---- wedge (Cuña de Resonancia de Flugel)
    public boolean grantWedge() { if (step.ordinal() < Step.EXIT.ordinal() || wedge != WEDGE_NONE) return false; wedge = WEDGE_GIVEN; dirty = true; return true; }
    /** Marks root i as resonating. Only at the tree (step TREE), once per root; the fourth one moves TREE -> OVERLOAD atomically (two players can never complete it twice). */
    public boolean placeRoot(int i) {
        if (step != Step.TREE || wedge != WEDGE_GIVEN || i < 0 || i >= ROOTS || rootDone(i)) return false;
        roots |= 1 << i; if (roots == ALL_ROOTS) { wedge = WEDGE_PLACED; step = Step.OVERLOAD; } dirty = true; return true;
    }
    /** Admin skip: completes every remaining root at once. */
    public boolean placeWedge() { if (step != Step.TREE || wedge != WEDGE_GIVEN) return false; roots = ALL_ROOTS; wedge = WEDGE_PLACED; step = Step.OVERLOAD; dirty = true; return true; }
    public boolean wedgeUsable() { return wedge == WEDGE_GIVEN && (step == Step.EXIT || step == Step.TREE); }

    /** Rebuilds a state from ALREADY VALIDATED values (FinaleStore.parseStrict is the only caller): no transition rules are applied, nothing advances. */
    static FinaleState restore(Step step, int eye, int wedge, int core, boolean built, int[] valves, List<UUID> members, int roots) {
        FinaleState s = new FinaleState();
        s.step = step; s.eyeMethod = eye; s.wedge = wedge; s.coreHits = core; s.built = built; s.roots = roots;
        System.arraycopy(valves, 0, s.valveHits, 0, VALVES);
        for (UUID u : members) s.members.add(u);
        return s;
    }

    // ---- persistence
    public String encode() {
        StringBuilder sb = new StringBuilder("v=1\nstep=").append(step.name()).append("\neye=").append(eyeMethod).append("\nwedge=").append(wedge).append("\nroots=").append(roots)
            .append("\ncore=").append(coreHits).append("\nbuilt=").append(built).append("\nvalves=");
        for (int i = 0; i < VALVES; i++) sb.append(i == 0 ? "" : ",").append(valveHits[i]);
        sb.append("\nmembers=");
        boolean first = true;
        for (UUID u : members) { sb.append(first ? "" : ",").append(u); first = false; }
        return sb.append('\n').toString();
    }

    /** Never throws: anything unreadable gives a fresh (NONE) state. Values are clamped, so a hand-edited file cannot skip a mechanic. */
    public static FinaleState decode(String text) {
        FinaleState s = new FinaleState();
        if (text == null) return s;
        try {
            Properties p = new Properties();
            p.load(new java.io.StringReader(text));
            Step st = stepOf(p.getProperty("step", "NONE"));
            s.step = st;
            s.eyeMethod = clamp(Integer.parseInt(p.getProperty("eye", "0").trim()), 0, 3);
            s.wedge = clamp(Integer.parseInt(p.getProperty("wedge", "0").trim()), 0, 2);
            s.coreHits = clamp(Integer.parseInt(p.getProperty("core", "0").trim()), 0, CORE_HITS);
            s.roots = clamp(Integer.parseInt(p.getProperty("roots", "0").trim()), 0, ALL_ROOTS);
            s.built = Boolean.parseBoolean(p.getProperty("built", "false").trim());
            String[] v = p.getProperty("valves", "0,0,0").split(",");
            for (int i = 0; i < VALVES && i < v.length; i++) s.valveHits[i] = clamp(Integer.parseInt(v[i].trim()), 0, VALVE_HITS);
            for (String m : p.getProperty("members", "").split(",")) { if (!m.isBlank()) { try { s.addMember(UUID.fromString(m.trim())); } catch (IllegalArgumentException ignored) { } } }
            s.dirty = false;
            // consistency: mechanics progress that belongs to a later step can only exist if that step was reached
            if (s.step.ordinal() < Step.INSIDE.ordinal()) { s.coreHits = 0; java.util.Arrays.fill(s.valveHits, 0); }
            if (s.step.ordinal() < Step.EXIT.ordinal() && s.wedge != WEDGE_NONE) s.wedge = WEDGE_NONE;
            if (s.step.ordinal() >= Step.OVERLOAD.ordinal() && s.wedge != WEDGE_PLACED) s.wedge = WEDGE_PLACED;
            if (s.step.ordinal() >= Step.OVERLOAD.ordinal()) s.roots = ALL_ROOTS; else if (s.step != Step.TREE) s.roots = 0; else if (s.roots == ALL_ROOTS) s.roots = ALL_ROOTS >> 1;
            if (s.step.ordinal() < Step.EYE_HIT.ordinal()) s.eyeMethod = EYE_NONE;
            return s;
        } catch (Exception e) { return new FinaleState(); }
    }
    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
