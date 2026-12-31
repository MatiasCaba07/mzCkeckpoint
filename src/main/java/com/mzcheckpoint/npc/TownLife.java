package com.mzcheckpoint.npc;

import com.mzcheckpoint.dialogue.DialogueNet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * La vida entre vecinos: charlas cuando se cruzan y visitas para contar algo. Así corre la voz: quien no vio un hecho solo
 * lo sabe cuando otro termina de contárselo. Solo afecta a los vecinos cargados.
 */
final class TownLife {
    private TownLife() {}

    private static final class Chat {
        NpcEntity a, b;
        List<String> lines;
        int index, seq = -1;
        long next;
    }

    private static final List<Chat> chats = new ArrayList<>();

    // charlas sin noticias: {quien empieza, quien responde}
    private static final String[][] SMALL = {
        {"¿Cómo va el día?", "Andando, que no es poco."}, {"¿Dormiste bien?", "Como un tronco."},
        {"Parece que aguanta el tiempo.", "Mientras no llueva sobre la ropa."}, {"Hace rato que no te veía.", "He estado con mil cosas."},
        {"¿Pasas por la posada después?", "Si Alden guarda algo caliente."}};
    private static final String[][] TRADE = {
        {"¿A cuánto está hoy?", "Para ti, lo de siempre."}, {"¿Te queda algo bueno?", "Todo lo que ves es bueno."},
        {"Anótamelo para mañana.", "Te lo anoto, pero no me olvido."}};
    private static final String[][] CHILD = {
        {"¿Jugamos?", "Cuando termine esto."}, {"¡Mira lo que encontré!", "Muy bonito. Ahora ve a lavarte las manos."}};

    static void reset() { chats.clear(); }

    /** Los niños se quedan en casa si saben de una amenaza de hoy o de ayer. */
    static boolean recentThreat(ServerLevel level, String npc) {
        NpcData data = NpcStore.get(level.getServer());
        if (data == null) return false;
        long today = level.getDayTime() / 24000L;
        for (VillageLog.Known k : data.log.knowledge(npc))
            if (k.entry().type() == VillageLog.Type.THREAT && today - k.entry().day() <= 1) return true;
        return false;
    }

    /** Se llama una vez por segundo. */
    static void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();
        NpcData data = NpcStore.get(server);
        if (data == null) return;
        long now = level.getGameTime(), today = level.getDayTime() / 24000L;
        advance(server, level, now);
        List<NpcEntity> free = new ArrayList<>();
        for (UUID id : data.entities.values())
            if (level.getEntity(id) instanceof NpcEntity npc && npc.isAlive() && npc.talkers.isEmpty() && !npc.alarmed()
                    && npc.profile() != null && now >= npc.partnerUntil)
                free.add(npc);
        Collections.shuffle(free);
        // quienes se cruzan, charlan
        for (int i = 0; i < free.size(); i++) {
            NpcEntity a = free.get(i);
            if (now < a.nextChat || now < a.partnerUntil) continue;
            for (NpcEntity b : free) {
                if (b == a || now < b.partnerUntil || a.distanceToSqr(b) > 12.0 || !a.hasLineOfSight(b)) continue;
                // con noticia que contar no esperan a que se les pase el descanso
                VillageLog.Entry news = data.log.news(a.npcId(), b.npcId(), today);
                if (news == null && now < b.nextChat) continue;
                start(a, b, news, today, now);
                break;
            }
        }
        // de vez en cuando alguien va a buscar a otro para contarle algo
        if (now % 600 < 20)
            for (NpcEntity a : free) {
                if (a.profile().vigilance() > 0 || a.profile().child() || now < a.partnerUntil) continue;
                NpcEntity target = free.stream().filter(b -> b != a && a.distanceToSqr(b) < 48 * 48
                    && data.log.news(a.npcId(), b.npcId(), today) != null).findAny().orElse(null);
                if (target == null) continue;
                a.seeking = target.getUUID();
                a.seekUntil = now + 600;
                break;
            }
    }

    private static boolean merchant(NpcProfile p) {
        return p.role().equals("Vendedora") || p.role().equals("Almacenero") || p.role().equals("Mercader ambulante");
    }

    private static void start(NpcEntity a, NpcEntity b, VillageLog.Entry news, long today, long now) {
        Chat chat = new Chat();
        chat.a = a;
        chat.b = b;
        if (news != null) {
            String when = TownScript.when(news.day(), today);
            chat.seq = news.seq();
            chat.lines = List.of("¿Supiste? " + when + " " + VillageLog.what(news) + ".", "No lo sabía. Gracias por contarme.");
        } else {
            NpcProfile first = a.profile(), second = b.profile();
            String[][] pool = first.child() || second.child() ? CHILD : merchant(first) || merchant(second) ? TRADE : SMALL;
            // en los juegos entre niños no hace falta un adulto que los mande a lavarse
            if (first.child() && second.child()) pool = new String[][] {{"¡Te toca buscar!", "¡No vale mirar!"}};
            else if (second.child()) pool = SMALL;
            chat.lines = List.of(pool[a.getRandom().nextInt(pool.length)]);
        }
        chat.next = now;
        a.seeking = null;
        a.partner = b.getUUID();
        b.partner = a.getUUID();
        a.partnerUntil = b.partnerUntil = now + 80L * chat.lines.size() + 40;
        a.nextChat = b.nextChat = now + 1200;
        chats.add(chat);
    }

    private static void advance(MinecraftServer server, ServerLevel level, long now) {
        for (Iterator<Chat> it = chats.iterator(); it.hasNext();) {
            Chat c = it.next();
            // interrumpida (un jugador, una alarma, alguien descargado): no llegó a contarlo
            if (!c.a.isAlive() || !c.b.isAlive() || !c.a.talkers.isEmpty() || !c.b.talkers.isEmpty() || c.a.alarmed() || c.b.alarmed()) {
                c.a.partnerUntil = c.b.partnerUntil = 0;
                it.remove();
                continue;
            }
            if (now < c.next) continue;
            if (c.index >= c.lines.size()) {
                if (c.seq >= 0) learn(server, c.seq, c.b.npcId(), c.a.profile().name());
                it.remove();
                continue;
            }
            NpcEntity speaker = c.index % 2 == 0 ? c.a : c.b;
            String text = c.lines.get(c.index++);
            speaker.gesture("talk", 50);
            for (ServerPlayer p : level.players())
                if (p.distanceToSqr((Entity) speaker) < 12 * 12) {
                    String who = NpcService.speaker(p, speaker.profile());
                    if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, 2, who, text, 70);
                    else p.sendSystemMessage(Component.literal(who + ": " + text));
                }
            c.next = now + 70;
        }
    }

    private static void learn(MinecraftServer server, int seq, String npc, String from) {
        NpcStore.update(server, d -> d.log.tell(seq, npc, from));
    }
}
