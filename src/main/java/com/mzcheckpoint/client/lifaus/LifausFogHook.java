package com.mzcheckpoint.client.lifaus;

import org.joml.Vector4f;

import com.mzcheckpoint.lifaus.LifausFog;

/** Called from the fog buffer writer of the renderer (inserted by LifausFogPlugin only if the method signature matches). Zero density = untouched values. */
public final class LifausFogHook {
    private LifausFogHook() {}

    public static float fog(float v, int idx) {
        try {
            LifausFogState.hookSeen = true;
            double d = LifausFogState.density;
            return d <= 0.001 ? v : LifausFog.apply(idx, v, d, System.nanoTime() / 1.2e9);
        } catch (Throwable t) {
            return v;
        }
    }

    /**
     * Same mist for Sodium's {@code FogParameters} record (red, green, blue, alpha, environmental start/end, render start/end, cull distance).
     * No "breathing" here (phase 0): Sodium rebuilds its visible chunk list every time the cull distance changes. Zero density = same object.
     */
    public static Object sodium(Object params) {
        try {
            LifausFogState.hookSeen = true;
            double d = LifausFogState.density;
            if (d <= 0.001 || params == null) return params;
            float[] v = new float[8];
            var parts = params.getClass().getRecordComponents();
            for (int i = 0; i < 8; i++) v[i] = (Float) parts[i].getAccessor().invoke(params);
            Vector4f c = new Vector4f(v[0], v[1], v[2], v[3]);
            color(c);
            var ctor = params.getClass().getConstructor(float.class, float.class, float.class, float.class, float.class, float.class, float.class, float.class);
            return ctor.newInstance(c.x, c.y, c.z, c.w, LifausFog.apply(0, v[4], d, 0), LifausFog.apply(1, v[5], d, 0),
                LifausFog.apply(2, v[6], d, 0), LifausFog.apply(3, v[7], d, 0));
        } catch (Throwable t) {
            return params;
        }
    }

    /** Tints the fog colour towards a grey-white mist in proportion to the density (nothing at density 0). */
    public static void color(Vector4f c) {
        try {
            double d = LifausFogState.density;
            if (d <= 0.001 || c == null) return;
            float k = (float) Math.min(0.8, d * 0.8);
            c.set(c.x + (LifausFog.MIST_R - c.x) * k, c.y + (LifausFog.MIST_G - c.y) * k, c.z + (LifausFog.MIST_B - c.z) * k, c.w);
        } catch (Throwable t) { /* never break rendering */ }
    }
}
