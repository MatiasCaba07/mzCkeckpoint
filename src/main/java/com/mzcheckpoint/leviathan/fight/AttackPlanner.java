package com.mzcheckpoint.leviathan.fight;

import java.util.List;
import java.util.Random;

/** Weighted attack choice with memory (pure). Never the same attack twice in a row, the one before last is damped, far/high situations bias the odds. */
public final class AttackPlanner {
    private AttackPlanner() {}

    public record Situation(int phase, Role role, double dist, double playerDy) {}

    public static final class Memory {
        private String last = "", last2 = "";
        public void remember(String id) { last2 = last; last = id; }
        public String last() { return last; }
        public String last2() { return last2; }
        public void restore(String l, String l2) { last = l == null ? "" : l; last2 = l2 == null ? "" : l2; }
    }

    /** @return the chosen attack, or null when nothing is allowed for this situation. If the memory rules would leave nothing (a phase with a single allowed attack), they are waived: repeating beats never attacking. */
    public static AttackDef pick(List<AttackDef> defs, Situation s, Memory m, Random r) {
        AttackDef d = choose(defs, s, m, r, true);
        return d != null ? d : choose(defs, s, m, r, false);
    }

    private static AttackDef choose(List<AttackDef> defs, Situation s, Memory m, Random r, boolean useMemory) {
        double[] w = new double[defs.size()];
        double sum = 0;
        for (int i = 0; i < w.length; i++) {
            AttackDef d = defs.get(i);
            double v = d.weight(s.role(), s.phase());
            if (s.dist() > 100) v *= d.far;
            if (s.playerDy() > 10) v *= d.above;
            if (useMemory) { if (d.id.equals(m.last())) v = 0; else if (d.id.equals(m.last2())) v *= 0.4; }
            w[i] = Math.max(0, v); sum += w[i];
        }
        if (sum <= 0) return null;
        double x = r.nextDouble() * sum;
        int lastPositive = -1;
        for (int i = 0; i < w.length; i++) { if (w[i] <= 0) continue; lastPositive = i; x -= w[i]; if (x <= 0) return defs.get(i); }
        return defs.get(lastPositive);
    }
}
