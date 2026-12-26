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
                case PLACES -> check(k.equals("garden") || regions.contains("\"" + k + "\"") || Files.isDirectory(data.resolve("structure/" + k)), "lugar sin respaldo: " + k);
                default -> check(false, "categoria sin verificacion: " + e.category());
            }
        }
        for (EncyclopediaCatalog.Entry e : EncyclopediaCatalog.of(EncyclopediaCatalog.Category.BESTIARY)) check(EncyclopediaSheets.of(e.id()) != null, "criatura sin ficha: " + e.id());
        for (var kv : EncyclopediaSheets.all().entrySet()) {
            check(EncyclopediaCatalog.find(kv.getKey()) != null, "ficha sin entrada: " + kv.getKey());
            check(kv.getValue().tabs().length == EncyclopediaSheets.TABS.size(), "pestanas " + kv.getKey());
            for (String t : kv.getValue().tabs()) check(t != null && t.length() > 10 && t.length() < 700, "texto de ficha fuera de rango " + kv.getKey());
            String m = kv.getValue().model(); if (m != null) check(lang.contains("\"entity.mzcheckpoint." + m + "\""), "modelo sin entidad: " + m);
        }
        check(EncyclopediaCatalog.find("bestiary/leviathan") != null && EncyclopediaCatalog.find("nope") == null, "find");
        System.out.println(bad == 0 ? "EncyclopediaSim: " + ok + " comprobaciones OK, 0 fallos" : "EncyclopediaSim: " + bad + " fallos");
        if (bad != 0) System.exit(1);
    }
}
