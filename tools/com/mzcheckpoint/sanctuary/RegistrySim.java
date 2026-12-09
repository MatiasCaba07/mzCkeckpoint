package com.mzcheckpoint.sanctuary;

import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryCodec;
import com.mzcheckpoint.memory.MemoryType;
import com.mzcheckpoint.sanctuary.RegistryBook.Category;
import com.mzcheckpoint.sanctuary.RegistryBook.Row;
import com.mzcheckpoint.sanctuary.RegistryBook.Style;
import com.mzcheckpoint.sanctuary.RegistryPager.VLine;

/**
 * javac -d /tmp/r -sourcepath src/main/java tools/com/mzcheckpoint/sanctuary/RegistrySim.java
 * java -cp /tmp/r com.mzcheckpoint.sanctuary.RegistrySim
 */
public final class RegistrySim {
    static int failures = 0, checks = 0;
    static void check(boolean ok, String what) {
        checks++;
        System.out.println((ok ? "  OK   " : "  FAIL ") + what);
        if (!ok) failures++;
    }
    static final String DIM = "minecraft:overworld";

    static boolean has(List<Row> rows, String part) {
        for (Row r : rows) if (r.text().contains(part)) return true;
        return false;
    }
    static boolean hasStyle(List<Row> rows, Style st) {
        for (Row r : rows) if (r.style() == st) return true;
        return false;
    }
    static String all(List<Row> rows) {
        StringBuilder sb = new StringBuilder();
        for (Row r : rows) sb.append(r.text()).append('\n');
        return sb.toString();
    }

    static MemoryBook story() {
        MemoryBook b = new MemoryBook();
        b.beginCycle(0, DIM, 0, 64, 0, false);
        b.decide("villager_gift", "kind", "Fuiste amable");
        b.learn(MemoryType.PLACE, "dim:" + DIM, "Overworld", DIM, 0, 64, 0, true);
        b.learn(MemoryType.PLACE, "biome:minecraft:plains", "Plains", DIM, 1, 64, 1, true);
        b.endCycleByDeath(90_000, DIM, 40, 70, 40, "fall");
        b.learn(MemoryType.DEATH, "fall", "Fall", DIM, 40, 70, 40, true);
        b.learn(MemoryType.PLACE, "pos:" + DIM + ":0:0", null, DIM, 40, 70, 40, true);
        b.addScent(120);
        b.beginCycle(100_000, DIM, 0, 64, 0, true);
        b.decide("villager_gift", "threat", "Los amenazaste");
        b.recordEvent("witch:whisper");
        b.learn(MemoryType.EVENT, "witch:whisper", "Un susurro sin dueno", DIM, 3, 64, 3, true);
        b.learn(MemoryType.EVENT, "secret:both:villager_gift", "Conoces ambos destinos", "", 0, 0, 0, false);
        b.endCycleByDeath(160_000, DIM, 5, 64, 5, "mob");
        b.learn(MemoryType.CREATURE, "minecraft:zombie", "Zombie", DIM, 5, 64, 5, true);
        b.addScent(480);
        b.beginCycle(200_000, DIM, 0, 64, 0, true);
        return b;
    }

    public static void main(String[] a) {
        System.out.println("Libro vacio y nulo en todas las categorias");
        for (Category c : Category.values()) {
            List<Row> n = RegistryBook.rows(c, null);
            check(n.size() >= 3 && n.get(0).style() == Style.TITLE && n.get(0).text().equals(c.title), c + ": con snapshot nulo hay titulo");
            List<Row> e = RegistryBook.rows(c, SanctuaryModel.build(new MemoryBook()));
            check(e.size() >= 4, c + ": libro nuevo no falla");
        }
        SanctuarySnapshot empty = SanctuaryModel.build(new MemoryBook());
        check(has(RegistryBook.rows(Category.DEATHS, empty), "Todavía no has muerto"), "Muertes vacio: no inventa muertes");
        check(has(RegistryBook.rows(Category.DECISIONS, empty), "Aún no has tomado"), "Decisiones vacio: lo dice");
        check(has(RegistryBook.rows(Category.SECRETS, empty), "ningún secreto"), "Secretos vacio: lo dice");
        check(has(RegistryBook.rows(Category.PLACES, empty), "ningún lugar"), "Lugares vacio: lo dice");
        check(has(RegistryBook.rows(Category.WITCH, empty), "aún no se ha manifestado"), "Bruja nivel 0 sin eventos: lo dice");
        check(!hasStyle(RegistryBook.rows(Category.DIVERGENCES, empty), Style.GRID), "Divergencias sin ciclos: sin cuadricula");

        System.out.println("Historia real");
        MemoryBook b = story();
        SanctuarySnapshot s = SanctuarySnapshot.decode(SanctuaryModel.build(b).encode());
        List<Row> cy = RegistryBook.rows(Category.CYCLES, s);
        check(has(cy, "Ciclo actual: 3") && has(cy, "Muertes: 2"), "Ciclos: totales reales");
        int nodes = 0; for (Row r : cy) if (r.style() == Style.CYCLE) nodes++;
        check(nodes == 3, "Ciclos: un nodo por ciclo (3)");
        int firstCycleRow = -1; for (int i = 0; i < cy.size(); i++) if (cy.get(i).style() == Style.CYCLE) { firstCycleRow = i; break; }
        check(cy.get(firstCycleRow).text().equals("Ciclo 3") && cy.get(firstCycleRow).tag() == 1, "Ciclos: el mas reciente primero y abierto (tag 1)");
        boolean alt = false; for (Row r : cy) if (r.style() == Style.CYCLE && r.text().equals("Ciclo 2") && r.tag() == 2) alt = true;
        check(alt, "Ciclos: el ciclo 2 es linea alternativa (tag 2)");

        List<Row> de = RegistryBook.rows(Category.DEATHS, s);
        check(has(de, "Caída - 1 vez") && has(de, "Ataque de una criatura"), "Muertes: causas en español");
        check(has(de, "Ciclo 1: Caída") && has(de, "Ciclo 2: Ataque de una criatura"), "Muertes: cronologia");
        check(!has(de, "Ciclo 3:"), "Muertes: el ciclo abierto no cuenta como muerte");

        List<Row> me = RegistryBook.rows(Category.MEMORIES, s);
        check(has(me, "Zombie") && !has(me, "susurro") && !has(me, "Conoces ambos"), "Recuerdos: criaturas, sin secretos ni Bruja");

        List<Row> dc = RegistryBook.rows(Category.DECISIONS, s);
        check(has(dc, "Ciclo 1: Los aldeanos - Fuiste amable") && has(dc, "Ciclo 2: Los aldeanos - Los amenazaste (distinto)"), "Decisiones: registro con (distinto)");
        check(!has(dc, "Los animales"), "Decisiones: no lista puntos nunca decididos");

        List<Row> dv = RegistryBook.rows(Category.DIVERGENCES, s);
        check(has(dv, "Divergencias: 1"), "Divergencias: total real");
        check(has(dv, "antes: Fuiste amable - ahora: Los amenazaste"), "Divergencias: antes/ahora");
        int grids = 0; for (Row r : dv) if (r.style() == Style.GRID) grids++;
        check(grids == 3, "Divergencias: una cuadricula por punto (3)");
        check(has(dv, "???"), "Divergencias: destinos no vividos son ???");

        List<Row> se = RegistryBook.rows(Category.SECRETS, s);
        check(has(se, "Conoces ambos destinos") && has(se, "Viste: Fuiste amable y Los amenazaste"), "Secretos: el desbloqueado");
        int locked = 0; for (Row r : se) if (r.text().startsWith("???")) locked++;
        check(locked == 2, "Secretos: 2 destinos aun ocultos, sin revelar cuales");
        check(!has(se, "Los animales") && !has(se, "Eco de tu muerte"), "Secretos: no filtra nombres de los no descubiertos");

        List<Row> pl = RegistryBook.rows(Category.PLACES, s);
        check(has(pl, "Overworld") && has(pl, "Plains") && has(pl, "Donde caíste"), "Lugares: dimension, bioma y lugar de muerte");
        check(!has(pl, "pos:"), "Lugares: la clave interna no se muestra");

        List<Row> wi = RegistryBook.rows(Category.WITCH, s);
        check(has(wi, "Nivel 2 de 4"), "Bruja: olor 600 -> nivel 2");
        check(has(wi, "Oíste un susurro") && hasStyle(wi, Style.METER), "Bruja: eventos reales y medidor");
        String meter = null; for (Row r : wi) if (r.style() == Style.METER) meter = r.text();
        check("600".equals(meter), "Bruja: medidor = olor real (" + meter + ")");

        System.out.println("Solo lectura");
        String before = MemoryCodec.write(b);
        long d0 = b.deaths(), c0 = b.cyclesStarted(), v0 = b.divergences();
        int sc0 = b.scent(); boolean dirty0 = b.isDirty();
        for (int i = 0; i < 5; i++) {
            SanctuarySnapshot x = SanctuaryModel.build(b);
            for (Category c : Category.values()) RegistryBook.rows(c, x);
        }
        check(MemoryCodec.write(b).equals(before), "consultar 5 veces no cambia el libro guardado");
        check(b.deaths() == d0 && b.cyclesStarted() == c0 && b.divergences() == v0 && b.scent() == sc0, "totales y olor intactos");
        check(b.isDirty() == dirty0, "consultar no marca el libro como modificado");

        System.out.println("Persistencia: guardar, recargar, mismo registro");
        MemoryBook re = MemoryCodec.read(MemoryCodec.write(b));
        SanctuarySnapshot s2 = SanctuaryModel.build(re);
        boolean same = true;
        for (Category c : Category.values()) if (!RegistryBook.rows(c, s2).equals(RegistryBook.rows(c, SanctuaryModel.build(b)))) same = false;
        check(same, "las 8 categorias son identicas tras guardar y recargar");

        System.out.println("Texto hostil");
        MemoryBook h = new MemoryBook();
        h.beginCycle(0, DIM, 0, 0, 0, false);
        h.learn(MemoryType.CREATURE, "x", "con\ttab y <§c>codigos", DIM, 1, 2, 3, true);
        h.learn(MemoryType.PLACE, "pos:weird", null, null, 0, 0, 0, true);
        h.endCycleByDeath(1000, null, 0, 0, 0, null);
        boolean ok = true;
        try { for (Category c : Category.values()) RegistryBook.rows(c, SanctuaryModel.build(h)); } catch (Throwable t) { ok = false; System.out.println(t); }
        check(ok, "campos nulos o raros no lanzan excepcion");
        check(RegistryBook.causeLabel(null).equals("Causa desconocida") && RegistryBook.causeLabel("").equals("Causa desconocida"), "causa vacia");
        check(RegistryBook.causeLabel("some_modded_cause").equals("Some Modded Cause"), "causa desconocida -> etiqueta legible");

        System.out.println("Paginacion");
        java.util.function.ToIntFunction<String> w6 = t -> t.length() * 6;
        List<String> wr = RegistryPager.wrap("uno dos tres cuatro cinco seis siete", 60, w6);
        boolean fits = true; for (String l : wr) if (w6.applyAsInt(l) > 60) fits = false;
        check(fits && String.join(" ", wr).equals("uno dos tres cuatro cinco seis siete"), "wrap: nada se pierde y todo cabe (" + wr.size() + " lineas)");
        List<String> lw = RegistryPager.wrap("a" + "b".repeat(50) + " fin", 60, w6);
        boolean lfits = true; for (String l : lw) if (w6.applyAsInt(l) > 60) lfits = false;
        check(lfits && String.join("", lw).replace(" ", "").equals("a" + "b".repeat(50) + "fin"), "wrap: palabra larguisima se corta sin perder letras");
        check(RegistryPager.wrap("", 60, w6).equals(List.of("")) && RegistryPager.wrap(null, 60, w6).size() == 1, "wrap: vacio y nulo");
        check(RegistryPager.wrap("abc", 1, w6).size() >= 1, "wrap: ancho minimo no entra en bucle");

        for (Category c : Category.values()) {
            for (int cap : new int[] {3, 8, 20}) {
                for (int pw : new int[] {60, 150, 400}) {
                    List<List<VLine>> pages = RegistryPager.paginate(RegistryBook.rows(c, s), cap, pw, w6);
                    boolean good = !pages.isEmpty();
                    for (List<VLine> p : pages) {
                        if (p.size() > cap || p.isEmpty()) good = false;
                        if (!p.isEmpty() && p.get(0).style() == Style.GAP) good = false;
                        if (!p.isEmpty() && (p.get(p.size() - 1).style() == Style.HEAD || p.get(p.size() - 1).style() == Style.CYCLE) && cap >= 3) good = false;
                    }
                    if (!good) check(false, c + " cap " + cap + " ancho " + pw + ": paginas validas");
                }
            }
        }
        check(true, "8 categorias x 3 alturas x 3 anchos: paginas no vacias, sin exceder, sin hueco arriba, sin titulo huerfano");

        // nothing lost: every row's text appears in the pages
        List<Row> rows = RegistryBook.rows(Category.CYCLES, s);
        List<List<VLine>> pages = RegistryPager.paginate(rows, 10, 150, w6);
        int cyclesSeen = 0; for (List<VLine> p : pages) for (VLine l : p) if (l.style() == Style.CYCLE) cyclesSeen++;
        check(cyclesSeen == 3, "paginar no pierde ciclos");
        int pageOfNode = 0; for (List<VLine> p : pages) for (VLine l : p) if (l.style() == Style.CYCLE && l.spine()) pageOfNode++;
        check(pageOfNode == 3, "los nodos conservan la marca de columna vertebral");

        // big book
        MemoryBook big = new MemoryBook();
        for (int i = 0; i < 130; i++) {
            big.beginCycle(i * 1000L, DIM, 0, 64, 0, i > 0);
            big.decide("wild_animal", i % 2 == 0 ? "hunt" : "nurture", "x");
            for (int j = 0; j < 6; j++) big.learn(MemoryType.PLACE, "p" + i + "_" + j, "Lugar " + i + " " + j, DIM, i, j, 0, true);
            big.endCycleByDeath(i * 1000L + 500, DIM, 0, 0, 0, "fall");
        }
        SanctuarySnapshot bs = SanctuaryModel.build(big);
        long t0 = System.nanoTime();
        int totalPages = 0;
        for (Category c : Category.values()) totalPages += RegistryPager.paginate(RegistryBook.rows(c, bs), 20, 150, w6).size();
        long ms = (System.nanoTime() - t0) / 1_000_000;
        check(totalPages > 8 && ms < 500, "libro lleno: " + totalPages + " paginas en " + ms + " ms");

        System.out.println(checks + " comprobaciones, " + failures + " fallos");
        if (failures > 0) System.exit(1);
    }
}
