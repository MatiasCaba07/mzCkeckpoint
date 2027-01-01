package com.mzcheckpoint.npc;

import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Arco 2, capítulos 3 a 7: el día en la mansión y los tres reinicios. Etapas 43 a 50 de {@link Story}. El punto de regreso
 * queda en la habitación la mañana del capítulo 3 y no se mueve hasta salir. Cuántas veces se murió se guarda aparte
 * ({@link NpcData#loop}), porque Return by Death devuelve la etapa a la de esa mañana.
 * APIs SIN VERIFICAR: ServerLevel#getDifficulty, Player#kill(ServerLevel).
 */
final class MathersLoop {
    private MathersLoop() {}

    private static final String LOCK = "mathers";

    private static final String[][] MORNING = {
        {"rem", "Buenos días. El señor toma té a primera hora. ¿Podría llevárselo al despacho?"}};
    private static final String[][] TEA = {
        {"roswaal", "Vaya, el invitado haciendo de sirviente. Qué considerado."},
        {"roswaal", "Dime, ¿dormiste bien? ¿Soñaste con algún lugar que reconozcas?"},
        {"", "No recuerdo ningún sueño."},
        {"roswaal", "Qué lástima. Si recuerdas algo, aunque sea un detalle, me gustará oírlo."}};
    private static final String[][] BOOK = {
        {"ram", "Anoche caminaste hasta la ventana dos veces."},
        {"", "¿Me estabas mirando?"},
        {"ram", "Ram mira la casa. Tú estabas en ella. Llévale este libro a Rem."}};
    private static final String[][] GIVEN = {
        {"rem", "Gracias. ¿De verdad no recuerda de dónde viene?"},
        {"", "Ya me lo preguntaron hoy. Más de una vez."},
        {"rem", "Entonces disculpe. Descanse; Rem le avisará al anochecer."}};
    private static final String[][] WAIT = {{"rem", "Descanse. Rem le avisará al anochecer."}};
    private static final String[][] INVITE = {
        {"rem", "El señor Roswaal quiere verlo en su despacho. Ahora."}};
    private static final String[][] TRAP = {
        {"roswaal", "Siéntate. Hablemos de tu viaje. ¿De dónde saliste? ¿Quién te envió a mi casa?"},
        {"", "Nadie. Ya le dije que no recuerdo nada."},
        {"roswaal", "Ese olor tuyo cuenta otra historia."},
        {"ram", "Ram cierra la puerta."},
        {"", "¿Qué está pasando? ¡Déjenme salir!"},
        {"ram", "No."}};
    private static final String[][] DOOR = {
        {"rem", "¿Adónde va?"},
        {"", "A tomar aire."},
        {"rem", "Con sus cosas. Sin despedirse."},
        {"", "Puedo explicarlo..."},
        {"rem", "Explíqueselo a Rem ahora. ...No. Ya es tarde."}};
    private static final String[][] MOUNTAIN = {
        {"ram", "Saliste por la ventana. Qué modales."},
        {"", "¡No hice nada! Solo quiero irme."},
        {"ram", "Ram no va a dejar que te lleves lo que viste. El viento ya te encontró."}};
    private static final String[][] MERCHANT = {
        {"roswaal", "Has venido a buscarme, qué sorpresa. Dime: ¿quién eres, y por qué debería dejarte ir?"},
        {"?", "coartada"}};
    private static final String[][] NOTICE = {
        {"roswaal", "Qué muchacho tan interesante. Esto va a tener consecuencias."}};

    private static final Set<UUID> anchored = new HashSet<>();
    private static final Map<UUID, Integer> waking = new HashMap<>(), woke = new HashMap<>();

    static void reset() {
        anchored.clear();
        waking.clear();
        woke.clear();
        CheckpointLock.unlock(LOCK);
    }

    /** Sin nadie dentro del bucle, los puntos de control vuelven a la normalidad. */
    static void free(boolean anyoneInside) {
        if (!anyoneInside) {
            CheckpointLock.unlock(LOCK);
            anchored.clear();
        }
    }

    static boolean inside(int stage) { return stage >= 44 && stage <= 49; }

    static void talk(ServerPlayer p, NpcData data, String key, int stage) {
        MinecraftServer server = p.level().getServer();
        int loop = data.loop(p.getUUID());
        if (loop > 0) {
            if (loop == 3 && key.equals("roswaal")) MathersMansion.start(p, MERCHANT, x -> leave(server, x), x -> fall(server, x, 3));
            else if (key.equals("rem")) {
                MathersMansion.say(p, "rem", "Quien tiene un oficio y un destino no suele quedarse mucho. El señor no lo retendría.");
                Clues.learn(server, p, "rem_motivo");
            } else if (key.equals("ram")) {
                MathersMansion.say(p, "ram", "Ram no pierde de vista a quien parece esconder algo. Deja de poner esa cara.");
                Clues.learn(server, p, "ram_noche");
            } else if (key.equals("roswaal")) {
                MathersMansion.say(p, "roswaal", "Dime, invitado: ¿de qué vive alguien como tú?");
                Clues.learn(server, p, "roswaal_oficio");
            } else MathersMansion.idle(p, key, stage);
            return;
        }
        if (stage == 44 && key.equals("rem")) MathersMansion.start(p, MORNING, x -> {
            if (advance(server, x, 45)) give(x, Items.HONEY_BOTTLE, "Té para el señor");
        });
        else if (stage == 45 && key.equals("roswaal")) MathersMansion.start(p, TEA, x -> {
            take(x, Items.HONEY_BOTTLE, "Té para el señor");
            if (advance(server, x, 46)) hint(x, "Ram quiere algo. Está en la entrada.");
        });
        else if (stage == 46 && key.equals("ram")) MathersMansion.start(p, BOOK, x -> {
            if (advance(server, x, 47)) give(x, Items.BOOK, "Libro para Rem");
        });
        else if (stage == 47 && key.equals("rem")) MathersMansion.start(p, GIVEN, x -> {
            take(x, Items.BOOK, "Libro para Rem");
            advance(server, x, 48);
        });
        else if (stage == 48 && key.equals("rem")) {
            if (server.overworld().getDayTime() % 24000L < 13000L) MathersMansion.start(p, WAIT, x -> { });
            else if (able(p)) MathersMansion.start(p, INVITE, x -> invitation(server, x));
        } else MathersMansion.idle(p, key, stage);
    }

    /** Una vez por segundo, por cada jugador entre las etapas 43 y 49. */
    static void tick(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p, int stage) {
        UUID id = p.getUUID();
        if (stage == 43) {
            long time = level.getDayTime();
            if (time / 24000L > NpcStore.get(server).restDay(id) && time % 24000L < 6000L && able(p)) morning(server, site, p);
            return;
        }
        int loop = NpcStore.get(server).loop(id);
        // tras reiniciar el servidor se vuelve a fijar el regreso en la habitación
        if (!anchored.contains(id) && !CheckpointLock.locked() && able(p) && anchor(p, site)) anchored.add(id);
        if (anchored.contains(id)) CheckpointLock.lock(LOCK);
        if (loop == 0) {
            // la trampa se repite si se cortó (desconexión)
            if (stage == 49 && !MathersMansion.busy(p) && able(p)) MathersMansion.start(p, TRAP, x -> fall(server, x, 1));
            return;
        }
        if (stage != 44) {
            advance(server, p, 44);
            return;
        }
        if (woke.getOrDefault(id, 0) < loop) {
            wake(p, loop);
            return;
        }
        if (MathersMansion.busy(p) || !able(p)) return;
        if (loop == 1 && MathersMansion.distance(p, site, MathersMansion.REM_GATE) <= 9) die(server, p, DOOR, 2, site, MathersMansion.REM_GATE);
        else if (loop == 2 && Math.hypot(p.getX() - (site.x() + 52), p.getZ() - (site.z() - 340)) > 170) mountain(server, level, p);
    }

    private static void morning(MinecraftServer server, ValdoriaSite.Site site, ServerPlayer p) {
        if (CheckpointLock.locked() || !advance(server, p, 44)) return;
        MathersMansion.teleport(p, server, MathersMansion.YOU_ROOM);
        if (anchor(p, site)) anchored.add(p.getUUID());
        hint(p, "Capítulo 3 — La hospitalidad de la mansión. Rem está junto a tu habitación.");
    }

    private static boolean anchor(ServerPlayer p, ValdoriaSite.Site site) {
        MathersMansion.Place room = MathersMansion.YOU_ROOM;
        return ZeroCheckpoint.anchor(p, site.x() + room.x() + 0.5, site.y() + room.y(), site.z() + room.z() + 0.5, room.yaw(), 0.0F);
    }

    private static void invitation(MinecraftServer server, ServerPlayer p) {
        ValdoriaSite.Site site = NpcSites.mathers(server);
        if (site == null || !advance(server, p, 49)) return;
        MathersMansion.teleport(p, server, MathersMansion.YOU_OFFICE);
        double x = site.x(), y = site.y() + 24 + 1.6, z = site.z();
        SceneScript s = new SceneScript();
        // el pasillo, y la puerta del despacho
        s.add(new SceneScript.Shot(90).cam(x + 40, y, z - 365, x + 56, y, z - 365).look(x + 62, y, z - 366, x + 62, y, z - 371)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(50).cam(x + 61, y + 0.3, z - 368, x + 62, y + 0.2, z - 370).look(x + 64, y, z - 373, x + 64, y, z - 373)
            .toPlayer());
        MathersMansion.send(p, s);
        MathersMansion.start(p, TRAP, x2 -> fall(server, x2, 1));
    }

    private static void die(MinecraftServer server, ServerPlayer p, String[][] lines, int loop, ValdoriaSite.Site site,
                            MathersMansion.Place look) {
        double x = site.x() + look.x() + 0.5, y = site.y() + look.y() + 1.4, z = site.z() + look.z() + 0.5;
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(120).cam(p.getX(), p.getEyeY() + 0.4, p.getZ(), p.getX(), p.getEyeY() + 0.2, p.getZ())
            .look(x, y, z, x, y, z).fov(1.0F, 0.75F).shake(0.0F, 0.3F));
        MathersMansion.send(p, s);
        MathersMansion.start(p, lines, x2 -> fall(server, x2, loop));
    }

    private static void mountain(MinecraftServer server, ServerLevel level, ServerPlayer p) {
        int x = p.getBlockX() + 5, z = p.getBlockZ() + 5;
        CharacterNpc ram = MathersMansion.find(server, level, "ram");
        if (ram != null) ram.teleportTo(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5);
        SceneScript s = new SceneScript();
        double px = p.getX(), py = p.getY(), pz = p.getZ();
        s.add(new SceneScript.Shot(120).cam(px - 12, py + 14, pz - 12, px - 6, py + 6, pz - 6).look(px, py + 1, pz, px + 4, py + 1, pz + 4));
        MathersMansion.send(p, s);
        MathersMansion.start(p, MOUNTAIN, x2 -> fall(server, x2, 3));
    }

    /** La muerte, sin mostrarla: pantalla en negro y Return by Death. "loop" es lo que se sabrá al despertar. */
    static void fall(MinecraftServer server, ServerPlayer p, int loop) {
        if (!able(p) || !NpcStore.update(server, d -> d.loop(p.getUUID(), loop))) return;
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(30).cam(p.getX(), p.getEyeY(), p.getZ(), p.getX(), p.getEyeY(), p.getZ())
            .look(p.getX() + 1, p.getEyeY(), p.getZ(), p.getX() + 1, p.getEyeY() - 1, p.getZ()).fade(0.0F, 1.0F).toPlayer());
        MathersMansion.send(p, s);
        ServerLevel level = (ServerLevel) p.level();
        p.hurtServer(level, level.damageSources().magic(), 10000.0F);
        if (p.isAlive()) p.kill(level);
        waking.remove(p.getUUID());
    }

    private static void wake(ServerPlayer p, int loop) {
        UUID id = p.getUUID();
        if (!p.isAlive()) return;
        int t = waking.merge(id, 1, Integer::sum);
        if (t == 8) MathersMansion.say(p, "", loop == 1 ? "La habitación... Es la mañana. Me mataron en ese despacho. Lo recuerdo."
            : loop == 2 ? "Otra vez. Rem me esperaba en la puerta. Por ahí no." : "Huir no sirve. Tengo que entender qué buscan en mí.");
        if (t == 13) MathersMansion.say(p, "", loop == 1 ? "Tengo que irme antes de que anochezca."
            : loop == 2 ? "Hay ventanas. Si salgo por una y me alejo hacia las montañas..."
            : "Puedo hablar con todos otra vez. Necesito una historia que él acepte.");
        if (t < 13) return;
        woke.put(id, loop);
        waking.remove(id);
        hint(p, loop == 1 ? "Escapa antes de la noche." : loop == 2 ? "Sal de la mansión y aléjate." : "Junta pistas hablando con la casa y después ve con Roswaal.");
    }

    private static void leave(MinecraftServer server, ServerPlayer p) {
        if (!advance(server, p, 50)) return;
        NpcStore.update(server, d -> d.loop(p.getUUID(), 0));
        anchored.remove(p.getUUID());
        CheckpointLock.unlock(LOCK);
        hint(p, Story.title(50) + ". El camino sigue hacia la capital.");
        ValdoriaSite.Site site = NpcSites.mathers(server);
        if (site != null) MathersMansion.teleport(p, server, MathersMansion.GATE);
        MathersArc3.keep(p); // morir camino a la capital no debe devolver al día en la mansión
        MathersMansion.start(p, NOTICE, x -> { });
    }

    private static boolean able(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative() && !p.level().getServer().isHardcore();
    }

    private static boolean advance(MinecraftServer server, ServerPlayer p, int stage) {
        return NpcStore.update(server, d -> d.story(p.getUUID(), stage));
    }

    private static void give(ServerPlayer p, Item item, String name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    private static void take(ServerPlayer p, Item item, String name) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(item) && s.getHoverName().getString().equals(name)) {
                s.shrink(1);
                return;
            }
        }
    }

    private static void hint(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), true); }
}
