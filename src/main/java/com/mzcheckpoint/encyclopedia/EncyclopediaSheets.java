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
    public static final List<String> MAGIC_TABS = List.of("Resumen", "Funcionamiento", "Obtención", "Límites", "Datos");
    public static final List<String> HISTORY_TABS = List.of("Resumen", "Detalle", "Registros", "Relación");
    public static final List<String> RECIPE_TABS = List.of("Receta", "Materiales", "Resultado");
    /** {@code model}: bestiary = entity type id; items and recipes = item registry id to draw (for recipes, the result). */
    public record Sheet(String model, int radius, List<String> tabNames, String[] tabs) { }

    private static final Map<String, Sheet> S = new LinkedHashMap<>();
    static void put(String id, String model, int radius, String resumen, String conducta, String habitat, String habilidades, String datos) { S.put(id, new Sheet(model, radius, TABS, new String[] {resumen, conducta, habitat, habilidades, datos})); }
    private static void putItem(String id, String item, String a, String b, String c, String d, String e) { S.put("item/" + id, new Sheet(item, 0, ITEM_TABS, new String[] {a, b, c, d, e})); }
    /** {@code size}: footprint "WxD" in blocks for the plan drawing (null = no known footprint). */
    private static void putPlace(String id, String size, String a, String b, String c, String d, String e) { S.put("place/" + id, new Sheet(size, 0, PLACE_TABS, new String[] {a, b, c, d, e})); }
    /** {@code emblem}: "rrggbb:n" = colour and number of points of the entry's own animated emblem. */
    static void putMagic(String id, String emblem, String a, String b, String c, String d, String e) { S.put("magic/" + id, new Sheet(emblem, 0, MAGIC_TABS, new String[] {a, b, c, d, e})); }
    private static void putHistory(String id, String emblem, String a, String b, String c, String d) { S.put("history/" + id, new Sheet(emblem, 0, HISTORY_TABS, new String[] {a, b, c, d})); }
    private static void putRecipe(String id, String result, String a, String b, String c) { S.put("recipe/" + id, new Sheet(result, 0, RECIPE_TABS, new String[] {a, b, c})); }

    static {
        BeastSheets.register();
        put("bestiary/wolgarm", "wolgarm", 32,
            "Mabeast con forma de lobo negro (cerca de 1 m), ojos rojos y un cuerno amarillo. Es hostil.",
            "Caza en manadas. Un lobo de cada manada es el líder: crece 1,45 veces, no pelea, observa a 16-26 bloques, aúlla para pedir refuerzos, huye si te acercas a menos de 10 y se vuelve desesperado (x1,5 de daño) si lo acorralan. Si el líder muere, la manada se retira. Huye cuando le queda menos del 35 % de vida y de un Wagpig sano.",
            "Bosques y taiga en grupos de 2 a 4. En el bosque oscuro es más frecuente (grupos de 3 a 5). Solo aparece en lugares oscuros y lejos de aldeas.",
            "Mordisco que roba prana (Hambre) cuando tiene hambre. Te nota desde más lejos cuanto más olor de la Bruja lleves; con olor 3 o más sigue tu rastro.",
            "Vida 22 · Daño 4 · Velocidad 0,33 · Rango de seguimiento 52. Botín: no tiene botín propio definido.");
        put("bestiary/guiltylowe", "guiltylowe", 28,
            "Mabeast del tamaño de un caballo: cabeza de león de ojos rojos, cuerpo de cabra y una serpiente por cola. Cazadora sigilosa.",
            "Acecha agazapada mientras no la miras y se queda inmóvil si la observas. De cerca salta encima, muerde una vez, se retira y vuelve a acechar.",
            "Bosques profundos: bosque oscuro y taiga de árboles gigantes. Solo aparece en la oscuridad y lejos de lo construido. Sola.",
            "Salto de emboscada a unos 7 bloques. Se puede cortar el acecho sin quitarle la vista de encima.",
            "Vida 45 · Daño 7 · Armadura 2. Botín: colmillo de Guiltylowe (flechas) y cuero.");
        put("bestiary/orthrus", "orthrus", 36,
            "Perro demoníaco de dos cabezas, pelaje negro, cuernos y garras largas. Un depredador de élite.",
            "Cada cabeza vigila por su lado. Aúlla al fijar una presa y la persigue de frente. Si la caza se alarga sin alcanzarte, desiste.",
            "Taiga nevada y arboledas de montaña, en la oscuridad. Nunca más de uno cerca.",
            "Muerde con una cabeza y luego con la otra; el tercer golpe es un zarpazo que te lanza hacia atrás.",
            "Vida 90 · Daño 9 · Armadura 4. Botín: cuerno de Orthrus (harina de hueso) y huesos.");
        put("bestiary/snow_blight", "snow_blight", 36,
            "Simio demoníaco blanco y pardo, de ojos amarillos y un cuerno en la frente. Se enfurece con facilidad.",
            "Defiende su territorio: primero se golpea el pecho como advertencia. Si te quedas cerca o lo hieres, ataca. No se aleja de su zona.",
            "Regiones nevadas, en la oscuridad. Solo.",
            "Golpe con los dos puños y bolas de nieve que caen donde estabas: apártate de los copos. El impacto te frena unos segundos. No daña bloques.",
            "Vida 80 · Daño 10 · Armadura 6. Botín: piel de Snow Blight (cuero) y bolas de nieve.");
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

        putMagic("return_by_death", "4A7DFF:6",
            "Retorno por Muerte: al morir vuelves al último punto de control y el mundo retrocede contigo. En el canon es el poder que otorga la Bruja de la Envidia.",
            "Una muerte normal te lleva al punto de control más reciente y no gasta el historial. El diario de bloques deshace los cambios del mundo hasta el inicio de ese tramo. Tus memorias y tus habilidades se conservan; los tiempos de espera y los recursos actuales retroceden.",
            "Es la mecánica central del mod: no se obtiene ni se pierde.",
            "Si mueres en bucle, el punto de control más reciente se descarta y vuelves uno más atrás; cada bucle retrocede una vez más, hasta el más antiguo, que nunca se descarta. El historial no se borra jamás. El Santuario, el bosque, el Jardín y los sitios del Culto nunca se deshacen.",
            "Cada regreso suma olor de la Bruja: +150 de olor fresco y +20 de sedimento.");
        putMagic("scent", "9C5CFF:5",
            "El olor de la Bruja es el miasma de la Bruja de la Envidia que queda pegado a quien vuelve de la muerte. No es una barra de corrupción, y tú no lo percibes.",
            "Lo perciben las Mabeasts y el Culto. Los Wolgarm te notan desde más lejos y, con nivel 3 o más, siguen tu rastro. Los cultistas te detectan desde más lejos, y más olor atrae más encuentros del Culto. Las ratas de alas negras sienten curiosidad desde el nivel 2.",
            "Aumenta cada vez que vuelves de la muerte.",
            "En el Jardín de Echidna no pasa nada de la Bruja: su reino está protegido.",
            "Escala de 0 a 1000, con niveles en 150, 400, 700 y 900. Cada regreso suma 20 de sedimento (permanente, tope 600) y 150 de olor fresco, que se disipa mientras vives (12 minutos de vida media por defecto, configurable).");
        putMagic("wolgarm_curse", "D04A4A:5",
            "La maldición del Wolgarm: su mordisco maldice por contacto, y la maldición se activa pasado un tiempo.",
            "La maldición se activa 10 minutos de juego después del mordisco (en el canon pasa medio día: es una adaptación). Cuando está activa, cada 10 segundos recibes Debilidad y Hambre.",
            "Un mordisco de Wolgarm.",
            "Una maldición por Wolgarm y por jugador, hasta 8. Matar al Wolgarm que la lanzó rompe su maldición. Return by Death vuelve a antes del mordisco: una maldición lanzada después del punto de control deja de existir.",
            "Se activa a las 12.000 ticks del mordisco.");

        putMagic("soul", "BFD8FF:6",
            "El alma es lo que cada ser es, más allá de su cuerpo. No todas son iguales.",
            "Un alma puede estar entera, perturbada o forzada según lo que le pase. Las heridas del cuerpo y las del alma no son la misma cosa.",
            "Se entiende al vivirlo, y conversando con quien sepa mirar.",
            "No hay forma de medirla a simple vista.",
            "Anotaciones incompletas.");
        putMagic("od", "7FE0C0:5",
            "El Od es el componente espiritual propio de cada ser. No es el maná del mundo ni un recurso común.",
            "Puede estar sereno, revuelto o ser drenado, por ejemplo por la maldición de un Wolgarm.",
            "Cada ser nace con el suyo.",
            "Gastar el Od es gastarse a uno mismo.",
            "Anotaciones incompletas.");
        putMagic("od_lagna", "E8F0FF:9",
            "Od Lagna es aquello a lo que vuelven las almas y por lo que fluye el mundo. No es un lugar al que se pueda caminar.",
            "Recibe las almas de quienes mueren y sostiene la relación entre los seres vivos y el mundo.",
            "Solo se sabe de él por lo que se presencia y por lo que otros explican.",
            "Se desconoce casi todo. Nadie puede afirmar que lo controla.",
            "Anotaciones incompletas.");
        putMagic("gate", "5CC8FF:4",
            "La Puerta es el mecanismo de cada individuo para manejar maná. El maná es la energía de la magia; la Puerta no es el Od.",
            "Algunas cosas la fuerzan: una maldición que drena o la cercanía prolongada de un Factor de Bruja.",
            "Cada persona tiene la suya, con capacidades distintas.",
            "Forzada, conviene no exigirle nada.",
            "Anotaciones incompletas.");
        putMagic("witch_factor", "C04AD0:7",
            "Un Factor de Bruja es un elemento extraordinario ligado a una Autoridad. No es maná ni Od.",
            "Su cercanía altera el alma: una persona común sufre interferencias. No todas las almas reaccionan igual.",
            "No se conoce una forma de tomarlo por voluntad propia.",
            "Cada Autoridad tiene sus propias reglas.",
            "Los documentos del Culto lo mencionan.");

        putMagic("soul_marks", "F0C0FF:8",
            "Algunas experiencias dejan una marca en el alma que no se borra. Ni siquiera volviendo atrás.",
            "Una marca cambia lo que percibes: un peligro que ya te alcanzó, una atadura que ya cortaste o un poder que ya te rozó se sienten antes o desde más lejos.",
            "Se ganan viviendo ciertas cosas, a veces muriendo por ellas.",
            "No todas las almas conservan las mismas.",
            "Anotaciones incompletas.");
        putMagic("lesser_spirits", "A0FFC8:8",
            "Pequeñas luces que a veces se juntan de noche en los bosques.",
            "Parecen curiosas con las personas. No todas las personas reciben la misma respuesta.",
            "Se ven de noche, a cielo abierto y entre árboles.",
            "No hacen daño ni responden a órdenes.",
            "Anotaciones incompletas.");

        putHistory("soul_departures", "D8E8FF:7",
            "Cuando muere alguien, su alma vuelve a Od Lagna. A veces queda un rastro en el lugar.",
            "Los rastros pueden sentirse al pasar. Algunos se ven turbios, como si algo hubiera enturbiado lo que se recibió.",
            "El registro pertenece al mundo: si el mundo retrocede, lo que pasó después deja de estar.",
            "Se relaciona con el alma y con Od Lagna.");
        putHistory("od_lagna_gaps", "8090B0:5",
            "Hay cosas que parecen no estar anotadas en ninguna parte.",
            "Un lugar donde alguien recuerda haber caído, aunque no haya ocurrido. Algo inmenso que busca y no encuentra.",
            "No hay registros. Solo lo que tú viste.",
            "Sin explicación por ahora.");
        putHistory("echidna_notes_1", "C9A7FF:5",
            "«Observación primera. El sujeto percibe su propio Od antes de saber nombrarlo.»",
            "El Od es de cada ser; no es maná ni Puerta. Lo anoto como observación, no como conclusión.",
            "Primera conversación sobre el alma, en el Jardín.",
            "Continúa si traes algo nuevo en otro té.");
        putHistory("echidna_notes_2", "C9A7FF:6",
            "«Hipótesis. Las almas vuelven a Od Lagna y allí se recibe lo que fueron. Hay que ver qué recibe de esta.»",
            "Una hipótesis no es una respuesta. Antes de seguir, pregunté si el sujeto quería oír lo que yo encontrara.",
            "Segunda conversación sobre el alma.",
            "Pendiente de comprobar.");
        putHistory("echidna_notes_3", "C9A7FF:7",
            "«Contradicción. Lo que esperaba encontrar no es lo que hay.»",
            "He tenido que descartar una hipótesis que me gustaba. Las preguntas que quedan no se responden desde esta mesa.",
            "Tercera conversación sobre el alma.",
            "Todavía abierto.");

        putHistory("wedge_resonance", "FFD890:6",
            "Un objeto puede responder a quien lo sostiene.",
            "La respuesta cambia con lo que hayas vivido. No a todas las personas les pasa lo mismo.",
            "Se siente al tenerlo en la mano.",
            "No sabes por qué.");
        putHistory("tree_anomaly", "9CD08A:7",
            "Hay un lugar donde lo que queda escrito de ti no coincide consigo mismo.",
            "No es un daño ni una maldición: lo extraño está en el registro, no en el cuerpo.",
            "Se percibe estando allí, más de una vez.",
            "Sin explicación por ahora.");
        putHistory("mist_records", "C8D0E0:5",
            "La niebla de la Ballena Blanca distorsiona lo que Od Lagna tiene anotado.",
            "Lo anotado puede quedar borroso, corrido de lugar, sin nombre o contradecirse. No desaparece.",
            "Si el mundo retrocede, también retrocede lo que la niebla alteró después.",
            "Se relaciona con las partidas.");
        putHistory("envy_silence", "8A4BB0:5",
            "A veces algo cercano reacciona y no dice nada.",
            "No explica ni pide. Solo está.",
            "Lo que viviste es el único registro.",
            "Sin explicación por ahora.");
        putHistory("others_notice", "FFC0C8:6",
            "Otras personas y espíritus notan cosas en ti, cada quien a su manera.",
            "Nadie ve todo. Lo que uno percibe como olor, otro lo nota en la cara o en el Od.",
            "Se descubre hablando con ellos.",
            "Si el mundo retrocede, ellos no recuerdan haberlo dicho. Tú sí.");

        putHistory("petelgeuse", "8A3FC0:6",
            "Petelgeuse Romanée-Conti se presenta como Arzobispo del Pecado de la Pereza, del Culto de la Bruja. Habla de diligencia y de amor.",
            "Golpea con manos que casi nadie ve. Cuando se esfuerza demasiado queda sin aliento: ese es el momento.",
            "Si cae, su cuerpo cambia. Y aun vencido, no parece haberse ido.",
            "Lo demás, por ahora, no se sabe.");

        putHistory("memories", "E9D08A:6",
            "Registro de Memorias: tu libro personal de lo que recuerdas entre ciclos. Cada jugador tiene el suyo.",
            "Guarda ciclos (los 100 más recientes en detalle; los viejos siguen sumando en los totales), recuerdos únicos por tipo y clave (hasta 1000), eventos de cada ciclo y decisiones. Los tipos de recuerdo son lugar, criatura, muerte, evento, decisión y objeto.",
            "Se lee en el atril de la sala de archivo del Santuario. En solitario o como administrador también con /zerosanctuary.",
            "Morir no borra tus memorias: Return by Death y los puntos de control no las tocan. De este libro sale el olor de la Bruja.");
        // Sites of exploration (ZeroCheckpoint original content, see EXPLORACION.md). Each entry is unlocked by revealing the secret that explains the place.
        putHistory("refugio_cartografos", "8FB3C8:5",
            "El Refugio de los Cartógrafos: un puesto subterráneo del gremio de cartógrafos que vigilaba las rutas de migración de las mabestias. Cinco miembros desaparecieron sin dejar cuerpos a la vista.",
            "Dos diarios se acusaban entre sí de haber sellado el archivo. El contrato de resguardo muestra que el archivo se cierra solo cuando el mapa maestro sale de la mesa: nadie traicionó a nadie.",
            "Diario de Ilse Varner, diario de Dorn Kess, contrato de resguardo, mapa de rutas marcado y último registro del refugio inferior.",
            "Contenido original de ZeroCheckpoint, sin relación con las brujas ni con otros sitios del mapa.");
        putHistory("casa_de_postas", "C8A878:5",
            "La Casa de Postas del Paso Seco: posada de relevo de mensajeros y depósito de correo. Se vació en una noche, con el libro de correos mutilado y el establo cerrado desde dentro.",
            "El maestro de postas dejó de enviar mensajeros al vado tras perder a seis, y retuvo cuarenta y dos cartas para conservar su licencia. El vado es el peligro real.",
            "Libro de cuentas, registro de correos, nota de la cocina, cartas sin entregar y correo retenido.",
            "Contenido original de ZeroCheckpoint.");
        putHistory("taller_herbolario", "7FB26A:5",
            "El Taller del Herbolario: un invernadero oculto donde un herbolario cultivaba una enredadera que se alimentaba del maná del suelo.",
            "La planta aprendió a seguir a la gente. El herbolario no la destruyó; cerró la cámara de cultivo para que nadie cargara con lo que había aprendido de ellos.",
            "Cuaderno de siembra de Lena, herbario, semillas marcadas, notas de Osric y última página.",
            "Contenido original de ZeroCheckpoint.");
        putHistory("gremio_cartografos", "8FB3C8:4",
            "El Gremio de Cartógrafos: una organización que levantaba mapas de rutas y de migraciones. Tienes una sola referencia, una bitácora de guardia incompleta.",
            "Hipótesis: mantenía puestos permanentes en lugares remotos. Falta saber quién los comandaba y por qué uno dejó de reportar.",
            "Bitácora de guardia del Refugio de los Cartógrafos.",
            "La entrada se actualizará si reúnes más registros del gremio.");
        putHistory("maestros_de_postas", "C8A878:4",
            "Los maestros de postas: encargados de las casas de relevo y del correo en los caminos. Solo conoces un libro de cuentas con un asiento inquietante.",
            "Hipótesis: respondían por la licencia de cada posada ante el reino. Aún no sabes qué ocurría cuando un mensajero no volvía.",
            "Libro de cuentas de la Casa de Postas del Paso Seco.",
            "Se completará si descubres qué pasó en esa casa.");
        putHistory("enredadera_de_mana", "7FB26A:4",
            "La enredadera de maná: una planta cuyas nervaduras repiten el dibujo de las líneas de maná del suelo. Solo hay un herbario pegado como evidencia.",
            "Hipótesis: crece sobre el maná del suelo. Falta saber cómo se comporta frente a las personas.",
            "Herbario del Taller del Herbolario.",
            "Se completará si reúnes los cuadernos de siembra.");
        putHistory("capilla_manantial", "6FC3D9:6",
            "La Capilla del Manantial Olvidado: un santuario sobre un manantial sellado. Una aldea ofrendaba en orden estacional para regular su caudal.",
            "El sello no encierra nada: regula el agua a cambio de ofrendas exactas. La aldea dejó de ofrendar bien, el manantial se volvió inestable y cada bando culpó al otro.",
            "Diario del padre Maren Teodel, carta de una aldeana, registro de ofrendas, libro de liturgia y cuenco de monedas.",
            "Contenido original de ZeroCheckpoint.");
        putHistory("mansion_alder", "B08A5A:6",
            "La Mansión de la Casa Alder: una casa noble menor que perdió su título la misma noche en que preparó una cena de compromiso con doce lugares.",
            "No hubo tragedia ni maldición: el señor sirvió una mesa para nadie para aparentar una prosperidad que ya no tenía. El duodécimo puesto era para un visitante del registro que no iba a venir.",
            "Libro de visitas, invitación, cuaderno de la cocinera, diario de Edric Alder y el aviso del registro.",
            "Contenido original de ZeroCheckpoint.");
        putHistory("culto_atalaya_ceniza", "D04A4A:6",
            "Atalaya de la Ceniza: El Culto de la Bruja la levantó sobre un cruce de caminos, con piedra de una cantera cercana y madera de abeto.",
            "Vigilar el cruce, anotar quién pasa y retener a quien el Guía considere útil o peligroso. La torre es la parte visible; el cuartel y el calabozo están bajo el patio. Una cautiva desapareció del calabozo y el puesto se llenó de acusaciones. Cada papel cuenta una versión distinta de quién abrió la reja.",
            "Documentos hallados: Libro de guardias, Orden de la noche, Carta que no se envió, Registro de huéspedes, Marcas en la pared de la celda.",
            "Contenido original de ZeroCheckpoint. Reunir el libro de guardias, el registro del calabozo y la carta de la adepta muestra quién fue y a dónde lo mandaron; el hilo lleva a una instalación mayor.");
        putHistory("culto_peaje_camino", "D04A4A:6",
            "Casa de Peaje del Camino Largo: Una cofradía de la Bruja que se hacía pasar por cobradores de la corona. Levantó la casa de peaje con vigas de abeto sobre una ruta de carretas.",
            "Cobrar el diezmo a los viajeros, mirar quién trae libros o medallones y apartar a quien llevara cosas que el Culto buscaba. Un día dejaron de cobrar y la barrera quedó abierta. En el sótano quedan celdas, tarifas y un libro de quienes no siguieron camino.",
            "Documentos hallados: Tarifa del camino, Orden del Alguacil, Libro de los que no siguieron, Queja del adepto contador, Cinta roja en una celda.",
            "Contenido original de ZeroCheckpoint. La tarifa pública, el libro secreto y las órdenes del Alguacil se contradicen: leerlos juntos dice qué buscaban y por qué se fueron sin llevarse los libros.");
        putHistory("culto_convento_silencio", "D04A4A:6",
            "Convento del Silencio Rojo: Las Hermanas del Silencio, una orden de ermitañas, lo levantaron con piedra de río y madera oscura. Hace treinta años el Culto de la Bruja lo tomó sin quemar nada: conservó la fachada y llenó los subsuelos.",
            "Convertido en casa de capítulo del Culto: la capilla sigue abierta a los peregrinos, y bajo el claustro hay una cripta ritual, calabozos, un archivo y un laboratorio. Las crónicas dicen que las hermanas abrazaron la fe por su voluntad. El diario de la novicia y la lista de los calabozos dicen otra cosa.",
            "Documentos hallados: Crónica de la abadesa Ysolde, Diario de la novicia Aldara, Lista del refectorio, Libro de horas con una página añadida, Receta de la ceniza callada.",
            "Contenido original de ZeroCheckpoint. Hay que reunir la crónica, el diario, la lista de las hermanas y los registros del calabozo para saber qué pasó con las que no aparecen en el refectorio; el campanario guarda una entrada que no figura en ningún plano.");
        putHistory("culto_cantera_hundida", "D04A4A:6",
            "Cantera Hundida de Orvane: Una cantera de pizarra que se hundió hace veinte años sepultando una galería entera. El Culto de la Bruja la reabrió y la excavó hasta ampliarla.",
            "Ocultar bajo la roca una forja, barracas, calabozos y una cámara de culto, con el pretexto de buscar una cámara sellada que según sus escritos estaba bajo las galerías. Los canteros excavaron meses sin encontrar nada. El Guía dio la orden de seguir. Entre papeles hay tres versiones de qué buscaban.",
            "Documentos hallados: Cuaderno del capataz, Orden de la gran obra, Diario de un picapedrero, Inventario de la forja, Lista de presos de la cantera.",
            "Contenido original de ZeroCheckpoint. Reunir el cuaderno del capataz, las órdenes de la obra y los sermones revela qué había realmente bajo la cantera, y por qué el Guía dejó la sala sin custodia al final.");
        putHistory("culto_fortaleza_velos", "D04A4A:6",
            "Fortaleza de los Velos: Los Velos son el consejo de Guías mayores del Culto de la Bruja. Levantaron la fortaleza con piedra gris traída de otra región, alrededor de un patio de armas, sobre las criptas de una abadía antigua.",
            "Sede de gobierno de las instalaciones menores: reciben órdenes, informes y presos; guardan el archivo, los laboratorios y la cámara del Campeón. Hacia fuera es una fortaleza cerrada con un solo portal. El consejo se partió en una votación sobre qué hacer con los puestos que habían perdido su Guía. Cada facción dejó papeles para probar que tenía razón. Nils Brandt, trasladado desde una atalaya, murió en la cárcel antes de poder declarar.",
            "Documentos hallados: Registro del portal, Orden de la guardia mayor, Carta de Nils Brandt, Inventario de la armería, Sermón de los Velos.",
            "Contenido original de ZeroCheckpoint. Las actas, el archivo, las listas de presos y las cuentas de la armería se contradicen; los tres sellos del consejo, repartidos por el subsuelo, abren la cámara del Campeón. Hay un camino secreto por los establos.");
        putHistory("culto_catacumbas_ojo", "D04A4A:6",
            "Catacumbas del Ojo: Galerías funerarias de un pueblo que desapareció por una peste hace ochenta años. El Culto de la Bruja las ocupó y las amplió hasta convertirlas en el mayor complejo subterráneo de la región.",
            "Un archivo, celdas de penitencia y, en el fondo, la nave del Ojo: un círculo inmenso donde el Culto dice vigilar algo. Una sola escalera baja desde una capilla enterrada. Dos facciones se acusaron de lo mismo: unos dicen que el Ojo vigila, otros que es el Culto el que debe vigilarlo. Ninguna probó nada y las catacumbas quedaron con los papeles de las dos.",
            "Documentos hallados: Inscripción de la entrada, Diario del enterrador, Registro del osario, Catálogo del scriptorium, Tratado del Ojo.",
            "Contenido original de ZeroCheckpoint. El tratado, el sermón, el grabado de la nave y la última acta muestran que el Ojo no vigila nada; el cuaderno del carcelero abre un camino que no pasa por la nave.");
        putHistory("cult", "D04A4A:7",
            "El Culto de la Bruja: facción hostil del mundo principal, con 7 clases de seguidores: común, adepto y guía (masculinos y femeninos) y el Campeón de seis brazos.",
            "Viven en cuatro tipos de sitio (campamento, reunión, bodega y archivo), que se construyen una sola vez por mundo. Además aparecen en patrullas inesperadas y en transportes de documentos que marchan hacia su sitio más cercano.",
            "Sus 3 evangelios y 3 documentos se encuentran en sus cofres. El Campeón lleva el factor de la Pereza.",
            "Perciben el olor de la Bruja. Return by Death nunca revierte sus sitios.");
        putHistory("witch_envy", "6B3FA0:5",
            "La Bruja de la Envidia (Satella): según el canon, de ella procede Return by Death. Su sombra acompaña a quien vuelve.",
            "La silueta de sombra existe solo para el jugador que carga el olor: cruza tu campo de visión, te observa desde lejos o aparece fuera de tu vista y desaparece cuando la miras. Nunca ataca.",
            "Su influencia se nota en el olor y la silueta; no hay otros registros sobre ella en el mod.",
            "En el Jardín de Echidna su influencia no existe: el reino está protegido.");
    }

    static { FaunaLore.register(S); }

    public static Sheet of(String entryId) { return S.get(entryId); }
    public static Map<String, Sheet> all() { return java.util.Collections.unmodifiableMap(S); }
}
