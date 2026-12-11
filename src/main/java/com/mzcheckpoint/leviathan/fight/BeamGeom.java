package com.mzcheckpoint.leviathan.fight;

/** Pure geometry of the Horn Beam (no Minecraft): Minecraft yaw/pitch conventions (yaw 0 = +z, pitch > 0 = looking down), a cone clamp so the beam never leaves the horn at an impossible angle, a sweep, and the point-to-segment distance used for hits. Server and client use the SAME functions so what is drawn is what hurts. */
public final class BeamGeom {
    private BeamGeom() {}

    public static double[] dir(float yawDeg, float pitchDeg) {
        double y = Math.toRadians(yawDeg), p = Math.toRadians(pitchDeg);
        return new double[] {-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p)};
    }

    public static float yawOf(double[] d) { return (float) Math.toDegrees(Math.atan2(-d[0], d[2])); }
    public static float pitchOf(double[] d) { return (float) Math.toDegrees(-Math.asin(Math.max(-1, Math.min(1, d[1])))); }

    public static double[] norm(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return l < 1.0E-9 ? new double[] {0, 0, 1} : new double[] {v[0] / l, v[1] / l, v[2] / l};
    }

    public static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }

    /** The direction closest to {@code want} that stays within {@code maxDeg} of {@code fwd} (both unit vectors). */
    public static double[] clampCone(double[] fwd, double[] want, double maxDeg) {
        double c = Math.max(-1, Math.min(1, dot(fwd, want))), ang = Math.acos(c), max = Math.toRadians(maxDeg);
        if (ang <= max) return want.clone();
        double[] side = norm(new double[] {want[0] - fwd[0] * c, want[1] - fwd[1] * c, want[2] - fwd[2] * c});
        if (Math.abs(c) > 0.9999999) return fwd.clone();                     // exactly opposite/equal: no defined side
        double cm = Math.cos(max), sm = Math.sin(max);
        return norm(new double[] {fwd[0] * cm + side[0] * sm, fwd[1] * cm + side[1] * sm, fwd[2] * cm + side[2] * sm});
    }

    /** Rotates {@code d} about the vertical axis by {@code deg} (the slow sweep of the beam). */
    public static double[] sweep(double[] d, double deg) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        return new double[] {d[0] * c + d[2] * s, d[1], -d[0] * s + d[2] * c};
    }

    /** Distance from point p to the segment a->b. */
    public static double segDist(double[] a, double[] b, double[] p) {
        double[] ab = {b[0] - a[0], b[1] - a[1], b[2] - a[2]}, ap = {p[0] - a[0], p[1] - a[1], p[2] - a[2]};
        double l2 = dot(ab, ab), t = l2 < 1.0E-12 ? 0 : Math.max(0, Math.min(1, dot(ap, ab) / l2));
        double dx = ap[0] - ab[0] * t, dy = ap[1] - ab[1] * t, dz = ap[2] - ab[2] * t;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** Charge level (0..1) along the telegraph: prep (no glow), warning (eyes + halo up to 0.55), accumulation (up to 1), aiming (1). Smoothstep inside each stretch. */
    public static float charge(int age, int prep, int warnEnd, int accumEnd) {
        if (age <= prep) return 0F;
        if (age <= warnEnd) return (float) (0.55 * smooth((age - prep) / (double) (warnEnd - prep)));
        if (age <= accumEnd) return (float) (0.55 + 0.45 * smooth((age - warnEnd) / (double) (accumEnd - warnEnd)));
        return 1F;
    }

    /** Intensity envelope of the fired beam over {@code total} ticks: quick rise, plateau, fade over the last {@code fade} ticks. */
    public static float envelope(int age, int rise, int total, int fade) {
        if (age <= 0 || age > total) return 0F;
        float up = Math.min(1F, age / (float) Math.max(1, rise)), down = Math.min(1F, (total - age + 1) / (float) Math.max(1, fade));
        return Math.max(0F, Math.min(up, down));
    }

    private static double smooth(double x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }
}
