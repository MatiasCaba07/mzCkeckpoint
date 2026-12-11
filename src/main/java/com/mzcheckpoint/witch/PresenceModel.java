package com.mzcheckpoint.witch;

import java.util.Random;

/**
 * "La mano de la Envidia" (M2). Pure logic, tested by PresenceSim.
 *
 * CANON: revealing Return by Death makes time stop and the Witch's black hand squeezes the heart (confirmed on Emilia;
 * exact rules unknown). The Witch's scent grows with every loop.
 * ADAPTATION (not canon; the taboo itself is NOT implemented): at a high scent (level 3+) the world, rarely, holds its
 * breath for 5 s: nearby non-hostile creatures stand still, a heartbeat is heard and shadow arms rise from the lower
 * edge of the screen toward the chest and withdraw. It NEVER hurts, never blocks the player and never takes control.
 * Fairness: at most {@link #MAX_PER_CYCLE} per cycle, long cooldown, quiet after a return, never in combat/low health.
 */
public final class PresenceModel {
    private PresenceModel() {}

    public static final int DURATION_TICKS = 100, RISE_TICKS = 35, FALL_TICKS = 35, MIN_LEVEL = 3, MAX_PER_CYCLE = 2;
    public static final long COOLDOWN_MS = 900_000L, QUIET_AFTER_CYCLE_MS = 120_000L;
    public static final float MIN_HEALTH = 8.0F;
    private static final double[] CHANCE = {0, 0, 0, 0.010, 0.020};

    public static final class State {
        public int cycleId = -1, count;
        public long lastMs = Long.MIN_VALUE / 4;
    }

    public static boolean decide(int scent, long nowMs, int cycleId, long cycleStartMs, State st, float health, boolean hostileNear, Random rng) {
        if (st.cycleId != cycleId) { st.cycleId = cycleId; st.count = 0; }
        int lv = WitchModel.levelOf(scent);
        if (lv < MIN_LEVEL || hostileNear || health < MIN_HEALTH) return false;
        if (nowMs - cycleStartMs < QUIET_AFTER_CYCLE_MS || st.count >= MAX_PER_CYCLE || nowMs - st.lastMs < COOLDOWN_MS) return false;
        if (rng.nextDouble() >= CHANCE[Math.min(4, lv)]) return false;
        st.count++; st.lastMs = nowMs;
        return true;
    }

    private static float smooth(float x) { x = Math.max(0F, Math.min(1F, x)); return x * x * (3F - 2F * x); }

    /** 0..1 strength at tick {@code t} of {@code dur}: slow rise, hold, slow withdrawal. No jumps. */
    public static float envelope(int t, int dur) {
        if (t < 0 || t >= dur) return 0F;
        return Math.min(smooth(t / (float) RISE_TICKS), smooth((dur - t) / (float) FALL_TICKS));
    }
}
