package com.mzcheckpoint.direct;

/** Camera state: position (world), yaw/pitch/roll in degrees (Minecraft: yaw 0 = south, pitch negative = up) and vertical FOV in degrees. */
public final class Pose {
    public double x, y, z;
    public float yaw, pitch, roll, fov = 70f;

    public Pose set(Pose o) { x = o.x; y = o.y; z = o.z; yaw = o.yaw; pitch = o.pitch; roll = o.roll; fov = o.fov; return this; }
    public Pose copy() { return new Pose().set(this); }

    /** Shortest signed difference b - a in degrees, in (-180, 180]. */
    public static float angleDiff(float a, float b) { return ((b - a) % 360f + 540f) % 360f - 180f; }

    /** Blend a -> b with weight w (0..1) into out: positions per component, angles by the shortest way (pitch included), FOV in the log domain so zooms feel even. */
    public static Pose blend(Pose a, Pose b, float w, Pose out) {
        out.x = a.x + (b.x - a.x) * w; out.y = a.y + (b.y - a.y) * w; out.z = a.z + (b.z - a.z) * w;
        out.yaw = a.yaw + angleDiff(a.yaw, b.yaw) * w;
        out.pitch = a.pitch + angleDiff(a.pitch, b.pitch) * w;
        out.roll = a.roll + angleDiff(a.roll, b.roll) * w;
        out.fov = (a.fov > 0 && b.fov > 0) ? (float) Math.exp(Math.log(a.fov) * (1 - w) + Math.log(b.fov) * w) : a.fov + (b.fov - a.fov) * w;
        return out;
    }
}
