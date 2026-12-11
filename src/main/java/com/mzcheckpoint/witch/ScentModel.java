package com.mzcheckpoint.witch;

/**
 * The Witch's scent (the miasma of the Witch of Envy that clings to whoever returns by death). Pure logic, no Minecraft
 * classes, tested offline ({@code tools/com/mzcheckpoint/witch/ScentSim.java}).
 *
 * Two layers (justification and sources in OLOR_DE_LA_BRUJA.md):
 *  - SEDIMENT: grows with every return and never fades. CANON: "each time he loops, Subaru reeks more and more of the
 *    scent of the Witch of Envy"; the Witch's shadow becomes more visible as his deaths accumulate.
 *  - FRESH: the part added by the latest returns, which thins out while the player lives (half-life configurable,
 *    default {@link #DEFAULT_FRESH_HALF_LIFE_MIN} minutes of play, see {@link ScentConfig}). ADAPTATION, NOT CANON:
 *    the canon does not say that the scent fades; the value is a gameplay choice, not a fact of the work. This layer
 *    exists so the strongest reactions happen right after a return and a run of quick deaths stacks up, instead of the
 *    world being permanently at the maximum after a long game.
 *
 * The total (0..1000) keeps the meaning it always had for every other system (levels 150/400/700/900): the sediment is
 * capped at {@link #SEDIMENT_CAP}, so levels 3 and 4 are only reached with fresh scent on top.
 */
public final class ScentModel {
    private ScentModel() {}

    public static final int MAX = 1000;
    public static final int SEDIMENT_PER_DEATH = 20;
    public static final int SEDIMENT_CAP = 600;
    public static final int FRESH_ON_DEATH = 150;
    /** Adaptation, configurable in {@code <world>/mzcheckpoint/witch.properties} (freshHalfLifeMinutes). */
    public static final int DEFAULT_FRESH_HALF_LIFE_MIN = 12;
    public static final int MIN_HALF_LIFE = 1, MAX_HALF_LIFE = 1440;
    private static volatile int freshHalfLifeMin = DEFAULT_FRESH_HALF_LIFE_MIN;

    public static int freshHalfLifeMin() { return freshHalfLifeMin; }
    /** Set from the world's configuration (clamped to 1..1440 minutes). */
    public static void setFreshHalfLifeMin(int minutes) { freshHalfLifeMin = clampHalfLife(minutes); }
    static int clampHalfLife(int m) { return Math.max(MIN_HALF_LIFE, Math.min(MAX_HALF_LIFE, m)); }

    public static int total(int sediment, int fresh) { return Math.min(MAX, Math.max(0, sediment) + Math.max(0, fresh)); }

    public static int clampSediment(int s) { return Math.max(0, Math.min(SEDIMENT_CAP, s)); }

    /** Fresh is bounded so the total never passes {@link #MAX}. */
    public static int clampFresh(int sediment, int f) { return Math.max(0, Math.min(MAX - clampSediment(sediment), f)); }

    /** One return by death: {sediment, fresh}. */
    public static int[] onDeath(int sediment, int fresh) {
        int s = clampSediment(sediment + SEDIMENT_PER_DEATH);
        return new int[] {s, clampFresh(s, fresh + FRESH_ON_DEATH)};
    }

    /** One minute of life with the configured half-life. */
    public static int decayFreshMinute(int fresh) { return decayFreshMinute(fresh, freshHalfLifeMin); }

    /** One minute of life: the fresh layer thins out (always by at least 1 so it reaches 0). Pure. */
    public static int decayFreshMinute(int fresh, int halfLifeMin) {
        if (fresh <= 0) return 0;
        double keep = Math.pow(2.0, -1.0 / clampHalfLife(halfLifeMin));
        int kept = (int) Math.floor(fresh * keep);
        return Math.max(0, Math.min(kept, fresh - 1));
    }

    /**
     * Generic change from other systems (divergences, debug): positive adds fresh scent; negative only removes fresh
     * scent (the sediment of past returns cannot be washed away).
     */
    public static int[] add(int sediment, int fresh, int delta) {
        return new int[] {clampSediment(sediment), clampFresh(sediment, fresh + delta)};
    }

    /** Debug: makes the total equal to {@code value}, keeping as much sediment as possible. */
    public static int[] setTotal(int sediment, int value) {
        int v = Math.max(0, Math.min(MAX, value));
        int s = Math.min(clampSediment(sediment), v);
        return new int[] {s, v - s};
    }

    /**
     * Saves written before the two layers only have one number. The part explained by the deaths already suffered
     * becomes sediment; the rest is fresh (and will thin out). Nothing is lost: the total is the same.
     */
    public static int[] migrate(int legacy, long deaths) {
        int v = Math.max(0, Math.min(MAX, legacy));
        long bySed = Math.max(0L, deaths) * SEDIMENT_PER_DEATH;
        int s = (int) Math.min(v, Math.min(SEDIMENT_CAP, bySed));
        return new int[] {s, v - s};
    }
}
