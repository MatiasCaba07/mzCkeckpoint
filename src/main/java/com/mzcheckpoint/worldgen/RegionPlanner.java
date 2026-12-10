package com.mzcheckpoint.worldgen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Chooses where every region goes, once per world (the caller persists the result). Pure: the world is reached through {@link Probe}.
 * Rules: footprint entirely between MIN_DIST and MAX_DIST blocks from 0,0, >= SEPARATION between footprints of the same dimension,
 * compatible biome under every construction ({@link RegionRules}), calm terrain. No compatible site => the region is reported unplaced, never forced.
 */
public final class RegionPlanner {
    private RegionPlanner() {}
    public static final int MIN_DIST = 1500, MAX_DIST = 10000, SEPARATION = 256, STEP = 64, ATTEMPTS = 6000, SEA = 63;

    public interface Probe {
        /** Biome id without namespace at a block column. */
        String biome(int x, int z);
        /** Ground height (first solid block, ocean floor) at a block column. */
        int height(int x, int z);
    }

    /** y per construction id is the world Y of the template origin. */
    public record Placement(String group, int x, int z, Map<String, Integer> y, int attempt) {}
    public record Result(Map<String, Placement> placed, List<String> unplaced) {}

    public static Result plan(long seed, List<RegionData.Group> groups, Probe probe) {
        List<RegionData.Group> order = new ArrayList<>(groups);
        order.sort((a, b) -> Long.compare((long) b.w() * b.d(), (long) a.w() * a.d()));
        Map<String, RegionData.Group> by = new HashMap<>();
        for (RegionData.Group g : groups) by.put(g.name(), g);
        Map<String, Placement> placed = new HashMap<>();
        List<String> unplaced = new ArrayList<>();
        for (RegionData.Group g : order) {
            Placement p = place(seed, g, placed, by, probe);
            if (p == null) unplaced.add(g.name()); else placed.put(g.name(), p);
        }
        return new Result(placed, unplaced);
    }

    private static Placement place(long seed, RegionData.Group g, Map<String, Placement> placed, Map<String, RegionData.Group> by, Probe probe) {
        List<RegionData.Structure> byCost = new ArrayList<>(g.structures());
        byCost.sort((a, b) -> Long.compare((long) a.sx() * a.sz(), (long) b.sx() * b.sz()));
        for (int n = 0; n < ATTEMPTS; n++) {
            int[] o = candidate(seed, g, n);
            if (!inRing(o[0], o[1], g.w(), g.d())) continue;
            // wide gap first (exploration), SEPARATION only after half the attempts
            if (!separated(g, o[0], o[1], placed, by, n < ATTEMPTS / 2 ? 1500 : SEPARATION)) continue;
            Map<String, Integer> ys = new HashMap<>();
            boolean ok = true;
            if (!g.nether()) for (RegionData.Structure s : byCost) {
                Integer y = fit(s, o[0], o[1], probe);
                if (y == null) { ok = false; break; }
                ys.put(s.id(), y);
            } else for (RegionData.Structure s : g.structures()) ys.put(s.id(), 128);   // origin y is the roof (128) in the original map
            if (ok) return new Placement(g.name(), o[0], o[1], ys, n);
        }
        return null;
    }

    /** Chunk-aligned origin of the group's footprint, fixed by seed, group name and attempt. */
    public static int[] candidate(long seed, RegionData.Group g, int n) {
        Random r = new Random(seed ^ (g.name().hashCode() * 0x9E3779B97F4AL) ^ (n * 0x85EBCA6BL));
        double angle = r.nextDouble() * Math.PI * 2, radius = MIN_DIST + r.nextDouble() * (MAX_DIST - MIN_DIST);
        int cx = (int) Math.round(Math.cos(angle) * radius), cz = (int) Math.round(Math.sin(angle) * radius);
        return new int[] {((cx - g.w() / 2) >> 4) << 4, ((cz - g.d() / 2) >> 4) << 4};
    }

    /** Whole footprint at least MIN_DIST from 0,0 and every corner within MAX_DIST. */
    public static boolean inRing(int x, int z, int w, int d) {
        double nx = Math.max(x, Math.min(0, x + w)), nz = Math.max(z, Math.min(0, z + d));
        if (Math.hypot(nx, nz) < MIN_DIST) return false;
        for (int cx : new int[] {x, x + w}) for (int cz : new int[] {z, z + d}) if (Math.hypot(cx, cz) > MAX_DIST) return false;
        return true;
    }

    private static boolean separated(RegionData.Group g, int x, int z, Map<String, Placement> placed, Map<String, RegionData.Group> by, int gap) {
        for (Placement p : placed.values()) {
            RegionData.Group o = by.get(p.group());
            if (o.nether() != g.nether()) continue;   // dimensions are independent
            if (gapBetween(x, z, g.w(), g.d(), p.x(), p.z(), o.w(), o.d()) < gap) return false;
        }
        return true;
    }

    /** Smallest empty distance between two axis-aligned rectangles (0 if they touch or overlap). */
    public static int gapBetween(int x1, int z1, int w1, int d1, int x2, int z2, int w2, int d2) {
        int dx = Math.max(0, Math.max(x1 - (x2 + w2), x2 - (x1 + w1))), dz = Math.max(0, Math.max(z1 - (z2 + d2), z2 - (z1 + d1)));
        return (int) Math.round(Math.hypot(dx, dz));
    }

    /** World Y of the template origin for this construction, or null when the biome or the terrain under it is wrong. */
    static Integer fit(RegionData.Structure s, int ox, int oz, Probe probe) {
        RegionRules.Rule rule = RegionRules.RULES.get(s.id());
        if (rule == null) throw new IllegalStateException("sin regla de bioma para " + s.id());
        int x0 = ox + s.rx(), z0 = oz + s.rz();
        int nx = Math.max(2, s.sx() / STEP + 1), nz = Math.max(2, s.sz() / STEP + 1);
        if (!biomeOk(s, rule, x0, z0, nx, nz, probe)) return null;
        int[] hs = new int[nx * nz];
        int n = 0;
        for (int i = 0; i < nx; i++) for (int k = 0; k < nz; k++)
            hs[n++] = probe.height(x0 + (int) ((long) i * (s.sx() - 1) / (nx - 1)), z0 + (int) ((long) k * (s.sz() - 1) / (nz - 1)));
        Arrays.sort(hs);
        int p10 = hs[hs.length / 10], p90 = hs[hs.length * 9 / 10], med = hs[hs.length / 2];
        if (p90 - p10 > rule.maxRelief() || p10 < SEA - 4) return null;
        return Math.max(med, SEA) - s.ground();
    }

    private static boolean biomeOk(RegionData.Structure s, RegionRules.Rule rule, int x0, int z0, int nx, int nz, Probe probe) {
        int total = 0, good = 0, bad = 0;
        for (int i = 0; i < nx; i++) for (int k = 0; k < nz; k++) {
            int x = x0 + (int) ((long) i * (s.sx() - 1) / (nx - 1)), z = z0 + (int) ((long) k * (s.sz() - 1) / (nz - 1));
            String b = probe.biome(x, z);
            total++;
            if (rule.allowed().contains(b)) good++;
            if (RegionRules.forbidden(b)) bad++;
        }
        return bad <= total * 0.03 && good >= total * rule.minFrac();
    }

    /** Why a group has no site: candidates passing each construction alone (biome, biome+terrain) and the whole group without it. */
    public static String diagnose(long seed, RegionData.Group g, Probe probe, int attempts) {
        int size = g.structures().size(), tried = 0, all = 0;
        int[] biome = new int[size], full = new int[size], without = new int[size];
        for (int n = 0; n < attempts; n++) {
            int[] o = candidate(seed, g, n);
            if (!inRing(o[0], o[1], g.w(), g.d())) continue;
            tried++;
            boolean[] ok = new boolean[size];
            int failed = 0;
            for (int i = 0; i < size; i++) {
                RegionData.Structure s = g.structures().get(i);
                int x0 = o[0] + s.rx(), z0 = o[1] + s.rz();
                if (biomeOk(s, RegionRules.RULES.get(s.id()), x0, z0, Math.max(2, s.sx() / STEP + 1), Math.max(2, s.sz() / STEP + 1), probe)) {
                    biome[i]++;
                    ok[i] = fit(s, o[0], o[1], probe) != null;
                }
                if (ok[i]) full[i]++; else failed++;
            }
            if (failed == 0) all++;
            for (int i = 0; i < size; i++) if (failed == 0 || (failed == 1 && !ok[i])) without[i]++;
        }
        StringBuilder out = new StringBuilder(g.name() + ": candidatos=" + tried + " todo=" + all);
        for (int i = 0; i < size; i++)
            out.append("; ").append(g.structures().get(i).id()).append(" bioma=").append(biome[i]).append(" completo=").append(full[i]).append(" grupo_sin_ella=").append(without[i]);
        return out.toString();
    }
}
