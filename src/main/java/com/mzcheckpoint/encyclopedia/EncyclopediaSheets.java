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
    public record Sheet(String model, int radius, String[] tabs) { }

    private static final Map<String, Sheet> S = new LinkedHashMap<>();
    private static void put(String id, String model, int radius, String resumen, String conducta, String habitat, String habilidades, String datos) { S.put(id, new Sheet(model, radius, new String[] {resumen, conducta, habitat, habilidades, datos})); }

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
    }

    public static Sheet of(String entryId) { return S.get(entryId); }
    public static Map<String, Sheet> all() { return java.util.Collections.unmodifiableMap(S); }
}
