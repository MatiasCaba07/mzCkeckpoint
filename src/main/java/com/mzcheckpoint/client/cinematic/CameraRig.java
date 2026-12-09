package com.mzcheckpoint.client.cinematic;

/**
 * Camera path of the third-person revive scene (pure maths, no Minecraft classes).
 *
 *   shot 1 (0 - 0.46): wide, low and dramatic, then it cranes up and swings round to the front of the player
 *   shot 2 (0.46 - 0.86): smooth push-in towards the face
 *   shot 3 (0.86 - 1.00): hold on the face (the eyelids close right after)
 */
public final class CameraRig {
    private CameraRig() {}

    /** Progress at which the close-up is reached: the revive audio is triggered here. */
    public static final float FACE_AT = 0.86f;

    public static final class Cam {
        public double x, y, z;       // camera position
        public double tx, ty, tz;    // what it looks at
        public float shakeYaw, shakePitch; // extra rotation (degrees)
    }

    // keyframes: progress, distance, azimuth (deg from the direction the player faces), camera height, look-at height
    private static final double[] KP = {0.00, 0.46, 0.86, 1.00};
    private static final double[] KD = {6.6, 4.9, 1.10, 0.85};
    private static final double[] KA = {150.0, 28.0, 0.0, 0.0};
    private static final double[] KH = {0.10, 2.15, -1, -1};   // -1 = eye height
    private static final double[] KL = {1.05, 1.15, -2, -2};   // -2 = eye height (a bit lower: centres the face)

    public static void compute(double progress, double px, double py, double pz, float yawDeg, float eye, Cam o) {
        double p = Math.max(0.0, Math.min(1.0, progress));
        int i = 0;
        while (i < KP.length - 2 && p > KP[i + 1]) i++;
        double t = (p - KP[i]) / (KP[i + 1] - KP[i]);
        double e = (i == 0) ? easeOut(t) : (i == 1 ? easeInOut(t) : smooth(t));

        double d = lerp(KD[i], KD[i + 1], e);
        double az = Math.toRadians(lerp(KA[i], KA[i + 1], e));
        double h0 = KH[i] < 0 ? eye : KH[i], h1 = KH[i + 1] < 0 ? eye : KH[i + 1];
        double l0 = KL[i] < -1 ? eye * 0.98 : KL[i], l1 = KL[i + 1] < -1 ? eye * 0.98 : KL[i + 1];
        double h = lerp(h0, h1, e), look = lerp(l0, l1, e);

        double yaw = Math.toRadians(yawDeg) + az;  // az 0 = in front of the player
        o.x = px - Math.sin(yaw) * d;
        o.z = pz + Math.cos(yaw) * d;
        o.y = py + h;
        o.tx = px;
        o.ty = py + look;
        o.tz = pz;

        // impact shake at the start
        double k = Math.max(0.0, 1.0 - p / 0.22);
        double a = k * k;
        o.x += Math.sin(p * 190.0) * 0.10 * a;
        o.y += Math.sin(p * 230.0 + 1.0) * 0.08 * a;
        o.z += Math.cos(p * 170.0) * 0.10 * a;
        o.shakeYaw = (float) (Math.sin(p * 260.0) * 1.6 * a);
        o.shakePitch = (float) (Math.cos(p * 210.0) * 1.2 * a);
    }

    /** yaw (degrees, Minecraft convention) from the camera towards its target. */
    public static float yawTo(Cam c) { return (float) Math.toDegrees(Math.atan2(-(c.tx - c.x), c.tz - c.z)); }

    public static float pitchTo(Cam c) {
        double dx = c.tx - c.x, dz = c.tz - c.z;
        return (float) -Math.toDegrees(Math.atan2(c.ty - c.y, Math.sqrt(dx * dx + dz * dz)));
    }

    static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    static double smooth(double t) { return t * t * (3 - 2 * t); }
    static double easeOut(double t) { return 1 - (1 - t) * (1 - t) * (1 - t); }
    static double easeInOut(double t) { return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2; }
}
