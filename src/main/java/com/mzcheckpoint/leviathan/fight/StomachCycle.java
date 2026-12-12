package com.mzcheckpoint.leviathan.fight;

/**
 * Digestion cycle of the whale's stomach (phase 4, 20% -> 5%), pure maths. One cycle = 800 ticks (40 s):
 * CALM 6 s (nothing rises: time to breathe and to read the room), RISE 15 s (acid climbs to ACID_MAX blocks above the floor; stand on a ledge),
 * VENT 6 s (one valve exhales: after 1 s it stays open and exhausted for 5 s = the only time it can be hit), CONTRACT 5 s (the walls tense),
 * DRAIN 8 s (acid drains; the contraction hits at its start, crouch to ride it out; a floor wave follows). The valve that vents rotates through the valves still alive.
 */
public final class StomachCycle {
    private StomachCycle() {}

    public enum Phase { CALM, RISE, VENT, CONTRACT, DRAIN }

    public static final int CALM = 120, RISE = 300, VENT = 120, CONTRACT = 100, DRAIN = 160, LEN = CALM + RISE + VENT + CONTRACT + DRAIN;
    public static final int T_RISE = CALM, T_VENT = T_RISE + RISE, T_CONTRACT = T_VENT + VENT, T_DRAIN = T_CONTRACT + CONTRACT;
    public static final int EXHAUST_FROM = 20;                    // ticks after the vent starts until the valve is open and vulnerable (it stays so until the vent phase ends: 100 ticks = 5 s)
    public static final double ACID_MAX = 1.8;                    // blocks above the floor surface: 2-high ledge tops (feet at +2) stay dry

    public static int at(long tick) { return (int) Math.floorMod(tick, (long) LEN); }
    public static int cycle(long tick) { return (int) Math.floorDiv(tick, (long) LEN); }

    public static Phase phase(long tick) {
        int t = at(tick);
        return t < T_RISE ? Phase.CALM : t < T_VENT ? Phase.RISE : t < T_CONTRACT ? Phase.VENT : t < T_DRAIN ? Phase.CONTRACT : Phase.DRAIN;
    }

    private static double smooth(double u) { u = Math.max(0, Math.min(1, u)); return u * u * (3 - 2 * u); }

    /** Acid height above the floor surface, in blocks. */
    public static double acid(long tick) {
        int t = at(tick);
        return switch (phase(tick)) {
            case CALM -> 0.0;
            case RISE -> ACID_MAX * smooth((t - T_RISE) / (double) RISE);
            case VENT, CONTRACT -> ACID_MAX;
            case DRAIN -> ACID_MAX * (1 - smooth((t - T_DRAIN) / (double) DRAIN));
        };
    }

    /** The valve that vents in this cycle: the cycle number rotates through the valves still alive; -1 when none is. */
    public static int ventValve(long tick, boolean[] dead) {
        int alive = 0; for (boolean d : dead) if (!d) alive++;
        if (alive == 0) return -1;
        int k = Math.floorMod(cycle(tick), alive);
        for (int i = 0; i < dead.length; i++) if (!dead[i] && k-- == 0) return i;
        return -1;
    }

    /** True while valve {@code v} is open and can be hit. */
    public static boolean exhausted(long tick, int v, boolean[] dead) {
        int t = at(tick);
        return v >= 0 && !dead[v] && t >= T_VENT + EXHAUST_FROM && t < T_CONTRACT && ventValve(tick, dead) == v;
    }

    /** True on the first tick the exhaust window is over (progress regresses). */
    public static boolean windowClosed(long tick) { return at(tick) == T_CONTRACT; }
    public static boolean contractionWarning(long tick) { return at(tick) == T_DRAIN - 40; }
    public static boolean contractionPulse(long tick) { return at(tick) == T_DRAIN; }

    /** Reflux: the vent valve aims at a player at these cycle ticks (30 and 60 after the vent starts, inside its exhaust window) and the jet fires {@link #REFLUX_DELAY} ticks later. */
    public static final int REFLUX_DELAY = 25;
    public static boolean refluxLock(long tick) { int t = at(tick); return t == T_VENT + 30 || t == T_VENT + 60; }
    /** Lit niches: during the whole CONTRACT phase (warning included) the ledges glow and shelter anyone standing within {@code NICHE_R} blocks of the ledge centre from the pulse. */
    public static final double NICHE_R = 3.5;
    public static boolean nicheLit(long tick) { int t = at(tick); return t >= T_CONTRACT && t < T_DRAIN; }
    /** Regurgitation: after the core dies the stomach convulses for this long (20 s) before the whale spits everybody out. */
    public static final int REGURG = 400;

    /** Is a player whose feet are {@code feetAboveFloor} blocks over the floor surface under the acid? */
    public static boolean submerged(double feetAboveFloor, double acidLevel) { return acidLevel > 0.05 && feetAboveFloor < acidLevel; }

    /** Core pulse once all valves are dead: diastole (red, vulnerable) 50 ticks, systole (closed, rebounds hits) 30 ticks. */
    public static final int CORE_BEAT = 80, CORE_OPEN = 50;
    public static boolean coreOpen(long tick) { return Math.floorMod(tick, (long) CORE_BEAT) < CORE_OPEN; }
}
