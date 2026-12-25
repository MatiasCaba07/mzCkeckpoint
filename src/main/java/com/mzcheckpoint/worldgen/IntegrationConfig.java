package com.mzcheckpoint.worldgen;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * config/mzcheckpoint-mundo.properties (no Minecraft classes). Every number is clamped; a bad or missing value falls back to its default.
 * Read once at launch. Distances and biomes only matter when a region is looked for: sites already saved in a world never move.
 */
public record IntegrationConfig(boolean keepOut, int keepOutMargin, Set<String> keepOutExceptions, int minDistance, int maxDistance, int separation,
                                Map<String, Set<String>> extraBiomes, Map<String, Set<String>> removedBiomes) {
    public static final String FILE = "mzcheckpoint-mundo.properties";

    private static volatile IntegrationConfig current = parse("");
    public static IntegrationConfig get() { return current; }

    /** Writes the default file when it is missing, then applies what it says. A file that cannot be read leaves the defaults. */
    public static void load(Path configDir) {
        Path f = configDir.resolve(FILE);
        try {
            if (!Files.isRegularFile(f)) { Files.createDirectories(configDir); Files.writeString(f, defaultText()); }
            apply(parse(Files.readString(f)));
        } catch (IOException e) { System.out.println("[mzcheckpoint] no se pudo leer " + f + ", se usan los valores por defecto: " + e); }
    }

    static void apply(IntegrationConfig c) {
        current = c;
        RegionPlanner.distances(c.minDistance, c.maxDistance, c.separation);
    }

    /** Never throws. */
    public static IntegrationConfig parse(String text) {
        Properties p = new Properties();
        try { p.load(new StringReader(text)); } catch (Exception ignored) { }
        Map<String, Set<String>> extra = new HashMap<>(), removed = new HashMap<>();
        for (String k : p.stringPropertyNames()) {
            if (k.startsWith("biomesExtra.")) extra.put(k.substring(12), names(p.getProperty(k), true));
            if (k.startsWith("biomesQuitar.")) removed.put(k.substring(13), names(p.getProperty(k), true));
        }
        return new IntegrationConfig(!p.getProperty("protegerRegiones", "true").trim().equalsIgnoreCase("false"),
            num(p, "margenProteccion", 128, 0, 512), names(p.getProperty("modsSinBloqueo", ""), false),
            num(p, "distanciaMinima", 1500, 500, 4000), num(p, "distanciaMaxima", 10000, 6000, 15000), num(p, "separacionRegiones", 256, 64, 2000), extra, removed);
    }

    /** Comma separated list; with {@code path} the namespace is dropped, because the region rules compare biome names without it. */
    private static Set<String> names(String v, boolean path) {
        Set<String> out = new HashSet<>();
        for (String s : v.split(",")) {
            String t = s.trim();
            if (path) t = t.substring(t.indexOf(':') + 1);
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    private static int num(Properties p, String k, int def, int lo, int hi) {
        try { return Math.max(lo, Math.min(hi, Integer.parseInt(p.getProperty(k, "").trim()))); } catch (NumberFormatException e) { return def; }
    }

    public static String defaultText() {
        return """
            # Integracion de ZeroCheckpoint con el mundo. Reinicia el juego despues de cambiar algo.
            # Impide que pueblos y otras estructuras de superficie ajenas nazcan sobre las regiones.
            protegerRegiones=true
            # Bloques libres alrededor de cada construccion (0 a 512). Solo afecta chunks sin generar.
            margenProteccion=128
            # Mods cuyas estructuras NO se bloquean, separados por coma (ejemplo: ctov,t_and_t).
            modsSinBloqueo=

            # Solo para regiones que todavia no tienen sitio; las ya ubicadas no se mueven.
            distanciaMinima=1500
            distanciaMaxima=10000
            separacionRegiones=256

            # Biomas extra o quitados por construccion. Los oceanos, picos, montanas, badlands y zonas heladas se rechazan siempre.
            # Construcciones: royal_capital augria_tower_ice augria_capital augria_roads port_bloodsand elven_lake_city mathers
            # petelgeuse_temple sanctuary_village_tomb great_tree
            # biomesExtra.royal_capital=biomeswevegone:zelkova_forest
            # biomesQuitar.great_tree=taiga
            """;
    }
}
