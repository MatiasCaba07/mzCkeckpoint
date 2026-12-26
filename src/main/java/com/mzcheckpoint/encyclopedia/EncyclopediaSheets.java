package com.mzcheckpoint.encyclopedia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bestiary sheets. Every number comes from the code (attributes in the entity classes, spawn rules in MabeastEntities, MabeastRules constants); nothing is invented.
 * {@code model} = entity type id to draw in 3D (null = no 3D model in the screen). Tabs: Resumen / Conducta / Hábitat / Habilidades / Datos.
 */
public final class EncyclopediaSheets {
    private EncyclopediaSheets() { }

    public static final List<String> TABS = List.of("Resumen", "Conducta", "Hábitat", "Habilidades", "Datos");
    /** {@code radius}: distance at which a player discovers it by seeing it (0 = not discovered by sight). */
    public static final List<String> ITEM_TABS = List.of("Resumen", "Función", "Obtención", "Variantes", "Datos");
    public static final List<String> PLACE_TABS = List.of("Resumen", "Dimensión", "Criaturas", "Recursos", "Exploración");
    public static final List<String> RECIPE_TABS = List.of("Receta", "Materiales", "Resultado");
    /** {@code model}: bestiary = entity type id; items and recipes = item registry id to draw (for recipes, the result). */
    public record Sheet(String model, int radius, List<String> tabNames, String[] tabs) { }

    private static final Map<String, Sheet> S = new LinkedHashMap<>();
    private static void put(String id, String model, int radius, String resumen, String conducta, String habitat, String habilidades, String datos) { S.put(id, new Sheet(model, radius, TABS, new String[] {resumen, conducta, habitat, habilidades, datos})); }
    private static void putItem(String id, String item, String a, String b, String c, String d, String e) { S.put("item/" + id, new Sheet(item, 0, ITEM_TABS, new String[] {a, b, c, d, e})); }
    /** {@code size}: footprint "WxD" in blocks for the plan drawing (null = no known footprint). */
    private static void putPlace(String id, String size, String a, String b, String c, String d, String e) { S.put("place/" + id, new Sheet(size, 0, PLACE_TABS, new String[] {a, b, c, d, e})); }
    private static void putRecipe(String id, String result, String a, String b, String c) { S.put("recipe/" + id, new Sheet(result, 0, RECIPE_TABS, new String[] {a, b, c})); }

    static {
        put("bestiary/wolgarm", "wolgarm", 32,
            "Mabeast con forma de lobo negro (cerca de 1 m), ojos rojos y un cuerno amarillo. Es hostil.",
            "Caza en manadas. Un lobo de cada manada es el líder: crece 1,45 veces, no pelea, observa a 16-26 bloques, aúlla para pedir refuerzos, huye si te acercas a menos de 10 y se vuelve desesperado (x1,5 de daño) si lo acorralan. Si el líder muere, la manada se retira. Huye cuando le queda menos del 35 % de vida y de un Wagpig sano.",
            "Bosques y taiga en grupos de 2 a 4. En el bosque oscuro es más frecuente (grupos de 3 a 5). Solo aparece en lugares oscuros y lejos de aldeas.",
            "Mordisco que roba prana (Hambre) cuando tiene hambre. Te nota desde más lejos cuanto más olor de la Bruja lleves; con olor 3 o más sigue tu rastro.",
            "Vida 22 · Daño 4 · Velocidad 0,33 · Rango de seguimiento 52. Botín: no tiene botín propio definido.");
        put("bestiary/black_winged_rat", "black_winged_rat", 24,
            "Rata diminuta con alas de murciélago. Inofensiva: nunca ataca.",
            "Huye de los jugadores que se acercan (8 bloques) y de los Wolgarm (10). Entra en pánico si la hieren. Con olor de la Bruja nivel 2 o más, la curiosidad la acerca a ti desde lejos.",
            "Cualquier bosque, en bandadas de 2 a 3.",
            "Vuela. Emite sonidos de despegue, aleteo y alerta cuando te acercas.",
            "Vida 4 · Velocidad de vuelo 0,5 · Velocidad 0,3 · Rango de seguimiento 32. Botín: no tiene botín propio definido.");
        put("bestiary/wagpig", "wagpig", 28,
            "Wagpig, el «cerdo de roca»: lento, muy duro y territorial. Piel tan dura como la piedra.",
            "Te ignora hasta que te acercas a 7 bloques o lo golpeas; entonces carga. Nunca se aleja más de 14 bloques del lugar donde apareció. No le afecta el olor de la Bruja. Huyen de él los Wolgarm.",
            "Bosques y taiga, solo o de a dos.",
            "Carga con embestida (velocidad de ataque 1,7) con retroceso fuerte.",
            "Vida 40 · Armadura 8 · Resistencia al retroceso 0,6 · Daño 6 · Retroceso de ataque 1,5 · Velocidad 0,2 · Rango 20. Botín: no tiene botín propio definido.");
        put("bestiary/echidna", "echidna", 24,
            "Echidna, la Bruja de la Avaricia. Personaje fijo, invulnerable y silencioso, con modelo propio.",
            "Siempre sentada en su silla, mirando al oeste, y gira la vista hacia los jugadores. Todo lo que hace lo dirige el servidor: la pose, la expresión, el gesto y la taza.",
            "Su silla está en el Jardín.",
            "Ceremonia del té y diálogos con menú de respuestas.",
            "Vida 20 (invulnerable) · No se mueve.");
        put("bestiary/cultist", "cultist", 32,
            "Cultista de la Bruja, el rango más bajo del Culto. Es hostil.",
            "Su cerebro alterna entre seis estados: reposo, patrulla, investigación, alerta, hostil y regreso. El grupo son los seguidores cercanos; actúa de líder el de mayor rango. Ataca cuerpo a cuerpo.",
            "Su hogar es el sitio del Culto más cercano que conoce, o el lugar donde apareció.",
            "Combate cuerpo a cuerpo con arma (según su equipamiento).",
            "Vida 20 · Daño 4 · Velocidad 0,26 · Rango de seguimiento 34. Existe en versión masculina y femenina.");
        put("bestiary/cultist_adept", "cultist_adept", 32,
            "Adepto del Culto de la Bruja, rango medio. Es hostil.",
            "Mismo cerebro que los demás cultistas: reposo, patrulla, investigación, alerta, hostil y regreso.",
            "Su hogar es el sitio del Culto más cercano que conoce, o el lugar donde apareció.",
            "Combate cuerpo a cuerpo con arma.",
            "Vida 32 · Daño 6 · Armadura 4 · Resistencia al retroceso 0,2 · Velocidad 0,27 · Rango 34.");
        put("bestiary/cultist_leader", "cultist_leader", 32,
            "Guía del Culto de la Bruja, rango alto. Es hostil.",
            "Cuando hay un Guía en el grupo, él actúa como líder.",
            "Su hogar es el sitio del Culto más cercano que conoce, o el lugar donde apareció.",
            "Combate cuerpo a cuerpo con arma.",
            "Vida 46 · Daño 8 · Armadura 6 · Resistencia al retroceso 0,4 · Velocidad 0,28 · Rango 34.");
        put("bestiary/cultist_champion", "cultist_champion", 32,
            "Campeón de Seis Brazos del Culto de la Bruja, el más fuerte de los cultistas. Es hostil.",
            "Usa el mismo cerebro que los demás rangos y es el más difícil de detener.",
            "Su hogar es el sitio del Culto más cercano que conoce, o el lugar donde apareció.",
            "Combate cuerpo a cuerpo con arma pesada y gran retroceso.",
            "Vida 90 · Daño 13 · Armadura 9 · Resistencia al retroceso 0,75 · Retroceso de ataque 1 · Velocidad 0,27 · Rango 34.");
        put("bestiary/leviathan", "leviathan", 96,
            "La Ballena Blanca: criatura colosal (hitbox de 16 x 11 bloques). Es un jefe hostil.",
            "La pelea tiene cinco fases y la ballena cambia de ataques al perder vida: al 70 %, 40 %, 20 % y 10 % de la barra.",
            "No tiene bioma: no aparece de forma natural, tiene su propio evento.",
            "Embestida, mordisco, pasada en vuelo, pasada baja, rayo del cuerno, aullido y barrido de cola.",
            "Vida base 2000. Con varios jugadores cerca aguanta más: +60 % por cada jugador extra.");
        put("bestiary/shadow_figure", null, 0,
            "Silueta de sombra: la presencia de la Bruja. No es canon, es una adaptación del mod.",
            "Existe para UN solo jugador: los demás no la ven ni la oyen. Nunca ataca, no se la puede golpear y no se guarda.",
            "Aparece cerca de quien lleva olor de la Bruja.",
            "Cruzar corriendo tu campo de visión (a unos 38 bloques), quedarse muy lejos mirándote, o aparecer a unos 22 bloques fuera de tu vista y desaparecer cuando la miras.",
            "Vida 1. No tiene modelo 3D en esta pantalla porque solo existe para su dueño.");

        putItem("whale_wedge", "whale_wedge",
            "Cuña de Resonancia de Flugel: reliquia de cristal azul con runas y marco de plata envejecida. Solo se puede llevar de a una por pila.",
            "Se coloca en las raíces del Gran Árbol durante el final de la Ballena Blanca: son 4 puntos de raíz y la cuña se usa en cada uno. Cuando estás a 10 bloques de una raíz que la necesita, la reliquia se enciende.",
            "No se fabrica. La entrega el combate contra la Ballena Blanca a cada participante, cuando el núcleo de la ballena se rompe.",
            "Dos estados: normal y activa (runas encendidas y brillo), que se muestra al acercarte a una raíz pendiente.",
            "Rareza: épica. Al colocarla se retiran todas las cuñas entregadas.");
        putItem("guiltywhip", "guiltywhip",
            "Látigo de cuero. Su comportamiento está adaptado de hahueuh 2.6.3, de NoiiLive, usado con permiso del autor; el código está escrito para este mod.",
            "Azota con daño que depende del tramo de la cuerda que golpea, y lanza un gancho que arrastra a las criaturas agarrables. No arrastra a los jefes ni a los personajes de escena (Echidna, la Ballena Blanca y sus partes, el rayo y la silueta de sombra).",
            "No tiene receta: está en la pestaña de Combate del inventario creativo.",
            "Algunas criaturas también pueden llevarlo y usarlo contra ti.",
            "Rareza: poco común · Daño de ataque 10 · Velocidad de ataque 2,0 · Durabilidad 400 · Se repara con cuero · Encantabilidad 14.");
        putItem("garden_pendant", "garden_pendant",
            "Colgante de cristal azul sobre un cordón negro.",
            "Llevarlo (en cualquier lugar del inventario, en la mano o en la armadura) es obligatorio para entrar al Jardín. No se consume. En la cinemática de entrada se enciende justo antes de que el jugador se desplome.",
            "Se fabrica con una receta de mesa de crafteo (ver Fabricación).",
            "Sin variantes.",
            "Se fabrica de a uno. Aparece en la pestaña de Herramientas del inventario creativo.");
        putItem("protection_crystal", "protection_crystal",
            "Cristal que, colocado en las esquinas y puntos de un rectángulo (4, 8, 16 o 32), cierra una barrera contra las Mabeasts.",
            "Un perímetro activo protege el área: se enciende (luz, partículas y sonido) y avisa por mensaje a los jugadores cercanos. Los aldeanos dentro no reciben daño de los tres Mabeasts (Wolgarm, Rata de Alas Negras y Wagpig).",
            "Se fabrica con una receta de mesa de crafteo: cada receta da 2 (ver Fabricación).",
            "Estado inactivo y activo: el cristal solo se enciende cuando el perímetro está completo.",
            "El perímetro se guarda en el mundo y se revisa solo cuando su zona está cargada.");
        putItem("witch_gospel_1", "witch_gospel_1",
            "Evangelio de la Ceniza: volumen I de los textos sagrados del Culto de la Bruja.",
            "Clic derecho para leerlo en una pantalla propia, con portada gruesa. El texto lo decide el servidor e incluye una página con una pista dinámica.",
            "Se encuentra en los cofres de los sitios del Culto, desde el nivel 1.",
            "Los tres evangelios son los volúmenes I, II y III.",
            "Rareza: rara · No se apila.");
        putItem("witch_gospel_2", "witch_gospel_2",
            "Evangelio de los Caminos: volumen II de los textos sagrados del Culto de la Bruja.",
            "Clic derecho para leerlo en una pantalla propia, con portada gruesa. El texto lo decide el servidor e incluye una página con una pista dinámica.",
            "Se encuentra en los cofres de los sitios del Culto, desde el nivel 2.",
            "Los tres evangelios son los volúmenes I, II y III.",
            "Rareza: rara · No se apila.");
        putItem("witch_gospel_3", "witch_gospel_3",
            "Evangelio de los Que Velan: volumen III de los textos sagrados del Culto de la Bruja.",
            "Clic derecho para leerlo en una pantalla propia, con portada gruesa. El texto lo decide el servidor e incluye una página con una pista dinámica.",
            "Se encuentra en los cofres de los sitios del Culto de nivel 3, el más profundo.",
            "Los tres evangelios son los volúmenes I, II y III.",
            "Rareza: rara · No se apila.");
        putItem("cult_orders", "cult_orders",
            "Orden de marcha: un documento del Culto de la Bruja.",
            "Clic derecho para leerlo. Es una hoja simple, sin la portada gruesa de los evangelios.",
            "Aparece en los cofres de los sitios del Culto: uno de los tres documentos al azar (35 % de probabilidad en nivel 1, 75 % en nivel 2 y 90 % en nivel 3).",
            "Los documentos son tres: Orden de marcha, Registro de depósito y Plano tosco.",
            "Rareza: poco común · No se apila.");
        putItem("cult_ledger", "cult_ledger",
            "Registro de depósito: un documento del Culto de la Bruja.",
            "Clic derecho para leerlo. Es una hoja simple, sin la portada gruesa de los evangelios.",
            "Aparece en los cofres de los sitios del Culto: uno de los tres documentos al azar (35 % de probabilidad en nivel 1, 75 % en nivel 2 y 90 % en nivel 3).",
            "Los documentos son tres: Orden de marcha, Registro de depósito y Plano tosco.",
            "Rareza: poco común · No se apila.");
        putItem("cult_map", "cult_map",
            "Plano tosco: un documento del Culto de la Bruja.",
            "Clic derecho para leerlo. Es una hoja simple, sin la portada gruesa de los evangelios.",
            "Aparece en los cofres de los sitios del Culto: uno de los tres documentos al azar (35 % de probabilidad en nivel 1, 75 % en nivel 2 y 90 % en nivel 3).",
            "Los documentos son tres: Orden de marcha, Registro de depósito y Plano tosco.",
            "Rareza: poco común · No se apila.");
        putRecipe("garden_pendant", "garden_pendant",
            "Receta con forma en la mesa de crafteo de 3x3. Fila superior: hilo, lapislázuli, hilo. Fila del medio: hilo, vacío, hilo. Fila inferior: vacío, diamante, vacío.",
            "4 hilos, 1 lapislázuli y 1 diamante. El hilo se consigue de arañas y telarañas; el lapislázuli y el diamante se minan bajo tierra.",
            "1 Colgante de cristal, que permite entrar al Jardín.");
        putRecipe("protection_crystal", "protection_crystal",
            "Receta con forma en la mesa de crafteo de 3x3. Esquinas: fragmento de amatista. Bordes: lapislázuli. Centro: diamante.",
            "4 fragmentos de amatista, 4 lapislázuli y 1 diamante. La amatista se saca de las geodas y también aparece en los cofres de los sitios del Culto de nivel 2 o más; el lapislázuli y el diamante se minan.",
            "2 Cristales de protección por cada receta.");

        final String MAPA = "En los mundos con el preset «RezeroMap» las regiones del mapa original se colocan según su diseño (en desarrollo); en un mundo normal no aparecen. Las coordenadas no se muestran: dependen del mundo.";
        putPlace("sanctuary", "37x37",
            "El Santuario: un templo escalonado de piedra cubierto de musgo, rodeado de un bosque oscuro. Su plano mide 37 x 37 bloques y se construye en el centro de la barrera, según la semilla del mundo.",
            "Mundo principal (Overworld). Lo rodea un bosque de robles oscuros retorcidos, con raíces, podzol, musgo, helechos y ceniza flotando. En mundos RezeroMap se usa el Santuario del mapa original (409 x 62 x 271).",
            "El Santuario no define criaturas propias.",
            "En su sala de archivo hay un atril que abre el Registro de Memorias, con tus propias memorias. Al norte, la cámara del colgante se ilumina cuando entra alguien digno que lleva el Colgante de cristal.",
            "Una barrera circular impide quedarse dentro a quien todavía no es digno: depende de lo que viviste, y las señales del bosque cambian según tu fase. Return by Death nunca deshace el Santuario ni el bosque.");
        putPlace("garden", null,
            "El Jardín de Echidna: una colina sobre el vacío, donde la Bruja de la Avaricia recibe a sus invitados.",
            "Dimensión propia (mzcheckpoint:garden): un mundo plano sobre el vacío, con el bioma del vacío, por lo que no aparecen monstruos.",
            "Echidna, sentada en su silla (ver Bestiario).",
            "No tiene recursos. Nadie, salvo en creativo, puede romper ni colocar bloques, y no hay daño salvo el del vacío.",
            "Se entra desde la cámara del colgante del Santuario: hay que ser digno y llevar el Colgante de cristal. Para salir: agáchate y haz clic derecho en una silla, o usa /zerogarden leave. Si caes de la colina, vuelves a ella.");
        putPlace("lifaus", "400x400",
            "La Bruma de la Corona: bioma exclusivo del encuentro con la Ballena Blanca. Hay un solo lugar así por mundo.",
            "Mundo principal (Overworld). Es un área seca de unos 400 x 400 bloques, nivelada y pintada con este bioma (más un borde de 32 bloques). La niebla solo la ven los participantes del encuentro.",
            "La Ballena Blanca (ver Bestiario).",
            "No tiene recursos propios.",
            "El lugar se decide una vez y se guarda con el mundo; se construye por chunks cuando hay un jugador cerca. Return by Death no lo deshace.");
        putPlace("great_tree", "181x239",
            "El Gran Árbol del mapa original de Re:Zero, exportado como estructura de 181 x 142 x 239 bloques.",
            "Mundo principal (Overworld). " + MAPA,
            "No tiene criaturas propias definidas. Su historia está ligada a la Ballena Blanca (ver Bestiario).",
            "Conserva los cofres y objetos decorativos del mapa original; sus tablas de botín son las de vanilla.",
            "Es una estructura de gran escala: conviene explorarla con calma y de día.");
        putPlace("petelgeuse_temple", "144x126",
            "El Templo de Petelgeuse, del mapa original: 144 x 95 x 126 bloques.",
            "Mundo principal (Overworld). Es la región con generación natural más probada: aparece en el preset «RezeroMap (prototipo)».",
            "No tiene criaturas propias definidas por el mod.",
            "Conserva los cofres del mapa original; sus tablas de botín son las de vanilla.",
            "Se encuentra explorando el mundo del preset. Las coordenadas no se muestran.");
        putPlace("royal_capital", "1206x1151",
            "La Capital Real, del mapa original: una ciudad enorme de 1206 x 231 x 1151 bloques.",
            "Mundo principal (Overworld). " + MAPA,
            "No tiene criaturas propias definidas por el mod.",
            "Conserva los cofres, libros y objetos decorativos del mapa original; sus tablas de botín son las de vanilla.",
            "Por su tamaño, es una zona para recorrer con tiempo y provisiones.");
        putPlace("territory_mathers", "643x778",
            "El Territorio de Mathers: la región base del mapa, de 499 x 119 x 778 bloques, junto con el Templo de Petelgeuse (el grupo mide 643 x 778 de huella).",
            "Mundo principal (Overworld). " + MAPA,
            "No tiene criaturas propias definidas por el mod.",
            "Conserva los cofres del mapa original; sus tablas de botín son las de vanilla.",
            "Las demás regiones del Overworld se colocan tomando este territorio como referencia.");
        putPlace("augria_desert", "1550x1400",
            "El Desierto de Augria: caminos, la Torre de hielo (301 x 285 x 211) y la capital (187 x 45 x 206), sobre una huella de 1550 x 1400 bloques.",
            "Mundo principal (Overworld). " + MAPA,
            "No tiene criaturas propias definidas por el mod.",
            "Conserva los cofres del mapa original; sus tablas de botín son las de vanilla.",
            "Los caminos del desierto unen sus estructuras: seguirlos es la forma más segura de llegar.");
    }

    public static Sheet of(String entryId) { return S.get(entryId); }
    public static Map<String, Sheet> all() { return java.util.Collections.unmodifiableMap(S); }
}
