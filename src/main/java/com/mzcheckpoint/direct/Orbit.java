package com.mzcheckpoint.direct;

/** Circular camera path around a centre: angle a0 -> a1 (degrees), radius r0 -> r1 and height h0 -> h1 (relative to the centre). Keeps going past 0..1. */
public final class Orbit implements PosFn {
    private final double cx, cy, cz, r0, r1, a0, a1, h0, h1;

    /** Angle 0 puts the camera south of the centre (+z), 90 west (-x): the camera sits at centre + r*(-sin a, h, cos a). */
    public Orbit(double cx, double cy, double cz, double r0, double r1, double a0Deg, double a1Deg, double h0, double h1) {
        this.cx = cx; this.cy = cy; this.cz = cz; this.r0 = r0; this.r1 = r1; this.a0 = a0Deg; this.a1 = a1Deg; this.h0 = h0; this.h1 = h1;
    }

    @Override
    public void at(float f, double[] out) {
        double a = Math.toRadians(a0 + (a1 - a0) * f), r = r0 + (r1 - r0) * f;
        out[0] = cx - Math.sin(a) * r;
        out[1] = cy + h0 + (h1 - h0) * f;
        out[2] = cz + Math.cos(a) * r;
    }
}
