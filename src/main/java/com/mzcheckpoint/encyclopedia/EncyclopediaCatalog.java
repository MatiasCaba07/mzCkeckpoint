package com.mzcheckpoint.encyclopedia;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Catalogue of the Encyclopedia: the entries that exist, by category. Block 1 lists only things that really exist in the mod (entity/item/place ids from the registries and
 * regions.json) with their in-game name; the full sheets (description, stats, drops...) arrive per category in later blocks, extracted from the code. Categories without
 * any real entry yet stay empty and the screen says so (no filler).
 */
public final class EncyclopediaCatalog {
    private EncyclopediaCatalog() { }

    public enum Category {
        BESTIARY("Bestiario", "Criaturas del mundo"), ITEMS("Objetos", "Equipamiento y reliquias"), CRAFTING("Fabricación", "Recetas reales"),
        PLACES("Lugares", "Regiones y dimensiones"), MAGIC("Magia", "Autoridades y poderes"), HISTORY("Historia", "Registros y hallazgos");
        public final String title, subtitle;
        Category(String t, String s) { title = t; subtitle = s; }
    }

    public record Entry(String id, Category category, String name) { }

    public static final List<Entry> ALL;
    static {
        List<Entry> l = new ArrayList<>();
        // bestiary: entity types registered by the mod (names as in es_es.json)
        for (String[] e : new String[][] {
            {"leviathan", "Ballena Blanca"}, {"wolgarm", "Wolgarm"}, {"black_winged_rat", "Rata de Alas Negras"}, {"wagpig", "Wagpig"}, {"echidna", "Echidna"},
            {"guiltylowe", "Guiltylowe"}, {"orthrus", "Orthrus"}, {"snow_blight", "Snow Blight"}, {"black_serpent", "Serpiente Negra"}, {"coffin_centipede", "Ciempiés Ataúd"}, {"crimson_scorpion", "Escorpión Carmesí"}, {"great_rabbit", "Gran Conejo (Oosagi)"}, {"hungry_horse_king", "Rey Caballo Hambriento (Gabaō)"}, {"feathered_mole", "Topo emplumado (Hanemogura)"}, {"sandworm", "Gusano de arena (Sunamimizu)"}, {"ash_crow", "Cuervo de ceniza"}, {"ember_salamander", "Salamandra de brasas"}, {"cave_spider", "Araña de las cavernas"}, {"root_beetle", "Escarabajo de raíz"}, {"ruin_lizard", "Lagarto de las ruinas"}, {"cliff_stalker", "Acechador de riscos"}, {"plains_runner", "Corredor de las llanuras"}, {"lake_turtle", "Tortuga de lago"}, {"river_biter", "Mordedor de río"}, {"borer_mole", "Topo perforador"}, {"swamp_toad", "Sapo de pantano"}, {"frost_fox", "Zorro de escarcha"}, {"thorn_deer", "Ciervo de espinas"}, {"horned_wolf", "Lobo cornudo"}, {"misfortune_bird", "Ave del infortunio"}, {"abonsconda", "Abonsconda"}, {"courtesan_bear", "Oso cortesano (Oiranguma)"}, {"benescy", "Benescy"}, {"possum", "Possum"}, {"horned_mouse", "Ratón de un cuerno"},
            {"shadow_figure", "Silueta de sombra"}, {"cultist", "Cultista de la Bruja"}, {"cultist_adept", "Adepto del Culto de la Bruja"}, {"cultist_leader", "Guía del Culto de la Bruja"},
            {"cultist_champion", "Campeón de Seis Brazos del Culto de la Bruja"},
            {"forest_deer", "Ciervo de Hojarasca"}, {"moss_hare", "Liebre de Musgo"}, {"striped_partridge", "Perdiz Rayada"}, {"ash_fox", "Zorro de Ceniza"},
            {"land_dragon", "Dragón Terrestre"}, {"water_dragon", "Dragón Acuático"}, {"diana_black", "Diana Negra"}, {"diana_scarlet", "Diana Escarlata"}, {"diana_desert", "Diana Desértica"}, {"glint_frog", "Rana Centella"} }) l.add(new Entry("bestiary/" + e[0], Category.BESTIARY, e[1]));
        // items (non decorative): ids of registered items
        for (String[] e : new String[][] {
            {"whale_wedge", "Cuña de Resonancia de Flugel"}, {"guiltywhip", "Guiltywhip"}, {"garden_pendant", "Colgante de cristal"}, {"protection_crystal", "Cristal de Protección"},
            {"witch_gospel_1", "Evangelio de la Ceniza"}, {"witch_gospel_2", "Evangelio de los Caminos"}, {"witch_gospel_3", "Evangelio de los Que Velan"}, {"cult_orders", "Orden de marcha"}, {"cult_ledger", "Registro de depósito"},
            {"cult_map", "Plano tosco"}}) l.add(new Entry("item/" + e[0], Category.ITEMS, e[1]));
        // crafting: the two real recipes in data/mzcheckpoint/recipe
        l.add(new Entry("recipe/garden_pendant", Category.CRAFTING, "Colgante de cristal"));
        l.add(new Entry("recipe/protection_crystal", Category.CRAFTING, "Cristal de Protección"));
        // places: groups of regions.json
        for (String[] e : new String[][] {
            {"sanctuary", "Santuario"}, {"garden", "Jardín de Echidna"}, {"lifaus", "Bruma de la Corona"}, {"great_tree", "Gran Árbol"}, {"petelgeuse_temple", "Templo de Petelgeuse"}, {"royal_capital", "Capital Real"},
            {"territory_mathers", "Territorio de Mathers"}, {"augria_desert", "Desierto de Augria"} }) l.add(new Entry("place/" + e[0], Category.PLACES, e[1]));
        // magic and authorities / history and records: systems that exist in the code
        for (String[] e : new String[][] {
            {"return_by_death", "Retorno por Muerte"}, {"scent", "Olor de la Bruja"},
            {"wolgarm_curse", "Maldición del Wolgarm"},
            {"soul", "El alma"}, {"od", "El Od"}, {"od_lagna", "Od Lagna"}, {"gate", "La Puerta y el maná"}, {"witch_factor", "Factores de Bruja"},
            {"soul_marks", "Marcas del alma"}, {"lesser_spirits", "Espíritus menores"} }) l.add(new Entry("magic/" + e[0], Category.MAGIC, e[1]));
        for (String[] e : new String[][] { {"memories", "Registro de Memorias"}, {"cult", "Culto de la Bruja"}, {"witch_envy", "La Bruja de la Envidia"},
            {"refugio_cartografos", "El Refugio de los Cartógrafos"}, {"casa_de_postas", "La Casa de Postas del Paso Seco"}, {"taller_herbolario", "El Taller del Herbolario"},
            {"gremio_cartografos", "El Gremio de Cartógrafos"}, {"maestros_de_postas", "Los maestros de postas"}, {"enredadera_de_mana", "La enredadera de maná"},
            {"capilla_manantial", "La Capilla del Manantial Olvidado"}, {"mansion_alder", "La Mansión de la Casa Alder"},
            {"culto_atalaya_ceniza", "Atalaya de la Ceniza"}, {"culto_peaje_camino", "Casa de Peaje del Camino Largo"}, {"culto_convento_silencio", "Convento del Silencio Rojo"}, {"culto_cantera_hundida", "Cantera Hundida de Orvane"}, {"culto_fortaleza_velos", "Fortaleza de los Velos"}, {"culto_catacumbas_ojo", "Catacumbas del Ojo"},
            {"soul_departures", "Las partidas"}, {"od_lagna_gaps", "Lo que no queda anotado"},
            {"wedge_resonance", "Una resonancia"}, {"tree_anomaly", "Lo anotado bajo el árbol"}, {"mist_records", "Registros en la niebla"},
            {"envy_silence", "Un silencio dulce"}, {"others_notice", "Lo que otros notan"}, {"petelgeuse", "El Arzobispo de la Pereza"},
            {"echidna_notes_1", "Notas de Echidna: observación"}, {"echidna_notes_2", "Notas de Echidna: hipótesis"}, {"echidna_notes_3", "Notas de Echidna: contradicción"} }) l.add(new Entry("history/" + e[0], Category.HISTORY, e[1]));
        ALL = List.copyOf(l);
    }

    public static List<Entry> of(Category c) { List<Entry> r = new ArrayList<>(); for (Entry e : ALL) if (e.category == c) r.add(e); return r; }
    public static Entry find(String id) { for (Entry e : ALL) if (e.id.equals(id)) return e; return null; }
    public static List<String> ids() { List<String> r = new ArrayList<>(); for (Entry e : ALL) r.add(e.id); return r; }
    /** Wire form of the catalogue is not sent: client and server share this class (same mod jar). */
    public static Map<String, Entry> byId() { Map<String, Entry> m = new java.util.LinkedHashMap<>(); for (Entry e : ALL) m.put(e.id, e); return m; }
}
