package com.mzcheckpoint.npc;

import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RegionLayout;
import com.mzcheckpoint.worldgen.RegionPlanner;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.phys.AABB;

/**
 * Arco 3, parte A: la capital. Etapas 51 a 56 de {@link Story}; al terminar pasa a la mansión ({@link MathersArc3}).
 * Las posiciones son bloques dentro de la estructura «royal_capital», medidos sobre ella. Todo ocurre al acercarse.
 * El punto de regreso es la llegada; las muertes se cuentan en {@link NpcData#loop}. No modifica bloques.
 */
final class CapitalArc {
    private CapitalArc() {}

    private static final String LOCK = "capital";

    private static MathersMansion.Place at(int x, int y, int z, float yaw) { return new MathersMansion.Place(x, y, z, yaw); }

    static final MathersMansion.Place
        ARRIVAL = at(379, 29, 915, 180F), EMILIA_STREET = at(379, 29, 907, 0F), FELT_FROM = at(372, 29, 905, -90F),
        FELT_TO = at(392, 29, 905, -90F), DOOR = at(299, 31, 833, 180F), YOU_INSIDE = at(299, 31, 826, 180F),
        FELT_INSIDE = at(297, 31, 822, 0F), EMILIA_INSIDE = at(300, 31, 828, 180F),
        ROM_INSIDE = at(303, 31, 822, 0F),
        ELSA_INSIDE = at(302, 31, 829, 90F), KNIGHTS = at(440, 29, 774, 0F),
        REINHARD_FAR = at(446, 34, 800, 180F), FELT_HOUSE = at(356, 29, 838, 180F);
    static final MathersMansion.Place[] NEIGHBOURS = {at(385, 29, 900, 90F), at(372, 29, 872, 0F), at(350, 29, 850, -90F)};
    private static final String[] TALES = {
        "¿Una chica rubia y rápida? Esa es Felt. Siempre baja hacia los barrios pobres.",
        "La vi pasar apretando algo en la mano. Iba para el lado viejo de la ciudad.",
        "Lo que roba lo vende en la taberna de Rom. La casa grande del techo roto."};

    private static final String[][] MEET = {
        {"chica", "¡Espera! ¡Devuélveme mi insignia!"},
        {"", "¿Te robaron?"},
        {"chica", "Sí, acaban de quitármela. La necesito de vuelta. ¿Viste por dónde se fue?"},
        {"?", "ayuda"},
        {"", "¿Cómo te llamas?"},
        {"satella", "...Satella. Preguntemos en el barrio: no puede haber ido muy lejos."}};
    private static final String[][] DEATH_1 = {
        {"", "¿Hola? Buscamos una insignia..."},
        {"mujer", "Qué pena. Llegaste antes de tiempo."},
        {"", "¿Quién...?"}};
    private static final String[][] DEATH_2 = {
        {"felt", "Tengo la insignia, sí. ¿Y tú qué ofreces por ella?"},
        {"", "Hablemos rápido. Va a venir alguien peligroso."},
        {"felt", "Buen truco para bajar el precio."},
        {"mujer", "Buenas noches. Veo que hay más gente de la que esperaba."},
        {"felt", "¡Tú eres la que me encargó el trabajo!"},
        {"mujer", "Y ya no hace falta pagarlo."}};
    private static final String[][] REFUSED = {
        {"", "Van a matar gente en la taberna. Necesito ayuda."},
        {"Caballero", "¿En los barrios bajos? No movemos la guardia por un presentimiento."},
        {"", "¡Es en serio!"},
        {"Caballero", "Circula."},
        {"pelirrojo", "...Qué raro. La espada se movió."}};
    private static final String[][] DEAL = {
        {"", "Antes de que vayas a venderla: te conviene escucharme."},
        {"?", "felt"},
        {"felt", "Habla en la taberna. Ahí negocio yo."}};
    private static final String[][] KNOCK = {
        {"felt", "Alguien golpea."},
        {"satella", "Al fin te encuentro. Vengo por mi insignia."},
        {"mujer", "Qué reunión tan concurrida."},
        {"", "¡Es ella! ¡Cuidado!"}};
    private static final String[][] RESCUE = {
        {"pelirrojo", "Perdón por la demora. Desde aquí me ocupo yo."},
        {"mujer", "El Santo de la Espada... Otra vez será."},
        {"reinhard", "Me llamo Reinhard. Ya están a salvo."},
        {"felt", "Tenías razón sobre esa mujer. Te debo una.", "felt=peligro"},
        {"felt", "Sigo esperando ver eso que ibas a ofrecerme.", "felt=precio"},
        {"satella", "Oye... ¿estás bien? ¡Oye!"}};

    private static final Set<UUID> anchored = new HashSet<>();
    private static final Map<UUID, Integer> waking = new HashMap<>(), woke = new HashMap<>(), heard = new HashMap<>();
    private static final List<UUID> villagers = new ArrayList<>();
    private static final String[] NAMES = {Errands.BAKER + " del barrio", Errands.CARRIER + " del barrio", "Vecino del barrio"};

    /** Clic derecho sobre un vecino del barrio: su encargo, o un saludo. */
    static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!(player instanceof ServerPlayer p) || entity.getCustomName() == null || !villagers.contains(entity.getUUID()))
                return InteractionResult.PASS;
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.SUCCESS;
            NpcData data = NpcStore.get(p.level().getServer());
            if (data == null || MathersMansion.busy(p)) return InteractionResult.SUCCESS;
            String who = entity.getCustomName().getString().split(" ")[0];
            if (!Errands.talk(p, who, data.story(p.getUUID())))
                MathersMansion.say(p, who, "Con cuidado por los callejones, que de noche se ponen feos.");
            return InteractionResult.SUCCESS;
        });
    }

    static void reset() {
        anchored.clear();
        waking.clear();
        woke.clear();
        heard.clear();
        ElsaFight.reset();
        villagers.clear();
        CheckpointLock.unlock(LOCK);
    }

    /** El primer vecino al que todavía no se le preguntó. */
    static MathersMansion.Place nextNeighbour(UUID player) {
        int mask = heard.getOrDefault(player, 0);
        for (int i = 0; i < NEIGHBOURS.length; i++) if ((mask & 1 << i) == 0) return NEIGHBOURS[i];
        return NEIGHBOURS[0];
    }

    static boolean inside(int stage) { return stage >= 50 && stage <= 56; }

    /** La esquina de la región de la capital (los puestos son posiciones dentro de ella), o null. */
    static ValdoriaSite.Site site(MinecraftServer server) {
        if (!NaturalWorldgen.regionsActive(server)) return null;
        RegionLayout.ensure(server);
        RegionPlanner.Placement placed = RegionLayout.placement("royal_capital");
        if (placed == null || placed.y().get("royal_capital") == null) return null;
        return new ValdoriaSite.Site(placed.x(), placed.y().get("royal_capital"), placed.z());
    }

    static void free(boolean anyoneInside) {
        if (!anyoneInside) {
            CheckpointLock.unlock(LOCK);
            anchored.clear();
        }
    }

    /** Una vez por segundo, por cada jugador entre las etapas 50 y 56. */
    static void tick(MinecraftServer server, ServerLevel level, ServerPlayer p, int stage) {
        ValdoriaSite.Site site = site(server);
        if (site == null || !able(p)) return;
        UUID id = p.getUUID();
        if (stage == 50) {
            if (near(p, site, ARRIVAL, 40)) arrive(server, level, site, p);
            return;
        }
        if (!anchored.contains(id) && !CheckpointLock.locked()) {
            // tras reiniciar el servidor, la capital vuelve a empezar desde la llegada
            if (stage != 51 && !advance(server, p, 51)) return;
            if (anchor(p, site)) anchored.add(id);
        }
        if (anchored.contains(id)) CheckpointLock.lock(LOCK);
        if (stage <= 55) neighbours(level, site);
        if (MathersMansion.busy(p)) return;
        int loop = NpcStore.get(server).loop(id);
        if (loop > 0 && woke.getOrDefault(id, 0) < loop) {
            wake(p, loop);
            return;
        }
        if (stage == 51 && loop == 0) {
            MathersMansion.place(server, level, site, "capital_emilia", "emilia", EMILIA_STREET);
            if (near(p, site, EMILIA_STREET, 12)) MathersMansion.start(p, MEET, x -> {
                heard.remove(x.getUUID());
                if (advance(server, x, 52)) hint(x, "Pregunta a la gente del barrio.");
            });
        } else if (stage == 52) {
            MathersMansion.place(server, level, site, "capital_emilia", "emilia", EMILIA_STREET);
            ask(server, level, site, p);
        } else if (stage == 53 && loop == 0) {
            tavern(server, level, site, p);
            if (near(p, site, DOOR, 4)) enter(server, site, p, DEATH_1, 1);
        } else if (stage == 51 && loop == 1) {
            tavern(server, level, site, p);
            if (near(p, site, DOOR, 4)) enter(server, site, p, DEATH_2, 2);
        } else if (stage == 51 && loop == 2) {
            MathersMansion.place(server, level, site, "capital_reinhard", "reinhard", REINHARD_FAR);
            if (near(p, site, KNIGHTS, 9)) MathersMansion.start(p, REFUSED, x -> {
                Clues.learn(server, x, "guardia");
                if (advance(server, x, 54)) hint(x, "Busca la casa de Felt, junto a la taberna.");
            });
        } else if (stage == 54) {
            MathersMansion.place(server, level, site, "capital_felt", "felt", FELT_HOUSE);
            if (near(p, site, FELT_HOUSE, 6)) MathersMansion.start(p, DEAL, x -> {
                if (advance(server, x, 55)) hint(x, "Ve a la taberna.");
            });
        } else if (stage == 55) {
            // Elsa todavía no está: aparece cuando empieza la pelea
            CharacterNpc early = MathersMansion.find(server, level, "capital_elsa");
            if (early != null) early.discard();
            MathersMansion.place(server, level, site, "capital_felt", "felt", FELT_INSIDE);
            MathersMansion.place(server, level, site, "capital_rom", "rom", ROM_INSIDE);
            if (near(p, site, DOOR, 4)) {
                teleport(p, site, YOU_INSIDE);
                MathersMansion.place(server, level, site, "capital_emilia", "emilia", EMILIA_INSIDE);
                MathersMansion.start(p, KNOCK, x -> {
                    if (advance(server, x, 56)) hint(x, "¡Enfrenta a Elsa! Esquiva y golpéala cuando quede expuesta.");
                });
            }
        } else if (stage == 56) fight(server, level, site, p);
    }

    private static void arrive(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        if (CheckpointLock.locked() || !advance(server, p, 51)) return;
        NpcStore.update(server, d -> d.loop(p.getUUID(), 0));
        if (anchor(p, site)) anchored.add(p.getUUID());
        double x = site.x() + ARRIVAL.x(), y = site.y() + ARRIVAL.y(), z = site.z() + ARRIVAL.z();
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(110).cam(x - 40, y + 60, z + 60, x + 20, y + 55, z + 30).look(x - 20, y + 10, z - 120, x - 30, y + 10, z - 140)
            .fade(1.0F, 0.0F));
        s.add(new SceneScript.Shot(70).cam(x + 6, y + 5, z + 4, x + 3, y + 3, z).look(x, y + 2, z - 10, x, y + 2, z - 10));
        MathersMansion.send(p, s);
        hint(p, Story.title(51));
    }

    private static boolean anchor(ServerPlayer p, ValdoriaSite.Site site) {
        return ZeroCheckpoint.anchor(p, site.x() + ARRIVAL.x() + 0.5, site.y() + ARRIVAL.y(), site.z() + ARRIVAL.z() + 0.5,
            ARRIVAL.yaw(), 0.0F);
    }

    private static void wake(ServerPlayer p, int loop) {
        UUID id = p.getUUID();
        int t = waking.merge(id, 1, Integer::sum);
        if (t == 8) MathersMansion.say(p, "", loop == 1 ? "La misma calle. Esa mujer me mató en la taberna."
            : "No alcanza con llegar antes. Necesito a alguien que pueda pelear.");
        if (t == 13) MathersMansion.say(p, "", loop == 1 ? "Esta vez no la ayudo. Voy directo por la insignia."
            : "Los caballeros. Tienen que escucharme.");
        if (t < 13) return;
        woke.put(id, loop);
        waking.remove(id);
        hint(p, loop == 1 ? "Ve a la taberna." : "Busca a la guardia, en el sector alto.");
    }

    /** Los vecinos del barrio: están mientras dura la búsqueda, para preguntarles y por sus encargos. */
    private static void neighbours(ServerLevel level, ValdoriaSite.Site site) {
        villagers.removeIf(v -> level.getEntity(v) == null);
        if (villagers.size() >= NEIGHBOURS.length) return;
        for (int i = 0; i < NEIGHBOURS.length; i++) {
            MathersMansion.Place at = NEIGHBOURS[i];
            int x = site.x() + at.x(), z = site.z() + at.z();
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            String name = NAMES[i];
            // si ya está (quedó guardado de antes), se reutiliza en vez de duplicarlo
            List<Mob> there = level.getEntitiesOfClass(Mob.class, new AABB(x, site.y() + at.y(), z, x + 1, site.y() + at.y() + 2, z + 1),
                m -> m.getCustomName() != null && m.getCustomName().getString().equals(name));
            if (!there.isEmpty()) {
                if (!villagers.contains(there.get(0).getUUID())) villagers.add(there.get(0).getUUID());
                continue;
            }
            Mob v = EntityType.VILLAGER.create(level, EntitySpawnReason.EVENT);
            if (v == null) continue;
            v.setPos(x + 0.5, site.y() + at.y(), z + 0.5);
            v.setNoAi(true);
            v.setInvulnerable(true);
            v.setCustomName(Component.literal(name));
            if (level.addFreshEntity(v)) villagers.add(v.getUUID());
        }
    }

    private static void ask(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        UUID id = p.getUUID();
        int mask = heard.getOrDefault(id, 0);
        for (int i = 0; i < NEIGHBOURS.length; i++) {
            if ((mask & 1 << i) != 0 || !near(p, site, NEIGHBOURS[i], 4)) continue;
            heard.put(id, mask | 1 << i);
            MathersMansion.start(p, new String[][] {{"", "Disculpe, ¿vio pasar corriendo a una chica?"}, {"Vecino", TALES[i]}}, x -> { });
            return;
        }
        if (mask != 7 || !advance(server, p, 53)) return;
        heard.remove(id);
        hint(p, "La taberna de Rom: la casa grande del techo roto, en los barrios bajos.");
    }

    private static void tavern(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        MathersMansion.place(server, level, site, "capital_felt", "felt", FELT_INSIDE);
        MathersMansion.place(server, level, site, "capital_elsa", "elsa", ELSA_INSIDE);
        MathersMansion.place(server, level, site, "capital_rom", "rom", ROM_INSIDE);
    }

    private static void enter(MinecraftServer server, ValdoriaSite.Site site, ServerPlayer p, String[][] lines, int loop) {
        teleport(p, site, YOU_INSIDE);
        MathersMansion.start(p, lines, x -> {
            waking.remove(x.getUUID());
            Clues.learn(server, x, "taberna");
            MathersLoop.fall(server, x, loop);
        });
    }

    /** Minijefe ({@link ElsaFight}); al superarlo llega Reinhard. Morir repite la capital desde la llegada. */
    private static void fight(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        CharacterNpc elsa = MathersMansion.find(server, level, "capital_elsa");
        if (elsa == null) {
            MathersMansion.place(server, level, site, "capital_elsa", "elsa", ELSA_INSIDE);
            return;
        }
        ElsaFight.begin(p, elsa, x -> {
            MathersMansion.place(server, level, site, "capital_reinhard", "reinhard", YOU_INSIDE);
            MathersMansion.start(x, RESCUE, y -> win(server, level, y));
        });
    }

    private static void win(MinecraftServer server, ServerLevel level, ServerPlayer p) {
        NpcStore.update(server, d -> d.loop(p.getUUID(), 0));
        anchored.remove(p.getUUID());
        for (UUID v : villagers) {
            Entity e = level.getEntity(v);
            if (e != null) e.discard();
        }
        villagers.clear();
        CheckpointLock.unlock(LOCK);
        for (String key : new String[] {"capital_emilia", "capital_felt", "capital_elsa", "capital_reinhard", "capital_rom"}) {
            CharacterNpc npc = MathersMansion.find(server, level, key);
            if (npc != null) npc.discard();
        }
        MathersArc3.start(p, server);
    }

    private static boolean near(ServerPlayer p, ValdoriaSite.Site site, MathersMansion.Place at, double range) {
        return MathersMansion.distance(p, site, at) <= range;
    }

    private static void teleport(ServerPlayer p, ValdoriaSite.Site site, MathersMansion.Place at) {
        p.teleportTo(site.x() + at.x() + 0.5, site.y() + at.y(), site.z() + at.z() + 0.5);
    }

    private static boolean able(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative() && !p.level().getServer().isHardcore();
    }

    private static boolean advance(MinecraftServer server, ServerPlayer p, int stage) {
        return NpcStore.update(server, d -> d.story(p.getUUID(), stage));
    }

    private static void hint(ServerPlayer p, String text) { p.displayClientMessage(Component.literal(text), true); }
}
