package com.mzcheckpoint.ecosystem;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Pure model (no Minecraft imports) of the Wolgarm den as a real cave: a rocky mound with a big main chamber, two side alcoves, a short entrance tunnel and an
 * open trench at the mouth. Coordinates are offsets from the site centre; {@code dy = 0} is the first free block above the floor (floor block at {@code dy = -1}).
 * Deterministic from (variant, dir). The service turns each column into blocks and adapts it to the terrain (fills below the floor, carves into hills).
 */
public final class DenCave {
    private DenCave() {}

    /** {@link EcoSites.Site#rev()}: 0 = not processed (old small den), -1 = tried and left as it was, 1..8 = built as a cave whose entrance heads {@code rev - 1} (x 45 degrees). */
    public static final int DECLINED = -1;
    public static int revOf(int dir) { return Math.floorMod(dir, 8) + 1; }
    public static boolean isCave(int rev) { return rev >= 1 && rev <= 8; }
    public static int dirOf(int rev) { return rev - 1; }
    public static final int SHELL = 3;
    /** Farthest column (blocks from the centre) a cave can touch, trench included. */
    public static final int MAX_RADIUS = 22;
    /** Distance from the centre at which the entrance mouth opens (used to pick the direction from the terrain). */
    public static final int MOUTH_DIST = 12;

    public enum Rock { BOULDER, BOULDER_MOSSY, STONE, ANDESITE, COARSE_DIRT, MOSS_BLOCK }
    public enum Floor { HOLLOW, TRAMPLED, EARTH, GRAVEL }
    public enum DecoKind { MOSS_CARPET, BONES }

    /** hollow = free cells above the floor (0 = solid column); top = highest solid dy (-1 = nothing above, e.g. the open trench). */
    public record Col(int dx, int dz, int hollow, int top) {}
    public record Deco(int dx, int dz, DecoKind kind) {}
    public record Plan(List<Col> cols, List<Deco> decos, int dir) {}

    private record Chamber(double cx, double cz, double ax, double az, double hc, double p1, double p2) {
        double rho(int dx, int dz, double ax2, double az2) {
            double u = (dx - cx) / ax2, v = (dz - cz) / az2;
            double th = Math.atan2(v, u);
            double n = 1 + 0.16 * Math.sin(3 * th + p1) + 0.09 * Math.sin(5 * th + p2);
            return Math.hypot(u, v) / n;
        }
        int hollow(int dx, int dz) {
            double rr = rho(dx, dz, ax, az) / 0.94;
            if (rr >= 1) return 0;
            return Math.max(2, (int) Math.round(hc * Math.sqrt(1 - rr * rr)));
        }
        /** Solid height count (cells) of the outer mound over this column. */
        int mound(int dx, int dz) {
            double ro = rho(dx, dz, ax + SHELL, az + SHELL);
            if (ro >= 1) return 0;
            return (int) Math.round((hc + SHELL) * Math.sqrt(1 - ro * ro));
        }
    }

    static int hash(long variant, int a, int b, int c) {
        long z = variant ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ (c * 0x165667B19E3779F9L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return (int) ((z ^ (z >>> 31)) & 0x7FFFFFFF);
    }

    public static int defaultDir(long variant) { return hash(variant, 7, 7, 7) % 8; }

    public static Plan plan(long variant, int dir) {
        dir = Math.floorMod(dir, 8);
        SplittableRandom r = new SplittableRandom(variant ^ 0xDE9CA7E5L);
        double ang0 = dir * Math.PI / 4, dxn = Math.cos(ang0), dzn = Math.sin(ang0);
        double ax = 6.6 + r.nextDouble() * 1.4, az = 6.2 + r.nextDouble() * 1.4;
        List<Chamber> ch = new ArrayList<>();
        ch.add(new Chamber(0, 0, ax, az, 5.2, r.nextDouble() * 6.28, r.nextDouble() * 6.28));
        double aA = ang0 + Math.PI + (r.nextDouble() - 0.5) * 0.8, dA = Math.max(ax, az) + 1.8;
        ch.add(new Chamber(Math.cos(aA) * dA, Math.sin(aA) * dA, 3.6 + r.nextDouble() * 0.6, 3.2 + r.nextDouble() * 0.6, 3.6, r.nextDouble() * 6.28, r.nextDouble() * 6.28));
        double aB = ang0 + (r.nextBoolean() ? 1 : -1) * Math.PI / 2 + (r.nextDouble() - 0.5) * 0.6, dB = Math.max(ax, az) + 1.2;
        ch.add(new Chamber(Math.cos(aB) * dB, Math.sin(aB) * dB, 3.0 + r.nextDouble() * 0.6, 3.0 + r.nextDouble() * 0.5, 3.2, r.nextDouble() * 6.28, r.nextDouble() * 6.28));

        // tunnel geometry along the entrance heading
        double edge = 1.0 / Math.hypot(dxn / ax, dzn / az) * 0.9;       // approx main chamber radius toward the mouth
        double sStart = edge - 2.5, sMouth = edge + SHELL + 0.5, sEnd = sMouth + 3.6;

        List<Col> cols = new ArrayList<>();
        int R = MAX_RADIUS;
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            int hollow = 0, mound = 0;
            for (Chamber c : ch) { hollow = Math.max(hollow, c.hollow(dx, dz)); mound = Math.max(mound, c.mound(dx, dz)); }
            int top = mound - 1;
            // ragged outer rim: low mound columns drop out now and then
            if (hollow == 0 && mound <= 2 && mound > 0 && hash(variant, dx, dz, 1) % 100 < 35) top = mound - 2;

            double s = dx * dxn + dz * dzn, l = -dx * dzn + dz * dxn, al = Math.abs(l);
            if (s >= sStart && s <= sEnd) {
                boolean open = s > sMouth;
                int th = 0;
                if (al <= 0.8) th = 3; else if (al <= 1.8) th = 2;
                if (th > 0) {
                    hollow = Math.max(hollow, th);
                    if (open) { if (hollow == th) top = Math.max(top, -1); }
                    else top = Math.max(top, th);               // 1 block roof over the tunnel (the mound is usually thicker)
                } else if (!open && al <= 3.6) {
                    top = Math.max(top, al <= 2.7 ? 2 : 1);       // tunnel walls
                } else if (open && s <= sMouth + 2 && al > 1.8 && al <= 2.8 && hash(variant, dx, dz, 2) % 100 < 60) {
                    top = Math.max(top, 1);                       // rocks flanking the mouth
                }
            }
            if (hollow > 0 && top < hollow) top = (hollow == 3 && s > sMouth && al <= 1.8 && s >= sStart) ? -1 : hollow;   // roof at least 1 thick, except the open trench
            if (hollow == 0 && top < 0) continue;
            cols.add(new Col(dx, dz, hollow, top));
        }

        // decoration: bedding in the first alcove, bones scattered in the chambers
        List<Deco> decos = new ArrayList<>();
        Chamber a = ch.get(1);
        for (Col c : cols) {
            if (c.hollow() < 2) continue;
            if (Math.hypot(c.dx() - a.cx(), c.dz() - a.cz()) <= 2.3 && hash(variant, c.dx(), c.dz(), 3) % 100 < 75) decos.add(new Deco(c.dx(), c.dz(), DecoKind.MOSS_CARPET));
        }
        int placed = 0;
        for (int tries = 0; tries < 80 && placed < 10; tries++) {
            Col c = cols.get(r.nextInt(cols.size()));
            if (c.hollow() >= 2 && c.top() >= c.hollow() && Math.hypot(c.dx(), c.dz()) <= 14) { decos.add(new Deco(c.dx(), c.dz(), DecoKind.BONES)); placed++; }
        }
        return new Plan(cols, decos, dir);
    }

    /** Rock for a solid cell. {@code surface} = the exposed top of a column. Never gravel/sand (would fall into the cave). */
    public static Rock rock(long variant, int dx, int dy, int dz, boolean surface) {
        int h = hash(variant, dx, dy * 31 + 5, dz) % 100;
        if (surface) {
            if (h < 25) return Rock.BOULDER; if (h < 45) return Rock.STONE; if (h < 60) return Rock.ANDESITE;
            if (h < 80) return Rock.BOULDER_MOSSY; if (h < 90) return Rock.COARSE_DIRT; return Rock.MOSS_BLOCK;
        }
        if (h < 35) return Rock.BOULDER; if (h < 58) return Rock.STONE; if (h < 76) return Rock.ANDESITE;
        return Rock.BOULDER_MOSSY;
    }

    public static Floor floor(long variant, int dx, int dz) {
        int h = hash(variant, dx, 99, dz) % 100;
        if (h < 40) return Floor.HOLLOW; if (h < 75) return Floor.TRAMPLED; if (h < 90) return Floor.EARTH; return Floor.GRAVEL;
    }
}
