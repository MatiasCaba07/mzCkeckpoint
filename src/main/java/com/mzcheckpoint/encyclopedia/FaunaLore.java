package com.mzcheckpoint.encyclopedia;

import java.util.ArrayList;
import java.util.List;

import com.mzcheckpoint.fauna.Species;

/**
 * Encyclopedia sheets of the six fauna species, unlocked tab by tab. Tab 0 ("Encuentro") is the bestiary entry itself (first time the player sees the animal);
 * tabs 1-5 each need their own discovery, stored in the same per-player set as {@code know/<species>/<aspect>}. The server decides each discovery
 * (see fauna/FaunaLoreService and the hooks in FaunaEntity); the client only shows a tab's text when its key is in the set, otherwise a hint about HOW to find out,
 * never about WHAT. Texts are about what the mod really does (numbers come from Species/FaunaRules).
 */
public final class FaunaLore {
    private FaunaLore() { }

    public static final List<String> TABS = List.of("Encuentro", "Observación", "Conducta", "Alimento", "Hábitat", "Especial");
    public static final String[] ASPECTS = {"encounter", "observe", "behavior", "feeding", "habitat", "special"};
    private static final String[] HINTS = {
        "",
        "Todavía no la observaste con calma. Quédate a una distancia prudente, sin asustarla, y obsérvala un rato.",
        "Todavía no la viste hacer cosas distintas. Obsérvala mientras camina, se detiene, descansa o se alarma.",
        "Todavía no sabes qué come. Mírala comer u ofrécele algo con la mano.",
        "Todavía no la observaste el tiempo suficiente como para saber dónde vive. Síguela con la vista, de lejos, un buen rato.",
        "Esta especie esconde algo más. Hay que presenciarlo con tus propios ojos."};

    public static String key(String speciesId, int tab) { return tab <= 0 ? "bestiary/" + speciesId : "know/" + speciesId + "/" + ASPECTS[tab]; }
    public static String hint(int tab) { return HINTS[Math.max(0, Math.min(HINTS.length - 1, tab))]; }
    /** Every know/ key (for the admin command that unlocks everything). */
    public static List<String> allKeys() { List<String> r = new ArrayList<>(); for (Species s : Species.values()) for (int i = 1; i < ASPECTS.length; i++) r.add(key(s.id, i)); return r; }
    public static boolean validKey(String id) {
        if (!id.startsWith("know/")) return false;
        String[] p = id.split("/"); if (p.length != 3 || Species.of(p[1]) == null) return false;
        for (int i = 1; i < ASPECTS.length; i++) if (ASPECTS[i].equals(p[2])) return true;
        return false;
    }
    public static boolean isFauna(String bestiaryId) { return bestiaryId.startsWith("bestiary/") && Species.of(bestiaryId.substring(9)) != null; }

    static void register(java.util.Map<String, EncyclopediaSheets.Sheet> s) {
        sheet(s, Species.FOREST_DEER,
            "Cérvido esbelto de pelaje pardo con motas claras en el lomo. Los machos llevan astas pequeñas. Es manso mientras nadie lo asuste.",
            "Se mueve en grupos de 3 a 6 y se mantiene cerca del rebaño. Es muy asustadizo: huye antes de que te acerques (unos 14 bloques si no te conoce; menos si vas agachado, más si corres). Cuando un extraño se acerca sin llegar a asustarlo, se detiene, alza la cabeza y lo vigila.",
            "Mordisquea pasto y brotes con la cabeza baja, a ratos. Acepta trigo, manzanas y zanahorias de la mano; con el tiempo se acostumbra a ti y deja de huir, pero nunca llega a ser mascota.",
            "Praderas, bosques y taiga. Es activo de día; al caer la noche se echa a descansar, y también se refugia de la lluvia. Se reproduce sola cuando hay comida y espacio suficientes.",
            "Al acostumbrarse a ti (necesita confianza 60 de 100), permite que lo alimentes para criar. Un golpe te cuesta la confianza ganada. Vida 22.");
        sheet(s, Species.MOSS_HARE,
            "Liebre pequeña con el lomo cubierto de musgo. Se camufla entre el pasto y los troncos caídos: cuesta verla si está quieta.",
            "Vive sola o de a dos. Tiene un sentido del peligro agudo: se queda quieta y, si la amenaza se acerca, sale disparada. Si un extraño se acerca sin llegar a asustarla, se queda inmóvil y alerta, vigilándolo.",
            "Come pasto, flores y zanahorias. Con zanahorias o dientes de león de la mano, de a poco acepta tu presencia (confianza 50 de 100).",
            "Bosques, taiga, llanuras y pantanos. Está activa de día, con un largo descanso a mediodía.",
            "Vida 6: muy frágil. Es presa de zorros y de Wolgarm; por eso nunca baja la guardia ni se aleja demasiado de un escondite.");
        sheet(s, Species.STRIPED_PARTRIDGE,
            "Ave terrestre rechoncha, de plumaje pardo con rayas oscuras. Prefiere caminar y correr antes que volar.",
            "Anda en bandadas de 4 a 8 y emite un cacareo áspero cuando algo la alarma. Si algo se acerca a unos 9 bloques, echa a correr con las alas abiertas; descansa en el suelo, con las patas recogidas.",
            "Picotea semillas: trigo, remolacha o melón. A quien le da semillas con paciencia, termina por tenerle confianza (40 de 100).",
            "Bosques claros, llanuras y sabanas. Es diurna; de noche duerme y se refugia cuando llueve.",
            "Una perdiz acostumbrada a ti y bien alimentada deja huevos de vez en cuando donde descansa. Vida 5.");
        sheet(s, Species.ASH_FOX,
            "Zorro de pelaje gris ceniza, cola espesa con la punta clara y orejas grandes. Sale de noche.",
            "Caza de noche y duerme de día. Cuando tiene hambre persigue conejos, liebres y perdices; evita lo que es más grande que él. Si lo hieren, muerde.",
            "Es carnívoro: acepta pollo y conejo, crudos o cocidos. Alimentarlo de a poco, con calma, es la única manera de ganarse su confianza.",
            "Bosques, taiga y montañas, siempre de noche. Marca un territorio y vuelve a él.",
            "Con confianza plena (100 de 100) y sin armas a la vista, puede quedar unido a un solo dueño: lo sigue, lo defiende y, cerca de él, marca con un brillo a los Wolgarm y las Ratas de Alas Negras. Vida 14, daño 3.");
        sheet(s, Species.LAND_DRAGON,
            "Gran reptil bípedo y emplumado de cuello largo en S, pico alargado, cresta de plumas en la nuca y cola larga con una pluma en la punta. Pelaje oscuro con el pecho claro. En este mundo es una criatura natural y no un monstruo.",
            "Vive solo y defiende su zona: si te acercas a unos 12 bloques primero gruñe y se endereza; si sigues, ataca. Es lento pero muy fuerte, y recibe los golpes casi sin retroceder.",
            "Pasta; acepta zanahorias (comunes o doradas), fardos de heno, trigo y manzanas. Alimentarlo seguido puede bajar su recelo, pero nunca olvida un golpe.",
            "Llanuras, sabanas y montañas, de día. Marca una zona grande como suya y no la abandona sin motivo.",
            "Vida 70, daño 9, armadura alta. Con confianza plena y en calma puede unirse a un solo dueño y defenderlo. Su dueño puede ponerle una silla de dragón (clic derecho con ella en la mano) y montarlo con la mano vacía; las tijeras le quitan la silla. Una vez con silla, puede tirar de un carruaje de dragón.");
        sheet(s, Species.DIANA_BLACK,
            "Dragón terrestre de la raza Diana negra: la de Patrasche. Escamas negras con un brillo azulado, vientre grisáceo y ojos ámbar. Orgulloso, de gran carácter y poco común.",
            "Animal de carrera y de carga de Lugunica: cuadrúpedo de patas fuertes, cola que le da equilibrio y hocico alargado. No es un monstruo ni un dragón superior. Defiende su zona: si te acercas a unos 12 bloques primero gruñe; si sigues, ataca.",
            "Come vegetales: acepta zanahorias (comunes o doradas), fardos de heno, trigo y manzanas. Con paciencia y regalos puede perder el recelo.",
            "Llanuras, bosques y montañas, de día. Es la raza más habitual de los caminos de Lugunica.",
            "Vida 80, daño 10, mucha resistencia al retroceso. Con confianza plena y en calma se une a un solo dueño y lo defiende. Su dueño puede ponerle una silla de dragón (clic derecho con ella en la mano), montarlo con la mano vacía y engancharlo a un carruaje; las tijeras le quitan la silla.");
        sheet(s, Species.DIANA_SCARLET,
            "Dragón terrestre de la raza Diana escarlata, como Romy, el dragón de Felt. Misma anatomía que la Diana negra, con escamas rojizas y vientre color arcilla. Orgulloso y de temperamento fuerte.",
            "Animal de carrera y de carga de Lugunica: cuadrúpedo de patas fuertes, cola que le da equilibrio y hocico alargado. No es un monstruo ni un dragón superior. Defiende su zona: si te acercas a unos 12 bloques primero gruñe; si sigues, ataca.",
            "Come vegetales: acepta zanahorias (comunes o doradas), fardos de heno, trigo y manzanas. Con paciencia y regalos puede perder el recelo.",
            "Llanuras y sabanas, de día. Es más rara que la negra.",
            "Vida 75, daño 11, algo más veloz. Con confianza plena y en calma se une a un solo dueño y lo defiende. Su dueño puede ponerle una silla de dragón (clic derecho con ella en la mano), montarlo con la mano vacía y engancharlo a un carruaje; las tijeras le quitan la silla.");
        sheet(s, Species.DIANA_DESERT,
            "Dragón terrestre de la variedad desértica (gyrus). Misma anatomía que la Diana, con escamas color arena y tierra que lo camuflan en terrenos áridos.",
            "Animal de carrera y de carga de Lugunica: cuadrúpedo de patas fuertes, cola que le da equilibrio y hocico alargado. No es un monstruo ni un dragón superior. Defiende su zona: si te acercas a unos 12 bloques primero gruñe; si sigues, ataca.",
            "Come vegetales: acepta zanahorias (comunes o doradas), fardos de heno, trigo y manzanas. Con paciencia y regalos puede perder el recelo.",
            "Desiertos y tierras áridas, de día.",
            "Vida 70, daño 9. Con confianza plena y en calma se une a un solo dueño y lo defiende. Su dueño puede ponerle una silla de dragón (clic derecho con ella en la mano), montarlo con la mano vacía y engancharlo a un carruaje; las tijeras le quitan la silla.");
        sheet(s, Species.WATER_DRAGON,
            "Reptil bípedo de cuerpo esbelto y escamas azul verdoso con el vientre claro. Tiene aletas en la nuca, a lo largo del lomo y al final de la cola, y los pies palmeados. En este mundo es una criatura natural y no un monstruo.",
            "Vive junto a ríos y lagos y defiende su orilla: si te acercas a unos 12 bloques primero gruñe y se endereza; si sigues, ataca. Nada con soltura y respira bajo el agua.",
            "Come pescado: acepta salmón crudo. Alimentarlo con paciencia puede bajar su recelo, pero nunca olvida un golpe.",
            "Orillas de ríos, lagos y pantanos, de día. Marca un tramo de agua y de orilla como suyo y no lo abandona sin motivo.",
            "Vida 60, daño 8, armadura alta. Con confianza plena y en calma puede unirse a un solo dueño y defenderlo. Su dueño puede ponerle una silla de dragón (clic derecho con ella en la mano) y montarlo con la mano vacía; las tijeras se la quitan. Montado nada hacia donde mira y, mientras nada, su jinete no se ahoga.");
        sheet(s, Species.GLINT_FROG,
            "Ranita diminuta de piel oscura con manchas y ojos que emiten una luz tenue, como una chispa en la oscuridad. Es una criatura rara.",
            "Huye a saltos de cualquier cosa que se mueva cerca, desde unos 16 bloques. Prefiere quedarse inmóvil junto al agua y sigue activa bajo la lluvia, cuando otras especies se refugian.",
            "Se alimenta de pequeños insectos que no ves: no acepta comida de la mano ni se puede domesticar.",
            "Pantanos y orillas del agua, sobre todo de noche. Su brillo hace que se la encuentre más fácil en la oscuridad.",
            "Sus manchas y ojos brillan de noche, incluso a plena sombra. Vida 3: cualquier golpe le es fatal.");
    }

    private static void sheet(java.util.Map<String, EncyclopediaSheets.Sheet> s, Species sp, String... t) {
        // TABS has 6 names (Encuentro, Observación, Conducta, …) but the species were written with 5 texts: tab 5 ("Especial") had no text and the sheet check failed.
        // The "Observación" tab gets a neutral line (no invented facts) until each species gets its own.
        if (t.length == TABS.size() - 1) {
            String[] six = new String[TABS.size()];
            six[0] = t[0];
            six[1] = "Observarla con calma, sin asustarla, deja ver cómo se desplaza y cómo reacciona a lo que la rodea.";
            System.arraycopy(t, 1, six, 2, t.length - 1);
            t = six;
        }
        s.put("bestiary/" + sp.id, new EncyclopediaSheets.Sheet(sp.id, 24, TABS, t));
    }
}
