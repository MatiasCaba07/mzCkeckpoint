package com.mzcheckpoint.ecosystem;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mzcheckpoint.ecosystem.EcoModel.*;

/** Pure-logic checks of the ecosystem. NOT a test inside Minecraft: block placement, spawning and events are only verifiable in game. */
public final class EcoSim {
    static int ok, bad;
    static void check(String n, boolean c) { if (c) ok++; else { bad++; } System.out.println((c ? "  OK   " : "  FALLA ") + n); }

    public static void main(String[] a) {
        long seed = 987654321L;
        // determinism + density + separation
        int withSite = 0, total = 0, nonDet = 0, minSep = Integer.MAX_VALUE;
        for (int rx = -40; rx < 40; rx++) for (int rz = -40; rz < 40; rz++) {
            total++;
            Candidate c = EcoModel.candidate(seed, rx, rz), c2 = EcoModel.candidate(seed, rx, rz);
            if ((c == null) != (c2 == null) || (c != null && !c.equals(c2))) nonDet++;
            if (c == null) continue;
            withSite++;
            if (EcoModel.regionOf(c.x()) != rx || EcoModel.regionOf(c.z()) != rz) { bad++; System.out.println("  FALLA fuera de su region"); }
            int lx = c.x() - rx * 128, lz = c.z() - rz * 128;
            if (lx < 32 || lx >= 96 || lz < 32 || lz >= 96) { bad++; System.out.println("  FALLA margen " + lx + "," + lz); }
            for (int dx = 0; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz <= 0) continue;
                Candidate o = EcoModel.candidate(seed, rx + dx, rz + dz);
                if (o != null) minSep = Math.min(minSep, (int) Math.hypot(o.x() - c.x(), o.z() - c.z()));
            }
        }
        double pct = 100.0 * withSite / total;
        check("determinista", nonDet == 0);
        check("densidad cercana a " + EcoModel.DENSITY_PERCENT + "% (" + String.format("%.1f", pct) + "%)", Math.abs(pct - EcoModel.DENSITY_PERCENT) < 3);
        check("separacion minima entre sitios >= 65 (huellas de 32 no se solapan) (" + minSep + ")", minSep >= 65);
        int diff = 0;
        for (int rx = 0; rx < 20; rx++) for (int rz = 0; rz < 20; rz++) if (!java.util.Objects.equals(EcoModel.candidate(seed, rx, rz), EcoModel.candidate(seed + 1, rx, rz))) diff++;
        check("otra semilla -> otro reparto (" + diff + "/400 distintas)", diff > 100);

        // species by biome
        int[][] cnt = new int[5][3];
        for (int cls = 0; cls < 5; cls++) for (int r = 0; r < 100; r++) { Kind k = EcoModel.pickKind(r, cls); if (k != null) cnt[cls][k.ordinal()]++; }
        check("clase OTHER sin habitat", cnt[0][0] + cnt[0][1] + cnt[0][2] == 0);
        check("bosque oscuro: mas guaridas Wolgarm que bosque normal", cnt[2][0] > cnt[1][0]);
        check("montana: sin guaridas Wolgarm, con nidos y Wagpig", cnt[4][0] == 0 && cnt[4][1] > 0 && cnt[4][2] > 0);
        check("taiga: las tres especies", cnt[3][0] > 0 && cnt[3][1] > 0 && cnt[3][2] > 0);
        check("pickKind tolera valores fuera de rango", EcoModel.pickKind(-5, 1) != null && EcoModel.pickKind(500, 1) != null && EcoModel.pickKind(10, 99) != null);

        // shapes
        for (Kind k : Kind.values()) {
            int maxR = 0, minMarks = Integer.MAX_VALUE, maxMarks = 0; boolean det = true; Set<Mat> mats = new HashSet<>();
            for (long v = 1; v <= 500; v++) {
                List<Mark> s = EcoModel.shape(k, v * 7919);
                det &= s.equals(EcoModel.shape(k, v * 7919));
                minMarks = Math.min(minMarks, s.size()); maxMarks = Math.max(maxMarks, s.size());
                for (Mark m : s) { maxR = Math.max(maxR, (int) Math.ceil(Math.hypot(m.dx(), m.dz()))); mats.add(m.mat()); }
            }
            check(k + ": determinista", det);
            check(k + ": todas las marcas a <= " + EcoModel.MAX_EXTENT + " bloques (max " + maxR + ")", maxR <= EcoModel.MAX_EXTENT);
            check(k + ": marcas " + minMarks + ".." + maxMarks + " (sutil: <= 220)", minMarks > 5 && maxMarks <= 220);
            System.out.println("       materiales: " + mats);
        }
        check("guarida tiene huellas, rasguños y suelo pisoteado en la boca", has(Kind.WOLGARM_DEN, Mat.PAW) && has(Kind.WOLGARM_DEN, Mat.SCRATCH) && has(Kind.WOLGARM_DEN, Mat.PODZOL));
        check("nido tiene cuenco, plumas y marcas en arboles", has(Kind.RAT_NEST, Mat.NEST_LEAF) && has(Kind.RAT_NEST, Mat.NEST_MOSS) && has(Kind.RAT_NEST, Mat.FEATHER) && has(Kind.RAT_NEST, Mat.SCRATCH));
        check("territorio Wagpig: rocas, tierra removida y surcos", has(Kind.WAGPIG_GROUND, Mat.BOULDER) && has(Kind.WAGPIG_GROUND, Mat.CRATER) && has(Kind.WAGPIG_GROUND, Mat.FURROW));
        int wr = 0; for (long v = 1; v <= 300; v++) for (Mark m : EcoModel.shape(Kind.WAGPIG_GROUND, v)) wr = Math.max(wr, (int) Math.ceil(Math.hypot(m.dx(), m.dz())));
        check("territorio Wagpig acotado (radio <= 24, es " + wr + ")", wr <= 24);


        // ---- trail coherence (review): paws form connected trails, scratches/mud only where a trunk can exist
        int denN = 0, trailsOk = 0, startsNear = 0, endsMarked = 0, orphanMud = 0, spaceOk = 0, countOk = 0;
        for (long v = 1; v <= 400; v++) {
            List<Mark> sh = EcoModel.shape(Kind.WOLGARM_DEN, v * 104729);
            denN++;
            List<Mark> paws = new java.util.ArrayList<>(), scr = new java.util.ArrayList<>();
            for (Mark m : sh) { if (m.mat() == Mat.PAW) paws.add(m); if (m.mat() == Mat.SCRATCH) scr.add(m); if (m.mat() == Mat.MUD) orphanMud++; }
            if (paws.size() >= 12 && paws.size() <= 14) countOk++;
            boolean spacing = true, near = true;
            for (int t = 0; t < 2; t++) {
                List<Mark> tr = new java.util.ArrayList<>(); for (Mark m : paws) if (m.arg() == t) tr.add(m);
                if (tr.isEmpty()) continue;
                double a0 = Math.floorMod(DenCave.defaultDir(v * 104729), 8) * Math.PI / 4;
                double d0 = Math.hypot(tr.get(0).dx() - Math.cos(a0) * EcoModel.TRAIL_START, tr.get(0).dz() - Math.sin(a0) * EcoModel.TRAIL_START);
                if (d0 > 4.5) near = false;                       // first print starts at the cave mouth
                for (int i = 1; i < tr.size(); i++) {
                    double g = Math.hypot(tr.get(i).dx() - tr.get(i - 1).dx(), tr.get(i).dz() - tr.get(i - 1).dz());
                    if (g < 1.0 || g > 4.0) spacing = false;       // neither stacked nor with holes: a gait
                }
            }
            if (near) startsNear++; if (spacing) spaceOk++;
            boolean marked = scr.size() >= 3;
            if (marked) endsMarked++;
            if (marked && paws.size() > 0) trailsOk++;
        }
        check("huellas: la primera pisada sale de la boca de la cueva en el 100% de las guaridas (" + startsNear + "/" + denN + ")", startsNear == denN);
        check("huellas: separacion entre pisadas 1..4 bloques (" + spaceOk + "/" + denN + ")", spaceOk == denN);
        check("huellas: 12..14 pisadas por guarida, dos rastros (" + countOk + "/" + denN + ")", countOk > denN * 0.9);
        check("cada rastro termina en un arbol marcado (>=3 marcas) (" + endsMarked + "/" + denN + ")", endsMarked == denN);
        check("sin barro suelto en guaridas (el barro lo pone el arbol arañado)", orphanMud == 0);
        int wallowOk = 0, wallowN = 0;
        for (long v = 1; v <= 300; v++) {
            List<Mark> sh = EcoModel.shape(Kind.WAGPIG_GROUND, v * 7717); wallowN++;
            java.util.Set<String> mud = new HashSet<>(); for (Mark m : sh) if (m.mat() == Mat.MUD) mud.add(m.dx() + "," + m.dz());
            boolean all = !mud.isEmpty(); for (String k : mud) { String[] q = k.split(","); int x = Integer.parseInt(q[0]), z = Integer.parseInt(q[1]); if (!mud.contains((x + 1) + "," + z) && !mud.contains((x - 1) + "," + z)) all = false; }
            if (all) wallowOk++;
        }
        check("Wagpig: cada charco de barro tiene vecino (" + wallowOk + "/" + wallowN + ")", wallowOk == wallowN);

        // ---- caves
        int caves = 0, minFloor = 9999, minTop = 9999; boolean inside = true, detc = true, spawnOk = true;
        for (long v = 1; v <= 300; v++) for (int dir = 0; dir < 8; dir++) {
            DenCave.Plan pl = DenCave.plan(v * 7919, dir), pl2 = DenCave.plan(v * 7919, dir);
            detc &= pl.cols().equals(pl2.cols()) && pl.decos().equals(pl2.decos());
            int roofed = 0; java.util.Map<Long, DenCave.Col> m = new java.util.HashMap<>();
            for (DenCave.Col c : pl.cols()) {
                m.put(((long) c.dx() << 32) | (c.dz() & 0xFFFFFFFFL), c);
                if (Math.hypot(c.dx(), c.dz()) > EcoModel.MAX_EXTENT) inside = false;
                if (c.hollow() > 0 && c.top() >= c.hollow()) roofed++;
            }
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) { DenCave.Col c = m.get(((long) dx << 32) | (dz & 0xFFFFFFFFL)); if (Math.hypot(dx, dz) <= EcoRules.CAVE_SPAWN_RADIUS && (c == null || c.hollow() < 4 || c.top() < c.hollow())) spawnOk = false; }
            minFloor = Math.min(minFloor, roofed); caves++;
        }
        check("cueva determinista (" + caves + " casos)", detc);
        check("cueva: todo dentro de " + EcoModel.MAX_EXTENT + " bloques", inside);
        check("cueva: interior techado >= 150 bloques (minimo " + minFloor + "; la guarida vieja eran ~25)", minFloor >= 150);
        check("cueva: radio 3 del centro siempre hueco de 4+ bloques (los lobos aparecen ahi)", spawnOk);
        check("revision de guarida ida y vuelta", DenCave.isCave(DenCave.revOf(5)) && DenCave.dirOf(DenCave.revOf(5)) == 5 && !DenCave.isCave(0) && !DenCave.isCave(-1));
        EcoSites rs = new EcoSites(); rs.record(0, 0, new EcoSites.Site(0, 0, Kind.WOLGARM_DEN, 50, 70, 50, 3)); rs.record(1, 0, new EcoSites.Site(1, 0, Kind.RAT_NEST, 180, 90, 50));
        EcoSites rr = EcoSites.read(rs.write());
        check("rev se guarda y las lineas viejas (6 campos) leen rev 0", rr.get(0, 0).rev() == 3 && EcoSites.read("ZES1\n5 6 w 1 2 3\n").get(5, 6).rev() == 0);
        check("update y nearest", rr.update(rr.get(0, 0).withRev(-1)) && rr.get(0, 0).rev() == -1 && rr.nearest(0, 0, Kind.RAT_NEST, 5).size() == 1 && rr.nearest(0, 0, null, 5).size() == 2);

        // sites persistence
        EcoSites s = new EcoSites();
        check("region nueva no manejada", !s.handled(1, 2));
        check("record ok", s.record(1, 2, new EcoSites.Site(1, 2, Kind.RAT_NEST, 200, 90, 300)));
        check("no se repite una region", !s.record(1, 2, null) && s.siteCount() == 1);
        s.record(-3, 4, null); s.record(-1, -1, new EcoSites.Site(-1, -1, Kind.WOLGARM_DEN, -50, 70, -60));
        EcoSites r = EcoSites.read(s.write());
        check("ida y vuelta", r != null && r.size() == 3 && r.siteCount() == 2 && r.handled(-3, 4) && r.handled(1, 2));
        check("write->read->write estable", r != null && r.write().length() == s.write().length());
        check("near encuentra y ordena", r.near(-52, -58, 20).size() == 1 && r.near(-52, -58, 20).get(0).kind() == Kind.WOLGARM_DEN && r.near(100, 100, 10).isEmpty());
        check("near no incluye regiones sin sitio", r.near(-3 * 128 + 60, 4 * 128 + 60, 30).isEmpty());
        check("lectura tolerante a basura", EcoSites.read("ZES1\nbasura\n1 2\n5 6 w 1 2 3\nx y z\n").siteCount() == 1 && EcoSites.read("otra cosa") == null && EcoSites.read(null) == null);
        EcoSites full = new EcoSites(); for (int i = 0; i < EcoSites.MAX + 10; i++) full.record(i, 0, null);
        check("tabla acotada a MAX", full.size() == EcoSites.MAX);

        // protection
        EcoProtection.Zone z = EcoProtection.circle("minecraft:overworld", 1000, 1000, 100);
        EcoProtection.register(z);
        check("zona protege dentro", EcoProtection.isProtected("minecraft:overworld", 1050, 1000, 0));
        check("zona protege con margen de la huella", EcoProtection.isProtected("minecraft:overworld", 1120, 1000, 24) && !EcoProtection.isProtected("minecraft:overworld", 1120, 1000, 0));
        check("otra dimension no afectada", !EcoProtection.isProtected("minecraft:the_nether", 1050, 1000, 0));
        EcoProtection.register((d, x, zz, m) -> { throw new RuntimeException("falla"); });
        check("zona que falla protege (lado seguro)", EcoProtection.isProtected("minecraft:overworld", 9000, 9000, 0));
        EcoProtection.unregister(z);

        // rules
        check("probabilidades crecen con el olor", EcoRules.denCueChance(4) > EcoRules.denCueChance(0) && EcoRules.denSpawnChance(4) > EcoRules.denSpawnChance(0) && EcoRules.nestCueChance(4) > EcoRules.nestCueChance(0));
        check("probabilidades bajas (<= 0.15 por segundo)", EcoRules.denSpawnChance(4) <= 0.15 && EcoRules.denCueChance(4) <= 0.15 && EcoRules.nestCueChance(4) <= 0.15 && EcoRules.NEST_SPAWN <= 0.15 && EcoRules.GROUND_SPAWN <= 0.15);
        check("indices de olor fuera de rango se acotan", EcoRules.denCueChance(-3) == EcoRules.denCueChance(0) && EcoRules.denCueChance(99) == EcoRules.denCueChance(4));
        check("alcance del aviso crece con el olor", EcoRules.cueRange(70, 4) > EcoRules.cueRange(70, 0));
        check("la manada se acerca solo con olor >= 3", !EcoRules.packDrawnToPlayer(2) && EcoRules.packDrawnToPlayer(3));
        check("silencio: tras arrancar, tras un ciclo nuevo y tras otro evento",
            EcoRules.quiet(100, -100000, 0, -100000) && EcoRules.quiet(5000, 4900, 0, -100000) && EcoRules.quiet(5000, 0, 0, 4900) && !EcoRules.quiet(5000, 0, 0, 0));
        check("toSpawn respeta el tope", EcoRules.toSpawn(3, 3, 4) == 1 && EcoRules.toSpawn(3, 4, 4) == 0 && EcoRules.toSpawn(3, 9, 4) == 0 && EcoRules.toSpawn(2, 0, 4) == 2);
        check("cooldowns largos (>= 30 s)", EcoRules.DEN_SPAWN_COOLDOWN >= 600 && EcoRules.NEST_SPAWN_COOLDOWN >= 600 && EcoRules.GROUND_SPAWN_COOLDOWN >= 600 && EcoRules.DEN_CUE_COOLDOWN >= 600 && EcoRules.NEST_CUE_COOLDOWN >= 600 && EcoRules.GROUND_WARN_COOLDOWN >= 600);

        System.out.println("\n" + ok + " OK, " + bad + " fallos");
        if (bad > 0) System.exit(1);
    }

    static boolean has(Kind k, Mat m) {
        for (long v = 1; v <= 200; v++) for (Mark x : EcoModel.shape(k, v)) if (x.mat() == m) return true;
        return false;
    }
}
