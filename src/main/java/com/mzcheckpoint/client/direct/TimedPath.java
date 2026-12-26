package com.mzcheckpoint.client.direct;

import com.mzcheckpoint.direct.PosFn;

/**
 * Path through samples taken at EQUAL TIME steps (Catmull-Rom, uniform): the camera is at the sampled point at the sampled time, so a legacy camera function keeps
 * its exact timing (its own easing included) instead of being re-timed by arc length. Outside 0..1 it continues straight along the end slope.
 */
final class TimedPath implements PosFn {
    private final double[][] p;
    TimedPath(double[][] samples) { if (samples.length < 2) throw new IllegalArgumentException("a path needs 2 samples"); p = samples; }

    @Override
    public void at(float f, double[] out) {
        int n = p.length - 1;
        double x = f * n;
        if (x <= 0) { for (int k = 0; k < 3; k++) out[k] = p[0][k] + (p[1][k] - p[0][k]) * x; return; }                       // before the start: back along the first segment
        if (x >= n) { for (int k = 0; k < 3; k++) out[k] = p[n][k] + (p[n][k] - p[n - 1][k]) * (x - n); return; }          // after the end: on along the last one
        int i = (int) Math.floor(x); double u = x - i;
        double[] a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(n, i + 2)];
        double u2 = u * u, u3 = u2 * u;
        for (int k = 0; k < 3; k++)
            out[k] = 0.5 * ((2 * b[k]) + (-a[k] + c[k]) * u + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * u2 + (-a[k] + 3 * b[k] - 3 * c[k] + d[k]) * u3);
    }
}
