package com.mzcheckpoint.leviathan.fight;

/**
 * Scripted strike path (pure maths): the whale does NOT steer towards the player any more, it follows a fixed line that is guaranteed to come down to the player:
 * a straight diagonal descent from where it starts to the locked point (origin height {@code hitY}), a level skim along the ground for {@code skim} blocks, then a climb of {@code climb} blocks.
 * Speed ramps up from {@code v0} to {@code vmax} with {@code accel} per tick. {@code lead} stops the descent that many blocks short of the lock (the head is ahead of the body origin).
 * The caller clamps the height against the terrain afterwards (it can only go up).
 */
public final class DivePath {
    private final double sx, sy, sz, dx, dz, hitDist, hitY, skim, climb, vmax, accel;
    private double s, v;

    public DivePath(double sx, double sy, double sz, double lockX, double lockZ, double hitY, double lead, double skim, double climb, double v0, double vmax, double accel) {
        this.sx = sx; this.sy = sy; this.sz = sz; this.hitY = hitY; this.skim = skim; this.climb = climb; this.v = v0; this.vmax = vmax; this.accel = accel;
        double hx = lockX - sx, hz = lockZ - sz, h = Math.hypot(hx, hz);
        if (h < 1.0E-6) { dx = 1; dz = 0; } else { dx = hx / h; dz = hz / h; }
        this.hitDist = Math.max(12.0, h - lead);                                      // never an instant drop: at least 12 blocks of diagonal
    }

    public double dirX() { return dx; }
    public double dirZ() { return dz; }
    public double hitDist() { return hitDist; }
    public double length() { return hitDist + skim + climb; }
    public double travelled() { return s; }
    public boolean done() { return s >= length(); }

    /** Origin position after having travelled {@code d} blocks along the path: {x, y, z}. */
    public double[] at(double d) {
        double y;
        if (d <= hitDist) y = sy + (hitY - sy) * (d / hitDist);
        else if (d <= hitDist + skim) y = hitY;
        else y = hitY + (d - hitDist - skim) * 0.55;
        return new double[] {sx + dx * d, y, sz + dz * d};
    }

    /** Advances one tick and returns the new origin position. */
    public double[] step() { v = Math.min(vmax, v + accel); s = Math.min(length(), s + v); return at(s); }
    public double speed() { return v; }
}
