package com.mzcheckpoint.direct;

/**
 * Smooths a 3D point that jumps or moves in steps (what the camera looks at): a damped spring solved EXACTLY per step, so it is stable at any frame rate.
 * zeta 1 = no overshoot (critical); below 1 the aim overshoots a little, like a heavy camera head. omega = speed of response (rad/s).
 */
public final class Spring3 {
    private final double omega, zeta;
    private final double[] x = new double[3], v = new double[3];
    private boolean seeded;

    public Spring3(double omega, double zeta) {
        if (omega <= 0 || zeta < 0) throw new IllegalArgumentException("omega > 0 and zeta >= 0 required");
        this.omega = omega; this.zeta = zeta;
    }

    public void reset() { seeded = false; v[0] = v[1] = v[2] = 0; }

    /** Advances dt seconds towards target and writes the smoothed point into out. The first call starts exactly on the target. */
    public void step(double dt, double[] target, double[] out) {
        if (!seeded) { System.arraycopy(target, 0, x, 0, 3); seeded = true; }
        else if (dt > 0) for (int c = 0; c < 3; c++) advance(c, Math.min(dt, 0.25), target[c]);
        System.arraycopy(x, 0, out, 0, 3);
    }

    private void advance(int c, double dt, double target) {
        double e0 = x[c] - target, v0 = v[c], e1, v1, w = omega;
        if (Math.abs(zeta - 1.0) < 1e-6) {                                              // critical
            double ex = Math.exp(-w * dt), k = v0 + w * e0;
            e1 = (e0 + k * dt) * ex; v1 = (v0 - w * k * dt) * ex;
        } else if (zeta < 1.0) {                                                         // under-damped
            double wd = w * Math.sqrt(1 - zeta * zeta), ex = Math.exp(-zeta * w * dt), cs = Math.cos(wd * dt), sn = Math.sin(wd * dt), b = (v0 + zeta * w * e0) / wd;
            e1 = ex * (e0 * cs + b * sn);
            v1 = ex * (v0 * cs - (e0 * wd + zeta * w * b) * sn);
        } else {                                                                         // over-damped
            double s = Math.sqrt(zeta * zeta - 1), r1 = -w * (zeta - s), r2 = -w * (zeta + s);
            double c2 = (v0 - r1 * e0) / (r2 - r1), c1 = e0 - c2, a = Math.exp(r1 * dt), b = Math.exp(r2 * dt);
            e1 = c1 * a + c2 * b; v1 = c1 * r1 * a + c2 * r2 * b;
        }
        x[c] = target + e1; v[c] = v1;
    }
}
