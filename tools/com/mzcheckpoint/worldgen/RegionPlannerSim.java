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
    }
}
