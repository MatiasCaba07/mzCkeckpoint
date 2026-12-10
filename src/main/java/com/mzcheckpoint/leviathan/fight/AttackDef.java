package com.mzcheckpoint.leviathan.fight;

/**
 * Data of one attack (pure, no Minecraft): durations per stage in ticks, the response window inside RECOVERY, weights per role and phase (1..5) and the
 * situational multipliers used by {@link AttackPlanner}. What the attack DOES lives in the server-side AttackLogic; this is only its timing and its odds.
 */
public final class AttackDef {
    public static final int PHASES = 5;
    public final String id;
    public final int approachMax, telegraph, execute, consequence, recovery, recoveryAggr;
    public final double telegraphAggrMul, far, above, windowBonus;
    public final int windowFrom, windowTo;
    private final double[][] weights;

    private AttackDef(Builder b) {
        id = b.id; approachMax = b.approachMax; telegraph = b.telegraph; execute = b.execute; consequence = b.consequence; recovery = b.recovery;
        recoveryAggr = b.recoveryAggr; telegraphAggrMul = b.telegraphAggrMul; far = b.far; above = b.above; windowBonus = b.windowBonus;
        windowFrom = b.windowFrom; windowTo = b.windowTo; weights = b.weights;
    }

    public static Builder of(String id) { return new Builder(id); }

    public double weight(Role r, int phase) { return phase < 1 || phase > PHASES ? 0 : weights[r.ordinal()][phase - 1]; }

    /** Telegraph length; a wounded (aggressive) whale telegraphs shorter (but never below 1 tick). */
    public int telegraphLen(boolean aggressive) { return Math.max(1, aggressive ? (int) (telegraph * telegraphAggrMul) : telegraph); }
    public int recoveryLen(boolean aggressive) { return aggressive ? recoveryAggr : recovery; }

    /** True while the player has the opening (ticks since RECOVERY started). */
    public boolean inWindow(int recoveryAge) { return recoveryAge >= windowFrom && recoveryAge < windowTo; }

    public static final class Builder {
        private final String id;
        private int approachMax = 220, telegraph = 40, execute = 60, consequence = 0, recovery = 70, recoveryAggr = 45, windowFrom = 0, windowTo = 0;
        private double telegraphAggrMul = 0.7, far = 1, above = 1, windowBonus = 1;
        private final double[][] weights = new double[Role.values().length][PHASES];

        private Builder(String id) { if (id == null || !id.matches("[a-z_]{1,24}")) throw new IllegalArgumentException("id"); this.id = id; }
        public Builder approachMax(int t) { approachMax = t; return this; }
        public Builder telegraph(int t, double aggrMul) { telegraph = t; telegraphAggrMul = aggrMul; return this; }
        public Builder execute(int t) { execute = t; return this; }
        public Builder consequence(int t) { consequence = t; return this; }
        public Builder recovery(int normal, int aggr) { recovery = normal; recoveryAggr = aggr; return this; }
        /** Response window: from..to ticks after RECOVERY starts, damage x bonus. */
        public Builder window(int from, int to, double bonus) { windowFrom = from; windowTo = to; windowBonus = bonus; return this; }
        public Builder far(double m) { far = m; return this; }
        public Builder above(double m) { above = m; return this; }
        /** Weight for a role in the given phases (1-based, inclusive). */
        public Builder weight(Role r, int fromPhase, int toPhase, double w) { for (int p = fromPhase; p <= toPhase; p++) weights[r.ordinal()][p - 1] = w; return this; }
        public AttackDef build() { return new AttackDef(this); }
    }
}
