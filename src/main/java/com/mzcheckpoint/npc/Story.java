package com.mzcheckpoint.npc;

/**
 * Arco 1: hasta dónde llegó cada jugador (sin clases de Minecraft). La etapa retrocede con Return by Death.
 * 0: recién llegado. 1: Alden le dio techo (capítulo 1). 2: lleva la comida a la forja. 3: conoció el taller (capítulo 2).
 * 4: lleva los suministros a Liria. 5: junta flores. 6 y 7: ordena los remedios. 8: recibió el remedio (capítulo 3).
 * 9: Serah le advirtió sobre los caminos (capítulo 4; la ronda es opcional). 10 a 12: biblioteca. 13: consultó el libro sobre la
 * memoria (capítulo 5). 14: invitado a la reunión. 15: hubo reunión (capítulo 6).
 * 16: Serah avisa de un rastro. 17: vio las huellas. 18: Maelis no reconoce la especie. 19: barricadas y brea listas. 20: listo
 * para defender el pueblo. 21: la Mabeastia cayó. 22: Alden le ofrece quedarse: fin del Arco 1.
 * Arco 2, capítulo 1 (pueblo Mathers): 23 llegó. 24 preguntó por la maldición. 25 amaneció. 26 a 28: reparte provisiones.
 * 29 repartidas. 30 advertido sobre Roswaal. 31 oyó los rumores. 32 busca las ovejas. 33 las trajo. 34 cenó. 35 partió.
 * Capítulo 2 (mansión, {@link MathersMansion}): 36 en la puerta. 37 en el despacho. 38 aceptado. 39 con habitación.
 * 40 habló con Rem. 41 habló con Ram. 42 con ambos. 43 Roswaal quedó observando.
 * Capítulos 3 a 7 ({@link MathersLoop}): 44 la mañana. 45 lleva el té. 46 lo entregó. 47 lleva el libro. 48 lo entregó.
 * 49 en el despacho, de noche. 50 salió de la mansión: fin del Arco 2.
 * Arco 3, capital ({@link CapitalArc}): 51 llegó. 52 ayuda a Emilia. 53 sabe de la taberna. 54 la guardia se negó.
 * 55 habló con Felt. 56 pelea con Elsa.
 * Arco 3, mansión ({@link MathersArc3}): 60 despertó. 61 Beatrice lo echó. 62 paseó con Emilia. 63 y 64 tareas. 65 entregadas.
 * 66 habló con Ram. 67 segunda visita a la biblioteca. 68 cenó. 69 habló con Roswaal. 70 salió con Emilia y Rem.
 * Arco 3, regreso ({@link ValdoriaRuin}): 71 vio Valdoria destruida. 72 lo aceptó: fin del Arco 3.
 */
public final class Story {
    private Story() {}

    /** La comida que Alden manda a la forja: pan con este nombre. */
    public static final String PARCEL = "Comida para Daren";

    public static final String SUPPLIES = "Suministros para Liria";
    public static final String REMEDY = "Remedio de Liria";
    /** Flores pequeñas que pide Liria. */
    public static final int FLOWERS = 3;

    /** Troncos que pide Daren para las barricadas y breas que entrega. */
    public static final int LOGS = 8, PITCH = 6;

    /** La etapa que queda tras entrar a un nodo de conversación; la misma si ese nodo no la cambia. */
    public static int after(String node, int stage) {
        if (node.equals("lodging") && stage == 0) return 1;
        if (node.equals("errand") && stage == 1) return 2;
        if (node.equals("delivery") && stage == 2) return 3;
        if (node.equals("errand_liria") && stage == 3) return 4;
        if (node.equals("supplies") && stage == 4) return 5;
        if (node.equals("herbs") && stage == 5) return 6;
        if (node.equals("sort1_ok") && stage == 6) return 7;
        if (node.equals("sort2_ok") && stage == 7) return 8;
        if (node.equals("roads") && stage == 8) return 9;
        if (node.equals("books") && stage == 9) return 10;
        if (node.equals("shelf1_ok") && stage == 10) return 11;
        if (node.equals("shelf2_ok") && stage == 11) return 12;
        if (node.equals("book_memory") && stage == 12) return 13;
        if (node.equals("meeting") && stage == 13) return 14;
        if (node.equals("tracks") && stage == 15) return 16;
        if (node.equals("report") && stage == 17) return 18;
        if (node.equals("barricades") && stage == 18) return 19;
        if (node.equals("hunt") && stage == 19) return 20;
        if (node.equals("stay") && stage == 21) return 22;
        String[] mathers = {"mz_curse", null, "mz_errand", "mz_parcel_a", "mz_parcel_b", "mz_parcel_c", "mz_warning",
            "mz_rumor", "mz_animals", null, "mz_dinner", "mz_farewell"};
        if (stage >= 23 && stage <= 34 && node.equals(mathers[stage - 23])) return stage + 1;
        return stage;
    }

    /** Color de una opción de diálogo. */
    public static final int TALK = 0, MAIN = 1, SIDE = 2;

    /**
     * Qué función cumple esa opción en este momento: hace avanzar la historia principal, un encargo secundario, o es solo
     * charla. En las preguntas con dos respuestas, ambas son de la misión, para no delatar la correcta.
     */
    public static int kind(String npc, String node, int stage) {
        if (after(node, stage) != stage) return MAIN;
        boolean main = switch (node) {
            case "errand_lost", "errand_liria_lost" -> true;
            case "shelf1_bad" -> stage == 10;
            case "shelf2_bad" -> stage == 11;
            case "sort1_bad" -> stage == 6;
            case "sort2_bad" -> stage == 7;
            case "barricades_ask" -> stage == 18;
            case "pitch" -> stage == 20;
            case "mz_lost" -> stage >= 26 && stage <= 28;
            // el primer encargo de Alden es parte del capítulo de llegada
            case "help", "thanks" -> npc.equals("alden") && stage <= 1;
            default -> false;
        };
        if (main) return MAIN;
        return node.equals("help") || node.equals("thanks") || node.equals("patrol") ? SIDE : TALK;
    }

    /** El aviso en pantalla al pasar a una etapa, o null. */
    public static String title(int stage) {
        return switch (stage) {
            case 1 -> "Capítulo 1 — La llegada";
            case 2 -> "Capítulo 2 — Un primer día";
            case 4 -> "Capítulo 3 — Las plantas de Liria";
            case 9 -> "Capítulo 4 — La guardia del pueblo";
            case 10 -> "Capítulo 5 — La biblioteca";
            case 14 -> "Capítulo 6 — La reunión del pueblo";
            case 16 -> "La amenaza del oeste";
            case 22 -> "Arco 1 completado";
            case 23 -> "Arco 2 — El territorio Mathers";
            case 35 -> "Arco 2, capítulo 1 completado";
            case 36 -> "Capítulo 2 — La residencia Mathers";
            case 43 -> "Arco 2, capítulo 2 completado";
            case 50 -> "Arco 2 completado";
            case 51 -> "Arco 3 — La capital";
            case 60 -> "Arco 3 — La mansión Mathers";
            case 70 -> "La salida al pueblo";
            case 71 -> "Arco 3 — El regreso a Valdoria";
            case 72 -> "Arco 3 completado";
            case 73 -> "Arco 4 — Las cenizas de Valdoria";
            case 80 -> "Arco 4 completado";
            case 81 -> "Arco 5 — El Gran Árbol de Flugel";
            case 86 -> "La Ballena Blanca ha caído";
            default -> null;
        };
    }
}
