package com.mzcheckpoint.npc;

/**
 * Arco 1: hasta dónde llegó cada jugador (sin clases de Minecraft). La etapa retrocede con Return by Death.
 * 0: recién llegado. 1: Alden le dio techo (capítulo 1). 2: lleva la comida a la forja. 3: conoció el taller (capítulo 2).
 */
public final class Story {
    private Story() {}

    /** La comida que Alden manda a la forja: pan con este nombre. */
    public static final String PARCEL = "Comida para Daren";

    /** La etapa que queda tras entrar a un nodo de conversación; la misma si ese nodo no la cambia. */
    public static int after(String node, int stage) {
        if (node.equals("lodging") && stage == 0) return 1;
        if (node.equals("errand") && stage == 1) return 2;
        if (node.equals("delivery") && stage == 2) return 3;
        return stage;
    }

    /** El aviso en pantalla al pasar a una etapa, o null. */
    public static String title(int stage) {
        return switch (stage) {
            case 1 -> "Capítulo 1 — La llegada";
            case 2 -> "Capítulo 2 — Un primer día";
            default -> null;
        };
    }
}
