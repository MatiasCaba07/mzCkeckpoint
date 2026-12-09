package com.mzcheckpoint.barrier;

/** Shape of the forest barrier: a vertical cylinder of radius {@code radius} around (cx, cz), with {@code slots} pillars on its edge (pure). */
public final class BarrierGeometry {
    public static final String[] COMPASS = {"norte", "noreste", "este", "sureste", "sur", "suroeste", "oeste", "noroeste"};

    public final double cx, cz, radius;
    public final int slots;

    public BarrierGeometry(double cx, double cz, double radius, int slots) {
        this.cx = cx; this.cz = cz;
        this.radius = Math.max(8.0, Math.min(512.0, radius));
        this.slots = Math.max(4, Math.min(256, slots));
    }

    /** Distance from the centre. */
    public double dist(double x, double z) { return Math.hypot(x - cx, z - cz); }
    public boolean inside(double x, double z) { return dist(x, z) < radius; }
    /** > 0 outside, < 0 inside. */
    public double signedDistToEdge(double x, double z) { return dist(x, z) - radius; }

    public double slotX(int i) { return cx + radius * Math.cos(angle(i)); }
    public double slotZ(int i) { return cz + radius * Math.sin(angle(i)); }
    private double angle(int i) { return 2.0 * Math.PI * (i % slots) / slots; }

    /** Index of the pillar closest to the point. */
    public int nearestSlot(double x, double z) {
        double a = Math.atan2(z - cz, x - cx);
        if (a < 0) a += 2.0 * Math.PI;
        return (int) Math.round(a / (2.0 * Math.PI) * slots) % slots;
    }

    /** Where to put a rejected player: on the line from the centre through the player, {@code margin} blocks outside the edge. Always outside. */
    public double[] pushTarget(double x, double z, double margin) {
        double dx = x - cx, dz = z - cz, d = Math.hypot(dx, dz);
        if (d < 1.0E-6) { dx = 1.0; dz = 0.0; d = 1.0; }
        double r = radius + Math.max(0.5, margin);
        return new double[] {cx + dx / d * r, cz + dz / d * r};
    }

    /** Point of the edge nearest to the player (for effects). */
    public double[] edgePoint(double x, double z) {
        double dx = x - cx, dz = z - cz, d = Math.hypot(dx, dz);
        if (d < 1.0E-6) { dx = 1.0; dz = 0.0; d = 1.0; }
        return new double[] {cx + dx / d * radius, cz + dz / d * radius};
    }

    /** 0..7 (norte, noreste, este...) of the direction from (px,pz) to the centre. Minecraft: +x east, +z south. */
    public int compassIndex(double px, double pz) {
        double deg = Math.toDegrees(Math.atan2(cx - px, -(cz - pz)));
        int i = (int) Math.round(deg / 45.0);
        return ((i % 8) + 8) % 8;
    }
    public String compass(double px, double pz) { return COMPASS[compassIndex(px, pz)]; }
}
