package com.mzcheckpoint.direct;

/** Easing curves of the cinematic engine (pure, no Minecraft classes). A curve maps progress 0..1 to eased progress 0..1. */
public interface Ease {
    float at(float t);

    Ease LINEAR = t -> clamp(t);
    /** Zero speed at both ends. */
    Ease SMOOTH = t -> { t = clamp(t); return t * t * (3f - 2f * t); };
    /** Zero speed and zero acceleration at both ends: camera moves with no visible start or stop. */
    Ease SMOOTHER = t -> { t = clamp(t); return t * t * t * (t * (t * 6f - 15f) + 10f); };
    Ease IN = t -> { t = clamp(t); return t * t * t; };
    Ease OUT = t -> { t = clamp(t); float u = 1f - t; return 1f - u * u * u; };
    Ease IN_OUT = SMOOTHER;

    static float clamp(float t) { return t < 0f ? 0f : (t > 1f ? 1f : t); }

    /** CSS-style cubic Bezier (x1,y1,x2,y2), solved for x by Newton with a bisection fallback. */
    static Ease bezier(double x1, double y1, double x2, double y2) {
        final double cx = 3 * x1, bx = 3 * (x2 - x1) - cx, ax = 1 - cx - bx;
        final double cy = 3 * y1, by = 3 * (y2 - y1) - cy, ay = 1 - cy - by;
        return t0 -> {
            double x = clamp(t0), u = x;
            for (int i = 0; i < 8; i++) {                                   // Newton
                double fx = ((ax * u + bx) * u + cx) * u - x;
                if (Math.abs(fx) < 1e-7) return (float) (((ay * u + by) * u + cy) * u);
                double d = (3 * ax * u + 2 * bx) * u + cx;
                if (Math.abs(d) < 1e-6) break;
                u -= fx / d;
            }
            double lo = 0, hi = 1; u = x;                                    // bisection
            for (int i = 0; i < 32; i++) {
                double fx = ((ax * u + bx) * u + cx) * u;
                if (Math.abs(fx - x) < 1e-7) break;
                if (fx < x) lo = u; else hi = u;
                u = (lo + hi) / 2;
            }
            return (float) (((ay * u + by) * u + cy) * u);
        };
    }
}
