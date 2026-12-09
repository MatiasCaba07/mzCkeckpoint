package com.mzcheckpoint.barrier;

/**
 * Is this ground fit for the Sanctuary? (pure). Looks at a grid of terrain samples over the barrier circle plus a margin:
 * no water on top, not under sea level, not too steep, not a mountain top. Lower penalty = better ground.
 */
public final class SiteRules {
    private SiteRules() {}

    public static final int STEP = 16, MARGIN = 16;
    public static final int MAX_RANGE = 28, MAX_HEIGHT = 190, MIN_ABOVE_SEA = 2;
    public static final double MAX_WATER = 0.04;

    /** Reads the generator's terrain without loading chunks (implemented over the real world generator in BarrierService). */
    public interface Terrain {
        /** Top of the ground or of the water above it (WORLD_SURFACE_WG). */
        int surface(int x, int z);
        /** Top of the solid ground, below any water (OCEAN_FLOOR_WG). */
        int floor(int x, int z);
        int seaLevel();
    }

    public record Verdict(boolean ok, int penalty, String reason) {}

    public static Verdict evaluate(Terrain t, int cx, int cz, int radius) {
        int half = radius + MARGIN, n = 0, wet = 0, low = 0, lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        long sum = 0;
        for (int dx = -half; dx <= half; dx += STEP)
            for (int dz = -half; dz <= half; dz += STEP) {
                if (Math.hypot(dx, dz) > half + STEP / 2.0) continue;     // only the circle (plus a margin), not the square's corners
                int x = cx + dx, z = cz + dz, f = t.floor(x, z), s = t.surface(x, z);
                n++; sum += f;
                if (s > f) wet++;
                if (f < t.seaLevel()) low++;
                lo = Math.min(lo, f); hi = Math.max(hi, f);
            }
        if (n == 0) return new Verdict(false, 100000, "sin muestras");
        double wetFrac = wet / (double) n, lowFrac = low / (double) n, mean = sum / (double) n;
        int range = hi - lo;
        int penalty = (int) Math.round(range + wetFrac * 400 + lowFrac * 200 + Math.max(0, t.seaLevel() + MIN_ABOVE_SEA - mean) * 4 + Math.max(0, hi - MAX_HEIGHT) * 4);
        if (wetFrac > MAX_WATER) return new Verdict(false, penalty, "agua: " + Math.round(wetFrac * 100) + "%");
        if (lowFrac > 0.10) return new Verdict(false, penalty, "bajo el nivel del mar: " + Math.round(lowFrac * 100) + "%");
        if (mean < t.seaLevel() + MIN_ABOVE_SEA) return new Verdict(false, penalty, "demasiado cerca del mar");
        if (range > MAX_RANGE) return new Verdict(false, penalty, "desnivel de " + range);
        if (hi > MAX_HEIGHT) return new Verdict(false, penalty, "montana (y=" + hi + ")");
        return new Verdict(true, penalty, "ok");
    }

    public record Choice(SanctuaryLocation loc, int attempt, int penalty, boolean fit, String reason) {}

    /** First candidate that is fit; if none of {@code tries} is, the least bad one (never fails, deterministic per seed). */
    public static Choice choose(long seed, Terrain t, int tries) {
        Choice best = null;
        for (int i = 0; i < Math.max(1, tries); i++) {
            SanctuaryLocation c = SanctuaryLocation.candidate(seed, i);
            Verdict v;
            try { v = evaluate(t, c.cx, c.cz, c.radius); }
            catch (RuntimeException e) { v = new Verdict(false, 100000, "error: " + e); }
            if (v.ok()) return new Choice(c, i, v.penalty(), true, v.reason());
            if (best == null || v.penalty() < best.penalty()) best = new Choice(c, i, v.penalty(), false, v.reason());
        }
        return best;
    }
}
