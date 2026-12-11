package com.mzcheckpoint.worldgen;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Pure checks of the multi-region planner on a fake world: ring, separation, determinism, biome honesty, chunk slicing of every piece. */
public class RegionPlannerSim {
    static final String[] POOL = {"plains", "plains", "forest", "desert", "desert", "savanna", "river", "birch_forest", "dark_forest", "taiga", "jungle", "swamp", "meadow", "ocean", "snowy_plains", "windswept_hills"};

    /** Biomes in 900-block cells, hashed from the seed: large, varied, deterministic. */
    record Fake(long seed) implements RegionPlanner.Probe {
        public String biome(int x, int z) {
            long h = (Math.floorDiv(x, 900) * 0x9E3779B97F4AL) ^ (Math.floorDiv(z, 900) * 0xC2B2AE3D27D4EBL) ^ seed;
            h ^= h >>> 29; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 32;
            return POOL[(int) Math.floorMod(h, (long) POOL.length)];
        }
        public int height(int x, int z) { return 72 + (int) (Math.sin(x * 0.004) * 6 + Math.cos(z * 0.005) * 6); }
    }

    static void check(boolean c, String m) { if (!c) throw new AssertionError(m); }

    public static void main(String[] a) throws Exception {
        Path f = Path.of("src/main/resources/data/mzcheckpoint/regions/regions.tsv");
        List<RegionData.Group> groups = RegionData.parse(Files.readAllLines(f));
        check(groups.size() == 8, "8 grupos");
        int pieces = groups.stream().flatMap(g -> g.structures().stream()).mapToInt(s -> s.pieces().size()).sum();
        check(pieces == 1276, "1276 piezas: " + pieces);
        for (RegionData.Group g : groups) for (RegionData.Structure s : g.structures()) check(RegionRules.RULES.containsKey(s.id()), "regla " + s.id());

        int placedTotal = 0, unplacedTotal = 0;
        for (long seed = 1; seed <= 12; seed++) {
            var probe = new Fake(seed);
            var r1 = RegionPlanner.plan(seed, groups, probe); var r2 = RegionPlanner.plan(seed, groups, probe);
            check(r1.placed().equals(r2.placed()) && r1.unplaced().equals(r2.unplaced()), "no determinista");
            placedTotal += r1.placed().size(); unplacedTotal += r1.unplaced().size();
            Map<String, RegionData.Group> by = new java.util.HashMap<>();
            for (var g : groups) by.put(g.name(), g);
            for (var p : r1.placed().values()) {
                var g = by.get(p.group());
                check(RegionPlanner.inRing(p.x(), p.z(), g.w(), g.d()), "fuera del anillo " + p);
                check((p.x() & 15) == 0 && (p.z() & 15) == 0, "sin alinear");
                for (var q : r1.placed().values()) {
                    var h = by.get(q.group());
                    if (p == q || g.nether() != h.nether()) continue;
                    check(RegionPlanner.gapBetween(p.x(), p.z(), g.w(), g.d(), q.x(), q.z(), h.w(), h.d()) >= RegionPlanner.SEPARATION, "separacion " + p.group() + "/" + q.group());
                }
                if (g.nether()) continue;
                for (var s : g.structures()) {   // biome honesty: re-evaluate what was placed
                    if (s.id().equals("augria_roads")) continue;   // por tramos, ver abajo
                    check(p.y().containsKey(s.id()), "sin y " + s.id());
                    check(RegionPlanner.fit(s, p.x(), p.z(), probe) != null, "bioma incorrecto " + s.id() + " seed " + seed);
                }
            }
            // a world with only ocean must place nothing in the overworld (never a wrong biome)
            var sea = new RegionPlanner.Probe() { public String biome(int x, int z) { return "deep_ocean"; } public int height(int x, int z) { return 40; } };
            var none = RegionPlanner.plan(seed, groups, sea);
            check(none.unplaced().size() == 7 && none.placed().keySet().equals(java.util.Set.of("snow_forest")), "oceano: " + none);
        }
        System.out.println("planificador: " + placedTotal + " colocadas, " + unplacedTotal + " sin sitio (mundo falso, 12 semillas)");

        // roads never decide the site: with forest everywhere but around the capital, Augria still places and omits stretches
        var augria = groups.stream().filter(g -> g.name().equals("augria")).findFirst().orElseThrow();
        var cap = augria.structures().stream().filter(s -> s.id().equals("augria_capital")).findFirst().orElseThrow();
        var tower = augria.structures().stream().filter(s -> s.id().equals("augria_tower_ice")).findFirst().orElseThrow();
        var roads = augria.structures().stream().filter(s -> s.id().equals("augria_roads")).findFirst().orElseThrow();
        int ax = 3200, az = 0;
        var island = new RegionPlanner.Probe() {
            public String biome(int x, int z) {
                for (var s : List.of(cap, tower)) if (x >= ax + s.rx() && x < ax + s.rx() + s.sx() && z >= az + s.rz() && z < az + s.rz() + s.sz()) return "desert";
                return "forest";
            }
            public int height(int x, int z) { return 70; }
        };
        check(RegionPlanner.fit(cap, ax, az, island) != null && RegionPlanner.fit(tower, ax, az, island) != null, "nucleo");
        var omitted = RegionPlanner.omittedRoads(roads, ax, az, 71, island);
        long all = roads.pieces().stream().map(RegionData.Piece::segment).distinct().count();
        check(!omitted.isEmpty() && omitted.size() < all, "tramos: omitidos " + omitted.size() + " de " + all);
        System.out.println("caminos: " + (all - omitted.size()) + " tramos de " + all + " junto a torre y capital");

        // every piece column belongs to exactly one slice per chunk: area covered == piece area, any origin
        Random rnd = new Random(7);
        long checked = 0;
        for (RegionData.Group g : groups) for (RegionData.Structure s : g.structures()) {
            int ox = (rnd.nextInt(2000) - 1000) * 16 + rnd.nextInt(16), oz = (rnd.nextInt(2000) - 1000) * 16 + rnd.nextInt(16);
            for (RegionData.Piece p : s.pieces()) {
                int x0 = ox + s.rx() + p.x(), z0 = oz + s.rz() + p.z(); long cov = 0;
                for (int cx = (x0 >> 4); cx <= ((x0 + p.sx() - 1) >> 4); cx++) for (int cz = (z0 >> 4); cz <= ((z0 + p.sz() - 1) >> 4); cz++) {
                    check(p.touches(ox + s.rx(), oz + s.rz(), cx, cz), "touches");
                    cov += (long) (Math.min(x0 + p.sx(), (cx << 4) + 16) - Math.max(x0, cx << 4)) * (Math.min(z0 + p.sz(), (cz << 4) + 16) - Math.max(z0, cz << 4));
                }
                check(cov == (long) p.sx() * p.sz(), "cobertura " + s.id() + "/" + p.name());
                checked++;
            }
        }
        System.out.println("cortes por chunk correctos en " + checked + " piezas");

        // ---- staged search: valid land only beyond the first ring (r > 11000): stage 0 fails, a wider stage places it, same rules
        var far = new RegionPlanner.Probe() {
            final Fake f = new Fake(77);
            public String biome(int x, int z) { return Math.hypot(x, z) > 11000 ? f.biome(x, z) : "deep_ocean"; }
            public int height(int x, int z) { return Math.hypot(x, z) > 11000 ? f.height(x, z) : 40; }
        };
        var by = new java.util.HashMap<String, RegionData.Group>();
        for (var g : groups) by.put(g.name(), g);
        var lug = by.get("royal_capital");
        var o0 = RegionPlanner.placeStaged(5, lug, new java.util.HashMap<>(), by, far);
        check(o0.placement() != null, "etapas: royal_capital debe encontrar sitio mas alla de 10000: " + o0.reason());
        var pp = o0.placement();
        check(!RegionPlanner.inRing(pp.x(), pp.z(), lug.w(), lug.d(), RegionPlanner.MAX_DIST), "debio salir del anillo base");
        check(RegionPlanner.inRing(pp.x(), pp.z(), lug.w(), lug.d(), 40000), "dentro del anillo ampliado");
        for (var st : lug.structures()) if (!st.id().equals("augria_roads")) check(RegionPlanner.fit(st, pp.x(), pp.z(), far) != null, "reglas intactas " + st.id());
        var again = RegionPlanner.placeStaged(5, lug, new java.util.HashMap<>(), by, far);
        check(again.placement().equals(pp), "etapas deterministas");
        // the base stage is unchanged: a normal fake world places exactly as before (same attempt indices as candidate())
        var norm = RegionPlanner.plan(3, groups, new Fake(3));
        for (var pl : norm.placed().values()) check(pl.attempt() < RegionPlanner.ATTEMPTS + 6000 + 1, "intento base " + pl);
        // no site anywhere: reason says what stopped it, retry widens and does not repeat origins
        var sea = new RegionPlanner.Probe() { public String biome(int x, int z) { return "deep_ocean"; } public int height(int x, int z) { return 40; } };
        var none = RegionPlanner.placeStaged(5, lug, new java.util.HashMap<>(), by, sea);
        check(none.placement() == null && none.reason().contains("candidatos evaluados") && none.reason().contains("royal_capital:bioma") && none.reason().contains("/rezero retry"), "razon: " + none.reason());
        check(none.maxDist() == 40000 && none.evaluated() > RegionPlanner.ATTEMPTS, "evaluo todas las etapas: " + none.evaluated());
        var r0 = RegionPlanner.retry(5, lug, new java.util.HashMap<>(), by, sea, 0);
        var r1 = RegionPlanner.retry(5, lug, new java.util.HashMap<>(), by, sea, 1);
        check(r0.placement() == null && r0.maxDist() == 40000 && r1.maxDist() == 60000, "reintentos amplian el anillo: " + r0.maxDist() + "," + r1.maxDist());
        check(RegionPlanner.candidate(5, lug, 1_000_000, 1500, 40000)[0] != RegionPlanner.candidate(5, lug, 2_000_000, 1500, 60000)[0], "rondas con candidatos distintos");
        // retry on the far world places and never overlaps an already placed region (separation kept)
        var occupied = new java.util.HashMap<String, RegionPlanner.Placement>();
        occupied.put("royal_capital", pp);
        var mat = by.get("mathers_group");
        var om = RegionPlanner.retry(9, mat, occupied, by, far, 0);
        if (om.placement() != null) check(RegionPlanner.gapBetween(om.placement().x(), om.placement().z(), mat.w(), mat.d(), pp.x(), pp.z(), lug.w(), lug.d()) >= RegionPlanner.SEPARATION, "separacion en el reintento");
        System.out.println("busqueda escalonada correcta (" + o0.evaluated() + " candidatos hasta hallar sitio; sin sitio: " + none.evaluated() + ")");
    }
}
