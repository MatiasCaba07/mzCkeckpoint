package com.mzcheckpoint.encyclopedia;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** Pure checks of the Encyclopedia catalogue: unique ids, and every entry points at something that really exists in the project resources. */
public final class EncyclopediaSim {
    static int ok = 0, bad = 0;
    static void check(boolean c, String m) { if (c) ok++; else { bad++; System.out.println("FALLO: " + m); } }

    public static void main(String[] a) throws Exception {
        Path res = Path.of("src/main/resources"), data = res.resolve("data/mzcheckpoint"), assets = res.resolve("assets/mzcheckpoint");
        String lang = Files.readString(assets.resolve("lang/es_es.json"), StandardCharsets.UTF_8);
        String regions = Files.readString(data.resolve("regions/regions.json"), StandardCharsets.UTF_8);
        Set<String> seen = new HashSet<>();
        check(!EncyclopediaCatalog.ALL.isEmpty(), "catalogo vacio");
        for (EncyclopediaCatalog.Entry e : EncyclopediaCatalog.ALL) {
            check(seen.add(e.id()), "id duplicado " + e.id());
            check(!e.name().isBlank(), "nombre vacio " + e.id());
            String k = e.id().substring(e.id().indexOf('/') + 1);
            switch (e.category()) {
                case BESTIARY -> check(lang.contains("\"entity.mzcheckpoint." + k + "\""), "entidad sin nombre en lang: " + k);
                case ITEMS -> check(Files.exists(assets.resolve("items/" + k + ".json")), "item sin definicion: " + k);
                case CRAFTING -> check(Files.exists(data.resolve("recipe/" + k + ".json")), "receta inexistente: " + k);
                case PLACES -> check(k.equals("garden") || k.equals("lifaus") || k.equals("sanctuary") || regions.contains("\"" + k + "\"") || Files.isDirectory(data.resolve("structure/" + k)), "lugar sin respaldo: " + k);
                case MAGIC, HISTORY -> check(EncyclopediaSheets.of(e.id()) != null, "ficha de sistema ausente: " + e.id());
                default -> check(false, "categoria sin verificacion: " + e.category());
            }
        }
        for (EncyclopediaCatalog.Entry e : EncyclopediaCatalog.of(EncyclopediaCatalog.Category.BESTIARY)) check(EncyclopediaSheets.of(e.id()) != null, "criatura sin ficha: " + e.id());
        for (EncyclopediaCatalog.Entry e : EncyclopediaCatalog.ALL) if (true) check(EncyclopediaSheets.of(e.id()) != null, "entrada sin ficha: " + e.id());
        for (var kv : EncyclopediaSheets.all().entrySet()) {
            String k0 = kv.getKey(); String m0 = kv.getValue().model();
            if (k0.startsWith("magic/") || k0.startsWith("history/")) check(m0 != null && m0.matches("[0-9A-F]{6}:[0-9]+"), "emblema " + k0);
            if (k0.startsWith("place/") && m0 != null) check(m0.matches("[0-9]+x[0-9]+"), "tamano de lugar " + k0);
            if (k0.startsWith("item/") || k0.startsWith("recipe/")) check(m0 != null && Files.exists(assets.resolve("items/" + m0 + ".json")), "ficha de objeto sin item: " + k0);
            check(kv.getValue().tabNames().size() == kv.getValue().tabs().length, "nombres de pestana " + k0);
            check(EncyclopediaCatalog.find(kv.getKey()) != null, "ficha sin entrada: " + kv.getKey());
            for (String t : kv.getValue().tabs()) check(t != null && t.length() > 10 && t.length() < 700, "texto de ficha fuera de rango " + kv.getKey());
            String m = kv.getValue().model(); if (m != null && k0.startsWith("bestiary/")) check(lang.contains("\"entity.mzcheckpoint." + m + "\""), "modelo sin entidad: " + m);
        }
        for (String own : new String[] {"encyclopedia"}) {                                                          // the book item itself: definition, model, texture and name
            check(Files.exists(assets.resolve("items/" + own + ".json")), "item sin definicion: " + own);
            check(Files.exists(assets.resolve("models/item/" + own + ".json")), "item sin modelo: " + own);
            check(Files.exists(assets.resolve("textures/item/" + own + "_book.png")), "item sin textura: " + own);
            check(lang.contains("\"item.mzcheckpoint." + own + "\""), "item sin nombre: " + own);
        }
        check(EncyclopediaCatalog.find("bestiary/leviathan") != null && EncyclopediaCatalog.find("nope") == null, "find");
        System.out.println(bad == 0 ? "EncyclopediaSim: " + ok + " comprobaciones OK, 0 fallos" : "EncyclopediaSim: " + bad + " fallos");
        if (bad != 0) System.exit(1);
    }
}
