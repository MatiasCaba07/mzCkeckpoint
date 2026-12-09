package com.mzcheckpoint.ecosystem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mzcheckpoint.ecosystem.EcoModel.Kind;

/**
 * Which regions were already handled and which sites exist (pure, bounded). Text form {@code ZES1}, one line per region:
 * {@code rx rz kind x y z rev} ({@code kind} = w|r|p, or '-' when the region got no site). Lenient reading, never throws.
 * A region is handled exactly ONCE: recorded before anything is built, so a crash in the middle never repeats (a half-built site beats a doubled one),
 * and the file lives in the world folder, outside the Return by Death journal, so a rewind can neither undo nor repeat it.
 */
public final class EcoSites {
    public static final int MAX = 40_000;

    /** {@code rev}: 0 = original (a den is only a trampled patch), see {@link DenCave#isCave}. Sites from older files read as 0. */
    public record Site(int rx, int rz, Kind kind, int x, int y, int z, int rev) {
        public Site(int rx, int rz, Kind kind, int x, int y, int z) { this(rx, rz, kind, x, y, z, 0); }
        public long key() { return EcoSites.key(rx, rz); }
        public Site withRev(int r) { return new Site(rx, rz, kind, x, y, z, r); }
    }

    private final Map<Long, Site> regions = new HashMap<>();   // value null = handled, no site
    private boolean dirty;

    public static long key(int rx, int rz) { return ((long) rx << 32) | (rz & 0xFFFFFFFFL); }

    public boolean handled(int rx, int rz) { return regions.containsKey(key(rx, rz)); }
    public int size() { return regions.size(); }
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    /** Records the region as handled (with or without a site). Returns false when it already was or the table is full. */
    public boolean record(int rx, int rz, Site site) {
        long k = key(rx, rz);
        if (regions.containsKey(k) || regions.size() >= MAX) return false;
        regions.put(k, site);
        dirty = true;
        return true;
    }

    public Site get(int rx, int rz) { return regions.get(key(rx, rz)); }

    /** Replaces the stored site of a handled region (used to bump {@code rev}). */
    public boolean update(Site site) {
        long k = site.key();
        if (!regions.containsKey(k)) return false;
        regions.put(k, site);
        dirty = true;
        return true;
    }

    /** The {@code limit} sites closest to (x, z) anywhere in the world, optionally of one kind only. */
    public List<Site> nearest(double x, double z, Kind kind, int limit) {
        List<Site> out = new ArrayList<>();
        for (Site s : regions.values()) if (s != null && (kind == null || s.kind() == kind)) out.add(s);
        out.sort((a, b) -> Double.compare(Math.hypot(a.x() - x, a.z() - z), Math.hypot(b.x() - x, b.z() - z)));
        return out.size() > limit ? new ArrayList<>(out.subList(0, Math.max(0, limit))) : out;
    }

    public int siteCount() { int n = 0; for (Site s : regions.values()) if (s != null) n++; return n; }

    /** Sites whose centre is within {@code radius} blocks of (x, z), nearest first. */
    public List<Site> near(double x, double z, double radius) {
        List<Site> out = new ArrayList<>();
        int r0 = EcoModel.regionOf((int) Math.floor(x - radius)), r1 = EcoModel.regionOf((int) Math.floor(x + radius));
        int q0 = EcoModel.regionOf((int) Math.floor(z - radius)), q1 = EcoModel.regionOf((int) Math.floor(z + radius));
        for (int rx = r0; rx <= r1; rx++) for (int rz = q0; rz <= q1; rz++) {
            Site s = regions.get(key(rx, rz));
            if (s != null && Math.hypot(s.x() + 0.5 - x, s.z() + 0.5 - z) <= radius) out.add(s);
        }
        out.sort((a, b) -> Double.compare(Math.hypot(a.x() - x, a.z() - z), Math.hypot(b.x() - x, b.z() - z)));
        return out;
    }

    public String write() {
        StringBuilder sb = new StringBuilder("ZES1\n");
        for (Map.Entry<Long, Site> e : regions.entrySet()) {
            long k = e.getKey(); Site s = e.getValue();
            sb.append((int) (k >> 32)).append(' ').append((int) k).append(' ');
            if (s == null) sb.append("- 0 0 0\n");
            else sb.append(s.kind().code).append(' ').append(s.x()).append(' ').append(s.y()).append(' ').append(s.z()).append(' ').append(s.rev()).append('\n');
        }
        return sb.toString();
    }

    /** @return null when the text is not a ZES1 file. */
    public static EcoSites read(String text) {
        if (text == null) return null;
        String[] lines = text.split("\n");
        if (lines.length == 0 || !lines[0].trim().equals("ZES1")) return null;
        EcoSites r = new EcoSites();
        for (int i = 1; i < lines.length && r.regions.size() < MAX; i++) {
            try {
                String[] f = lines[i].trim().split(" ");
                int rx = Integer.parseInt(f[0]), rz = Integer.parseInt(f[1]);
                Kind k = f[2].isEmpty() || f[2].charAt(0) == '-' ? null : Kind.of(f[2].charAt(0));
                int rev = f.length > 6 ? Math.max(-1, Math.min(8, Integer.parseInt(f[6]))) : 0;   // files written before the caves have 6 fields
                r.regions.put(key(rx, rz), k == null ? null : new Site(rx, rz, k, Integer.parseInt(f[3]), Integer.parseInt(f[4]), Integer.parseInt(f[5]), rev));
            } catch (RuntimeException ignored) { }
        }
        return r;
    }
}
