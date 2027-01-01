package com.mzcheckpoint.npc;

import com.mzcheckpoint.dialogue.Conversation;
import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.leviathan.SceneCamPayload;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Arco 2, capítulo 2: «La residencia Mathers». Etapas 35 a 42. Rem, Ram y Roswaal son los personajes de
 * {@link NpcEntities}; aquí se colocan en la mansión y dicen sus escenas. Las posiciones son relativas a la plaza del pueblo
 * ({@link NpcSites}) y salen de los bloques de la estructura. No modifica bloques.
 */
public final class MathersMansion {
    private MathersMansion() {}

    /** x, y, z relativos a la plaza, y hacia dónde mira. */
    record Place(int x, int y, int z, float yaw) {}

    static final Place GATE = new Place(52, 2, -348, 180F), REM_GATE = new Place(52, 2, -354, 0F),
        RAM_HALL = new Place(50, 2, -356, 0F), ROSWAAL = new Place(64, 24, -373, 45F), REM_OFFICE = new Place(60, 24, -371, 0F),
        RAM_OFFICE = new Place(59, 24, -370, 0F), YOU_OFFICE = new Place(61, 24, -369, 215F), YOU_ROOM = new Place(-58, 10, -325, -90F),
        REM_ROOM = new Place(-56, 10, -325, 90F);

    /** {quién, qué dice}; "" es el protagonista. */
    private static final String[][] DOOR = {
        {"rem", "Buenos días. Soy Rem, sirvienta de esta casa. ¿Tiene una cita?"},
        {"", "No. Necesito hablar con Roswaal. Busco ayuda para quitarme una maldición."},
        {"rem", "Rem va a comunicar su llegada."},
        {"ram", "Ram es la hermana mayor y quiere saber quién es este. ¿Y por qué lo dejaron entrar sin saberlo?"},
        {"?", "llegada"},
        {"", "Estoy aquí mismo. Pueden preguntarme a mí."},
        {"ram", "Ram ya te preguntó todo lo que le interesaba. Nada."},
        {"rem", "Disculpe a mi hermana. Por aquí, por favor. Rem lo lleva al despacho."}};
    private static final String[][] OFFICE = {
        {"roswaal", "Una visita. Pasa, pasa. Los papeles pueden esperar."},
        {"roswaal", "Soy Roswaal L. Mathers, el señor de esta casa. Ahora, dime qué te trae."},
        {"", "No recuerdo mi pasado. Y necesito ayuda para quitarme una maldición."},
        {"roswaal", "¿Una maldición, dices? Qué interesante…"},
        {"", "Otras personas también notaron algo extraño en mí."},
        {"roswaal", "Entonces no puedo dejarte ir así. Quédate un tiempo mientras investigo tu situación."},
        {"roswaal", "Rem, una habitación para nuestro invitado."}};
    private static final String[][] ROOM = {
        {"rem", "Esta es la habitación de huéspedes."},
        {"rem", "Las comidas se sirven a su hora. No entre a habitaciones cerradas y avise si sale al jardín de noche."},
        {"ram", "No te acostumbres demasiado. Todavía no sabemos cuánto vas a estar aquí."},
        {"ram", "Al menos no inventaste una historia larga. Ram lo tendrá en cuenta.", "llegada=franco"},
        {"ram", "Y guárdate los chistes para cuando Ram no esté.", "llegada=broma"},
        {"ram", "Tus modales no bastan para confiar en ti. Ayudan poco, pero ayudan.", "llegada=formal"},
        {"", "Entendido. Creo."},
        {"rem", "Puede recorrer la casa. Rem estará cerca si necesita algo."}};
    private static final String[][] ASK_REM = {
        {"", "¿Cómo es Roswaal?"},
        {"rem", "Es el señor de esta casa. Rem y su hermana le deben mucho."},
        {"", "No respondiste del todo."},
        {"rem", "Rem respondió lo que podía."}};
    private static final String[][] ASK_RAM = {
        {"", "¿Roswaal siempre recibe así a las visitas?"},
        {"ram", "No recibe visitas. Saca la cuenta."},
        {"", "¿Y eso es bueno o malo?"},
        {"ram", "Ram sirve té, no respuestas."}};
    private static final String[][] WATCH = {
        {"roswaal", "Tiene el olor de la Bruja... y no recuerda su pasado."},
        {"roswaal", "Vamos a averiguar qué eres en realidad."}};

    private static final class Scene {
        java.util.List<String[]> lines;
        int line, end;
        /** La pregunta que espera respuesta, o null; y si la respuesta fue la equivocada. */
        String asking;
        boolean failed;
        java.util.function.Consumer<ServerPlayer> fail;
        /** Ticks que faltan para la frase siguiente, y cuántos lleva en pantalla la actual. */
        int wait, shown;
        /** Si está, reemplaza al avance de etapa al terminar. */
        java.util.function.Consumer<ServerPlayer> then;
    }

    private static final Map<UUID, Scene> scenes = new HashMap<>();
    private static final Map<String, Integer> missing = new HashMap<>();

    static void reset() {
        scenes.clear();
        missing.clear();
        MathersLoop.reset();
        MathersArc3.reset();
        CapitalArc.reset();
        ValdoriaRuin.reset();
        AshesArc.reset();
        LifausArc.reset();
    }

    /** Clic derecho sobre Rem, Ram o Roswaal. true si la historia se hizo cargo. */
    static boolean talk(ServerPlayer p, CharacterNpc npc) {
        MinecraftServer server = p.level().getServer();
        NpcData data = NpcStore.get(server);
        if (data == null || p.isSpectator()) return false;
        if (npc.getUUID().equals(data.entities.get("capital_" + npc.key()))) {
            if (!scenes.containsKey(p.getUUID())) idle(p, npc.key(), data.story(p.getUUID()));
            return true;
        }
        if (!npc.getUUID().equals(data.entities.get("canon_" + npc.key()))) return false;
        if (scenes.containsKey(p.getUUID())) return true;
        int stage = data.story(p.getUUID());
        String key = npc.key();
        if (stage >= 60) MathersArc3.talk(p, key, stage);
        else if (stage >= 43) MathersLoop.talk(p, data, key, stage);
        else if (stage == 36 && key.equals("rem")) start(p, DOOR, 37);
        else if (stage == 37 && key.equals("roswaal")) start(p, OFFICE, 38);
        else if (stage == 38 && key.equals("rem")) {
            teleport(p, server, YOU_ROOM);
            start(p, ROOM, 39);
        } else if ((stage == 39 || stage == 41) && key.equals("rem")) start(p, ASK_REM, stage == 39 ? 40 : 42);
        else if ((stage == 39 || stage == 40) && key.equals("ram")) start(p, ASK_RAM, stage == 39 ? 41 : 42);
        else idle(p, key, stage);
        return true;
    }

    /** Lo que responde un personaje cuando no tiene nada pendiente con el jugador, según el momento. */
    static void idle(ServerPlayer p, String key, int stage) {
        if (Errands.talk(p, key, stage)) return;
        boolean capital = stage >= 50 && stage <= 56, early = stage <= 43, day = stage >= 44 && stage <= 50;
        String line = switch (key) {
            case "rem" -> stage == 37 ? "El señor lo espera. Rem no lo haría esperar."
                : stage == 68 ? "El señor lo espera en su despacho."
                : early ? "Rem tiene trabajo. Si necesita algo concreto, pídalo."
                : "Rem está ocupada con la casa. Lo atiende en un momento.";
            case "ram" -> stage == 36 ? "Habla con Rem. Ram no anuncia visitas."
                : early ? "Si no traes nada útil, al menos no estorbes."
                : "Ram está trabajando. Intenta imitarla en otra parte.";
            case "roswaal" -> early ? "Las respuestas llegan a quien sabe esperarlas. Por ahora, disfruta de mi casa."
                : day ? "¿Cómodo en la casa? Me alegra. Hablaremos a su debido tiempo."
                : stage >= 69 ? "Por hoy ya conversamos bastante."
                : "Descansa primero. Ya tendremos tiempo de conversar.";
            case "emilia" -> capital ? "Sigamos buscando. No puede haber ido muy lejos."
                : stage >= 70 ? "Gracias por acompañarnos hoy."
                : "Descansa cuando puedas. Todavía tienes mala cara.";
            case "beatrice" -> stage >= 67 ? "Betty ya respondió todo lo que pensaba responder."
                : "¿Otra vez tú? La puerta está detrás. Úsala.";
            case "felt" -> "¿Qué miras? Si no vas a ofrecer nada, circula.";
            case "rom" -> "Aquí se bebe o se negocia. Lo demás, afuera.";
            default -> null;
        };
        // en la capital todavía se la conoce por el nombre que dio
        if (line != null) say(p, capital && key.equals("emilia") ? "satella" : key, line);
    }

    static void start(ServerPlayer p, String[][] lines, java.util.function.Consumer<ServerPlayer> then) {
        start(p, lines, 0);
        scenes.get(p.getUUID()).then = then;
    }

    /** {@code fail} reemplaza a {@code then} si se eligió la respuesta equivocada. */
    static void start(ServerPlayer p, String[][] lines, java.util.function.Consumer<ServerPlayer> then,
                      java.util.function.Consumer<ServerPlayer> fail) {
        start(p, lines, then);
        scenes.get(p.getUUID()).fail = fail;
    }

    /** El jugador eligió una respuesta en medio de una escena. */
    static void choose(ServerPlayer p, String id) {
        Scene s = scenes.get(p.getUUID());
        if (s == null || s.asking == null) return;
        MinecraftServer server = p.level().getServer();
        for (Choices.Option o : Choices.ALL.get(s.asking)) {
            if (!o.id().equals(id)) continue;
            Choices.remember(server, p.getUUID(), s.asking, o.id());
            DialogueNet.closeMenu(p);
            // lo que dijo y lo que le contestan van a continuación
            int at = s.line;
            s.lines.add(at++, new String[] {"", o.label()});
            for (String[] reply : o.reply()) s.lines.add(at++, reply);
            s.failed = o.fails();
            s.asking = null;
            s.wait = 0;
            return;
        }
    }

    private static void ask(ServerPlayer p, String choice) {
        java.util.List<Choices.Option> options = Choices.ALL.get(choice);
        if (DialogueNet.hasMenuUi(p)) {
            var entries = new java.util.ArrayList<com.mzcheckpoint.echidna.DialogueMenuPayload.Entry>();
            for (Choices.Option o : options)
                entries.add(new com.mzcheckpoint.echidna.DialogueMenuPayload.Entry(o.id(), o.label(), false, Story.MAIN));
            var look = p.getLookAngle();
            ServerPlayNetworking.send(p, new com.mzcheckpoint.echidna.DialogueMenuPayload("¿Qué dices?", entries,
                p.getX() + look.x * 2.5, p.getEyeY(), p.getZ() + look.z * 2.5, "zeronpc pick"));
        } else {
            for (Choices.Option o : options) p.sendSystemMessage(Component.literal(o.label() + "  →  /zeronpc pick " + o.id()));
        }
    }

    static boolean busy(ServerPlayer p) { return scenes.containsKey(p.getUUID()); }

    private static void start(ServerPlayer p, String[][] lines, int end) {
        Scene s = new Scene();
        s.lines = new java.util.ArrayList<>(java.util.Arrays.asList(lines));
        s.end = end;
        scenes.put(p.getUUID(), s);
    }

    /** Clic derecho durante una escena: pasa a la frase siguiente. */
    static boolean skip(ServerPlayer p) {
        Scene s = scenes.get(p.getUUID());
        if (s == null) return false;
        if (s.shown >= 6 && s.asking == null) s.wait = 0;
        return true;
    }

    /** Cada tick: las frases avanzan según su largo, sin esperas fijas, y el jugador se queda quieto mientras dura. */
    static void playScenes(MinecraftServer server) {
        if (scenes.isEmpty()) return;
        for (UUID id : java.util.List.copyOf(scenes.keySet())) {
            Scene s = scenes.get(id);
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (s == null) continue;
            if (p == null) { scenes.remove(id); continue; } // se desconectó: la escena se repite cuando toque
            if (p.isAlive() && !p.isSpectator()) play(server, p, s);
        }
    }

    /** Se llama una vez por segundo. */
    static void tick(MinecraftServer server) {
        NpcData data = NpcStore.get(server);
        if (data == null) return;
        ServerLevel level = server.overworld();
        ValdoriaSite.Site site = null;
        boolean placed = false, inside = false, capital = false, ruin = false, whale = false;
        for (ServerPlayer p : level.players()) {
            int stage = data.story(p.getUUID());
            inside |= MathersLoop.inside(stage); // también muerto: el regreso sigue bloqueado
            capital |= stage >= 51 && stage <= 56;
            ruin |= stage == 71;
            whale |= stage == 84;
            if (!p.isAlive() || p.isSpectator() || stage < 35 || stage > 56 && !MathersArc3.inside(stage) && !ValdoriaRuin.inside(stage)
                && !AshesArc.inside(stage) && !LifausArc.inside(stage)) {
                if (scenes.remove(p.getUUID()) != null) { DialogueNet.closeMenu(p); DialogueNet.release(p); } // murió o volvió atrás: se repite cuando toque
                continue;
            }
            if (site == null && (site = NpcSites.mathers(server)) == null) return;
            if (stage == 35) {
                if (distance(p, site, GATE) <= 24) arrive(server, p, site);
                continue;
            }
            // los tres siguen la escena del primer jugador que está en el capítulo
            if (!placed && stage != 42 && stage < 50) {
                placed = true;
                int loop = data.loop(p.getUUID());
                place(server, level, site, "rem", stage == 36 || loop == 1 ? REM_GATE : stage <= 38 || stage == 49 && loop == 0 ? REM_OFFICE : REM_ROOM);
                if (loop != 2) place(server, level, site, "ram", stage == 36 || loop == 1 ? RAM_HALL : stage <= 38 || stage == 49 ? RAM_OFFICE : REM_GATE);
                place(server, level, site, "roswaal", ROSWAAL);
            }
            if (CapitalArc.inside(stage)) CapitalArc.tick(server, level, p, stage);
            if (ValdoriaRuin.inside(stage)) ValdoriaRuin.tick(server, level, p, stage);
            if (stage == 72 || AshesArc.inside(stage)) AshesArc.tick(server, level, p, stage);
            if (LifausArc.inside(stage)) LifausArc.tick(server, level, p, stage);
            if (MathersArc3.inside(stage)) MathersArc3.tick(server, level, site, p, stage);
            Scene s = scenes.get(p.getUUID());
            if (s == null && stage == 42) watch(server, level, site, p);
            if (stage >= 43 && stage < 50) MathersLoop.tick(server, level, site, p, stage);
        }
        MathersLoop.free(inside);
        CapitalArc.free(capital);
        ValdoriaRuin.free(ruin);
        LifausArc.free(whale);
    }

    static double distance(ServerPlayer p, ValdoriaSite.Site site, Place at) {
        double dx = p.getX() - (site.x() + at.x()), dy = p.getY() - (site.y() + at.y()), dz = p.getZ() - (site.z() + at.z());
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    static CharacterNpc find(MinecraftServer server, ServerLevel level, String slot) {
        // "rem" y compañía son los de la mansión; los de la capital traen su propio nombre de hueco
        UUID id = NpcStore.get(server).entities.get(slot.startsWith("capital_") ? slot : "canon_" + slot);
        return id != null && level.getEntity(id) instanceof CharacterNpc npc && npc.isAlive() ? npc : null;
    }

    static void place(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, String key, Place at) {
        place(server, level, site, key, key, at);
    }

    static void place(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, String slot, String key, Place at) {
        double x = site.x() + at.x() + 0.5, y = site.y() + at.y(), z = site.z() + at.z() + 0.5;
        if (!level.hasChunk((site.x() + at.x()) >> 4, (site.z() + at.z()) >> 4)) return;
        CharacterNpc npc = find(server, level, slot);
        if (npc != null) {
            missing.remove(slot);
            if (npc.distanceToSqr(x, y, z) > 1.0) npc.teleportTo(x, y, z);
            return;
        }
        // las entidades se cargan después que el chunk: esperar antes de darlo por perdido
        if (missing.merge(slot, 1, Integer::sum) < 4) return;
        missing.remove(slot);
        var type = NpcEntities.TYPES.get(key);
        if (type == null) return;
        CharacterNpc fresh = new CharacterNpc(type, level);
        fresh.setPos(x, y, z);
        fresh.setYRot(at.yaw());
        fresh.setYBodyRot(at.yaw());
        fresh.setYHeadRot(at.yaw());
        UUID id = fresh.getUUID();
        if (NpcStore.update(server, d -> d.entities.put(slot.startsWith("capital_") ? slot : "canon_" + slot, id))) level.addFreshEntity(fresh);
    }

    private static void arrive(MinecraftServer server, ServerPlayer p, ValdoriaSite.Site site) {
        if (!NpcStore.update(server, d -> d.story(p.getUUID(), 36))) return;
        double x = site.x() + GATE.x(), y = site.y() + GATE.y(), z = site.z() + GATE.z();
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(110).cam(x - 90, y + 55, z + 110, x - 30, y + 45, z + 120).look(x, y + 25, z - 25, x, y + 25, z - 25)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(80).cam(x + 4, y + 4, z + 22, x + 1, y + 3, z + 8).look(x, y + 3, z - 6, x, y + 2, z - 6));
        send(p, s);
        hint(p, Story.title(36));
    }

    private static void play(MinecraftServer server, ServerPlayer p, Scene s) {
        if (s.shown++ % 10 == 0) {
            com.mzcheckpoint.cinematic.SceneShield.on(p, 30); // tampoco durante el diálogo
            DialogueNet.hold(p, 40, false);
        }
        if (s.asking != null) {
            if (s.shown % 200 == 0) ask(p, s.asking); // por si se cerró la lista
            return;
        }
        if (s.wait > 0) { s.wait--; return; }
        while (s.line < s.lines.size()) {
            String[] line = s.lines.get(s.line++);
            if (line[0].equals("?")) {
                s.asking = line[1];
                ask(p, s.asking);
                return;
            }
            if (line.length > 2 && !Choices.chose(server, p.getUUID(), line[2])) continue;
            say(p, line[0], line[1]);
            s.wait = Conversation.holdFor(line[1]);
            s.shown = 1;
            return;
        }
        DialogueNet.release(p);
        if (s.then != null) {
            scenes.remove(p.getUUID());
            (s.failed && s.fail != null ? s.fail : s.then).accept(p); // puede empezar otra escena
            return;
        }
        long today = server.overworld().getDayTime() / 24000L;
        if (!NpcStore.update(server, d -> {
            d.story(p.getUUID(), s.end);
            if (s.end == 43) d.restDay(p.getUUID(), today);
        })) return;
        scenes.remove(p.getUUID());
        if (s.end == 37) {
            teleport(p, server, YOU_OFFICE);
            hint(p, "El despacho de Roswaal. Habla con él.");
        } else if (s.end == 38) hint(p, "Habla con Rem para ir a tu habitación.");
        else if (s.end == 39) hint(p, "Recorre la casa. Rem está junto a tu habitación y Ram, en la entrada.");
        else if (s.end == 43) hint(p, Story.title(43) + ". Duerme o espera a la mañana.");
    }

    /** Roswaal a solas; se repite si se cortó antes de terminar. */
    private static void watch(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        CharacterNpc roswaal = find(server, level, "roswaal");
        double x = site.x() + ROSWAAL.x() + 0.5, y = site.y() + ROSWAAL.y() + 1.5, z = site.z() + ROSWAAL.z() + 0.5;
        SceneScript cam = new SceneScript();
        cam.add(new SceneScript.Shot(100).cam(x - 3.5, y + 0.5, z + 3.5, x - 2.0, y + 0.2, z + 2.0).look(x, y, z, x, y, z)
            .fade(1.0F, 0.0F).fov(1.0F, 0.8F));
        cam.add(new SceneScript.Shot(80).cam(x - 2.0, y + 0.2, z + 2.0, x - 1.8, y + 0.2, z + 1.8).look(x, y, z, x, y, z)
            .fade(0.0F, 1.0F));
        if (roswaal != null) send(p, cam);
        start(p, WATCH, 43);
    }

    static void teleport(ServerPlayer p, MinecraftServer server, Place at) {
        ValdoriaSite.Site site = NpcSites.mathers(server);
        if (site == null) return;
        SceneScript fade = new SceneScript();
        double x = site.x() + at.x() + 0.5, y = site.y() + at.y(), z = site.z() + at.z() + 0.5;
        p.teleportTo(x, y, z);
        fade.add(new SceneScript.Shot(30).cam(x, y + 1.6, z, x, y + 1.6, z).look(x - 2, y + 1.5, z - 2, x - 2, y + 1.5, z - 2)
            .fade(1.0F, 0.0F).toPlayer());
        send(p, fade);
    }

    static void send(ServerPlayer p, SceneScript s) {
        if (!ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) return;
        com.mzcheckpoint.cinematic.SceneShield.on(p, s.total());
        ServerPlayNetworking.send(p, new SceneCamPayload(s));
    }

    private static void hint(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), true); }

    static void say(ServerPlayer p, String who, String text) {
        String speaker = switch (who) { case "emilia" -> "Emilia"; case "beatrice" -> "Beatrice"; case "felt" -> "Felt"; case "elsa" -> "Elsa"; case "reinhard" -> "Reinhard"; case "rem" -> "Rem"; case "ram" -> "Ram"; case "rom" -> "Rom"; case "mujer" -> "Mujer de negro"; case "pelirrojo" -> "Joven pelirrojo"; case "chica" -> "Chica de cabello plateado"; case "satella" -> "Satella"; case "roswaal" -> "Roswaal"; case "" -> p.getName().getString(); default -> who; };
        if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, who.isEmpty() ? 1 : 2, speaker, text, Conversation.holdFor(text));
        else p.sendSystemMessage(Component.literal(speaker + ": " + text));
    }
}
