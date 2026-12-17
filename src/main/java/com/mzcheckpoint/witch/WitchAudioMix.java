package com.mzcheckpoint.witch;

/**
 * Adaptive mix of the Witch's presence (M6), pure and tested by WitchAudioSim. It is NOT music that plays at fixed moments: two quiet
 * layers follow the player's scent (sub-bass drone from ~300, ghost choir from ~650), each fades in slowly and out quickly, and it is only
 * heard in swells (30-90 s per 4 minutes, at unpredictable but deterministic moments); the rest is silence, so it never feels constant.
 * ADAPTATION (not canon): the sound identity of the scent. Always capped low so it never competes with the world, creatures or the player.
 */
public final class WitchAudioMix {
    private WitchAudioMix() {}

    public static final float LOW_MAX = 0.5F, HIGH_MAX = 0.32F;
    public static final float UP_PER_TICK = 0.0025F, DOWN_PER_TICK = 0.006F;
    public static final int EPOCH_TICKS = 4800;                 // one swell per 4 minutes

    private static float smooth(float x) { x = Math.max(0F, Math.min(1F, x)); return x * x * (3F - 2F * x); }

    public static float lowTarget(int total) { return LOW_MAX * smooth((total - 300F) / 600F); }
    public static float highTarget(int total) { return HIGH_MAX * smooth((total - 650F) / 350F); }

    private static int hash(long v) {
        v = (v ^ (v >>> 33)) * 0xff51afd7ed558ccdL; v = (v ^ (v >>> 33)) * 0xc4ceb9fe1a85ec53L; v ^= v >>> 33;
        return (int) (v & 0x7fffffff);
    }

    /**
     * True when the presence must be silent. It is heard only in "swells": in each 4-minute epoch one window (30 s at total 300, up to 90 s at 1000) at a
     * deterministic but unpredictable moment; the rest of the time there is silence, so it never feels constant. Below 300 there is nothing to hear anyway.
     */
    public static boolean silence(long tick, int total, int salt) {
        long epoch = tick / EPOCH_TICKS; int h = hash(epoch * 31 + salt);
        int len = swellLen(total);
        int start = (h >> 3) % Math.max(1, EPOCH_TICKS - len);
        long in = tick % EPOCH_TICKS;
        return !(in >= start && in < start + len);
    }

    public static int swellLen(int total) {
        float f = Math.max(0F, Math.min(1F, (total - 300F) / 700F));
        return Math.round(600F + 1200F * f);
    }

    /** One tick of smoothing: slow in, fast out. */
    public static float step(float cur, float target) {
        if (target > cur) return Math.min(target, cur + UP_PER_TICK);
        return Math.max(target, cur - DOWN_PER_TICK);
    }
}
