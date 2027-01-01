package com.mzcheckpoint.npc;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

/**
 * Lo que el jugador puede decir en las escenas y lo que queda de eso. Una escena pide una elección con una línea
 * {@code {"?", id}}; una línea con un tercer valor {@code "id=opcion"} solo se dice si se eligió eso. Las decisiones quedan
 * guardadas junto a los recuerdos, así que Return by Death no las borra: valen las de la última vez que se eligieron.
 */
final class Choices {
    private Choices() {}

    /** {@code reply}: lo que sigue; {@code fails}: era la respuesta equivocada. */
    record Option(String id, String label, String[][] reply, boolean fails) {}

    private static Option option(String id, String label, String[][] reply) { return new Option(id, label, reply, false); }
    private static Option wrong(String id, String label, String[][] reply) { return new Option(id, label, reply, true); }

    static final Map<String, List<Option>> ALL = new java.util.HashMap<>(Map.of(
        "llegada", List.of(
            option("franco", "No tengo mucho que contar. Solo un problema.", new String[][] {{"ram", "Por lo menos es breve."}}),
            option("broma", "Un desastre con piernas. Y con una maldición.", new String[][] {{"ram", "Ram ya había notado lo primero."}}),
            option("formal", "Perdonen que llegue sin avisar.", new String[][] {{"rem", "Rem agradece la cortesía."}})),
        "ayuda", List.of(
            option("desinteres", "Te ayudo. No quiero nada a cambio.", new String[][] {{"chica", "...Eso no suele pasar."}}),
            option("trato", "Te ayudo, y después me ayudas tú.", new String[][] {{"chica", "Me parece justo. Acepto."}})),
        "felt", List.of(
            option("peligro", "Quien te la encargó no piensa pagarte: va a matarte.",
                new String[][] {{"felt", "Qué forma más rara de regatear... Igual voy a tener los ojos abiertos."}}),
            option("precio", "Puedo ofrecerte algo mejor que lo que te prometieron.",
                new String[][] {{"felt", "Eso ya me interesa. Pero quiero verlo."}})),
        "cena", List.of(
            option("callar", "Todavía no.", new String[][] {{"roswaal", "Una lástima. La curiosidad es paciente."}}),
            option("contar", "Algunos lugares me suenan, aunque no sé por qué.",
                new String[][] {{"roswaal", "Vaya. Eso sí que es interesante."}})),
        "promesa", List.of(
            option("verdad", "Cuando sepa quién soy, te lo voy a contar todo.", new String[][] {{"Serah", "Le voy a cobrar esa promesa."}}),
            option("quedarme", "No puedo prometerte respuestas. Solo que no me voy a ir.",
                new String[][] {{"Serah", "...Eso, al menos, puedo comprobarlo."}})),
        "coartada", List.of(
            wrong("memoria", "No recuerdo nada. Es la verdad.",
                new String[][] {{"roswaal", "Ya escuché esa historia. Dejó de entretenerme."}, {"ram", "Ram cierra la puerta."}}),
            wrong("amenaza", "Sé lo que piensan hacerme.",
                new String[][] {{"roswaal", "¿Ah, sí? Entonces no puedo dejarte contarlo."}}),
            option("comerciante", "Soy un comerciante viajero. Llegué por casualidad.", new String[][] {
                {"roswaal", "¿Un comerciante? ¿Sin mercancía?"},
                {"", "Por eso necesito seguir camino."},
                {"roswaal", "Muy bien. No te retendré. La capital de Lugunica queda al final del camino del sur."},
                {"roswaal", "Espero que nuestros caminos vuelvan a cruzarse, joven visitante."}}))));

    // los encargos se aceptan o se rechazan igual que cualquier otra respuesta
    static {
        for (Errands.Errand e : Errands.ALL)
            ALL.put(e.key(), List.of(option("si", e.yes(), new String[0][]),
                wrong("no", "Ahora no puedo.", new String[][] {{e.who(), "Está bien. Otra vez será."}})));
    }

    static boolean chose(MinecraftServer server, UUID player, String condition) {
        NpcData data = NpcStore.get(server);
        return data != null && data.copy().memories("decision", player).contains(condition);
    }

    /** Guarda la elección, reemplazando la que hubiera para la misma pregunta. */
    static void remember(MinecraftServer server, UUID player, String choice, String option) {
        NpcStore.update(server, d -> {
            d.memories("decision", player).removeIf(m -> m.startsWith(choice + "="));
            d.memories("decision", player).add(choice + "=" + option);
        });
    }
}
