package com.mzcheckpoint.direct;

/**
 * Smooth camera path through several waypoints: centripetal Catmull-Rom (no loops or overshoot at uneven spacing), re-parametrised by ARC LENGTH so the
 * easing of the shot controls the real speed of the camera (not the spacing of the waypoints). Outside 0..1 the path continues straight along its end tangent.
 */
public final class Spline implements PosFn {
    private static final int N = 48;                       // samples per segment
    private final double[][] pts;
    private final double[][] samp;                         // sampled positions
    private final double[] cum;                            // cumulative length at every sample
    private final double length;

    public Spline(double[]... waypoints) {
        if (waypoints.length < 2) throw new IllegalArgumentException("a path needs at least 2 waypoints");
        pts = waypoints;
        int segs = pts.length - 1;
        samp = new double[segs * N + 1][3];
        cum = new double[samp.length];
        double[] tmp = new double[3];
        for (int s = 0; s < segs; s++)
            for (int k = 0; k <= N; k++) {
                if (s > 0 && k == 0) continue;
                eval(s, k / (double) N, tmp);
                System.arraycopy(tmp, 0, samp[s * N + k], 0, 3);
            }
        for (int i = 1; i < samp.length; i++) cum[i] = cum[i - 1] + dist(samp[i - 1], samp[i]);
        length = cum[cum.length - 1];
    }

    public double length() { return length; }

    private static double dist(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }

    private double[] ctrl(int i) {                                                  // ghost points mirror the ends
        if (i < 0) return mirror(pts[0], pts[1]);
        if (i >= pts.length) return mirror(pts[pts.length - 1], pts[pts.length - 2]);
        return pts[i];
    }
    private static double[] mirror(double[] end, double[] next) { return new double[] {2 * end[0] - next[0], 2 * end[1] - next[1], 2 * end[2] - next[2]}; }

    /** Barry-Goldman evaluation of the centripetal Catmull-Rom segment between waypoints seg and seg+1. */
    private void eval(int seg, double u, double[] out) {
        double[] p0 = ctrl(seg - 1), p1 = ctrl(seg), p2 = ctrl(seg + 1), p3 = ctrl(seg + 2);
        double t0 = 0, t1 = t0 + Math.pow(Math.max(dist(p0, p1), 1e-4), 0.5), t2 = t1 + Math.pow(Math.max(dist(p1, p2), 1e-4), 0.5), t3 = t2 + Math.pow(Math.max(dist(p2, p3), 1e-4), 0.5);
        double t = t1 + (t2 - t1) * u;
        for (int c = 0; c < 3; c++) {
            double a1 = (t1 - t) / (t1 - t0) * p0[c] + (t - t0) / (t1 - t0) * p1[c];
            double a2 = (t2 - t) / (t2 - t1) * p1[c] + (t - t1) / (t2 - t1) * p2[c];
            double a3 = (t3 - t) / (t3 - t2) * p2[c] + (t - t2) / (t3 - t2) * p3[c];
            double b1 = (t2 - t) / (t2 - t0) * a1 + (t - t0) / (t2 - t0) * a2;
            double b2 = (t3 - t) / (t3 - t1) * a2 + (t - t1) / (t3 - t1) * a3;
            out[c] = (t2 - t) / (t2 - t1) * b1 + (t - t1) / (t2 - t1) * b2;
        }
    }

    @Override
    public void at(float f, double[] out) {
        if (length < 1e-9) { System.arraycopy(pts[0], 0, out, 0, 3); return; }
        double s = f * length;
        if (s <= 0 || s >= length) {                                                // straight continuation along the end tangent
            boolean start = s <= 0;
            double[] e = start ? samp[0] : samp[samp.length - 1], n = start ? samp[1] : samp[samp.length - 2];
            double d = Math.max(dist(e, n), 1e-9), over = start ? -s : s - length;
            for (int c = 0; c < 3; c++) out[c] = e[c] + (e[c] - n[c]) / d * over;       // away from the path, along its end tangent
            return;
        }
        int lo = 0, hi = cum.length - 1;
        while (hi - lo > 1) { int mid = (lo + hi) >>> 1; if (cum[mid] <= s) lo = mid; else hi = mid; }
        double w = (s - cum[lo]) / Math.max(cum[hi] - cum[lo], 1e-12);
        for (int c = 0; c < 3; c++) out[c] = samp[lo][c] + (samp[hi][c] - samp[lo][c]) * w;
    }
}
