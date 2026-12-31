package com.mzcheckpoint.npc;

import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.leviathan.LeviathanEntities;
import com.mzcheckpoint.leviathan.LeviathanEntity;
import com.mzcheckpoint.leviathan.LeviathanIntro;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.lifaus.LifausData;
import com.mzcheckpoint.lifaus.LifausService;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Arco 5: «El Gran Árbol de Flugel y la Ballena Blanca». Etapas 80 a 86 de {@link Story}. El guion solo da la dirección:
 * las escenas son una PROPUESTA y no responden nada sobre el árbol. La Ballena es el combate que el mod ya tiene
 * ({@link LeviathanIntro}), en el lugar de encuentro de {@link LifausService}. No modifica bloques.
 */
final class LifausArc {
    private LifausArc() {}

    private static final String LOCK = "ballena";
    private static final String[][] SILHOUETTE = {
        {"", "Ahí está. Se ve entre la bruma, más alto que cualquier cosa."},
        {"Serah", "El mapa de Maelis terminaba aquí."},
        {"", "¿Lo habías visto antes?"},
        {"Serah", "De lejos todos lo han visto. Acercarse es otra cosa."}};
    private static final String[][] ROOTS = {
        {"", "Es enorme. No oigo pájaros."},
        {"Serah", "La nota decía que no te dejara llegar."},
        {"", "¿Vas a detenerme?"},
        {"Serah", "Todavía no. Si lo que hay aquí explica lo del pueblo, quiero verlo."},
        {"", "Entonces busquemos alrededor."}};
    private static final String[][][] CLUES = {
        {{"", "Hay marcas talladas en la corteza. Se parecen al símbolo del medallón."},
            {"Serah", "Se parecen. No son iguales. Ya van tres símbolos distintos."}},
        {{"", "Un viejo fogón apagado hace mucho. Alguien esperó aquí."},
            {"Serah", "Esperó, o vigiló. No sé cuál de las dos me gusta menos."}},
        {{"", "Este lugar... Siento que ya estuve aquí."},
            {"Serah", "Dijiste que no recuerdas nada."},
            {"", "Y no recuerdo nada. Eso es lo que me asusta."}}};
    /** Dónde está cada pista, respecto del tronco. */
    private static final int[][] CLUE_AT = {{30, 0}, {-30, 10}, {0, -32}};
    private static final String[][] LEAVE = {
        {"Serah", "El árbol no nos va a contestar hoy."},
        {"", "Las notas hablan de estas llanuras. Hay algo que no deja que nadie se quede."},
        {"Serah", "La Ballena Blanca. Los comerciantes bajan la voz cuando la nombran."}};
    private static final String[][] BEFORE = {
        {"Serah", "Esta niebla no es normal."},
        {"", "Si algo sale mal, puedo volver a intentarlo. Tú no lo vas a recordar."},
        {"Serah", "¿De qué habla?"},
        {"", "De nada. Quédate atrás."},
        {"Serah", "Vuelva entero. Todavía me debe respuestas."}};
    private static final String[][] AFTER = {
        {"Serah", "Cayó... De verdad cayó."},
        {"", "No sé cómo lo hicimos."},
        {"Serah", "Lo vi moverse antes de que atacara. Como si ya lo supiera."},
        {"", "..."},
        {"Serah", "Algún día va a tener que contármelo."},
        {"", "Algún día. Primero quiero saber quién soy."}};
    /** El combate puede terminar con el árbol derribado sobre la Ballena. */
    private static final String[][] AFTER_FALL = {
        {"Serah", "El árbol... Cayó encima de ella."},
        {"", "Lo que guardaba quedó ahí debajo. O ya no está."},
        {"Serah", "Lo vi moverse antes de que atacara. Como si ya lo supiera."},
        {"", "..."},
        {"Serah", "Algún día va a tener que contármelo."},
        {"", "Algún día. Primero quiero saber quién soy."}};

    private static final Map<UUID, Integer> heard = new HashMap<>(), calm = new HashMap<>();

    static void reset() {
        heard.clear();
        calm.clear();
        CheckpointLock.unlock(LOCK);
    }

    static boolean inside(int stage) { return stage >= 80 && stage <= 86; }

    static void free(boolean fighting) {
        if (!fighting) CheckpointLock.unlock(LOCK);
    }

    /**
     * El Gran Árbol. En los mundos por regiones {@link com.mzcheckpoint.map.MapFrame} lo ubica en la estructura «great_tree» y
     * el encuentro de la Ballena ocurre ahí mismo: es el centro de {@link LifausService}. null si todavía no está listo.
     */
    static BlockPos tree(MinecraftServer server) { return LifausService.centre(); }

    /** La próxima pista sin revisar; sirve también para señalarla. */
    static BlockPos clue(MinecraftServer server, UUID player) {
        BlockPos tree = tree(server);
        if (tree == null) return null;
        int mask = heard.getOrDefault(player, 0);
        for (int i = 0; i < CLUE_AT.length; i++)
            if ((mask & 1 << i) == 0) return tree.offset(CLUE_AT[i][0], 0, CLUE_AT[i][1]);
        return tree;
    }

    private static double flat(ServerPlayer p, BlockPos at) {
        return Math.hypot(p.getX() - at.getX() - 0.5, p.getZ() - at.getZ() - 0.5);
    }

    /** Una vez por segundo, por cada jugador en las etapas 80 a 86. */
    static void tick(MinecraftServer server, ServerLevel level, ServerPlayer p, int stage) {
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (site == null || !p.isAlive() || p.isSpectator()) return;
        if (stage != 84) AshesArc.follow(server, level, site, p);
        boolean busy = MathersMansion.busy(p);
        BlockPos tree = tree(server), lair = LifausService.centre();
        UUID id = p.getUUID();
        switch (stage) {
            case 80 -> {
                if (tree == null || busy || flat(p, tree) > 320) return;
                SceneScript s = new SceneScript();
                double x = tree.getX(), y = tree.getY(), z = tree.getZ();
                s.add(new SceneScript.Shot(140).cam(p.getX(), p.getY() + 14, p.getZ(), p.getX(), p.getY() + 24, p.getZ())
                    .look(x, y + 40, z, x, y + 80, z).fade(1.0F, 0.0F));
                MathersMansion.send(p, s);
                MathersMansion.start(p, SILHOUETTE, q -> AshesArc.advance(server, q, 80, 81));
            }
            case 81 -> {
                if (tree == null || busy || flat(p, tree) > 70) return;
                heard.remove(id);
                MathersMansion.start(p, ROOTS, q -> AshesArc.advance(server, q, 81, 82));
            }
            case 82 -> {
                if (tree == null || busy) return;
                int mask = heard.getOrDefault(id, 0);
                if (mask == 7) {
                    MathersMansion.start(p, LEAVE, q -> {
                        heard.remove(q.getUUID());
                        AshesArc.advance(server, q, 82, 83);
                    });
                    return;
                }
                for (int i = 0; i < CLUE_AT.length; i++) {
                    if ((mask & 1 << i) != 0 || flat(p, tree.offset(CLUE_AT[i][0], 0, CLUE_AT[i][1])) > 8) continue;
                    int bit = 1 << i;
                    MathersMansion.start(p, CLUES[i], q -> heard.merge(q.getUUID(), bit, (a, b) -> a | b));
                    return;
                }
            }
            case 83 -> {
                if (lair == null || busy || flat(p, lair) > 220) return;
                if (fallen()) { // la Ballena ya había caído en este mundo
                    AshesArc.advance(server, p, 83, 85);
                    return;
                }
                int mask = heard.getOrDefault(id, 0);
                if ((mask & 8) == 0) {
                    heard.put(id, mask | 8);
                    MathersMansion.say(p, "", "Algo rugió muy arriba. Dentro de la niebla.");
                } else if (p.onGround()) {
                    if (!CheckpointLock.locked() && !ZeroCheckpoint.anchor(p, p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0F)) return;
                    MathersMansion.start(p, BEFORE, q -> {
                        if (AshesArc.advance(server, q, 83, 84)) calm.put(q.getUUID(), 8);
                    });
                }
            }
            case 84 -> {
                if (lair == null || flat(p, lair) > 280) return;
                CheckpointLock.lock(LOCK);
                NpcEntity serah = AshesArc.serah(server, level);
                if (serah != null) serah.discard(); // espera lejos del combate
                List<LeviathanEntity> whales = new ArrayList<>(level.getEntities(LeviathanEntities.LEVIATHAN, e -> true));
                if (LeviathanIntro.running() || !whales.isEmpty()) {
                    calm.remove(id);
                    return;
                }
                if (fallen()) {
                    AshesArc.advance(server, p, 84, 85);
                    return;
                }
                if (calm.merge(id, 1, Integer::sum) < 10) return;
                calm.remove(id);
                String refused = LeviathanIntro.start(level, whales, true);
                if (refused != null) p.displayClientMessage(Component.literal(refused), true);
            }
            case 85 -> {
                if (busy || !AshesArc.near(server, level, p)) return;
                MathersMansion.start(p, fallen() ? AFTER_FALL : AFTER, q -> AshesArc.advance(server, q, 85, 86));
            }
            default -> { }
        }
    }

    private static boolean fallen() {
        LifausData data = LifausService.data();
        return data != null && data.isFallen();
    }

    /** La Ballena murió: avanza quien estaba en el combate. */
    static void whaleDied(ServerLevel level) {
        MinecraftServer server = level.getServer();
        NpcData data = NpcStore.get(server);
        if (data == null) return;
        for (ServerPlayer p : level.players())
            if (data.story(p.getUUID()) == 84) {
                AshesArc.advance(server, p, 84, 85);
                CheckpointLock.unlock(LOCK);
            }
    }
}
