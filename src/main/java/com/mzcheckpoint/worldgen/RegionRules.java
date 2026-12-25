package com.mzcheckpoint.worldgen;

import java.util.Map;
import java.util.Set;

/**
 * Where each construction may stand. Sources: "map" = biomes observed under it in the original map (ESTRUCTURAS_MANIFEST.json, bioma_terreno_esperado);
 * "canon" = Re:Zero setting (Pleiades Watchtower: Augria Sand Dunes, otakumode.com); "diseno" = project/user decision, not canon.
 * Biomes We've Gone names (prairie, orchard, mojave_desert...) are "diseno" too; they only appear when that mod is installed.
 * Biome ids have no namespace. Anything not listed counts as foreign; oceans, mountains and ice are always rejected.
 */
public final class RegionRules {
    private RegionRules() {}
    /** minFrac: share of 64-block samples inside the allowed set; maxRelief: ground height spread (p90-p10) allowed under the construction. */
    public record Rule(Set<String> allowed, double minFrac, int maxRelief) {}

    private static final Set<String> TEMPERATE = Set.of("plains", "sunflower_plains", "meadow", "forest", "flower_forest", "birch_forest", "river",
            "prairie", "orchard", "temperate_grove", "allium_shrubland", "amaranth_grassland", "coconino_meadow", "rose_fields");
    private static final Set<String> DESERT = Set.of("desert", "savanna", "savanna_plateau", "river", "beach", "plains",
            "mojave_desert", "atacama_outback", "baobab_savanna", "araucaria_savanna", "rainbow_beach");
    private static final Set<String> WOODS = Set.of("forest", "birch_forest", "dark_forest", "flower_forest", "swamp", "plains", "river", "taiga", "meadow",
            "zelkova_forest", "ebony_woods", "temperate_grove", "cypress_wetlands", "bayou");
    private static final Set<String> JUNGLE = Set.of("jungle", "sparse_jungle", "bamboo_jungle", "forest", "taiga", "river", "plains",
            "prairie", "temperate_grove", "zelkova_forest", "tropical_rainforest", "fragment_jungle", "redwood_thicket");

    public static final Map<String, Rule> RULES = Map.ofEntries(
        // diseno (usuario): llanuras/praderas templadas. El mapa original tenia sabana/desierto, que NO se usa aqui.
        Map.entry("royal_capital", new Rule(TEMPERATE, 0.70, 40)),
        // canon: la torre esta en las dunas de Augria; mapa: desert/plains/forest/river
        Map.entry("augria_tower_ice", new Rule(Set.of("desert", "river", "plains",
            "mojave_desert", "atacama_outback"), 0.60, 40)),
        Map.entry("augria_capital", new Rule(Set.of("desert", "river", "beach",
            "mojave_desert", "atacama_outback", "rainbow_beach"), 0.70, 30)),
        // diseno: puerto sin oceano (el usuario pidio evitar oceanos); si debe ser costero es una INCERTIDUMBRE
        Map.entry("port_bloodsand", new Rule(DESERT, 0.70, 30)),
        // mapa: forest/birch/river/dark_forest/swamp/plains
        Map.entry("elven_lake_city", new Rule(WOODS, 0.70, 30)),
        // los caminos solo exigen terreno de Augria, sin relieve estricto
        Map.entry("augria_roads", new Rule(DESERT, 0.50, 70)),
        // mapa: plains/forest/jungle/river ; el desierto y la selva del mapa no se aceptan (usuario: boscoso y templado)
        Map.entry("mathers", new Rule(Set.of("plains", "forest", "birch_forest", "flower_forest", "river", "meadow",
            "prairie", "orchard", "temperate_grove", "zelkova_forest", "coconino_meadow"), 0.65, 40)),
        Map.entry("petelgeuse_temple", new Rule(Set.of("plains", "forest", "dark_forest", "river", "swamp", "meadow",
            "zelkova_forest", "ebony_woods", "black_forest", "temperate_grove", "weeping_witch_forest", "prairie"), 0.65, 40)),
        // usuario: bosque y entorno montanoso/boscoso; mapa: jungle/forest/taiga/river
        Map.entry("sanctuary_village_tomb", new Rule(Set.of("forest", "taiga", "jungle", "sparse_jungle", "river", "birch_forest", "old_growth_birch_forest",
            "black_forest", "coniferous_forest", "redwood_thicket", "zelkova_forest", "maple_taiga", "ebony_woods"), 0.65, 40)),
        // mapa: jungle. usuario: praderas de Lifaus. DISENO: junglas/bosque claro alrededor de praderas
        Map.entry("great_tree", new Rule(JUNGLE, 0.60, 30)),
        // Nether Roof: el bioma no se muestrea (no hay terreno a 128+); sin reglas
        Map.entry("sanctuary_snow_forest", new Rule(Set.of(), 0, 0)));

    /** The rule of a construction with the biomes the configuration adds or removes; null when there is no rule. */
    public static Rule rule(String id) {
        Rule base = RULES.get(id);
        IntegrationConfig c = IntegrationConfig.get();
        if (base == null || !c.extraBiomes().containsKey(id) && !c.removedBiomes().containsKey(id)) return base;
        Set<String> allowed = new java.util.HashSet<>(base.allowed());
        allowed.addAll(c.extraBiomes().getOrDefault(id, Set.of()));
        allowed.removeAll(c.removedBiomes().getOrDefault(id, Set.of()));
        return new Rule(allowed, base.minFrac(), base.maxRelief());
    }

    /** Biomes never acceptable under any construction. */
    public static boolean forbidden(String biome) {
        return biome.contains("ocean") || biome.contains("peaks") || biome.contains("mountain") || biome.contains("frozen") || biome.contains("ice")
            || biome.contains("snowy") || biome.contains("badlands") || biome.contains("deep") || biome.contains("jagged") || biome.contains("stony") || biome.contains("windswept");
    }
}
