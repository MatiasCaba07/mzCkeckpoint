package com.mzcheckpoint.witch;

/**
 * Adaptive mix of the Witch's presence (M6), pure and tested by WitchAudioSim. It is NOT music that plays at fixed moments: two quiet
 * layers follow the player's scent (sub-bass drone from ~300, ghost choir from ~650), each fades in slowly and out quickly, and in
 * the strongest levels there are intentional silences of 12-20 s at unpredictable (but deterministic) moments, so the sound has contrast.
 * ADAPTATION (not canon): the sound identity of the scent. Always capped low so it never competes with the world, creatures or the player.
 */
public final class WitchAudioMix {
    private WitchAudioMix() {}

    public static final float LOW_MAX = 0.5F, HIGH_MAX = 0.32F;
    public static final float UP_PER_TICK = 0.0006F, DOWN_PER_TICK = 0.02F;
    public static final int EPOCH_TICKS = 3600;                 // one possible silence per 3 minutes

    private static float smooth(float x) { x = Math.max(0F, Math.min(1F, x)); return x * x * (3F - 2F * x); }

    public static float lowTarget(int total) { return LOW_MAX * smooth((total - 300F) / 600F); }
    public static float highTarget(int total) { return HIGH_MAX * smooth((total - 650F) / 350F); }

    private static int hash(long v) {
        v = (v ^ (v >>> 33)) * 0xff51afd7ed558ccdL; v = (v ^ (v >>> 33)) * 0xc4ceb9fe1a85ec53L; v ^= v >>> 33;
        return (int) (v & 0x7fffffff);
    }

    /** True inside an intentional silence (only with total >= 700): in 60 % of the 3-minute epochs, one window of 12-20 s. */
    public static boolean silence(long tick, int total, int salt) {
        if (total < 700) return false;
        long epoch = tick / EPOCH_TICKS; int h = hash(epoch * 31 + salt);
        if (h % 10 >= 6) return false;
        int start = 600 + (h >> 4) % 2400, len = 240 + (h >> 12) % 160;
        long in = tick % EPOCH_TICKS;
        return in >= start && in < start + len;
    }

    /** One tick of smoothing: slow in, fast out. */
    public static float step(float cur, float target) {
        if (target > cur) return Math.min(target, cur + UP_PER_TICK);
        return Math.max(target, cur - DOWN_PER_TICK);
    }
}
