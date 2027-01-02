package com.mzcheckpoint.npc;

import com.mzcheckpoint.campaign.ArcService;
import com.mzcheckpoint.lifaus.LifausService;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Qué tiene que hacer cada jugador, con quién y dónde: la misión principal (según la etapa de {@link Story}) y las
 * secundarias de los vecinos de Valdoria. Solo lee; no cambia nada del progreso.
 */
final class Quests {
    private Quests() {}

    private static final Map<UUID, List<QuestPayload.Entry>> sent = new HashMap<>();

    static void reset() { sent.clear(); }

    static void forget(UUID player) { sent.remove(player); }

    /** Una vez por segundo: manda la lista solo cuando cambió. */
    static void tick(MinecraftServer server) {
        NpcData data = NpcStore.get(server);
        if (data == null) return;
        boolean started = ArcService.campaignStarted(server);
        NpcData copy = data.copy(); // progress() crea entradas: nunca sobre los datos reales
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!ServerPlayNetworking.canSend(p, QuestPayload.TYPE)) continue;
            List<QuestPayload.Entry> list = started ? list(server, copy, p) : List.of();
            if (list.equals(sent.get(p.getUUID()))) continue;
            sent.put(p.getUUID(), list);
            ServerPlayNetworking.send(p, new QuestPayload(list));
        }
    }

    /** Adónde señalar; null si no hay un lugar concreto. */
    private record Goal(String text, BlockPos at) {}

    private static List<QuestPayload.Entry> list(MinecraftServer server, NpcData data, ServerPlayer p) {
        List<QuestPayload.Entry> out = new ArrayList<>();
        int stage = data.story(p.getUUID());
        Goal main = main(server, data, p, stage);
        out.add(entry("main", true, chapter(stage), main, p));
        secondary(server, data, p, stage, out);
        mathersErrands(server, data, p, stage, out);
        storyErrands(server, data, p, stage, out);
        // «lo que sabes»: el panel las muestra aparte
        Set<String> clues = data.memories("pista", p.getUUID());
        Clues.ALL.forEach((id, clue) -> {
            if (clues.contains(id)) out.add(new QuestPayload.Entry("pista_" + id, false, clue.title(), clue.text(), false, 0, 0, 0));
        });
        return out;
    }

    private static QuestPayload.Entry entry(String id, boolean main, String title, Goal goal, ServerPlayer p) {
        // las posiciones son del mundo principal: en otra dimensión no se señala nada
        BlockPos at = p.level().dimension() == Level.OVERWORLD ? goal.at() : null;
        return at == null ? new QuestPayload.Entry(id, main, title, goal.text(), false, 0, 0, 0)
            : new QuestPayload.Entry(id, main, title, goal.text(), true, at.getX(), at.getY(), at.getZ());
    }

    private static String chapter(int stage) {
        if (stage <= 22) return "Arco 1 — Valdoria";
        if (stage <= 50) return "Arco 2 — El territorio Mathers";
        if (stage <= 56) return "Arco 3 — La capital";
        if (stage <= 69) return "Arco 3 — La mansión Mathers";
        if (stage <= 72) return "Arco 3 — El regreso a Valdoria";
        if (stage <= 79) return "Arco 4 — Las cenizas de Valdoria";
        return "Arco 5 — El Gran Árbol y la Ballena Blanca";
    }

    // ------------------------------------------------------------------ misión principal

    private static Goal main(MinecraftServer server, NpcData data, ServerPlayer p, int stage) {
        int loop = data.loop(p.getUUID());
        if (stage == 1 && data.progress("alden", p.getUUID()).quest != NpcProgress.Quest.DONE)
            return errand(server, data, p, NpcProfiles.ALDEN);
        return switch (stage) {
            case 0 -> talk(server, "alden", data.progress("alden", p.getUUID()).met ? "Habla con Alden, el posadero."
                : "Habla con el posadero de Valdoria.");
            case 1 -> talk(server, "alden", "Habla con Alden: tiene algo más para ti.");
            case 2 -> talk(server, "daren", "Lleva la comida a Daren, el herrero.");
            case 3 -> talk(server, "alden", "Vuelve con Alden, en la posada.");
            case 4 -> talk(server, "liria", "Lleva los frascos a Liria, la herbolaria.");
            case 5 -> talk(server, "liria", "Junta " + Story.FLOWERS + " flores pequeñas y llévaselas a Liria.");
            case 6, 7 -> talk(server, "liria", "Ayuda a Liria a ordenar los remedios.");
            case 8 -> talk(server, "serah", "Pregunta a Serah, la guardia, qué caminos evitar.");
            case 9 -> talk(server, "maelis", "Ofrece ayuda a Maelis, en la biblioteca.");
            case 10, 11 -> talk(server, "maelis", "Ayuda a Maelis a ordenar los papeles.");
            case 12 -> talk(server, "maelis", "Consulta con Maelis el libro sobre la memoria.");
            case 13 -> talk(server, "alden", "Pregunta a Alden qué está preparando.");
            case 14 -> valdoria(server, 0, 1, 0, "Ve a la reunión en la plaza.");
            case 15 -> talk(server, "serah", "Habla con Serah: parece preocupada.");
            case 16 -> valdoria(server, -80, 1, 6, "Revisa el camino del oeste, pasando el cruce.");
            case 17 -> talk(server, "maelis", "Cuéntale a Maelis sobre las huellas.");
            case 18 -> talk(server, "daren", "Lleva " + Story.LOGS + " troncos a Daren para las barricadas.");
            case 19 -> talk(server, "serah", "Avísale a Serah que estás listo.");
            case 20 -> valdoria(server, -80, 1, 6, "Defiende el pueblo en el camino del oeste.");
            case 21 -> talk(server, "alden", "Habla con Alden.");
            case 22 -> mathers(server, 0, 1, 0, "Viaja al pueblo del territorio Mathers.");
            case 23 -> talk(server, "mathers_posadero", "Pregunta al posadero del pueblo por tu maldición.");
            case 24 -> mathers(server, 0, 1, 0, "Pasa la noche en el pueblo: duerme o espera a la mañana.");
            case 25 -> talk(server, "mathers_comerciante", "Habla con el comerciante de la plaza.");
            case 26 -> talk(server, "mathers_vecino", "Entrega las provisiones al vecino.");
            case 27 -> talk(server, "mathers_vecina", "Entrega las provisiones a la vecina.");
            case 28 -> talk(server, "mathers_pastora", "Entrega las provisiones a la pastora.");
            case 29 -> talk(server, "mathers_comerciante", "Avisa al comerciante que ya entregaste todo.");
            case 30 -> talk(server, "mathers_aldeano", "Pregunta a los aldeanos por Roswaal.");
            case 31 -> talk(server, "mathers_pastora", "Habla con la pastora: se la ve preocupada.");
            case 32 -> mathers(server, -53, 9, 60, "Busca las tres ovejas y llévalas al corral.");
            case 33 -> talk(server, "mathers_posadero", "Cena con el posadero al anochecer.");
            case 34 -> talk(server, "mathers_posadero", "Despídete del posadero, de día.");
            case 35 -> mansion(server, MathersMansion.GATE, "Ve a la puerta de la mansión Mathers.");
            case 36 -> character(server, "rem", MathersMansion.REM_GATE, "Habla con Rem, en la puerta.");
            case 37 -> character(server, "roswaal", MathersMansion.ROSWAAL, "Habla con Roswaal, en su despacho.");
            case 38 -> character(server, "rem", MathersMansion.REM_OFFICE, "Habla con Rem para ir a tu habitación.");
            case 39, 41 -> character(server, "rem", MathersMansion.REM_ROOM, "Habla con Rem.");
            case 40 -> character(server, "ram", MathersMansion.RAM_HALL, "Habla con Ram, en la entrada.");
            case 42 -> new Goal("Descansa un momento.", null);
            case 43 -> mansion(server, MathersMansion.YOU_ROOM, "Duerme o espera a la mañana.");
            case 44, 45, 46, 47, 48, 49 -> day(server, stage, loop);
            case 50 -> capital(server, CapitalArc.ARRIVAL, "Viaja a la capital, Lugunica: entrada sur.");
            case 51 -> loop == 0 ? capital(server, CapitalArc.EMILIA_STREET, "Habla con la chica de la calle.")
                : loop == 1 ? capital(server, CapitalArc.DOOR, "Ve a la taberna de Rom.")
                : capital(server, CapitalArc.KNIGHTS, "Pide ayuda a la guardia, en el sector alto.");
            case 52 -> capital(server, CapitalArc.nextNeighbour(p.getUUID()), "Pregunta a la gente del barrio.");
            case 53, 55 -> capital(server, CapitalArc.DOOR, "Ve a la taberna de Rom.");
            case 54 -> capital(server, CapitalArc.FELT_HOUSE, "Busca a Felt en su casa.");
            case 56 -> new Goal("¡Enfrenta a Elsa! Esquiva y golpéala cuando quede expuesta.", null);
            case 60 -> new Goal("Sal de la habitación.", null);
            case 61 -> character(server, "emilia", MathersArc3.CORRIDOR, "Habla con la chica de cabello plateado.");
            case 62 -> character(server, "rem", MathersMansion.REM_ROOM, "Habla con Rem: tiene tareas para ti.");
            case 63 -> mansion(server, MathersArc3.DINING, "Lleva las provisiones al comedor.");
            case 64 -> character(server, "rem", MathersMansion.REM_ROOM, "Avísale a Rem.");
            case 65 -> character(server, "ram", MathersMansion.RAM_HALL, "Habla con Ram.");
            case 66 -> mansion(server, MathersArc3.LIBRARY, "Habla con Beatrice, en la biblioteca.");
            case 67 -> mansion(server, MathersArc3.DINING, "Cena en el comedor, al anochecer.");
            case 68 -> character(server, "roswaal", MathersMansion.ROSWAAL, "Habla con Roswaal en su despacho.");
            case 69 -> character(server, "emilia", MathersArc3.CORRIDOR, "Habla con Emilia, de día.");
            case 70 -> valdoria(server, 0, 1, 8, "Visita Valdoria, tu primer hogar.");
            case 71 -> valdoria(server, 0, 1, 8, "Camina hasta la plaza de Valdoria.");
            case 72 -> ruins(server, AshesArc.ENTRANCE, "Vuelve a la entrada oeste de Valdoria.");
            case 73 -> ruins(server, AshesArc.GUARD_POST, "Busca sobrevivientes en las ruinas.");
            case 74 -> talk(server, "serah", "Quédate quieto, a unos pasos de Serah.");
            case 75 -> ruins(server, AshesArc.CAMP, "Lleva a Serah al campamento abandonado, al oeste.");
            case 76 -> ruins(server, AshesArc.LECTERN, "Busca el cuaderno de Maelis en la biblioteca.");
            case 77 -> ruins(server, AshesArc.STUDY, "Sigue el camino viejo hasta las ruinas del oeste.");
            case 78 -> ruins(server, AshesArc.ALTAR, "Revisa el altar.");
            case 79 -> ruins(server, AshesArc.CAMP, "Vuelve al campamento con Serah.");
            case 80 -> new Goal("Sigue el mapa de Maelis hasta el Gran Árbol.", LifausArc.tree(server));
            case 81 -> new Goal("Acércate al Gran Árbol.", LifausArc.tree(server));
            case 82 -> new Goal("Busca pistas alrededor del tronco.", LifausArc.clue(server, p.getUUID()));
            case 83 -> new Goal(LifausService.centre() == null ? "Las llanuras todavía se están preparando. Espera un momento."
                : "Quédate junto al Gran Árbol, en las Llanuras de Lifaus.", LifausService.centre());
            case 84 -> new Goal("Derrota a la Ballena Blanca.", LifausService.centre());
            case 85 -> new Goal("Reúnete con Serah.", null);
            default -> new Goal("Por ahora no hay más historia. Continuará.", null);
        };
    }

    /** El día en la mansión (etapas 44 a 49) y sus reinicios. */
    private static Goal day(MinecraftServer server, int stage, int loop) {
        if (loop == 1) return mansion(server, MathersMansion.REM_GATE, "Escapa de la mansión antes de la noche.");
        if (loop == 2) return new Goal("Sal de la mansión y aléjate hacia las montañas.", null);
        if (loop >= 3 || stage == 49) return character(server, "roswaal", MathersMansion.ROSWAAL, "Habla con Roswaal en su despacho.");
        return switch (stage) {
            case 44 -> character(server, "rem", MathersMansion.REM_ROOM, "Habla con Rem, junto a tu habitación.");
            case 45 -> character(server, "roswaal", MathersMansion.ROSWAAL, "Lleva el té a Roswaal.");
            case 46 -> character(server, "ram", MathersMansion.RAM_HALL, "Habla con Ram, en la entrada.");
            case 47 -> character(server, "rem", MathersMansion.REM_ROOM, "Lleva el libro a Rem.");
            default -> character(server, "rem", MathersMansion.REM_ROOM, "Habla con Rem al anochecer.");
        };
    }

    // ------------------------------------------------------------------ secundarias

    private static void secondary(MinecraftServer server, NpcData data, ServerPlayer p, int stage, List<QuestPayload.Entry> out) {
        if (ValdoriaSite.get(server) == null || data.ruined) return;
        for (NpcProfile profile : NpcProfiles.MAIN) {
            if (stage <= 1 && profile.id().equals("alden")) continue; // ya es la principal
            NpcProgress progress = data.progress(profile.id(), p.getUUID());
            if (progress.quest == NpcProgress.Quest.ACTIVE)
                out.add(entry(profile.id(), false, "Encargo de " + profile.name(), errand(server, data, p, profile), p));
            else if (progress.quest == NpcProgress.Quest.NONE && stage >= 1 && stage <= 22) {
                // nadie ofrece trabajo a un desconocido: primero presentarse, después saber a qué se dedica
                boolean known = progress.met, asked = profile.id().equals("alden") || data.memories(profile.id(), p.getUUID()).contains("place");
                String who = profile.script().stranger();
                String text = !known ? "Conoce a " + Character.toLowerCase(who.charAt(0)) + who.substring(1) + "."
                    : !asked ? "Pregunta a " + profile.name() + " a qué se dedica."
                    : "Habla con " + profile.name() + " (" + profile.role() + ") y ofrece ayuda.";
                out.add(entry(profile.id(), false, known ? "Encargo posible" : "Vecino por conocer", talk(server, profile.id(), text), p));
            }
        }
        int patrol = data.patrol(p.getUUID());
        if (patrol == 1 || patrol == 0 && stage >= 9 && stage <= 22 && data.progress("serah", p.getUUID()).met)
            out.add(entry("ronda", false, "La ronda con Serah", talk(server, "serah",
                patrol == 1 ? "Camina junto a Serah." : "Pregunta a Serah por la ronda."), p));
    }

    private static void mathersErrands(MinecraftServer server, NpcData data, ServerPlayer p, int stage, List<QuestPayload.Entry> out) {
        if (stage < 29 || stage > 50 || NpcSites.mathers(server) == null) return;
        for (NpcProfile profile : MathersVillage.ALL) {
            if (!(profile.script() instanceof MathersScript script) || script.need() == null) continue;
            NpcProgress progress = data.progress(profile.id(), p.getUUID());
            if (progress.quest == NpcProgress.Quest.DONE) continue;
            String who = profile.name().toLowerCase(), text = progress.quest == NpcProgress.Quest.ACTIVE
                ? "Encargo en el pueblo Mathers: vuelve con lo pedido (" + script.need().count() + " " + script.need().kind() + ")."
                : progress.met ? "Pregunta si necesita algo: " + who + "." : "Conoce a alguien más del pueblo Mathers.";
            out.add(entry(profile.id(), false, progress.quest == NpcProgress.Quest.ACTIVE ? "Encargo: " + who : "Encargo posible",
                talk(server, profile.id(), text), p));
        }
    }

    private static void storyErrands(MinecraftServer server, NpcData data, ServerPlayer p, int stage, List<QuestPayload.Entry> out) {
        for (Errands.Errand e : Errands.ALL) {
            if (stage < e.from() || stage > e.to()) continue;
            NpcProgress.Quest quest = Errands.state(data, p, e);
            if (quest == NpcProgress.Quest.DONE || Errands.of(data, p, e.who(), stage) != e) continue;
            String who = switch (e.who()) {
                case "rem" -> "Rem";
                case "ram" -> "Ram";
                case "beatrice" -> "Beatrice";
                case Errands.BAKER -> "la panadera del barrio";
                default -> "el aguador del barrio";
            };
            String text = quest == NpcProgress.Quest.NONE ? "Habla con " + who + "."
                : Errands.count(p, e) >= e.count() ? "Encargo listo: vuelve con " + who + "."
                : "Consigue " + e.count() + " " + e.what() + " para " + who + " (" + Errands.count(p, e) + "/" + e.count() + ").";
            Goal goal = switch (e.who()) {
                case "rem" -> character(server, "rem", MathersMansion.REM_ROOM, text);
                case "ram" -> character(server, "ram", MathersMansion.RAM_HALL, text);
                case "beatrice" -> mansion(server, MathersArc3.LIBRARY, text);
                case Errands.BAKER -> capital(server, CapitalArc.NEIGHBOURS[0], text);
                default -> capital(server, CapitalArc.NEIGHBOURS[1], text);
            };
            out.add(entry(e.key(), false, quest == NpcProgress.Quest.NONE ? "Encargo posible" : "Encargo: " + who, goal, p));
        }
    }

    /** El paso que falta del encargo de un vecino. */
    private static Goal errand(MinecraftServer server, NpcData data, ServerPlayer p, NpcProfile profile) {
        NpcProgress progress = data.progress(profile.id(), p.getUUID());
        String name = profile.name();
        if (progress.quest != NpcProgress.Quest.ACTIVE) return talk(server, profile.id(), "Habla con " + name + " y ofrece ayuda.");
        int coal = profile.script().coalNeeded();
        if (coal > 0)
            return talk(server, profile.id(), NpcService.coal(p) >= coal ? "Lleva el carbón a " + name + "."
                : "Consigue " + coal + " de carbón para " + name + ".");
        List<int[]> objectives = profile.script().objectives();
        for (int[] o : objectives)
            if (!progress.objectives.contains(o[0] + "_" + o[1] + "_" + o[2]))
                return valdoria(server, o[0], o[1], o[2], "Encargo de " + name + ": haz clic derecho en el punto marcado ("
                    + progress.objectives.size() + "/" + objectives.size() + ").");
        return talk(server, profile.id(), "Encargo listo: avísale a " + name + ".");
    }

    // ------------------------------------------------------------------ lugares

    private static BlockPos at(ValdoriaSite.Site site, int x, int y, int z) {
        return site == null ? null : new BlockPos(site.x() + x, site.y() + y, site.z() + z);
    }

    private static Goal valdoria(MinecraftServer server, int x, int y, int z, String text) {
        return new Goal(text, at(ValdoriaSite.get(server), x, y, z));
    }

    private static Goal mathers(MinecraftServer server, int x, int y, int z, String text) {
        return new Goal(text, at(NpcSites.mathers(server), x, y, z));
    }

    private static Goal mansion(MinecraftServer server, MathersMansion.Place place, String text) {
        return mathers(server, place.x(), place.y(), place.z(), text);
    }

    private static Goal capital(MinecraftServer server, MathersMansion.Place place, String text) {
        return new Goal(text, at(CapitalArc.site(server), place.x(), place.y(), place.z()));
    }

    private static Goal ruins(MinecraftServer server, MathersMansion.Place place, String text) {
        return valdoria(server, place.x(), place.y(), place.z(), text);
    }

    /** Donde está el vecino ahora o, si no está cargado, su puesto de esta hora. */
    private static Goal talk(MinecraftServer server, String id, String text) {
        ServerLevel level = server.overworld();
        UUID uuid = NpcStore.get(server).entities.get(id);
        Entity found = uuid == null ? null : level.getEntity(uuid);
        if (found != null) return new Goal(text, found.blockPosition());
        for (NpcProfile profile : NpcProfiles.ALL) {
            if (!profile.id().equals(id)) continue;
            NpcProfile.Spot spot = profile.stopAt(level.getDayTime()).spots().get(0);
            return new Goal(text, at(NpcSites.of(server, profile), spot.x(), spot.y(), spot.z()));
        }
        return new Goal(text, null);
    }

    private static Goal character(MinecraftServer server, String key, MathersMansion.Place usual, String text) {
        CharacterNpc npc = MathersMansion.find(server, server.overworld(), key);
        return npc != null ? new Goal(text, npc.blockPosition()) : mansion(server, usual, text);
    }
}
