package com.mzcheckpoint.greed;

/** Numbers of Greed's authority (defaults of hahueuh 2.6.3 by NoiiLive). Pure Java. */
public final class GreedRules {
    public static final int LIONS_HEART = 0, COR_LEONIS = 1, ECHIDNA = 2;

    /** Weights 30 / 65 / 5; {@code roll} in 0..99. */
    public static int variant(int roll) { return roll < 30 ? LIONS_HEART : roll < 95 ? COR_LEONIS : ECHIDNA; }

    /** Each implanted heart in range lasts as long again. */
    public static int duration(int baseTicks, int heartsInRange) { return baseTicks * (1 + heartsInRange); }

    /** Damage of the strained heart, every 5 ticks: from 4 up to 20 as the strain goes on. */
    public static float burnout(int ticksOver, int duration) {
        return 4 + 16 * Math.min(1F, ticksOver / (float) Math.max(1, duration));
    }

    /** What each of {@code people} takes of a shared blow. */
    public static float share(float damage, int people) { return damage / Math.max(1, people); }
}
