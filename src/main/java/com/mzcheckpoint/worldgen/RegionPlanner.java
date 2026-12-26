package com.mzcheckpoint.worldgen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Chooses where every region goes, once per world (the caller persists the result). Pure: the world is reached through {@link Probe}.
 * Rules: footprint entirely between MIN_DIST and MAX_DIST blocks from 0,0, >= SEPARATION between footprints of the same dimension,
 * compatible biome under every construction ({@link RegionRules}), calm terrain. No compatible site => the region is reported unplaced, never forced.
 */
public final class RegionPlanner {
    private RegionPlanner() {}
    public static int MIN_DIST = 1500, MAX_DIST = 10000, SEPARATION = 256;   // set from IntegrationConfig at launch
    public static final int STEP = 64, ATTEMPTS = 6000, SEA = 63;

    public interface Probe {
        /** Biome id without namespace at a block column. */
        String biome(int x, int z);
        /** Ground height (first solid block, ocean floor) at a block column. */
        int height(int x, int z);
    }

    /** y per construction id is the world Y of the template origin; omitted are the road stretches the terrain does not admit. */
    public record Placement(String group, int x, int z, Map<String, Integer> y, Set<String> omitted, int attempt) {}
    public record Result(Map<String, Placement> placed, List<String> unplaced, Map<String, String> reasons) {}

    /** Staged search: stage 0 is the original ring (candidates identical to the first version); each next stage widens the ring and adds new candidates (never a repeated origin). */
    public static final int[] STAGE_MAX = {MAX_DIST, 15000, 25000, 40000}, STAGE_ATTEMPTS = {ATTEMPTS, 12000, 20000, 30000};
    static void distances(int min, int max, int separation) {
        MIN_DIST = min; MAX_DIST = max; SEPARATION = separation;
        STAGE_MAX[0] = max;
        STAGE_MAX[1] = Math.max(15000, max);
    }
    /** Manual retry round r: ring up to min(RETRY_CAP, RETRY_BASE + r*RETRY_STEP), RETRY_ATTEMPTS new candidates. */
    public static final int RETRY_BASE = 40000, RETRY_STEP = 20000, RETRY_CAP = 120000, RETRY_ATTEMPTS = 60000;
    static final long EXT_BUDGET_MS = 90_000, RETRY_BUDGET_MS = 180_000;

    /** placement == null: no valid site; reason says which condition stopped it. */
    public record Outcome(Placement placement, String reason, int evaluated, int maxDist) {}

    private static final class Counters {
        int evaluated, ring, close, maxDist; boolean timeout;
        final Map<String, Integer> fit = new TreeMap<>();
        String reason(String group) {
            StringBuilder b = new StringBuilder("region " + group + ": " + evaluated + " candidatos evaluados (anillo hasta " + maxDist + " bloques); descartados "
                + ring + " por salirse del anillo, " + close + " por separacion < " + SEPARATION + " con otras regiones, " + fit.values().stream().mapToInt(Integer::intValue).sum() + " por reglas de bioma/terreno");
            if (!fit.isEmpty()) {
                b.append(" [");
                fit.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(4).forEach(e -> b.append(e.getKey()).append('=').append(e.getValue()).append(' '));
                b.setLength(b.length() - 1); b.append(']');
            }
            if (timeout) b.append("; la busqueda se corto por tiempo");
            return b.append(". Reintentar con /rezero retry (amplia el anillo y prueba candidatos nuevos).").toString();
        }
    }

    public static Result plan(long seed, List<RegionData.Group> groups, Probe probe) {
        List<RegionData.Group> order = new ArrayList<>(groups);
        order.sort((a, b) -> Long.compare((long) b.w() * b.d(), (long) a.w() * a.d()));
        Map<String, RegionData.Group> by = new HashMap<>();
        for (RegionData.Group g : groups) by.put(g.name(), g);
        Map<String, Placement> placed = new HashMap<>();
        List<String> unplaced = new ArrayList<>();
        Map<String, String> reasons = new TreeMap<>();
        for (RegionData.Group g : order) {
            Outcome o = placeStaged(seed, g, placed, by, probe);
            if (o.placement() == null) { unplaced.add(g.name()); reasons.put(g.name(), o.reason()); } else placed.put(g.name(), o.placement());
        }
        return new Result(placed, unplaced, reasons);
    }

    /** Stage 0 (original rules and candidates), then the wider stages. The rules are never relaxed: only the area and the number of candidates grow. */
    public static Outcome placeStaged(long seed, RegionData.Group g, Map<String, Placement> placed, Map<String, RegionData.Group> by, Probe probe) {
        Counters c = new Counters();
        Set<Long> seen = new HashSet<>();
        int offset = ATTEMPTS;
        for (int st = 0; st < STAGE_MAX.length; st++) {
            Placement p = st == 0
                ? search(seed, g, placed, by, probe, c, MAX_DIST, MIN_DIST, ATTEMPTS, 0, Long.MAX_VALUE, null)
                : search(seed, g, placed, by, probe, c, STAGE_MAX[st], STAGE_MAX[st - 1], STAGE_ATTEMPTS[st], offset, System.currentTimeMillis() + EXT_BUDGET_MS, seen);
            if (st > 0) offset += STAGE_ATTEMPTS[st];
            if (p != null) return new Outcome(p, null, c.evaluated, c.maxDist);
        }
        return new Outcome(null, c.reason(g.name()), c.evaluated, c.maxDist);
    }

    /** Manual retry of an unplaced group: a wider ring and candidates that no earlier stage or round produced. round = how many retries were done before. */
    public static Outcome retry(long seed, RegionData.Group g, Map<String, Placement> placed, Map<String, RegionData.Group> by, Probe probe, int round) {
        Counters c = new Counters();
        int max = Math.min(RETRY_CAP, RETRY_BASE + round * RETRY_STEP), prev = round == 0 ? STAGE_MAX[STAGE_MAX.length - 1] : Math.min(RETRY_CAP, RETRY_BASE + (round - 1) * RETRY_STEP);
        Placement p = search(seed, g, placed, by, probe, c, max, prev, RETRY_ATTEMPTS, 1_000_000 * (round + 1), System.currentTimeMillis() + RETRY_BUDGET_MS, new HashSet<>());
        return p != null ? new Outcome(p, null, c.evaluated, c.maxDist) : new Outcome(null, c.reason(g.name()), c.evaluated, c.maxDist);
    }

    /** Roads do not decide whether the site is valid: each stretch is accepted or omitted afterwards, at the original offsets. */
    private static final String ROADS = "augria_roads", ROADS_REFERENCE = "augria_capital";
    private static final int ROAD_MAX_STEP = 20;   // design: how far the natural ground may be from the road level

    /**
     * World Y of the template origin in the original map (ESTRUCTURAS_MANIFEST.json). That map has its water surface at y=62, like the
     * vanilla sea, so keeping it aligns every water body and the original heights between constructions. The site rules are unchanged.
     * Not listed (great_tree: no sea-level water) = follows the natural ground.
     */
    static final Map<String, Integer> ORIGIN_Y = Map.of("royal_capital", 35, "mathers", 45, "petelgeuse_temple", 58, "sanctuary_village_tomb", 57,
        "augria_tower_ice", 35, "augria_capital", 55, "port_bloodsand", 42, "elven_lake_city", 38);

    private static Placement search(long seed, RegionData.Group g, Map<String, Placement> placed, Map<String, RegionData.Group> by, Probe probe, Counters c,
                                    int maxDist, int prevMax, int attempts, int offset, long end, Set<Long> seen) {
        boolean base = seen == null;
        c.maxDist = maxDist;
        List<RegionData.Structure> byCost = new ArrayList<>(g.structures());
        byCost.removeIf(s -> s.id().equals(ROADS));
        byCost.sort((a, b) -> Long.compare((long) a.sx() * a.sz(), (long) b.sx() * b.sz()));
        List<int[]> guided = guided(seed, g, probe, maxDist, base ? MIN_DIST : prevMax);   // empty for most groups
        for (int m = 0; m < guided.size() + attempts; m++) {
            if (!base && (m & 31) == 0 && System.currentTimeMillis() > end) { c.timeout = true; return null; }
            int n = m - guided.size();
            int[] o = n < 0 ? guided.get(m) : candidate(seed, g, offset + n, base || (n & 1) == 0 ? MIN_DIST : prevMax, maxDist);
            if (!base && !seen.add(((long) o[0] << 32) ^ (o[1] & 0xffffffffL))) continue;   // the same origin is never evaluated twice
            c.evaluated++;
            if (!inRing(o[0], o[1], g.w(), g.d(), maxDist)) { c.ring++; continue; }
            // wide gap first (exploration), SEPARATION only after half the attempts
            if (!separated(g, o[0], o[1], placed, by, n < attempts / 2 ? 1500 : SEPARATION)) { c.close++; continue; }
            Map<String, Integer> ys = new HashMap<>();
            boolean ok = true;
            if (!g.nether()) for (RegionData.Structure s : byCost) {
                String[] why = new String[1];
                Integer y = fit(s, o[0], o[1], probe, why);
                if (y == null) { c.fit.merge(s.id() + ":" + why[0], 1, Integer::sum); ok = false; break; }
                ys.put(s.id(), ORIGIN_Y.getOrDefault(s.id(), y));
            } else for (RegionData.Structure s : g.structures()) ys.put(s.id(), 128);   // origin y is the roof (128) in the original map
            if (!ok) continue;
            Set<String> omitted = new TreeSet<>();
            for (RegionData.Structure s : g.structures()) if (s.id().equals(ROADS)) {
                // same vertical offset to the capital as in the original map, so the connection is kept
                int y = ys.get(ROADS_REFERENCE) + s.ry() - g.structures().stream().filter(x -> x.id().equals(ROADS_REFERENCE)).findFirst().orElseThrow().ry();
                ys.put(ROADS, y);
                omitted.addAll(omittedRoads(s, o[0], o[1], y + s.ground(), probe));
            }
            return new Placement(g.name(), o[0], o[1], ys, omitted, offset + m);
        }
        return null;
    }

    /** Measurements of one road stretch; heights are natural ground minus the road level. Empty causes = it is placed. */
    record Segment(String id, int pieces, List<String> causes, int allowedPct, int forbiddenPct, int p10, int med, int p90, Map<String, Integer> biomes) {}

    static List<Segment> roadReport(RegionData.Structure s, int ox, int oz, int level, Probe probe) {
        RegionRules.Rule rule = RegionRules.rule(s.id());
        Map<String, List<RegionData.Piece>> segments = new TreeMap<>();
        for (RegionData.Piece p : s.pieces()) segments.computeIfAbsent(p.segment(), k -> new ArrayList<>()).add(p);
        List<Segment> out = new ArrayList<>();
        for (var e : segments.entrySet()) {
            int total = 0, good = 0, bad = 0;
            List<Integer> hs = new ArrayList<>();
            Map<String, Integer> biomes = new TreeMap<>();
            for (RegionData.Piece p : e.getValue()) for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) {
                int x = ox + s.rx() + p.x() + i * (p.sx() - 1) / 2, z = oz + s.rz() + p.z() + k * (p.sz() - 1) / 2;
                String b = probe.biome(x, z);
                total++;
                biomes.merge(b, 1, Integer::sum);
                if (rule.allowed().contains(b)) good++;
                if (RegionRules.forbidden(b)) bad++;
                hs.add(probe.height(x, z));
            }
            Collections.sort(hs);
            int p10 = hs.get(hs.size() / 10), p90 = hs.get(hs.size() * 9 / 10), med = Math.max(hs.get(hs.size() / 2), SEA);
            List<String> causes = new ArrayList<>();
            if (bad > total * 0.03) causes.add("bioma_prohibido");
            if (good < total * rule.minFrac()) causes.add("bioma_insuficiente");
            if (p90 - p10 > rule.maxRelief()) causes.add("relieve");
            if (p10 < SEA - 4) causes.add("bajo_el_agua");
            if (Math.abs(med - level) > ROAD_MAX_STEP) causes.add("altura");
            out.add(new Segment(e.getKey(), e.getValue().size(), causes, 100 * good / total, 100 * bad / total, p10 - level, med - level, p90 - level, biomes));
        }
        return out;
    }

    /** Stretches that fail the road rule (same biomes, share and relief as before) or lie too far above or below the road level. */
    static Set<String> omittedRoads(RegionData.Structure s, int ox, int oz, int level, Probe probe) {
        Set<String> omitted = new TreeSet<>();
        for (Segment g : roadReport(s, ox, oz, level, probe)) if (!g.causes().isEmpty()) omitted.add(g.id());
        return omitted;
    }

    /** Diagnostic only: up to max distinct sites (256+ apart) that pass the current core rules, in the order place() tries them. */
    static void reportSites(long seed, RegionData.Group g, Probe probe, int max, long budgetMs) {
        long end = System.currentTimeMillis() + budgetMs;
        var core = g.structures().stream().filter(s -> !s.id().equals(ROADS)).toList();
        var roads = g.structures().stream().filter(s -> s.id().equals(ROADS)).findFirst().orElseThrow();
        var ref = core.stream().filter(s -> s.id().equals(ROADS_REFERENCE)).findFirst().orElseThrow();
        List<int[]> guided = guided(seed, g, probe, MAX_DIST, MIN_DIST), found = new ArrayList<>();
        int m = 0;
        for (; m < guided.size() + ATTEMPTS && found.size() < max && System.currentTimeMillis() < end; m++) {
            int[] o = m < guided.size() ? guided.get(m) : candidate(seed, g, m - guided.size());
            if (!inRing(o[0], o[1], g.w(), g.d()) || found.stream().anyMatch(f -> Math.hypot(f[0] - o[0], f[1] - o[1]) < 256)) continue;
            Integer capital = fit(ref, o[0], o[1], probe);
            if (capital == null || core.stream().anyMatch(s -> s != ref && fit(s, o[0], o[1], probe) == null)) continue;
            found.add(o);
            var report = roadReport(roads, o[0], o[1], ORIGIN_Y.getOrDefault(ref.id(), capital) + roads.ry() - ref.ry() + roads.ground(), probe);
            StringBuilder out = new StringBuilder();
            for (Segment t : report) if (!t.causes().isEmpty())
                out.append(' ').append(t.id()).append(':').append(String.join("+", t.causes()));
            System.out.println("[mzcheckpoint] SITIO " + found.size() + " x=" + o[0] + " z=" + o[1] + " validos=" + report.stream().filter(t -> t.causes().isEmpty()).count()
                + "/" + report.size() + " omitidos=" + out);
        }
        System.out.println("[mzcheckpoint] FIN sitios=" + found.size() + " candidatos_revisados=" + m + " de " + (guided.size() + ATTEMPTS));
    }

    /** Structure whose position is searched directly on the biome map, with the biome wanted there (outside it, for the port: its shore). */
    private record Anchor(String structure, String biome, int step, boolean beside) {}
    private static final Map<String, Anchor> ANCHORS = Map.of(
        "augria", new Anchor("augria_capital", "desert", 192, false),
        "port_bloodsand", new Anchor("port_bloodsand", "beach", 96, true));
    private static final int MAX_GUIDED = 4000;

    /** Candidates that put the anchor structure on (or next to) its biome, in seeded order. Same rules as any other candidate. */
    private static List<int[]> guided(long seed, RegionData.Group g, Probe probe, int maxDist, int minR) {
        Anchor a = ANCHORS.get(g.name());
        List<int[]> out = new ArrayList<>();
        if (a == null) return out;
        RegionData.Structure s = g.structures().stream().filter(x -> x.id().equals(a.structure())).findFirst().orElseThrow();
        int step = a.step() * Math.max(1, (maxDist + MAX_DIST / 2) / MAX_DIST);   // the same grid in the first ring; coarser when the ring is wider
        for (int x = -maxDist; x <= maxDist; x += step) for (int z = -maxDist; z <= maxDist; z += step) {
            double r = Math.hypot(x, z);
            if (r < minR || r > maxDist || !probe.biome(x, z).equals(a.biome())) continue;
            int cx = x - s.rx() - s.sx() / 2, cz = z - s.rz() - s.sz() / 2;
            if (!a.beside()) out.add(new int[] {cx >> 4 << 4, cz >> 4 << 4});
            else {   // the shore point lies 48 blocks outside one of the four sides
                int dx = s.sx() / 2 + 48, dz = s.sz() / 2 + 48;
                for (int[] d : new int[][] {{dx, 0}, {-dx, 0}, {0, dz}, {0, -dz}}) out.add(new int[] {(cx + d[0]) >> 4 << 4, (cz + d[1]) >> 4 << 4});
            }
        }
        Collections.shuffle(out, new Random(seed ^ g.name().hashCode() ^ (maxDist == MAX_DIST ? 0 : maxDist * 0x9E3779B9L)));
        return out.size() > MAX_GUIDED ? out.subList(0, MAX_GUIDED) : out;
    }

    /** The port needs real sea beside it: an ocean biome 48 or 96 blocks outside its footprint. */
    static boolean coast(RegionData.Structure s, int x0, int z0, Probe probe) {
        for (int m : new int[] {48, 96}) {
            for (int x = x0 - m; x <= x0 + s.sx() + m; x += 32)
                if (probe.biome(x, z0 - m).contains("ocean") || probe.biome(x, z0 + s.sz() + m).contains("ocean")) return true;
            for (int z = z0 - m; z <= z0 + s.sz() + m; z += 32)
                if (probe.biome(x0 - m, z).contains("ocean") || probe.biome(x0 + s.sx() + m, z).contains("ocean")) return true;
        }
        return false;
    }

    /** Chunk-aligned origin of the group's footprint, fixed by seed, group name and attempt. */
    public static int[] candidate(long seed, RegionData.Group g, int n) { return candidate(seed, g, n, MIN_DIST, MAX_DIST); }

    /** Same stream as the first version when (minR, maxR) = (MIN_DIST, MAX_DIST); a wider or narrower ring only changes the radius. */
    public static int[] candidate(long seed, RegionData.Group g, int n, int minR, int maxR) {
        Random r = new Random(seed ^ (g.name().hashCode() * 0x9E3779B97F4AL) ^ (n * 0x85EBCA6BL));
        double angle = r.nextDouble() * Math.PI * 2, radius = minR + r.nextDouble() * (maxR - minR);
        int cx = (int) Math.round(Math.cos(angle) * radius), cz = (int) Math.round(Math.sin(angle) * radius);
        return new int[] {((cx - g.w() / 2) >> 4) << 4, ((cz - g.d() / 2) >> 4) << 4};
    }

    /** Whole footprint at least MIN_DIST from 0,0 and every corner within MAX_DIST. */
    public static boolean inRing(int x, int z, int w, int d) { return inRing(x, z, w, d, MAX_DIST); }

    public static boolean inRing(int x, int z, int w, int d, int maxDist) {
        double nx = Math.max(x, Math.min(0, x + w)), nz = Math.max(z, Math.min(0, z + d));
        if (Math.hypot(nx, nz) < MIN_DIST) return false;
        for (int cx : new int[] {x, x + w}) for (int cz : new int[] {z, z + d}) if (Math.hypot(cx, cz) > maxDist) return false;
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
    static Integer fit(RegionData.Structure s, int ox, int oz, Probe probe) { return fit(s, ox, oz, probe, null); }

    /** why[0] receives the first failed condition: bioma, costa, relieve or bajo_el_agua. */
    static Integer fit(RegionData.Structure s, int ox, int oz, Probe probe, String[] why) {
        RegionRules.Rule rule = RegionRules.rule(s.id());
        if (rule == null) throw new IllegalStateException("sin regla de bioma para " + s.id());
        int x0 = ox + s.rx(), z0 = oz + s.rz();
        int nx = Math.max(2, s.sx() / STEP + 1), nz = Math.max(2, s.sz() / STEP + 1);
        if (!biomeOk(s, rule, x0, z0, nx, nz, probe)) { if (why != null) why[0] = "bioma"; return null; }
        if (s.id().equals("port_bloodsand") && !coast(s, x0, z0, probe)) { if (why != null) why[0] = "costa"; return null; }
        int[] hs = new int[nx * nz];
        int n = 0;
        for (int i = 0; i < nx; i++) for (int k = 0; k < nz; k++)
            hs[n++] = probe.height(x0 + (int) ((long) i * (s.sx() - 1) / (nx - 1)), z0 + (int) ((long) k * (s.sz() - 1) / (nz - 1)));
        Arrays.sort(hs);
        int p10 = hs[hs.length / 10], p90 = hs[hs.length * 9 / 10], med = hs[hs.length / 2];
        if (p90 - p10 > rule.maxRelief() || p10 < SEA - 4) { if (why != null) why[0] = p10 < SEA - 4 ? "bajo_el_agua" : "relieve"; return null; }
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
            if (bad > nx * nz * 0.03 || good + (nx * nz - total) < nx * nz * rule.minFrac()) return false;   // can no longer pass: same answer, fewer probes
        }
        return bad <= total * 0.03 && good >= total * rule.minFrac();
    }

    /** Why a group has no site: candidates passing each construction alone (biome, biome+terrain) and the whole group without it. */
    public static String diagnose(long seed, RegionData.Group g, Probe probe, int attempts) {
        List<RegionData.Structure> core = g.structures().stream().filter(s -> !s.id().equals(ROADS)).toList();
        int size = core.size(), tried = 0, all = 0;
        int[] biome = new int[size], full = new int[size], without = new int[size];
        for (int n = 0; n < attempts; n++) {
            int[] o = candidate(seed, g, n);
            if (!inRing(o[0], o[1], g.w(), g.d())) continue;
            tried++;
            boolean[] ok = new boolean[size];
            int failed = 0;
            for (int i = 0; i < size; i++) {
                RegionData.Structure s = core.get(i);
                int x0 = o[0] + s.rx(), z0 = o[1] + s.rz();
                if (biomeOk(s, RegionRules.rule(s.id()), x0, z0, Math.max(2, s.sx() / STEP + 1), Math.max(2, s.sz() / STEP + 1), probe)) {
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
            out.append("; ").append(core.get(i).id()).append(" bioma=").append(biome[i]).append(" completo=").append(full[i]).append(" grupo_sin_ella=").append(without[i]);
        return out.toString();
    }
}
