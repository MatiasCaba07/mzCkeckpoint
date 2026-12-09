package com.mzcheckpoint.crystal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mzcheckpoint.crystal.PerimeterRegistry.Change;
import com.mzcheckpoint.crystal.PerimeterRegistry.Kind;

/**
 * Pure tests of the perimeter crystal system (no Minecraft).
 * Run from the project root:
 *   javac -d /tmp/zc src/main/java/com/mzcheckpoint/crystal/{CrystalRules,CPos,Perimeter,PerimeterGeometry,PerimeterRegistry,CrystalCodec}.java tools/com/mzcheckpoint/crystal/CrystalSim.java
 *   java -cp /tmp/zc com.mzcheckpoint.crystal.CrystalSim
 */
public final class CrystalSim {
    static int fails, checks;
    static void check(boolean ok, String m) { checks++; if (!ok) { fails++; System.out.println("FALLA: " + m); } }

    /** Ring points of a rectangle at s segments per side, using exact (rounded-down) columns. y varies with terrain(x,z). */
    static List<CPos> ring(int x0, int z0, int x1, int z1, int s) {
        List<CPos> l = new ArrayList<>();
        for (int i = 0; i < 4 * s; i++) { int[] c = PerimeterGeometry.candidates(x0, z0, x1, z1, s, i)[0]; l.add(new CPos(c[0], 64 + ((c[0] / 4 + c[1] / 4) & 3), c[1])); }
        return l;
    }
    static void addAll(PerimeterRegistry r, List<CPos> l) { for (CPos c : l) r.add(c); }
    static int active(PerimeterRegistry r) { int n = 0; for (Perimeter p : r.all()) if (p.active()) n++; return n; }
    static boolean has(List<Change> ch, Kind k) { for (Change c : ch) if (c.kind() == k) return true; return false; }

    public static void main(String[] a) {
        levels();
        incompleteAndWrong();
        distances();
        protectionArea();
        breakRepair();
        multiple();
        halvesNeverActivate();
        upgradeDowngrade();
        persistence();
        escapeGeometry();
        hardGuard();
        System.out.println(fails == 0 ? "CrystalSim: todo OK (" + checks + " comprobaciones)" : "CrystalSim: " + fails + " fallas de " + checks);
        if (fails > 0) System.exit(1);
    }

    // 1-5: placing 4/8/16/32 crystals gives levels 1..4 (also with uneven terrain and odd sizes)
    static void levels() {
        int[][] sizes = {{32, 32}, {64, 48}, {128, 100}, {256, 250}, {31, 29}, {63, 61}, {127, 125}, {255, 253}};
        int[] sg = {1, 2, 4, 8};
        for (int i = 0; i < 4; i++) for (int j = 0; j < 8; j++) {
            int s = sg[i], w = sizes[j][0], d = sizes[j][1];
            boolean feasible = w <= s * 32 && d <= s * 32 && w >= s * 4 && d >= s * 4;
            PerimeterRegistry r = new PerimeterRegistry();
            List<CPos> ring = ring(100, -50, 100 + w, -50 + d, s);
            addAll(r, ring);
            Perimeter top = null;
            for (Perimeter p : r.all()) if (p.segs() == s) top = p;
            check((top != null && top.active()) == feasible, "nivel " + (i + 1) + " tamaño " + w + "x" + d + " factible=" + feasible + " obtenido=" + (top != null));
            // crystals left over from a failed attempt may form small valid strips INSIDE the player's rectangle, never outside it
            check(!r.isProtected(100 - 1, -50 + d / 2) && !r.isProtected(100 + w + 1, -50 + d / 2) && !r.isProtected(100 + w / 2, -50 - 1) && !r.isProtected(100 + w / 2, -50 + d + 1), "nada protegido fuera del rectangulo");
            if (feasible) {
                check(r.all().size() == 1 && top.level() == i + 1 && top.members().size() == 4 * s, "nivel y cantidad " + (i + 1) + " " + w + "x" + d);
                check(top.area() == (long) w * d, "area efectiva");
            }
        }
        // any build order works (shuffled)
        for (int s : sg) {
            List<CPos> ring = ring(0, 0, 32 * s, 32 * s, s);
            for (int seed = 0; seed < 20; seed++) {
                java.util.Collections.shuffle(ring, new java.util.Random(seed));
                PerimeterRegistry r = new PerimeterRegistry();
                addAll(r, ring);
                check(r.all().size() == 1 && active(r) == 1 && r.all().iterator().next().segs() == s, "orden aleatorio s=" + s + " seed " + seed + " perimetros=" + r.all().size());
            }
        }
    }

    // 6-7: incomplete / wrong distributions are rejected
    static void incompleteAndWrong() {
        for (int s : new int[]{1, 2, 4, 8}) {
            List<CPos> ring = ring(0, 0, 32 * s, 32 * s, s);
            for (int skip = 0; skip < ring.size(); skip++) {
                PerimeterRegistry r = new PerimeterRegistry();
                for (int i = 0; i < ring.size(); i++) if (i != skip) r.add(ring.get(i));
                // incomplete: nothing active, except the degenerate case where the remaining crystals themselves form a smaller valid perimeter (none here)
                check(active(r) == 0, "incompleto s=" + s + " sin el punto " + skip + " activo=" + active(r));
            }
            // a midpoint (or any non-corner) displaced 2 blocks -> rejected; displaced into the line direction only
            if (s > 1) {
                PerimeterRegistry r = new PerimeterRegistry();
                for (int i = 0; i < ring.size(); i++) { CPos c = ring.get(i); if (i == 1) c = new CPos(c.x() + 3, c.y(), c.z()); r.add(c); }
                check(active(r) == 0, "punto intermedio corrido 3 bloques rechazado s=" + s);
                PerimeterRegistry r2 = new PerimeterRegistry();
                for (int i = 0; i < ring.size(); i++) { CPos c = ring.get(i); if (i == 1) c = new CPos(c.x(), c.y(), c.z() + 1); r2.add(c); }
                check(active(r2) == 0, "punto intermedio fuera de la linea s=" + s);
            }
            // corner off line -> no rectangle
            PerimeterRegistry r3 = new PerimeterRegistry();
            for (int i = 0; i < ring.size(); i++) { CPos c = ring.get(i); if (i == 0) c = new CPos(c.x() - 1, c.y(), c.z()); r3.add(c); }
            check(active(r3) == 0, "esquina desalineada s=" + s);
        }
        // unrelated groups: 4 loose crystals not forming a rectangle, plus clusters far apart
        PerimeterRegistry r = new PerimeterRegistry();
        r.add(new CPos(0, 64, 0)); r.add(new CPos(20, 64, 5)); r.add(new CPos(40, 64, 40)); r.add(new CPos(7, 64, 33));
        check(active(r) == 0, "cuatro cristales sueltos no activan");
        // two L-shapes of different groups far apart never combine
        PerimeterRegistry r2 = new PerimeterRegistry();
        r2.add(new CPos(0, 64, 0)); r2.add(new CPos(32, 64, 0)); r2.add(new CPos(0, 64, 32));
        r2.add(new CPos(500, 64, 500)); r2.add(new CPos(532, 64, 500));
        check(active(r2) == 0, "grupos sin relacion");
        r2.add(new CPos(32, 64, 32));
        check(active(r2) == 1 && r2.all().size() == 1, "el cuarto cristal correcto cierra el nivel 1");
        // crystals too close together (below MIN_SEGMENT) do not count
        PerimeterRegistry r3 = new PerimeterRegistry();
        addAll(r3, ring(0, 0, 3, 3, 1));
        check(active(r3) == 0, "cuadrado minusculo rechazado");
        // wrong crystal count: level 2 pattern with an extra crystal elsewhere still valid, but with a missing midpoint is not
        PerimeterRegistry r4 = new PerimeterRegistry();
        addAll(r4, ring(0, 0, 64, 64, 2));
        r4.add(new CPos(10, 64, 0));    // stray on the line
        check(active(r4) == 1, "cristal sobrante en la linea no rompe un perimetro completo");
    }

    // 8: maximum distance between consecutive crystals
    static void distances() {
        for (int s : new int[]{1, 2, 4, 8}) {
            PerimeterRegistry ok = new PerimeterRegistry();
            addAll(ok, ring(0, 0, 32 * s, 32 * s, s));
            check(active(ok) == 1, "32 por tramo OK s=" + s);
            PerimeterRegistry bad = new PerimeterRegistry();
            addAll(bad, ring(0, 0, 32 * s + 2 * s + 2, 32 * s, s));
            check(active(bad) == 0, "mas de 32 por tramo rechazado s=" + s);
        }
        // a level-1 rectangle of 40x40 cannot be a level-2 by skipping midpoints: 40 > 32
        PerimeterRegistry r = new PerimeterRegistry();
        addAll(r, ring(0, 0, 40, 40, 1));
        check(active(r) == 0, "nivel 1 de 40x40 supera la distancia");
        // terrain: 20 blocks of height difference between neighbours is tolerated, 40 is not
        PerimeterRegistry t = new PerimeterRegistry();
        List<CPos> ring = ring(0, 0, 32, 32, 1);
        t.add(ring.get(0)); t.add(new CPos(32, 64 + 20, 0)); t.add(ring.get(2)); t.add(ring.get(3));
        check(active(t) == 1, "desnivel moderado tolerado");
        PerimeterRegistry t2 = new PerimeterRegistry();
        t2.add(ring.get(0)); t2.add(new CPos(32, 64 + 40, 0)); t2.add(ring.get(2)); t2.add(ring.get(3));
        check(active(t2) == 0, "desnivel enorme rechazado");
    }

    // 9: interior protected, exterior not
    static void protectionArea() {
        PerimeterRegistry r = new PerimeterRegistry();
        addAll(r, ring(100, 200, 164, 240, 2));
        check(r.isProtected(130, 220) && r.isProtected(100, 200) && r.isProtected(164, 240), "interior y borde protegidos");
        check(!r.isProtected(99, 220) && !r.isProtected(165, 220) && !r.isProtected(130, 199) && !r.isProtected(130, 241), "exterior no protegido");
        check(!r.isProtected(-5000, 33), "lejos no protegido");
        check(r.activeNear(98, 220, 5).size() == 1 && r.activeNear(90, 220, 5).isEmpty(), "activeNear respeta el margen");
        // no radius: a point near the center of the bbox diagonal corner outside the rectangle but inside a circle is NOT protected
        check(!r.isProtected(100 - 3, 200 - 3), "sin radio circular");
    }

    // 12-13: break one crystal -> inactive; others stay; repair -> active
    static void breakRepair() {
        for (int s : new int[]{1, 2, 4, 8}) {
            List<CPos> ring = ring(0, 0, 32 * s, 32 * s, s);
            for (int i = 0; i < ring.size(); i++) {
                PerimeterRegistry r = new PerimeterRegistry();
                addAll(r, ring);
                int before = r.crystalCount();
                List<Change> ch = r.remove(ring.get(i));
                check(has(ch, Kind.DEACTIVATED), "romper punto " + i + " desactiva s=" + s);
                check(active(r) == 0 && !r.isProtected(5, 5), "inactivo tras romper s=" + s + " i=" + i);
                check(r.crystalCount() == before - 1, "los demas cristales siguen");
                List<Change> rep = r.add(ring.get(i));
                check(has(rep, Kind.ACTIVATED) && active(r) == 1 && r.all().size() == 1, "reparar reactiva s=" + s + " i=" + i);
            }
        }
        // wrong repair (misplaced) leaves it inactive until fixed
        List<CPos> ring = ring(0, 0, 64, 64, 2);
        PerimeterRegistry r = new PerimeterRegistry();
        addAll(r, ring);
        r.remove(ring.get(1));
        r.add(new CPos(ring.get(1).x() + 5, ring.get(1).y(), ring.get(1).z()));
        check(active(r) == 0, "reparacion mal colocada no activa");
        r.add(ring.get(1));
        check(active(r) == 1, "colocar bien el punto activa");
        // removing all crystals deletes the record
        for (CPos c : ring) r.remove(c);
        check(r.all().isEmpty() && r.crystalCount() == 1, "sin cristales no quedan registros (queda el suelto)");
    }

    // 14: several perimeters, overlapping, independent
    static void multiple() {
        PerimeterRegistry r = new PerimeterRegistry();
        List<CPos> a = ring(0, 0, 64, 64, 2), b = ring(1000, 1000, 1032, 1032, 1), c = ring(40, 40, 104, 104, 2); // c overlaps a
        addAll(r, a); addAll(r, b); addAll(r, c);
        check(r.all().size() == 3 && active(r) == 3, "tres perimetros (uno superpuesto) -> " + r.all().size());
        check(r.isProtected(50, 50), "zona superpuesta protegida");
        r.remove(a.get(2));   // break a corner of A
        check(active(r) == 2 && r.isProtected(80, 80) && r.isProtected(1010, 1010), "romper A no afecta a B ni C");
        check(r.isProtected(50, 50), "la zona superpuesta sigue protegida por C");
        check(!r.isProtected(10, 10), "lo exclusivo de A queda sin proteccion");
        r.remove(c.get(0));
        check(active(r) == 1 && !r.isProtected(50, 50), "al romper C tambien se apaga la zona comun");
        r.add(a.get(2)); r.add(c.get(0));
        check(active(r) == 3, "reparaciones independientes");
        // adjacent villages sharing a street: second perimeter uses its own crystals one block apart
        PerimeterRegistry s = new PerimeterRegistry();
        addAll(s, ring(0, 0, 32, 32, 1)); addAll(s, ring(33, 0, 65, 32, 1));
        check(active(s) == 2, "aldeas vecinas con cristales contiguos");
        // crossing rectangles
        PerimeterRegistry x = new PerimeterRegistry();
        addAll(x, ring(0, 20, 96, 52, 4)); addAll(x, ring(32, 0, 64, 64, 2));
        check(active(x) == 2, "rectangulos que se cruzan: " + active(x));
    }

    // the 8-crystal perimeter must not leave half-perimeters active when one crystal is broken
    static void halvesNeverActivate() {
        List<CPos> ring = ring(0, 0, 64, 32, 2);   // corners + 4 midpoints
        PerimeterRegistry r = new PerimeterRegistry();
        addAll(r, ring);
        check(active(r) == 1 && r.all().iterator().next().level() == 2, "nivel 2 completo");
        r.remove(ring.get(2));   // NE... a corner
        check(active(r) == 0 && !r.isProtected(5, 5) && !r.isProtected(60, 5), "al romper una esquina no queda ninguna mitad activa");
        r.remove(ring.get(1));   // also a midpoint
        check(active(r) == 0, "dos faltantes siguen inactivos");
        // building order that passes through a half rectangle: C1,C4,Mn,Ms first, then the rest -> final structure is the level-2 one
        PerimeterRegistry o = new PerimeterRegistry();
        CPos nw = ring.get(0), mn = ring.get(1), ne = ring.get(2), me = ring.get(3), se = ring.get(4), ms = ring.get(5), sw = ring.get(6), mw = ring.get(7);
        // ring: 0 NW,1 N-mid,2 NE,3 E-mid,4 SE,5 S-mid,6 SW,7 W-mid  (s=2: indices side*2+k)
        o.add(nw); o.add(sw); o.add(mn); o.add(ms);
        check(active(o) == 0 || o.all().size() == 1, "mitad accidental: como maximo un perimetro");
        o.add(ne); o.add(se); o.add(me); o.add(mw);
        check(o.all().size() == 1 && active(o) == 1 && o.all().iterator().next().segs() == 2 && o.all().iterator().next().width() == 64, "la mitad se absorbe en el perimetro completo: " + o.all().size());
    }

    // upgrades keep the same record; shrinking only when extras were removed
    static void upgradeDowngrade() {
        PerimeterRegistry r = new PerimeterRegistry();
        List<CPos> l1 = ring(0, 0, 64, 64, 1 /* too long for level 1 */);
        addAll(r, l1);
        check(active(r) == 0, "64x64 no cabe en nivel 1");
        PerimeterRegistry u = new PerimeterRegistry();
        addAll(u, ring(0, 0, 32, 32, 1));
        java.util.UUID id = u.all().iterator().next().id;
        for (CPos c : ring(0, 0, 32, 32, 2)) u.add(c);
        check(u.all().size() == 1 && u.all().iterator().next().id.equals(id) && u.all().iterator().next().segs() == 2, "nivel 1 -> 2 misma identidad");
        for (CPos c : ring(0, 0, 32, 32, 4)) u.add(c);
        check(u.all().iterator().next().segs() == 4 && u.all().iterator().next().level() == 3 && active(u) == 1, "nivel 2 -> 3");
        // during the upgrade the lower level stays active (strays ignored)
        PerimeterRegistry p = new PerimeterRegistry();
        addAll(p, ring(0, 0, 64, 64, 2));
        List<CPos> l3 = ring(0, 0, 64, 64, 4);
        int n = 0;
        for (CPos c : l3) { p.add(c); n++; if (p.crystalCount() < 16) check(active(p) == 1 && p.all().iterator().next().segs() == 2, "mejora en curso mantiene nivel 2 (" + p.crystalCount() + ")"); }
        check(p.all().iterator().next().segs() == 4, "mejora completa -> nivel 3");
        // breaking one of the NEW crystals of a level 3 must deactivate (not fall back to level 2)
        CPos extra = null; for (CPos c : l3) if (!ring(0, 0, 64, 64, 2).contains(c)) { extra = c; break; }
        p.remove(extra);
        check(active(p) == 0, "romper un cristal nuevo del nivel 3 desactiva (no cae al nivel 2)");
        p.add(extra);
        check(active(p) == 1 && p.all().iterator().next().segs() == 4, "reparar vuelve al nivel 3");
        // intentional shrink: remove all new crystals
        for (CPos c : l3) if (!ring(0, 0, 64, 64, 2).contains(c)) p.remove(c);
        check(active(p) == 1 && p.all().iterator().next().segs() == 2, "quitar todos los extras reduce a nivel 2");
        // expansion to a new larger rectangle that reuses one old corner: old record absorbed, protection continues
        PerimeterRegistry e = new PerimeterRegistry();
        addAll(e, ring(0, 0, 32, 32, 1));
        e.remove(new CPos(32, 64 + (((32 / 4) + (0 / 4)) & 3), 0)); e.remove(ring(0, 0, 32, 32, 1).get(2)); e.remove(ring(0, 0, 32, 32, 1).get(3));
        List<CPos> big = ring(0, 0, 64, 64, 2);
        for (CPos c : big) if (!e.has(c)) e.add(c);
        check(e.all().size() == 1 && active(e) == 1 && e.all().iterator().next().segs() == 2, "ampliacion reutilizando la esquina: " + e.all().size());
    }

    // 15: persistence
    static void persistence() {
        Map<String, PerimeterRegistry> dims = new HashMap<>();
        PerimeterRegistry ow = new PerimeterRegistry(), ne = new PerimeterRegistry();
        List<CPos> a = ring(0, 0, 128, 128, 4), b = ring(500, 500, 532, 532, 1);
        addAll(ow, a); addAll(ow, b); ow.remove(b.get(2));   // one active (level 3), one broken (ghost)
        addAll(ne, ring(10, 10, 74, 74, 2));
        ow.add(new CPos(9999, 70, 9999));                    // loose crystal
        dims.put("minecraft:overworld", ow); dims.put("minecraft:the_nether", ne);
        String text = CrystalCodec.write(dims);
        Map<String, PerimeterRegistry> back = CrystalCodec.read(text);
        check(back != null && back.size() == 2, "se leen las dos dimensiones");
        PerimeterRegistry o2 = back.get("minecraft:overworld");
        check(o2.crystalCount() == ow.crystalCount() && o2.all().size() == 2, "cristales y perimetros conservados");
        int act = 0, lvl3 = 0; for (Perimeter p : o2.all()) { if (p.active()) act++; if (p.level() == 3) lvl3++; }
        check(act == 1 && lvl3 == 1, "estado de activacion y nivel conservados");
        check(o2.isProtected(60, 60) && !o2.isProtected(510, 510) && back.get("minecraft:the_nether").isProtected(40, 40), "proteccion tras reiniciar");
        o2.add(b.get(2));
        check(active(o2) == 2, "el fantasma se repara despues de reiniciar");
        check(CrystalCodec.write(back).equals(CrystalCodec.write(Map.of("minecraft:overworld", o2, "minecraft:the_nether", back.get("minecraft:the_nether")))), "escritura estable");
        // corrupt / duplicated data
        check(CrystalCodec.read("garbage") == null, "cabecera invalida -> null");
        String dup = text + text.substring(text.indexOf('\n') + 1);   // everything twice
        Map<String, PerimeterRegistry> d2 = CrystalCodec.read(dup);
        check(d2 != null && d2.get("minecraft:overworld").crystalCount() == ow.crystalCount() && d2.get("minecraft:overworld").all().size() == 2, "datos duplicados no se duplican");
        String bad = text.replace("P ", "P zz ") ;
        Map<String, PerimeterRegistry> d3 = CrystalCodec.read(bad);
        check(d3 != null && d3.get("minecraft:overworld").crystalCount() == ow.crystalCount(), "lineas rotas se omiten");
        // tampered flag: a record marked active but whose structure is incomplete is re-validated to inactive
        String tamper = text.replace("532 532 1 0 ", "532 532 1 1 ");
        Map<String, PerimeterRegistry> d4 = CrystalCodec.read(tamper);
        check(d4 != null && active(d4.get("minecraft:overworld")) == 1, "un perimetro incompleto marcado activo se desactiva al cargar");
    }

    // hard guard: nothing can walk in, sliding along the border works, leaving works
    static void hardGuard() {
        PerimeterRegistry r = new PerimeterRegistry();
        addAll(r, ring(0, 0, 64, 64, 2));
        List<Perimeter> near = new ArrayList<>(r.all());
        java.util.Random rnd = new java.util.Random(7);
        int entered = 0;
        for (int trial = 0; trial < 2000; trial++) {
            double x = -20 + rnd.nextDouble() * 104, z = -20 + rnd.nextDouble() * 104;
            if (x >= -0.01 && x <= 65.01 && z >= -0.01 && z <= 65.01) continue;
            double ang = rnd.nextDouble() * Math.PI * 2, sp = 0.05 + rnd.nextDouble() * 0.5;     // wolves ~0.4, knockback up to ~0.6
            for (int step = 0; step < 400; step++) {
                double wob = (rnd.nextDouble() - 0.5) * 0.4;
                double dx = Math.cos(ang + wob) * sp, dz = Math.sin(ang + wob) * sp;
                double[] m = PerimeterGeometry.clampMove(near, x, z, dx, dz, 0.35);
                x += m[0]; z += m[1];
                if (x >= 0 && x < 65 && z >= 0 && z < 65) { entered++; break; }
                if (Math.abs(x) > 400 || Math.abs(z) > 400) break;
            }
        }
        check(entered == 0, "ninguna Mabeast logra entrar caminando/empujada (" + entered + " intrusiones)");
        // heading straight at the west side: blocked, but not teleported or flung; sliding along it is allowed
        double[] b = PerimeterGeometry.clampMove(near, -1.0, 30.5, 0.4, 0, 0.35);
        check(b[0] <= 0.65 + 1e-9 && b[0] >= 0, "avanza solo hasta el borde: " + b[0]);
        double[] stop = PerimeterGeometry.clampMove(near, -0.35, 30.5, 0.4, 0.3, 0.35);
        check(stop[0] == 0 && stop[1] == 0.3, "pegada al borde: se desliza en paralelo: " + stop[0] + "," + stop[1]);
        double[] away = PerimeterGeometry.clampMove(near, -0.3, 30.5, -0.4, 0, 0.35);
        check(away[0] == -0.4, "alejarse siempre se permite");
        double[] inside = PerimeterGeometry.clampMove(near, 10, 30, -0.4, 0.2, 0.35);
        check(inside[0] == -0.4 && inside[1] == 0.2, "dentro puede moverse y salir libremente");
        check(PerimeterGeometry.clampMove(List.of(), -1, 1, 0.4, 0.4, 0.35)[0] == 0.4, "sin perimetros no cambia nada");
    }

    // 6.3-6.4: steering
    static void escapeGeometry() {
        PerimeterRegistry r = new PerimeterRegistry();
        addAll(r, ring(0, 0, 64, 64, 2));
        List<Perimeter> near = new ArrayList<>(r.all());
        check(PerimeterGeometry.escape(near, 200, 200, 5, 6) == null, "lejos: sin direccion");
        double[] in = PerimeterGeometry.escape(near, 10.5, 30.5, 5, 6);
        check(in != null && in[0] < 0 && Math.abs(in[1] - 30.5) < 1e-9, "dentro cerca del lado oeste: sale por el oeste");
        double[] in2 = PerimeterGeometry.escape(near, 32.5, 60.5, 5, 6);
        check(in2 != null && in2[1] > 65, "dentro cerca del lado sur: sale por el sur");
        double[] near1 = PerimeterGeometry.escape(near, -3.0, 30.5, 5, 6);
        check(near1 != null && near1[0] < -3.0, "fuera y cerca: se aleja");
        check(PerimeterGeometry.escape(near, -6.5, 30.5, 5, 6) == null, "fuera del margen: libre");
        double[] corner = PerimeterGeometry.escape(near, -2, -2, 5, 6);
        check(corner != null && corner[0] < -2 && corner[1] < -2, "esquina: diagonal hacia afuera");
        // exit target is truly outside the box
        for (int i = 0; i < 500; i++) {
            double x = -4 + Math.random() * 72, z = -4 + Math.random() * 72;
            double[] e = PerimeterGeometry.escape(near, x, z, 5, 6);
            if (e != null) check(e[0] < 0 || e[0] >= 65 || e[1] < 0 || e[1] >= 65, "destino fuera del perimetro " + x + "," + z);
        }
    }
}
