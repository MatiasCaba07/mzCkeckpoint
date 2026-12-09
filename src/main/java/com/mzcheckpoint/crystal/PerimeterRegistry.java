package com.mzcheckpoint.crystal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Pure state of the crystals of ONE dimension (no Minecraft imports; tested by CrystalSim).
 *
 * Model
 * - Every placed crystal is registered. A perimeter is a rectangle given by four corner crystals plus the intermediate crystals of its level
 *   (4 / 8 / 16 / 32). The check is horizontal: Y only has to stay within CrystalRules.MAX_ADJACENT_DY between consecutive crystals.
 * - A crystal belongs to at most one perimeter ("owner"). A new structure may take crystals owned by another perimeter only when ALL of that
 *   perimeter's crystals are part of the new structure (it is then absorbed: expansion/upgrade). Otherwise it is rejected, so the halves of an
 *   8-crystal perimeter can never activate on their own when one of its crystals is broken.
 * - A perimeter whose structure is no longer complete stays as an inactive record (keeps its level and remaining crystals) until repaired.
 *   It is only downgraded when the player removed every crystal that exceeds a lower level (intentional shrink).
 * - Work happens only when a crystal is added/removed (local search around it). Queries use a chunk index of ACTIVE perimeters.
 */
public final class PerimeterRegistry {
    public enum Kind { ACTIVATED, UPGRADED, DEACTIVATED, REMOVED, ABSORBED }
    public record Change(Kind kind, Perimeter p) {}

    private static final int SEARCH = CrystalRules.maxSide(8);

    private final Set<CPos> crystals = new LinkedHashSet<>();
    private final Map<Long, List<CPos>> cols = new HashMap<>();
    private final Map<Long, Set<CPos>> chunks = new HashMap<>();
    private final Map<CPos, Perimeter> owner = new HashMap<>();
    private final Map<UUID, Perimeter> perimeters = new LinkedHashMap<>();
    private final Map<Long, List<Perimeter>> activeIdx = new HashMap<>();

    private static long key(int a, int b) { return ((long) a << 32) | (b & 0xffffffffL); }

    // ------------------------------------------------------------------ queries

    public boolean has(CPos p) { return crystals.contains(p); }
    public int crystalCount() { return crystals.size(); }
    public Perimeter ownerOf(CPos p) { return owner.get(p); }
    public Collection<Perimeter> all() { return Collections.unmodifiableCollection(perimeters.values()); }
    public Collection<CPos> allCrystals() { return Collections.unmodifiableSet(crystals); }
    public Collection<CPos> crystalsInChunk(int cx, int cz) {
        Set<CPos> s = chunks.get(key(cx, cz));
        return s == null ? List.of() : new ArrayList<>(s);
    }

    /** Active perimeters whose box expanded by {@code margin} (<= INDEX_MARGIN) contains the block column. O(1) chunk lookup. */
    public List<Perimeter> activeNear(int bx, int bz, int margin) {
        List<Perimeter> l = activeIdx.get(key(bx >> 4, bz >> 4));
        if (l == null) return List.of();
        List<Perimeter> r = null;
        for (Perimeter p : l) {
            if (bx >= p.x0 - margin && bx <= p.x1 + margin && bz >= p.z0 - margin && bz <= p.z1 + margin) { if (r == null) r = new ArrayList<>(2); r.add(p); }
        }
        return r == null ? List.of() : r;
    }

    public boolean isProtected(int bx, int bz) {
        List<Perimeter> l = activeIdx.get(key(bx >> 4, bz >> 4));
        if (l == null) return false;
        for (Perimeter p : l) if (p.contains(bx, bz)) return true;
        return false;
    }

    /** True if any ACTIVE perimeter overlaps the block-column box (inclusive). For footprints of lairs, nests, territories and events. */
    public boolean intersectsActive(int minX, int minZ, int maxX, int maxZ) {
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++)
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                List<Perimeter> l = activeIdx.get(key(cx, cz));
                if (l == null) continue;
                for (Perimeter p : l) if (p.x0 <= maxX && p.x1 >= minX && p.z0 <= maxZ && p.z1 >= minZ) return true;
            }
        return false;
    }

    /** Ring columns of the perimeter's level that have no crystal yet (one {x,z} per missing point, lower rounding for fractional ones). */
    public List<int[]> missingPoints(Perimeter p) {
        List<int[]> out = new ArrayList<>();
        int s = p.segs;
        for (int i = 0; i < 4 * s; i++) {
            int[][] cand = PerimeterGeometry.candidates(p.x0, p.z0, p.x1, p.z1, s, i);
            if (pick(cand, p) == null) out.add(cand[0]);
        }
        return out;
    }

    // ------------------------------------------------------------------ mutations

    public List<Change> add(CPos p) {
        List<Change> out = new ArrayList<>();
        if (!crystals.add(p)) return out;
        List<CPos> col = cols.computeIfAbsent(key(p.x(), p.z()), k -> new ArrayList<>());
        col.add(p); Collections.sort(col);
        chunks.computeIfAbsent(key(p.x() >> 4, p.z() >> 4), k -> new LinkedHashSet<>()).add(p);
        for (Perimeter r : new ArrayList<>(perimeters.values())) if (r.onBoundary(p.x(), p.z())) reevaluate(r, out);
        if (!owner.containsKey(p)) discover(p, out);
        return out;
    }

    public List<Change> remove(CPos p) {
        List<Change> out = new ArrayList<>();
        if (!crystals.remove(p)) return out;
        List<CPos> col = cols.get(key(p.x(), p.z()));
        if (col != null) { col.remove(p); if (col.isEmpty()) cols.remove(key(p.x(), p.z())); }
        Set<CPos> ch = chunks.get(key(p.x() >> 4, p.z() >> 4));
        if (ch != null) { ch.remove(p); if (ch.isEmpty()) chunks.remove(key(p.x() >> 4, p.z() >> 4)); }
        Perimeter r = owner.remove(p);
        if (r != null) {
            r.members.remove(p);
            if (r.members.isEmpty()) { boolean was = r.active; setActive(r, false); perimeters.remove(r.id); if (was) out.add(new Change(Kind.DEACTIVATED, r)); out.add(new Change(Kind.REMOVED, r)); }
            else reevaluate(r, out);
        }
        return out;
    }

    /** Re-checks every record (after loading from disk). */
    public List<Change> revalidate() {
        List<Change> out = new ArrayList<>();
        for (Perimeter r : new ArrayList<>(perimeters.values())) if (perimeters.containsKey(r.id)) reevaluate(r, out);
        return out;
    }

    // ------------------------------------------------------------------ structure checks

    private CPos pickAt(int x, int z, Perimeter self) {
        List<CPos> l = cols.get(key(x, z));
        if (l == null) return null;
        for (CPos c : l) if (self != null && owner.get(c) == self) return c;
        return l.get(0);
    }

    private CPos pick(int[][] cand, Perimeter self) {
        CPos best = null;
        for (int[] c : cand) {
            CPos f = pickAt(c[0], c[1], self);
            if (f == null) continue;
            if (best == null || (self != null && owner.get(f) == self && owner.get(best) != self)) best = f;
        }
        return best;
    }

    /** The 4*s crystals (ring order) of a complete structure on this rectangle, or null if any is missing, misaligned, too far/near or too uneven. */
    private List<CPos> structure(int x0, int z0, int x1, int z1, int s, Perimeter self) {
        int w = x1 - x0, d = z1 - z0;
        if (w <= 0 || d <= 0 || w > s * CrystalRules.MAX_SEGMENT || d > s * CrystalRules.MAX_SEGMENT) return null;
        List<CPos> ring = new ArrayList<>(4 * s);
        for (int i = 0; i < 4 * s; i++) {
            CPos c = pick(PerimeterGeometry.candidates(x0, z0, x1, z1, s, i), self);
            if (c == null) return null;
            ring.add(c);
        }
        for (int i = 0; i < ring.size(); i++) {
            CPos a = ring.get(i), b = ring.get((i + 1) % ring.size());
            int dist = Math.abs(a.x() - b.x()) + Math.abs(a.z() - b.z());
            if (dist > CrystalRules.MAX_SEGMENT || dist < CrystalRules.MIN_SEGMENT || Math.abs(a.y() - b.y()) > CrystalRules.MAX_ADJACENT_DY) return null;
        }
        return ring;
    }

    /** Every member is free, ours, or owned by a perimeter that this structure fully contains (absorbed). */
    private boolean claimable(List<CPos> m, Perimeter self) {
        Set<CPos> ms = new HashSet<>(m);
        for (CPos c : m) {
            Perimeter o = owner.get(c);
            if (o == null || o == self) continue;
            if (!ms.containsAll(o.members)) return false;
        }
        return true;
    }

    private void adopt(Perimeter r, int s, List<CPos> m, List<Change> out) {
        Set<Perimeter> absorbed = new LinkedHashSet<>();
        for (CPos c : m) { Perimeter o = owner.get(c); if (o != null && o != r) absorbed.add(o); }
        for (Perimeter o : absorbed) {
            setActive(o, false);
            for (CPos c : o.members) owner.remove(c);
            o.members.clear();
            perimeters.remove(o.id);
            out.add(new Change(Kind.ABSORBED, o));
        }
        for (CPos c : r.members) owner.remove(c);
        r.members.clear();
        r.members.addAll(m);
        for (CPos c : m) owner.put(c, r);
        r.segs = s;
    }

    private void setActive(Perimeter p, boolean on) {
        if (p.active == on) return;
        p.active = on;
        int e = CrystalRules.INDEX_MARGIN;
        for (int cx = (p.x0 - e) >> 4; cx <= (p.x1 + e) >> 4; cx++)
            for (int cz = (p.z0 - e) >> 4; cz <= (p.z1 + e) >> 4; cz++) {
                long k = key(cx, cz);
                if (on) activeIdx.computeIfAbsent(k, kk -> new ArrayList<>()).add(p);
                else { List<Perimeter> l = activeIdx.get(k); if (l != null) { l.remove(p); if (l.isEmpty()) activeIdx.remove(k); } }
            }
    }

    private void reevaluate(Perimeter r, List<Change> out) {
        boolean was = r.active; int oldS = r.segs;
        int best = -1; List<CPos> bm = null;
        for (int i = CrystalRules.SEGS.length - 1; i >= 0; i--) {
            int s = CrystalRules.SEGS[i];
            List<CPos> m = structure(r.x0, r.z0, r.x1, r.z1, s, r);
            if (m != null && claimable(m, r)) { best = s; bm = m; break; }
        }
        boolean ok = best >= oldS || (best > 0 && new HashSet<>(bm).containsAll(r.members));   // upgrade/repair, or intentional shrink
        if (ok) {
            adopt(r, best, bm, out);
            setActive(r, true);
            if (!was) out.add(new Change(Kind.ACTIVATED, r));
            else if (best != oldS) out.add(new Change(Kind.UPGRADED, r));
        } else if (was) {
            setActive(r, false);
            out.add(new Change(Kind.DEACTIVATED, r));
        }
    }

    /** New structures that include the freshly placed crystal {@code p} (never on the rectangle of an existing record: those are re-evaluated instead). */
    private void discover(CPos p, List<Change> out) {
        Map<Long, CPos> col = new HashMap<>();
        int cr = SEARCH >> 4;
        for (int cx = (p.x() >> 4) - cr - 1; cx <= (p.x() >> 4) + cr + 1; cx++)
            for (int cz = (p.z() >> 4) - cr - 1; cz <= (p.z() >> 4) + cr + 1; cz++) {
                Set<CPos> s = chunks.get(key(cx, cz));
                if (s == null) continue;
                for (CPos c : s)
                    if (Math.abs(c.x() - p.x()) <= SEARCH && Math.abs(c.z() - p.z()) <= SEARCH) col.merge(key(c.x(), c.z()), c, (a, b) -> a.y() <= b.y() ? a : b);
            }
        Map<Integer, List<CPos>> byZ = new HashMap<>(), byX = new HashMap<>();
        for (CPos c : col.values()) { byZ.computeIfAbsent(c.z(), k -> new ArrayList<>()).add(c); byX.computeIfAbsent(c.x(), k -> new ArrayList<>()).add(c); }
        Set<String> existing = new HashSet<>();
        for (Perimeter r : perimeters.values()) existing.add(r.rectKey());
        record Cand(int x0, int z0, int x1, int z1, int s) {}
        List<Cand> cands = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (CPos a : col.values()) {
            for (CPos b : byZ.getOrDefault(a.z(), List.of())) {
                if (b.x() <= a.x() || b.x() - a.x() > SEARCH) continue;
                for (CPos d : byX.getOrDefault(a.x(), List.of())) {
                    if (d.z() <= a.z() || d.z() - a.z() > SEARCH || !col.containsKey(key(b.x(), d.z()))) continue;
                    Perimeter probe = new Perimeter(null, a.x(), a.z(), b.x(), d.z(), 1);
                    if (!probe.onBoundary(p.x(), p.z())) continue;
                    String rk = probe.rectKey();
                    if (existing.contains(rk) || !seen.add(rk)) continue;
                    for (int i = CrystalRules.SEGS.length - 1; i >= 0; i--) {
                        int s = CrystalRules.SEGS[i];
                        List<CPos> m = structure(a.x(), a.z(), b.x(), d.z(), s, null);
                        if (m != null && m.contains(p) && claimable(m, null)) { cands.add(new Cand(a.x(), a.z(), b.x(), d.z(), s)); break; }
                    }
                }
            }
        }
        cands.sort((u, v) -> {
            if (u.s != v.s) return Integer.compare(v.s, u.s);
            long au = (long) (u.x1 - u.x0) * (u.z1 - u.z0), av = (long) (v.x1 - v.x0) * (v.z1 - v.z0);
            if (au != av) return Long.compare(av, au);
            return u.x0 != v.x0 ? Integer.compare(u.x0, v.x0) : Integer.compare(u.z0, v.z0);
        });
        for (Cand c : cands) {
            List<CPos> m = structure(c.x0, c.z0, c.x1, c.z1, c.s, null);
            if (m == null || !m.contains(p) || !claimable(m, null)) continue;
            Perimeter np = new Perimeter(UUID.randomUUID(), c.x0, c.z0, c.x1, c.z1, c.s);
            perimeters.put(np.id, np);
            adopt(np, c.s, m, out);
            setActive(np, true);
            out.add(new Change(Kind.ACTIVATED, np));
        }
    }

    // ------------------------------------------------------------------ persistence (text, one section per dimension is written by CrystalCodec)

    void writeTo(StringBuilder sb) {
        for (CPos c : crystals) sb.append("C ").append(c.x()).append(' ').append(c.y()).append(' ').append(c.z()).append('\n');
        for (Perimeter p : perimeters.values()) {
            sb.append("P ").append(p.id).append(' ').append(p.x0).append(' ').append(p.z0).append(' ').append(p.x1).append(' ').append(p.z1)
              .append(' ').append(p.segs).append(' ').append(p.active ? 1 : 0).append(' ');
            boolean first = true;
            for (CPos c : p.members) { if (!first) sb.append(';'); first = false; sb.append(c.x()).append(',').append(c.y()).append(',').append(c.z()); }
            sb.append('\n');
        }
    }

    void restoreCrystal(CPos c) {
        if (!crystals.add(c)) return;
        List<CPos> col = cols.computeIfAbsent(key(c.x(), c.z()), k -> new ArrayList<>());
        col.add(c); Collections.sort(col);
        chunks.computeIfAbsent(key(c.x() >> 4, c.z() >> 4), k -> new LinkedHashSet<>()).add(c);
    }

    /** Rejects (false) anything inconsistent: unknown level, unknown or already-owned crystals, duplicate ids/rectangles. */
    boolean restorePerimeter(UUID id, int x0, int z0, int x1, int z1, int segs, boolean active, List<CPos> members) {
        if (!CrystalRules.validSegs(segs) || x1 <= x0 || z1 <= z0 || perimeters.containsKey(id) || members.isEmpty()) return false;
        Perimeter p = new Perimeter(id, x0, z0, x1, z1, segs);
        for (Perimeter o : perimeters.values()) if (o.rectKey().equals(p.rectKey())) return false;
        for (CPos c : members) if (!crystals.contains(c) || owner.containsKey(c)) return false;
        p.members.addAll(members);
        for (CPos c : members) owner.put(c, p);
        perimeters.put(id, p);
        if (active) setActive(p, true);
        return true;
    }
}
