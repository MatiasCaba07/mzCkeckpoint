package com.mzcheckpoint.memory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Offline tests of the memory core (no Minecraft): the REAL classes of the mod.
 *   javac -d /tmp/mem src/main/java/com/mzcheckpoint/memory/{MemoryType,CycleResult,MemoryEntry,CycleRecord,MemoryBook,MemoryCodec,MemoryStore,MemoryKeys}.java tools/com/mzcheckpoint/memory/MemorySim.java
 *   java -cp /tmp/mem com.mzcheckpoint.memory.MemorySim
 */
public final class MemorySim {
    static int failures = 0, checks = 0;

    static void check(boolean ok, String what) {
        checks++;
        System.out.println((ok ? "  OK   " : "  FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("zcm");
        UUID id = UUID.randomUUID();
        MemoryStore store = new MemoryStore(tmp.resolve("memories"));

        System.out.println("Sin memorias / archivo inexistente");
        MemoryBook b = store.load(id);
        check(b.current() == null && b.deaths() == 0 && b.memories().isEmpty(), "libro vacio sin errores");
        check(b.endCycleByDeath(1, "overworld", 0, 64, 0, "fall") != null && b.deaths() == 1, "muerte sin ciclo abierto no se pierde");

        System.out.println("40 ciclos consecutivos (begin -> aprender -> morir -> guardar -> recargar cada 5)");
        b = new MemoryBook();
        long t = 1000;
        b.beginCycle(t, "minecraft:overworld", 0, 64, 0, false);
        Set<Integer> ids = new HashSet<>();
        int newMemSum = 0;
        for (int i = 1; i <= 40; i++) {
            if (b.learn(MemoryType.PLACE, "biome:plains", "Plains", "minecraft:overworld", i, 64, i, true)) newMemSum++;
            if (b.learn(MemoryType.PLACE, "biome:b" + (i % 7), "B", "minecraft:overworld", i, 64, i, true)) newMemSum++;
            b.recordEvent("ev" + (i % 3));
            b.recordEvent("ev" + (i % 3)); // duplicado en el mismo ciclo
            CycleRecord open = b.current();
            check(open != null && ids.add(open.id), "ciclo " + i + ": un unico ciclo abierto, id nuevo " + (open == null ? -1 : open.id));
            check(open.events.size() == 1, "ciclo " + i + ": evento duplicado no se repite");
            b.endCycleByDeath(t += 60000, "minecraft:overworld", i, 60, i, i % 2 == 0 ? "mob_attack" : "fall");
            check(b.current() == null, "ciclo " + i + ": cerrado tras la muerte");
            if (i % 5 == 0) {
                check(store.save(id, b), "ciclo " + i + ": guardado");
                String before = MemoryCodec.write(b);
                b = store.load(id);
                check(before.equals(MemoryCodec.write(b)), "ciclo " + i + ": recarga identica");
            }
            b.beginCycle(t += 5000, "minecraft:overworld", i, 64, i, true);
        }
        check(b.deaths() == 40, "40 muertes contadas (" + b.deaths() + ")");
        check(b.checkpointsUsed() == 40, "40 usos de checkpoint (" + b.checkpointsUsed() + ")");
        check(b.cyclesStarted() == 41, "41 ciclos iniciados (" + b.cyclesStarted() + ")");
        check(b.memoryCount(MemoryType.PLACE) == 8, "memorias de lugar sin duplicados: 8 (" + b.memoryCount(MemoryType.PLACE) + ")");
        check(b.memory(MemoryType.PLACE, "biome:plains").seen == 40, "'seen' refleja 40 reencuentros");
        check(b.memory(MemoryType.PLACE, "biome:plains").firstCycle == 1, "firstCycle conservado");
        check(newMemSum == 8, "learn() devolvio true solo 8 veces (" + newMemSum + ")");

        System.out.println("Persistencia al cerrar/abrir (instancia nueva de store)");
        store.save(id, b);
        MemoryBook re = new MemoryStore(tmp.resolve("memories")).load(id);
        check(MemoryCodec.write(b).equals(MemoryCodec.write(re)), "contenido identico tras reabrir");
        check(re.deaths() == 40 && re.current() != null && re.current().id == 41, "ciclo abierto 41 sobrevive al reinicio");

        System.out.println("Texto raro (tabuladores, saltos, unicode, barras)");
        MemoryBook w = new MemoryBook();
        w.beginCycle(1, "d\tim", 1, 2, 3, false);
        String weird = "a\tb\nc\\d\rñ☃ \\t literal";
        w.learn(MemoryType.EVENT, weird, weird, "x", 1, 2, 3, true);
        w.endCycleByDeath(2, "d", 1, 2, 3, weird);
        MemoryBook w2 = MemoryCodec.read(MemoryCodec.write(w));
        check(w2.memory(MemoryType.EVENT, weird) != null && w2.memory(MemoryType.EVENT, weird).label.equals(weird), "clave y etiqueta con caracteres raros intactas");
        check(w2.cycles().iterator().next().cause.equals(weird), "causa con caracteres raros intacta");

        System.out.println("Archivos danados");
        Path f = tmp.resolve("memories").resolve(id + ".zcm");
        Files.write(f, "basura total \u0000\u0001".getBytes(StandardCharsets.UTF_8));
        MemoryBook g = store.load(id);
        check(g.memories().isEmpty() && g.deaths() == 0, "basura -> libro vacio sin excepcion");
        check(Files.exists(tmp.resolve("memories").resolve(id + ".zcm.corrupt")), "el archivo danado se conserva como .corrupt");
        Files.write(f, new byte[0]);
        check(store.load(id).memories().isEmpty(), "archivo vacio -> libro vacio");
        String good = MemoryCodec.write(b);
        Files.write(f, good.substring(0, good.length() - 40).getBytes(StandardCharsets.UTF_8));
        MemoryBook half = store.load(id);
        check(half.deaths() == 40 && !half.memories().isEmpty(), "archivo truncado al final (corte a mitad de linea): se recupera lo que se pueda (muertes=" + half.deaths() + ", memorias=" + half.memories().size() + ")");
        String mangled = good.replace("\nm\tPLACE\tbiome:plains", "\nm\tPLACE").replace("c\t5\t", "c\tNaN\t");
        MemoryBook mg = MemoryCodec.read(mangled);
        check(mg != null && mg.memory(MemoryType.PLACE, "biome:b1") != null, "lineas rotas se saltan, el resto se conserva");
        long opens = mg.cycles().stream().filter(CycleRecord::isOpen).count();
        check(opens <= 1, "tras cargar nunca hay mas de un ciclo abierto (" + opens + ")");

        System.out.println("Limites (sin archivos infinitos)");
        MemoryBook big = new MemoryBook();
        big.beginCycle(0, "d", 0, 0, 0, false);
        for (int i = 0; i < 5000; i++) big.learn(MemoryType.PLACE, "k" + i, "k", "d", i, 0, i, true);
        check(big.memories().size() == MemoryBook.MAX_MEMORIES, "memorias limitadas a " + MemoryBook.MAX_MEMORIES);
        for (int i = 0; i < 500; i++) { big.endCycleByDeath(i, "d", 0, 0, 0, "x" + "y".repeat(500)); big.beginCycle(i, "d", 0, 0, 0, true); }
        check(big.cycles().size() <= MemoryBook.MAX_CYCLES + 0, "ciclos detallados limitados (" + big.cycles().size() + ")");
        check(big.deaths() == 500 && big.checkpointsUsed() == 500, "los totales no se pierden al recortar");
        for (int i = 0; i < 100; i++) big.recordEvent("e" + i);
        check(big.current().events.size() == MemoryBook.MAX_EVENTS_PER_CYCLE, "eventos por ciclo limitados");
        int size = MemoryCodec.write(big).getBytes(StandardCharsets.UTF_8).length;
        check(size < 200_000, "tamano maximo razonable: " + size + " bytes");
        check(big.cycles().iterator().next().cause.length() <= MemoryBook.MAX_STR, "cadenas recortadas");
        check(!big.learn(null, "x", "x", "d", 0, 0, 0, false) && !big.learn(MemoryType.PLACE, "", "x", "d", 0, 0, 0, false), "entradas invalidas ignoradas");

        System.out.println("Claves");
        check(MemoryKeys.cleanId("ResourceKey[minecraft:worldgen/biome / minecraft:dark_forest]").equals("minecraft:dark_forest"), "cleanId de ResourceKey");
        check(MemoryKeys.cleanId("minecraft:overworld").equals("minecraft:overworld"), "cleanId de id simple");
        check(MemoryKeys.label("minecraft:dark_forest").equals("Dark Forest"), "label legible");
        check(MemoryKeys.cleanId(null).isEmpty(), "cleanId(null)");

        System.out.println("\n" + checks + " comprobaciones, " + failures + " fallos");
        System.exit(failures == 0 ? 0 : 1);
    }
}
