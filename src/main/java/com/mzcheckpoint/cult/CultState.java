package com.mzcheckpoint.cult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mzcheckpoint.cult.CultRules.SiteType;

/**
 * World registry of built cult sites (pure Java, saved as text "ZCC1" by {@link CultService}). Only BUILT sites are stored: the rest of the map is a pure function of the seed,
 * so nothing is generated twice and nothing per-chunk is remembered. No entity references are saved.
 */
public final class CultState {
    public static final class Site {
        public final long id; public final SiteType type; public final int x, y, z;
        public long repopAt;            // game tick before which the site is not (re)populated
        public Site(long id, SiteType type, int x, int y, int z, long repopAt) { this.id = id; this.type = type; this.x = x; this.y = y; this.z = z; this.repopAt = repopAt; }
        public double dist2(double px, double pz) { double dx = x - px, dz = z - pz; return dx * dx + dz * dz; }
    }

    private final Map<Long, Site> sites = new LinkedHashMap<>();
    private final java.util.Set<Long> decided = new java.util.HashSet<>();   // cells already resolved (built or rejected): never retried -> no regeneration
    private boolean dirty;

    public static long cellKey(int cx, int cz) { return ((long) cx << 32) | (cz & 0xFFFFFFFFL); }
    public boolean isDecided(long cell) { return decided.contains(cell); }
    public void decide(long cell) { if (decided.size() < 200_000 && decided.add(cell)) dirty = true; }
    public Site add(long cell, SiteType t, int x, int y, int z) {
        if (sites.size() >= CultRules.MAX_SITES) return null;
        Site s = new Site(cell, t, x, y, z, 0L);
        sites.put(cell, s); decided.add(cell); dirty = true; return s;
    }
    public Iterable<Site> all() { return sites.values(); }
    public int count() { return sites.size(); }
    public Site get(long id) { return sites.get(id); }
    public boolean isDirty() { return dirty; }
    public void markDirty() { dirty = true; }
    public void markClean() { dirty = false; }

    public Site nearest(double px, double pz, double maxDist) {
        Site best = null; double bd = maxDist * maxDist;
        for (Site s : sites.values()) { double d = s.dist2(px, pz); if (d <= bd) { bd = d; best = s; } }
        return best;
    }
    public boolean anyWithin(double px, double pz, double r) { return nearest(px, pz, r) != null; }

    public String write() {
        StringBuilder b = new StringBuilder("ZCC1\n");
        for (Site s : sites.values()) b.append("S ").append(s.id).append(' ').append(s.type.name()).append(' ').append(s.x).append(' ').append(s.y).append(' ').append(s.z).append(' ').append(s.repopAt).append('\n');
        for (long c : decided) if (!sites.containsKey(c)) b.append("D ").append(c).append('\n');
        return b.toString();
    }

    public static CultState read(String text) {
        CultState st = new CultState();
        String[] lines = text.split("\n");
        if (lines.length == 0 || !lines[0].trim().equals("ZCC1")) return st;
        for (int i = 1; i < lines.length; i++) {
            try {
                String[] p = lines[i].trim().split(" ");
                if (p.length == 7 && p[0].equals("S")) {
                    long id = Long.parseLong(p[1]); SiteType t = SiteType.valueOf(p[2]);
                    Site s = new Site(id, t, Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]), Long.parseLong(p[6]));
                    if (st.sites.size() < CultRules.MAX_SITES) { st.sites.put(id, s); st.decided.add(id); }
                } else if (p.length == 2 && p[0].equals("D")) st.decided.add(Long.parseLong(p[1]));
            } catch (RuntimeException ignored) { /* a damaged line is skipped, the rest still loads */ }
        }
        st.dirty = false;
        return st;
    }
    public List<Site> list() { return new ArrayList<>(sites.values()); }
}
