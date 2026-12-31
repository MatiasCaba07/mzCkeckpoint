package com.mzcheckpoint.npc;

import com.mzcheckpoint.dialogue.Conversation;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** La voz y las reglas de un personaje (sin clases de Minecraft). Cada vecino tiene la suya. */
public interface NpcScript {
    /**
     * Situación al conversar. "remembered" son los temas que el jugador recuerda, aunque el vecino no; "returned", que hubo un
     * Return by Death desde la última charla; "helped" y "known", cuántos otros vecinos ayudó o conoce; "carried", cuánto
     * lleva de lo que pide el encargo.
     */
    record Context(NpcProgress progress, Set<String> remembered, boolean night, boolean armed, boolean villageDiscovered,
                   boolean returned, boolean alarm, int helped, int known, int carried, int ingots, long day,
                   List<VillageLog.Known> events, int story, boolean parcel,
                   int flowers, int patrol, int logs, int pitch) {}

    /** Temas de la historia principal que este vecino ofrece ahora ({@link Story}). */
    default List<String> story(Context context) { return List.of(); }

    /** Algo que se puede encargar: cuántos lingotes de hierro cuesta y qué se recibe al día siguiente. */
    record Order(String id, String label, int ingots, String item) {}

    /** Recompensa a entregar: id del objeto y cantidad. */
    record Reward(String item, int count) {}

    /** Expresión (neutral, happy, worried, angry, laugh) y gesto (nombre de animación, o "" si ninguno). */
    record Mood(String expression, String gesture) {}

    Conversation.Content content(Supplier<Context> context);

    /** Cómo se lo llama antes de que se presente, o null para usar su oficio. */
    default String stranger() { return null; }

    /** Efectos de entrar a un nodo, sobre una copia del progreso. Devuelve la recompensa o null. */
    Reward enter(String node, NpcProgress progress);

    Mood mood(String node);

    /** Si el nodo es un tema que el jugador debe recordar. */
    boolean memorable(String node);

    /** Puntos relativos a la plaza que cuentan para el encargo, con clic derecho. */
    List<int[]> objectives();

    /** Cuántos carbones (o carbones vegetales) pide el encargo; 0 si no pide entrega. */
    int coalNeeded();

    String objectiveMessage(int done);

    /** Lo que dice si el jugador lo golpea. */
    String struck();

    /** Lo que se le puede encargar (vacío si no fabrica). */
    List<Order> orders();

    /** Lo que dice al recibir a alguien que entra en su local, o null. */
    String welcome();

    /** Lo que grita ante una amenaza, o null. */
    String warning();
}
