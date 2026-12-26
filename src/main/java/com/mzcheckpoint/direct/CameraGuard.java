package com.mzcheckpoint.direct;

/**
 * Keeps the camera out of walls and inside the loaded world. The client supplies {@link Solid}: a block with collision OR a chunk that is not loaded counts as
 * solid, so a shot can never show unloaded terrain or go through a wall: the camera is pulled back along the line to the anchor (usually the player's eye).
 * (IC instead asks the server to load chunks around the camera; this guard is cheaper and enough for shots near the player. Far cameras would need a server anchor.)
 */
public final class CameraGuard {
    private CameraGuard() {}

    public interface Solid { boolean solid(int x, int y, int z); }

    private static final double STEP = 0.2;

    /** Moves cam (x,y,z) towards anchor until it is at least margin blocks in front of the first solid cell on the line. Returns true when it had to move. */
    public static boolean pullBack(double[] anchor, double[] cam, Solid solid, double margin) {
        double dx = cam[0] - anchor[0], dy = cam[1] - anchor[1], dz = cam[2] - anchor[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return false;
        int steps = (int) Math.ceil(len / STEP);
        double lastFree = 0;
        boolean hit = false;
        for (int i = 1; i <= steps; i++) {
            double d = Math.min(len, i * STEP), k = d / len;
            if (solid.solid(floor(anchor[0] + dx * k), floor(anchor[1] + dy * k), floor(anchor[2] + dz * k))) { hit = true; break; }
            lastFree = d;
        }
        if (!hit && !solid.solid(floor(cam[0]), floor(cam[1]), floor(cam[2]))) return false;
        double d = Math.max(0, lastFree - margin), k = d / len;
        cam[0] = anchor[0] + dx * k; cam[1] = anchor[1] + dy * k; cam[2] = anchor[2] + dz * k;
        return true;
    }

    private static int floor(double v) { return (int) Math.floor(v); }
}
