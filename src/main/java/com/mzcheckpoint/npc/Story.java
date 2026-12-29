package com.mzcheckpoint.npc;

/**
 * Arco 1: hasta dónde llegó cada jugador (sin clases de Minecraft). La etapa retrocede con Return by Death.
 * 0: recién llegado. 1: Alden le dio techo (capítulo 1). 2: lleva la comida a la forja. 3: conoció el taller (capítulo 2).
 * 4: lleva los suministros a Liria. 5: junta flores. 6 y 7: ordena los remedios. 8: recibió el remedio (capítulo 3).
 */
public final class Story {
    private Story() {}

    /** La comida que Alden manda a la forja: pan con este nombre. */
    public static final String PARCEL = "Comida para Daren";

    public static final String SUPPLIES = "Suministros para Liria";
    public static final String REMEDY = "Remedio de Liria";
    /** Flores pequeñas que pide Liria. */
    public static final int FLOWERS = 3;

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
        return stage;
    }

    /** El aviso en pantalla al pasar a una etapa, o null. */
    public static String title(int stage) {
        return switch (stage) {
            case 1 -> "Capítulo 1 — La llegada";
            case 2 -> "Capítulo 2 — Un primer día";
            case 4 -> "Capítulo 3 — Las plantas de Liria";
            default -> null;
        };
    }
}
