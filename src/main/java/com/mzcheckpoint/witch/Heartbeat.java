package com.mzcheckpoint.witch;

/**
 * Heartbeat of Satella's dress of shadows (canon: it pulses with her heart). Pure math: a soft "lub-dub" (two smooth bumps) once per second.
 * It only drives the brightness/size of the apparition's glow, never the screen overlay, and it is smooth (no flashes).
 */
public final class Heartbeat {
    private Heartbeat() {}
    public static final float PERIOD_TICKS = 20F;

    /** 0..1 smooth lub-dub; peak 1 at the first beat, about 0.6 at the second. */
    public static float beat(float ticks) {
        float ph = (ticks % PERIOD_TICKS + PERIOD_TICKS) % PERIOD_TICKS / PERIOD_TICKS;
        return Math.min(1F, bump(ph, 0.14F, 0.12F) + 0.6F * bump(ph, 0.42F, 0.13F));
    }

    private static float bump(float ph, float centre, float width) {
        float dd = Math.abs(ph - centre);
        float d = Math.min(dd, 1F - dd) / width;           // circular distance: no jump at the period boundary
        return (float) Math.exp(-d * d);
    }

    /** Glow multiplier used by the renderer: between 0.6 (rest) and 1.0 (beat). */
    public static float glow(float ticks) { return 0.6F + 0.4F * beat(ticks); }
}
