package com.mzcheckpoint.witch;

import java.util.Random;

/**
 * Rules of the Witch's presence and scent (pure logic, no Minecraft classes, tested offline).
 *
 * SCENT (0..1000, stored in the MemoryBook): grows with every death (more when the player dies again quickly),
 * fades slowly while the player lives. Its LEVEL (0..4) decides what can happen and how often.
 *
 * Fairness: nothing at level 0, a quiet period after every return, a cooldown between events, a cap per cycle,
 * nothing when the player is nearly dead. Events are rare (a check every 10 s with a low chance).
 */
public final class WitchModel {
    private WitchModel() {}

    public enum Event { WHISPER, DARK_PULSE, APPARITION_NEAR, APPARITION_VISITED, MESSAGE }

    public static final int[] LEVEL_AT = {0, 150, 400, 700, 900};
    public static final int CHECK_TICKS = 200;
    public static final int DECAY_TICKS = 1200;
    public static final int DECAY_PER_MINUTE = 5;
    public static final long QUIET_AFTER_CYCLE_MS = 30_000L;
    public static final long RAPID_DEATH_MS = 180_000L;
    public static final int MAX_EVENTS_PER_CYCLE = 6;
    public static final float MIN_HEALTH = 6.0F;

    private static final double[] CHANCE = {0.0, 0.004, 0.008, 0.015, 0.025};
    private static final long[] COOLDOWN_MS = {Long.MAX_VALUE, 600_000L, 420_000L, 300_000L, 210_000L};

    public static int levelOf(int scent) {
        int lv = 0;
        for (int i = 1; i < LEVEL_AT.length; i++) if (scent >= LEVEL_AT[i]) lv = i;
        return lv;
    }

    /** Scent gained by one death: 60, +40 when the cycle lasted less than 3 minutes. */
    public static int gainOnDeath(long cycleDurationMs) {
        return 60 + (cycleDurationMs >= 0 && cycleDurationMs < RAPID_DEATH_MS ? 40 : 0);
    }

    public static double chance(int level) { return CHANCE[clamp(level)]; }
    public static long cooldownMs(int level) { return COOLDOWN_MS[clamp(level)]; }
    private static int clamp(int lv) { return Math.max(0, Math.min(4, lv)); }

    /** Per-player memory of the director. Reset when a new cycle begins. */
    public static final class State {
        public int cycleId = -1;
        public int eventsThisCycle;
        public long lastEventMs = Long.MIN_VALUE / 4;
    }

    /** @return the event that happens now, or null. The check is meant to run every {@link #CHECK_TICKS} ticks. */
    public static Event decide(int scent, long nowMs, int cycleId, long cycleStartMs, State st,
                               float health, boolean hasVisitedSpot, Random rng) {
        if (st.cycleId != cycleId) { st.cycleId = cycleId; st.eventsThisCycle = 0; }
        int level = levelOf(scent);
        if (level == 0) return null;
        if (nowMs - cycleStartMs < QUIET_AFTER_CYCLE_MS) return null;
        if (health < MIN_HEALTH) return null;
        if (st.eventsThisCycle >= MAX_EVENTS_PER_CYCLE) return null;
        if (nowMs - st.lastEventMs < cooldownMs(level)) return null;
        if (rng.nextDouble() >= chance(level)) return null;

        Event e = pick(level, hasVisitedSpot, rng);
        if (e != null) { st.lastEventMs = nowMs; st.eventsThisCycle++; }
        return e;
    }

    static Event pick(int level, boolean hasVisitedSpot, Random rng) {
        Event[] ev = Event.values();
        int[] w = new int[ev.length];
        w[Event.WHISPER.ordinal()] = 40;
        if (level >= 2) { w[Event.DARK_PULSE.ordinal()] = 30; w[Event.APPARITION_NEAR.ordinal()] = 30; }
        if (level >= 3) { w[Event.MESSAGE.ordinal()] = 15; if (hasVisitedSpot) w[Event.APPARITION_VISITED.ordinal()] = 25; }
        if (level >= 4) { w[Event.APPARITION_NEAR.ordinal()] += 20; if (hasVisitedSpot) w[Event.APPARITION_VISITED.ordinal()] += 20; }
        int total = 0;
        for (int x : w) total += x;
        int r = rng.nextInt(total);
        for (int i = 0; i < w.length; i++) { r -= w[i]; if (r < 0) return ev[i]; }
        return null;
    }

    /** Horizontal offset (dx, dz) of a point {@code dist} blocks away, {@code angleDeg} to the side of where the player looks. */
    public static double[] peripheralOffset(double yawDeg, double angleDeg, double dist) {
        double a = Math.toRadians(yawDeg + angleDeg);
        return new double[] {-Math.sin(a) * dist, Math.cos(a) * dist};
    }

    /**
     * The shadow figure as particle offsets from its feet: a tall, narrow body, a head, arms hanging and long
     * hair / veils streaming away from the viewer ({@code awayX, awayZ} unit vector). It sways with {@code age}
     * so the movement is organic and never a frozen statue. Original interpretation, not a canonical design.
     */
    public static double[][] silhouette(int age, double phase, double awayX, double awayZ) {
        java.util.ArrayList<double[]> p = new java.util.ArrayList<>(48);
        double sway = Math.sin(age * 0.13 + phase) * 0.10;
        double sx = -awayZ, sz = awayX; // sideways
        // body: tapering column (a long dress)
        for (int i = 0; i < 9; i++) {
            double t = i / 8.0, y = 0.05 + t * 1.45, w = 0.42 - t * 0.22;
            p.add(new double[] {sx * w + sx * sway * t, y, sz * w + sz * sway * t});
            p.add(new double[] {-sx * w + sx * sway * t, y, -sz * w + sz * sway * t});
        }
        // head
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + age * 0.05;
            p.add(new double[] {Math.cos(a) * 0.12 * sx + Math.sin(a) * 0.12 * awayX + sx * sway, 1.78 + Math.sin(a) * 0.05,
                                Math.cos(a) * 0.12 * sz + Math.sin(a) * 0.12 * awayZ + sz * sway});
        }
        // arms hanging
        for (int i = 0; i < 3; i++) {
            double y = 1.35 - i * 0.28;
            p.add(new double[] {sx * 0.30, y, sz * 0.30});
            p.add(new double[] {-sx * 0.30, y, -sz * 0.30});
        }
        // long hair / veils streaming away, waving
        for (int i = 0; i < 8; i++) {
            double t = (i + 1) / 8.0, y = 1.75 - t * 1.25;
            double drift = t * 0.55 + Math.sin(age * 0.17 + phase + i) * 0.06;
            p.add(new double[] {awayX * drift + sx * 0.10, y, awayZ * drift + sz * 0.10});
            p.add(new double[] {awayX * drift - sx * 0.10, y, awayZ * drift - sz * 0.10});
        }
        return p.toArray(new double[0][]);
    }
}
