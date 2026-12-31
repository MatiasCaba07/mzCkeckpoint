package com.mzcheckpoint.npc;

import com.mzcheckpoint.dialogue.Conversation;
import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.leviathan.SceneCamPayload;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Las partes de la historia que no son una conversación: la ronda con Serah y la reunión en la plaza. */
final class StoryEvents {
    private StoryEvents() {}

    /** Segundos junto a Serah que dura la ronda; segundos máximos de espera antes de empezar la reunión. */
    private static final int PATROL = 90, WAIT = 90;

    /** {quién, qué dice}; "" es el protagonista. */
    private static final String[][] MEETING = {
        {"alden", "Coman antes de que se enfríe. Y antes de que Daren diga que no tiene hambre."},
        {"daren", "No tengo hambre."},
        {"liria", "Vas por el segundo plato."},
        {"daren", "Es para no ofender."},
        {"maelis", "Voy a registrar este momento: el herrero miente."},
        {"serah", "Anoten también que la bibliotecaria trajo una vela a una plaza con faroles."},
        {"maelis", "La vela tiene valor sentimental."},
        {"", "¿Siempre es así?"},
        {"liria", "Los días buenos."},
        {"alden", "Y tú ya tienes tu lugar en ellos."}};

    private static final class Meeting {
        int waited, line, wait, shown;
        boolean started;
    }

    private static final Map<UUID, Integer> walking = new HashMap<>();
    private static final Map<UUID, Meeting> meetings = new HashMap<>();

    static void reset() {
        walking.clear();
        meetings.clear();
    }

    /** Se llama una vez por segundo. */
    static void tick(MinecraftServer server) {
        NpcData data = NpcStore.get(server);
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (data == null || site == null) return;
        ServerLevel level = server.overworld();
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            if (data.patrol(p.getUUID()) == 1) patrol(server, level, p);
            if (data.story(p.getUUID()) == 14) meeting(server, level, site, p);
        }
    }

    static boolean busy(ServerPlayer p) {
        Meeting m = meetings.get(p.getUUID());
        return m != null && m.started;
    }

    static void skip(ServerPlayer p) {
        Meeting m = meetings.get(p.getUUID());
        if (m != null && m.shown >= 6) m.wait = 0;
    }

    /** Cada tick: las frases de la reunión, al ritmo de lectura. */
    static void playMeetings(MinecraftServer server) {
        if (meetings.isEmpty()) return;
        for (UUID id : java.util.List.copyOf(meetings.keySet())) {
            Meeting m = meetings.get(id);
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) { meetings.remove(id); continue; }
            if (m != null && m.started && p.isAlive() && !p.isSpectator()) play(server, server.overworld(), p, m);
        }
    }

    private static NpcEntity find(MinecraftServer server, ServerLevel level, String id) {
        UUID uuid = NpcStore.get(server).entities.get(id);
        return uuid != null && level.getEntity(uuid) instanceof NpcEntity npc && npc.isAlive() ? npc : null;
    }

    private static void patrol(MinecraftServer server, ServerLevel level, ServerPlayer p) {
        NpcEntity serah = find(server, level, "serah");
        if (serah == null || serah.alarmed() || p.distanceToSqr(serah) > 8 * 8) return;
        int done = walking.merge(p.getUUID(), 1, Integer::sum);
        if (done == 30) say(p, "serah", "Mire los faroles, los portones y quién no está donde debería.");
        if (done == 60) say(p, "serah", "Camina sin hacer ruido. Eso se aprende o se trae.");
        if (done < PATROL) return;
        if (!NpcStore.update(server, d -> {
            d.patrol(p.getUUID(), 2);
            d.progress("serah", p.getUUID()).trust(1);
        })) return;
        walking.remove(p.getUUID());
        say(p, "serah", "Fin de la ronda. Sin novedad. Lo hizo bien.");
        p.displayClientMessage(Component.literal("Ronda terminada"), true);
    }

    private static void meeting(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        double dx = p.getX() - site.x(), dz = p.getZ() - site.z(), d = Math.hypot(dx, dz);
        if (d > 24.0 || Math.abs(p.getY() - site.y()) > 12) {
            meetings.remove(p.getUUID()); // se fue: la reunión empieza otra vez cuando vuelva
            return;
        }
        Meeting m = meetings.get(p.getUUID());
        if (m == null) {
            if (d > 14.0) return;
            meetings.put(p.getUUID(), m = new Meeting());
        }
        for (NpcProfile profile : NpcProfiles.ALL) {
            NpcEntity npc = profile.visit() == null && !NpcSites.isMathers(profile) ? find(server, level, profile.id()) : null;
            if (npc != null) npc.meetUntil = level.getGameTime() + 100;
        }
        if (!m.started) {
            Map<String, NpcEntity> here = new LinkedHashMap<>();
            for (NpcProfile profile : NpcProfiles.MAIN) {
                NpcEntity npc = find(server, level, profile.id());
                if (npc != null && npc.distanceToSqr(site.x() + 0.5, site.y() + 1, site.z() + 0.5) <= 10 * 10) here.put(profile.id(), npc);
            }
            // espera a los cinco; si alguno no logra llegar, empieza igual con quienes estén
            if (here.size() < NpcProfiles.MAIN.size() && (++m.waited < WAIT || here.isEmpty())) return;
            m.started = true;
            camera(p, site);
        }
    }

    private static void play(MinecraftServer server, ServerLevel level, ServerPlayer p, Meeting m) {
        if (m.shown++ % 10 == 0) DialogueNet.hold(p, 40, false);
        if (m.wait > 0) { m.wait--; return; }
        while (m.line < MEETING.length) {
            String[] line = MEETING[m.line++];
            if (!line[0].isEmpty()) {
                NpcEntity npc = find(server, level, line[0]);
                if (npc == null) continue; // quien no llegó no habla
                npc.gesture("talk", 60);
            }
            say(p, line[0], line[1]);
            m.wait = Conversation.holdFor(line[1]);
            m.shown = 1;
            return;
        }
        DialogueNet.release(p);
        if (NpcStore.update(server, x -> x.story(p.getUUID(), 15))) {
            meetings.remove(p.getUUID());
            p.displayClientMessage(Component.literal("Valdoria ya te cuenta como de los suyos"), true);
        }
    }

    private static void camera(ServerPlayer p, ValdoriaSite.Site site) {
        if (!ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) return;
        double x = site.x() + 0.5, y = site.y() + 1, z = site.z() + 0.5;
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(90).cam(x - 14, y + 10, z + 14, x - 9, y + 7, z + 10).look(x, y + 1, z, x, y + 1, z).fade(0.6F, 0.0F));
        s.add(new SceneScript.Shot(100).cam(x + 9, y + 3, z + 7, x + 7, y + 3, z - 6).look(x, y + 1.4, z, x, y + 1.4, z));
        com.mzcheckpoint.cinematic.SceneShield.on(p, s.total());
        ServerPlayNetworking.send(p, new SceneCamPayload(s));
    }

    private static void say(ServerPlayer p, String who, String text) {
        NpcProfile profile = NpcProfiles.byId(who);
        String speaker = profile == null ? p.getName().getString() : profile.name();
        if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, profile == null ? 1 : 2, speaker, text, Conversation.holdFor(text));
        else p.sendSystemMessage(Component.literal(speaker + ": " + text));
    }
}
