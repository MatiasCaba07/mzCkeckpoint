package com.mzcheckpoint.npc;

import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Arco 4: «Las cenizas de Valdoria». Etapas 73 a 80 de {@link Story} (la 72, fin del Arco 3, espera a que el jugador vuelva
 * a la entrada). Todo ocurre en lugares que Valdoria ya tiene: la puesta de guardia, el campamento abandonado, la biblioteca
 * y las ruinas del oeste (que hacen de refugio de investigación; el guion habla de una cabaña y no hay ninguna). No modifica
 * bloques. Quién atacó, quién es el visitante y qué guarda el árbol no se responde a propósito.
 */
final class AshesArc {
    private AshesArc() {}

    /** Posiciones relativas a la plaza de Valdoria. */
    static final MathersMansion.Place ENTRANCE = new MathersMansion.Place(-80, 1, 2, -90F),
        GUARD_POST = new MathersMansion.Place(-52, 1, -7, 90F), CAMP = new MathersMansion.Place(-167, 1, 25, -90F),
        LECTERN = new MathersMansion.Place(31, 1, -40, 0F), STUDY = new MathersMansion.Place(-303, 1, 11, 180F),
        ALTAR = new MathersMansion.Place(-303, 1, 8, 0F);

    private static final String[][] REUNION = {
        {"", "¿Serah? Soy yo... ¿No me reconoces?"},
        {"Serah", "Ese olor... Es el mismo... ¡Es el mismo olor que tenían ellos!"},
        {"", "¿Quiénes? Serah, soy yo."},
        {"Serah", "No se acerque. Ni un paso más."}};
    private static final String[][] CALM = {
        {"", "Está bien. Me quedo aquí. No voy a acercarme."},
        {"Serah", "..."},
        {"Serah", "Huele igual. Pero ellos no se habrían detenido."},
        {"?", "promesa"},
        {"", "Aquí no es seguro. El campamento viejo, al oeste. Puedes ir delante o detrás, como quieras."},
        {"Serah", "Detrás. Quiero verle las manos."}};
    private static final String[][] FRAGMENTS = {
        {"Serah", "No eran bandidos."},
        {"Serah", "Los bandidos se llevan comida, monedas, herramientas. Estos no se llevaron nada."},
        {"Serah", "Entraban, revisaban, seguían a la otra casa. Buscaban algo."},
        {"", "¿Qué buscaban?"},
        {"Serah", "No lo sé. No... No puedo seguir."},
        {"", "No tienes que hacerlo ahora."},
        {"Serah", "Maelis anotaba todo. Si sabía algo, está en su cuaderno. En la biblioteca."}};
    private static final String[][] NOTEBOOK = {
        {"", "El cuaderno de Maelis. Está chamuscado, pero se lee."},
        {"Cuaderno", "El olor que llaman «de la Bruja» no nació donde todos creen."},
        {"Cuaderno", "Hay registros más viejos que cualquiera de las casas de este pueblo. Hablan de algo anterior."},
        {"Cuaderno", "No buscan a la Bruja. Están buscando algo que estuvo aquí mucho antes que nosotros."},
        {"", "Maelis lo sabía... ¿Desde cuándo?"},
        {"Serah", "Ella salía sola hacia las ruinas del oeste, más allá del campamento. Conozco el camino viejo."}};
    private static final String[][] DOCUMENTS = {
        {"Serah", "Aquí venía. Creí que miraba piedras."},
        {"", "Hay papeles bajo el altar. Son apuntes de investigación."},
        {"Cuaderno", "El Gran Árbol de Flugel. Todo lo que encuentro termina en él."},
        {"Cuaderno", "Hubo alguien a quien borraron de la historia. Donde debía estar su nombre, no queda nada."},
        {"Cuaderno", "Vino un visitante. Dijo que alguien regresaría a buscar lo que el árbol guarda."},
        {"", "¿Lo que guarda? Serah, ¿viste alguna vez a ese visitante?"},
        {"Serah", "No. Pero hay algo más en la piedra."}};
    private static final String[][] MEDALLION = {
        {"", "Un medallón. El símbolo se parece al de Maelis, pero no es el mismo."},
        {"Cuaderno", "Usaba capa. No le vi la cara. Me dejó esto."},
        {"Nota", "Si alguna vez aparece alguien con el mismo olor, no permitas que llegue al árbol."},
        {"Serah", "..."},
        {"", "Habla de mí."},
        {"Serah", "Habla de alguien que huele como usted. Como ellos."},
        {"", "No sé quién soy, Serah. No sé qué hay en ese árbol."},
        {"Serah", "Volvamos al campamento. Necesito pensar."}};
    private static final String[][] DECISION = {
        {"Serah", "Voy a ir a las Llanuras de Lifaus."},
        {"", "¿Conmigo?"},
        {"Serah", "Cerca de usted. No es lo mismo."},
        {"Serah", "Quiero saber quién destruyó mi pueblo y qué pasó con mis amigos."},
        {"Serah", "Volvió a las casas a mirar, no a llevarse nada. Lo tuve en cuenta.", "ruinas=si"},
        {"Serah", "Prometió contármelo todo. No lo olvidé.", "promesa=verdad"},
        {"Serah", "Dijo que no se iba a ir. Hasta ahora lo cumple.", "promesa=quedarme"},
        {"Serah", "Si la respuesta es usted, voy a estar ahí."},
        {"", "Me parece justo."},
        {"Serah", "No. Nada de esto es justo. Vamos."}};

    private static final Map<UUID, Integer> waiting = new HashMap<>();
    private static final Map<UUID, Vec3> stood = new HashMap<>();
    private static int serahMissing;

    static void reset() {
        waiting.clear();
        stood.clear();
        serahMissing = 0;
    }

    static boolean inside(int stage) { return stage >= 73 && stage <= 79; }

    /** Una vez por segundo, por cada jugador en las etapas 72 (fin del Arco 3) a 79. */
    static void tick(MinecraftServer server, ServerLevel level, ServerPlayer p, int stage) {
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (site == null || !p.isAlive() || p.isSpectator()) return;
        if (stage >= 73) ValdoriaRuin.keep(server, level, site);
        if (stage == 72) {
            if (MathersMansion.distance(p, site, ENTRANCE) <= 12 && advance(server, p, 72, 73)) {
                view(p, site, ENTRANCE, 40, 22, 26, site.x(), site.y() + 3, site.z());
                MathersMansion.say(p, "", "Todo quemado... Si alguien quedó con vida, tengo que encontrarlo.");
            }
            return;
        }
        boolean busy = MathersMansion.busy(p);
        if (stage >= 75 && !busy) explore(server, site, p);
        switch (stage) {
            case 73 -> {
                place(server, level, site, p, GUARD_POST);
                if (!busy && MathersMansion.distance(p, site, GUARD_POST) <= 9 && serah(server, level) != null)
                    MathersMansion.start(p, REUNION, x -> {
                        advance(server, x, 73, 74);
                        hint(x, "No la fuerces: quédate a unos pasos, sin moverte.");
                    });
                if (busy) face(server, level, p);
            }
            case 74 -> {
                NpcEntity serah = serah(server, level);
                if (serah == null) {
                    place(server, level, site, p, GUARD_POST);
                    return;
                }
                double d = p.distanceTo(serah);
                if (d < 4.0 && !busy) {
                    // retrocede: se aleja del jugador en línea recta, sin salir de su zona
                    double dx = serah.getX() - p.getX(), dz = serah.getZ() - p.getZ(), len = Math.max(0.1, Math.hypot(dx, dz));
                    order(serah, site, serah.getX() + dx / len * 4, serah.getY(), serah.getZ() + dz / len * 4);
                    waiting.remove(p.getUUID());
                    MathersMansion.say(p, "Serah", "¡Dije que no se acerque!");
                    return;
                }
                order(serah, site, serah.getX(), serah.getY(), serah.getZ());
                face(server, level, p);
                if (busy) return;
                // el servidor no conoce la velocidad del jugador: se compara con dónde estaba hace un segundo
                Vec3 before = stood.put(p.getUUID(), p.position());
                boolean calm = d <= 11.0 && before != null && before.distanceToSqr(p.position()) < 0.25;
                int t = calm ? waiting.merge(p.getUUID(), 1, Integer::sum) : 0;
                if (!calm) waiting.remove(p.getUUID());
                if (t >= 6) MathersMansion.start(p, CALM, x -> {
                    waiting.remove(x.getUUID());
                    advance(server, x, 74, 75);
                });
            }
            case 75 -> {
                follow(server, level, site, p);
                if (!busy && MathersMansion.distance(p, site, CAMP) <= 8 && near(server, level, p))
                    MathersMansion.start(p, FRAGMENTS, x -> advance(server, x, 75, 76));
            }
            case 76 -> {
                follow(server, level, site, p);
                if (!busy && MathersMansion.distance(p, site, LECTERN) <= 6) {
                    view(p, site, LECTERN, 3, 3, 4, site.x() + LECTERN.x() + 0.5, site.y() + 2, site.z() + LECTERN.z() + 0.5);
                    MathersMansion.start(p, NOTEBOOK, x -> advance(server, x, 76, 77));
                }
            }
            case 77 -> {
                follow(server, level, site, p);
                if (!busy && MathersMansion.distance(p, site, STUDY) <= 8 && near(server, level, p)) {
                    view(p, site, ALTAR, 14, 8, 14, site.x() + ALTAR.x() + 0.5, site.y() + 2, site.z() + ALTAR.z() + 0.5);
                    MathersMansion.start(p, DOCUMENTS, x -> advance(server, x, 77, 78));
                }
            }
            case 78 -> {
                follow(server, level, site, p);
                if (!busy && MathersMansion.distance(p, site, ALTAR) <= 3) {
                    view(p, site, ALTAR, 2, 2, 3, site.x() + ALTAR.x() + 0.5, site.y() + 2, site.z() + ALTAR.z() + 0.5);
                    MathersMansion.start(p, MEDALLION, x -> advance(server, x, 78, 79));
                }
            }
            case 79 -> {
                follow(server, level, site, p);
                if (!busy && MathersMansion.distance(p, site, CAMP) <= 8 && near(server, level, p)) {
                    view(p, site, CAMP, 9, 5, 9, site.x() + CAMP.x() + 0.5, site.y() + 2, site.z() + CAMP.z() + 0.5);
                    long seen = java.util.Arrays.stream(SPOTS).filter(s -> Clues.has(server, p, s.clue())).count();
                    Choices.remember(server, p.getUUID(), "ruinas", seen >= 3 ? "si" : "no");
                    MathersMansion.start(p, DECISION, x -> {
                        if (!advance(server, x, 79, 80)) return;
                        gift(server, x);
                        MathersArc3.keep(x);
                    });
                }
            }
            default -> { }
        }
    }

    /** Según lo que le prometió, Serah le deja una cosa u otra antes del viaje. */
    private static void gift(MinecraftServer server, ServerPlayer p) {
        boolean truth = Choices.chose(server, p.getUUID(), "promesa=verdad");
        var stack = new net.minecraft.world.item.ItemStack(truth ? net.minecraft.world.item.Items.GOLDEN_APPLE : net.minecraft.world.item.Items.SHIELD,
            truth ? 2 : 1);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
            Component.literal(truth ? "Reservas de la guardia" : "Escudo de la guardia"));
        if (!p.getInventory().add(stack)) p.drop(stack, false);
        MathersMansion.say(p, "Serah", truth ? "Es lo que quedaba en mi puesto. Lo va a necesitar para cumplir su palabra."
            : "Tome. Si se va a quedar, al menos cúbrase.");
    }

    /** Lugares que se pueden revisar por cuenta propia: los puestos de quienes vivían ahí. */
    private record Spot(String clue, MathersMansion.Place at, String thought) {}

    private static final Spot[] SPOTS = {
        new Spot("ruina_posada", new MathersMansion.Place(26, 1, -14, 0F), "La posada de Alden... La olla sigue en su sitio."),
        new Spot("ruina_fragua", new MathersMansion.Place(34, 1, 13, 0F), "Las herramientas de Daren siguen colgadas."),
        new Spot("ruina_jardin", new MathersMansion.Place(-35, 1, -45, 0F), "Los frascos de Liria... Rotos uno por uno, en orden."),
        new Spot("ruina_guardia", new MathersMansion.Place(-52, 1, 5, 0F), "La campana de la guardia. No parece que nadie la haya tocado.")};

    private static void explore(MinecraftServer server, ValdoriaSite.Site site, ServerPlayer p) {
        for (Spot s : SPOTS)
            if (MathersMansion.distance(p, site, s.at()) <= 4 && Clues.learn(server, p, s.clue())) {
                MathersMansion.say(p, "", s.thought());
                return;
            }
    }

    /** Clic derecho sobre Serah después de la destrucción. */
    static void talk(ServerPlayer p, NpcData data) {
        int stage = data.story(p.getUUID());
        String line = stage <= 74 ? "No se acerque."
            : stage <= 76 ? "Camine. Lo sigo."
            : stage <= 79 ? "No me pregunte si estoy bien."
            : stage <= 85 ? "Siga. No le quito los ojos de encima."
            : "Todavía no confío en usted. Pero sigo aquí.";
        if (!MathersMansion.busy(p)) MathersMansion.say(p, "Serah", line);
    }

    // ------------------------------------------------------------------ Serah

    static NpcEntity serah(MinecraftServer server, ServerLevel level) {
        NpcData data = NpcStore.get(server);
        UUID id = data == null ? null : data.entities.get("serah");
        return id != null && level.getEntity(id) instanceof NpcEntity npc && npc.isAlive() ? npc : null;
    }

    static boolean near(MinecraftServer server, ServerLevel level, ServerPlayer p) {
        NpcEntity serah = serah(server, level);
        return serah != null && p.distanceTo(serah) <= 14;
    }

    /** La pone en un lugar fijo si no está en el mundo. */
    private static void place(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p, MathersMansion.Place at) {
        double x = site.x() + at.x() + 0.5, y = site.y() + at.y(), z = site.z() + at.z() + 0.5;
        NpcEntity serah = serah(server, level);
        if (serah == null) spawn(server, level, x, y, z);
        else if (serah.distanceToSqr(x, y, z) > 100) serah.teleportTo(x, y, z);
        else order(serah, site, x, y, z);
    }

    /** Camina detrás del jugador; si quedó muy atrás, reaparece a unos pasos. */
    static void follow(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        NpcEntity serah = serah(server, level);
        double yaw = Math.toRadians(p.getYRot());
        double bx = p.getX() + Math.sin(yaw) * 3, bz = p.getZ() - Math.cos(yaw) * 3;
        if (serah == null) {
            if (p.onGround()) spawn(server, level, p.getX(), p.getY(), p.getZ());
            return;
        }
        double d = serah.distanceTo(p);
        if (d > 24 && p.onGround()) serah.teleportTo(p.getX(), p.getY(), p.getZ());
        else if (d > 5) order(serah, site, bx, p.getY(), bz);
        else order(serah, site, serah.getX(), serah.getY(), serah.getZ());
    }

    private static void order(NpcEntity serah, ValdoriaSite.Site site, double x, double y, double z) {
        serah.order(new NpcProfile.Spot((int) Math.floor(x) - site.x(), (int) Math.floor(y) - site.y(), (int) Math.floor(z) - site.z(),
            serah.getYRot(), List.of()), 60);
    }

    private static void spawn(MinecraftServer server, ServerLevel level, double x, double y, double z) {
        if (!level.hasChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) return;
        // las entidades se cargan después que el chunk: esperar antes de darla por perdida
        if (++serahMissing < 4) return;
        serahMissing = 0;
        NpcEntity npc = new NpcEntity(NpcService.TYPES.get("serah"), level, "serah");
        npc.setPos(x, y, z);
        npc.setCustomName(Component.literal("Guardia"));
        UUID id = npc.getUUID();
        if (NpcStore.update(server, d -> d.entities.put("serah", id))) level.addFreshEntity(npc);
    }

    private static void face(MinecraftServer server, ServerLevel level, ServerPlayer p) {
        NpcEntity serah = serah(server, level);
        if (serah == null) return;
        serah.getLookControl().setLookAt(p, 40.0F, 30.0F);
        serah.setExpression("worried");
    }

    // ------------------------------------------------------------------ comunes

    /** Plano que se acerca a un punto, desde el lado oeste y en altura. */
    static void view(ServerPlayer p, ValdoriaSite.Site site, MathersMansion.Place from, int back, int up, int side, double lx, double ly, double lz) {
        double x = site.x() + from.x() + 0.5, y = site.y() + from.y(), z = site.z() + from.z() + 0.5;
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(100).cam(x - back, y + up, z + side, x - back * 0.5, y + up * 0.6 + 1, z + side * 0.5)
            .look(lx, ly, lz, lx, ly, lz).fade(1.0F, 0.0F));
        MathersMansion.send(p, s);
    }

    static boolean advance(MinecraftServer server, ServerPlayer p, int from, int to) {
        NpcData data = NpcStore.get(server);
        if (data == null || data.story(p.getUUID()) != from) return false;
        if (!NpcStore.update(server, d -> d.story(p.getUUID(), to))) return false;
        String title = Story.title(to);
        if (title != null) hint(p, title);
        return true;
    }

    private static void hint(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), true); }
}
