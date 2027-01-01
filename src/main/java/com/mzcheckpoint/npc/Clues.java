package com.mzcheckpoint.npc;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * «Lo que sabes»: pistas que el jugador junta. Se guardan junto a los recuerdos: Return by Death no las borra, porque son
 * suyas. Ninguna responde quién atacó Valdoria ni qué guarda el árbol.
 */
final class Clues {
    private Clues() {}

    record Clue(String title, String text) {}

    static final Map<String, Clue> ALL = new LinkedHashMap<>();
    private static void add(String id, String title, String text) { ALL.put(id, new Clue(title, text)); }

    static {
        add("taberna", "La mujer de negro", "En la taberna de Rom espera una mujer de negro. Llegar solo no alcanza.");
        add("guardia", "La guardia", "Los caballeros no se mueven por un presentimiento. El pelirrojo prestó atención.");
        add("rem_motivo", "Rem y las visitas", "Rem dice que el señor no retiene a quien tiene un oficio claro y sigue su camino.");
        add("ram_noche", "Ram vigila", "Ram mira la casa de noche. Lo que más le llama la atención es quien parece esconder algo.");
        add("roswaal_oficio", "Roswaal pregunta", "A Roswaal le importa saber de qué vive cada quien. Un viajero sin oficio le parece sospechoso.");
        add("ruina_posada", "La posada", "La olla sigue en su sitio. No se llevaron comida.");
        add("ruina_fragua", "La fragua", "Las herramientas siguen colgadas. No vinieron a robar.");
        add("ruina_jardin", "La herboristería", "Los frascos están rotos estante por estante. Buscaban algo, con método.");
        add("ruina_guardia", "La guardia", "La campana no tiene marcas de uso reciente. La alarma llegó tarde, o no llegó.");
    }

    static boolean has(MinecraftServer server, ServerPlayer p, String id) {
        NpcData data = NpcStore.get(server);
        return data != null && data.copy().memories("pista", p.getUUID()).contains(id);
    }

    /** La anota una sola vez y avisa. true si era nueva. */
    static boolean learn(MinecraftServer server, ServerPlayer p, String id) {
        if (has(server, p, id) || !NpcStore.update(server, d -> d.memories("pista", p.getUUID()).add(id))) return false;
        p.displayClientMessage(Component.literal("Pista anotada: " + ALL.get(id).title() + " (tecla J)"), false);
        return true;
    }
}
