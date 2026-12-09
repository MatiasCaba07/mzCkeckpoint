package com.mzcheckpoint.barrier;

/**
 * Stops push loops. Pushing always lands OUTSIDE the barrier, so a loop can only come from something dragging the
 * player back in (another mod, a vehicle, lag). Escalation: normal margin -> bigger margin -> pause pushing for a while.
 */
public final class PushLimiter {
    public static final int WINDOW = 100, WIDE_AFTER = 6, PAUSE_AFTER = 14, PAUSE_TICKS = 200;
    private long windowStart = Long.MIN_VALUE, pausedUntil = Long.MIN_VALUE;
    private int count;

    /** @return margin multiplier (1 normal, 4 wide) or 0 when pushing is paused. */
    public int onViolation(long tick) {
        if (tick < pausedUntil) return 0;
        if (windowStart == Long.MIN_VALUE || tick - windowStart > WINDOW) { windowStart = tick; count = 0; }
        count++;
        if (count > PAUSE_AFTER) { pausedUntil = tick + PAUSE_TICKS; windowStart = Long.MIN_VALUE; return 0; }
        return count > WIDE_AFTER ? 4 : 1;
    }

    public boolean paused(long tick) { return tick < pausedUntil; }
}
