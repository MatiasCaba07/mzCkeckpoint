package com.mzcheckpoint.direct;

/**
 * Hand-held camera: smooth deterministic noise on yaw / pitch / roll (and a tiny position bob), so the same time always gives the same wobble (seek-safe,
 * identical for every player). {@code trauma} adds a shake that decays with time (impacts, fear): amplitude = intensity * (1 + 6 * trauma(t)^2).
 * Unlike IC the position also moves a little and the amplitude is in degrees at FOV 70.
 */
public final class Handheld {
    public static final Handheld NONE = new Handheld(0, 1, 0, 0, 1);
    private final double intensity, speed, trauma0, decay;
    private final long seed;

    /** @param intensity degrees of wobble (0.15 = calm breathing, 0.5 = running); speed 1 = about one slow sway per second */
    public Handheld(double intensity, double speed, long seed, double trauma0, double decay) {
        this.intensity = intensity; this.speed = speed; this.seed = seed; this.trauma0 = trauma0; this.decay = decay;
    }

    public static Handheld calm(long seed) { return new Handheld(0.18, 0.9, seed, 0, 1); }

    private static double hash(long seed, long i) {                       // -1..1
        long h = seed * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 31; h *= 0x94D049BB133111EBL; h ^= h >>> 29;
        return ((h >>> 11) / (double) (1L << 53)) * 2.0 - 1.0;
    }

    private static double noise(long seed, double x) {
        long i = (long) Math.floor(x);
        double f = x - i, s = f * f * (3 - 2 * f), a = hash(seed, i), b = hash(seed, i + 1);
        return a + (b - a) * s;
    }

    private double fbm(long s, double x) { return (noise(s, x) + 0.5 * noise(s + 101, x * 2.03 + 7.3)) / 1.5; }

    /** Writes {yaw, pitch, roll} in degrees and {dx, dy, dz} in blocks for local time t (seconds). */
    public void sample(double t, double[] ang, double[] pos) {
        if (intensity <= 0 && trauma0 <= 0) { ang[0] = ang[1] = ang[2] = 0; pos[0] = pos[1] = pos[2] = 0; return; }
        double tr = trauma0 * Math.exp(-decay * Math.max(t, 0)), amp = intensity * (1 + 6 * tr * tr), x = t * speed;
        ang[0] = amp * fbm(seed, x);
        ang[1] = amp * 0.8 * fbm(seed + 1, x);
        ang[2] = amp * 0.5 * fbm(seed + 2, x);
        double bob = 0.004 * amp / Math.max(intensity, 1e-9) * Math.min(1, intensity * 4);
        pos[0] = bob * fbm(seed + 3, x * 0.8); pos[1] = bob * fbm(seed + 4, x * 1.1); pos[2] = bob * fbm(seed + 5, x * 0.8);
    }
}
