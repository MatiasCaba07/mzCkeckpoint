package com.mzcheckpoint.campaign;

import com.mzcheckpoint.worldgen.NaturalWorldgen;
import com.mzcheckpoint.worldgen.RezeroCommand;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Arco 1: procedencia del mundo, despertar en el Gran Bosque y llegada a Valdoria. No genera ni modifica bloques, no toca
 * inventarios ni Return by Death. El único teletransporte es /zeroarco recuperar. Todo corre en el hilo del servidor.
 */
public final class ArcService implements ModInitializer {
    /** Margen sin recuperar después de reaparecer. */
    private static final int AFTER_RESPAWN_TICKS = 200;
    /** Espera antes de reintentar un guardado que falló. */
    private static final int RETRY_TICKS = 20 * 30;

    private static Path loaded;
    private static ArcFiles.Loaded<ArcOrigin> origin;
    private static ArcFiles.Loaded<ArcState> campaign;
    /** El mundo se está creando en este arranque. */
    private static boolean creating;
    private static int ticks, retryAt;
    /** Tick de la última reaparición de cada jugador. */
    private static final Map<UUID, Integer> respawned = new HashMap<>();
    /** Jugadores cuyo despertar al entrar todavía no se pudo resolver. */
    private static final Set<UUID> pending = new HashSet<>();

    /** DONE: registrado. RETRY: condición temporal. NEVER: no puede resolverse en esta sesión. */
    private enum Awaken { DONE, RETRY, NEVER }

    private record Block(String reason, boolean permanent) {}

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            forget();
            creating = isCreating(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(ArcService::registerNewWorld);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> forget());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            // queda pendiente hasta que se confirme: un error no lo pierde
            UUID id = handler.getPlayer().getUUID();
            pending.add(id);
            try { if (awaken(server, handler.getPlayer()) != Awaken.RETRY) pending.remove(id); }
            catch (RuntimeException e) { System.out.println("[mzcheckpoint] arco 1 (entrada): " + e); }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (!alive) respawned.put(newPlayer.getUUID(), ticks);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks % 20 != 0) return;
            try { explore(server); }
            catch (RuntimeException e) { System.out.println("[mzcheckpoint] arco 1 (exploración): " + e); }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zeroarco").requires(RezeroCommand::allowed)
                .then(Commands.literal("start")
                    .executes(ctx -> start(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                    .then(Commands.argument("jugador", EntityArgument.player())
                        .executes(ctx -> start(ctx.getSource(), EntityArgument.getPlayer(ctx, "jugador")))))
                .then(Commands.literal("recuperar")
                    .executes(ctx -> recover(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                    .then(Commands.argument("jugador", EntityArgument.player())
                        .executes(ctx -> recover(ctx.getSource(), EntityArgument.getPlayer(ctx, "jugador")))))
                .then(Commands.literal("migrar")
                    .executes(ctx -> migrate(ctx.getSource(), false))
                    .then(Commands.literal("confirmar").executes(ctx -> migrate(ctx.getSource(), true))))
                .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))));
    }

    private static void forget() {
        loaded = null;
        origin = null;
        campaign = null;
        creating = false;
        ticks = 0;
        respawned.clear();
        retryAt = 0;
        pending.clear();
    }

    // ------------------------------------------------------------------ archivos

    private static Path file(MinecraftServer server, String name) {
        return server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve(name);
    }

    private static void loadFiles(MinecraftServer server) {
        Path dir = file(server, "origen.properties");
        if (dir.equals(loaded)) return;
        long seed = server.overworld().getSeed();
        origin = ArcFiles.load(dir, p -> ArcOrigin.read(p, seed));
        campaign = ArcFiles.load(file(server, "arco1.properties"), ArcState::read);
        loaded = dir;
        if (origin.status() == ArcFiles.Status.BLOCKED) System.out.println("[mzcheckpoint] " + origin.error());
        if (campaign.status() == ArcFiles.Status.BLOCKED) System.out.println("[mzcheckpoint] " + campaign.error());
    }

    /** Se lee cada vez: lo escribe ValdoriaService y aquí no se cambia. */
    private static ArcFiles.Loaded<ArcVillage> village(MinecraftServer server) {
        return ArcFiles.load(file(server, "valdoria.properties"), ArcVillage::read);
    }

    // ------------------------------------------------------------------ mundo nuevo

    /**
     * Antes de crear los niveles: el juego todavía no marcó el mundo como inicializado (createLevels consulta esa misma
     * marca para elegir el punto de aparición). Como control adicional, no puede haber terreno guardado.
     */
    private static boolean isCreating(MinecraftServer server) {
        if (server.getWorldData().overworldData().isInitialized()) return false;
        Path region = server.getWorldPath(LevelResource.ROOT).resolve("region");
        if (Files.notExists(region)) return true;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(region, "*.mca")) {
            return !files.iterator().hasNext();
        } catch (IOException e) {
            return false;
        }
    }

    private static void registerNewWorld(MinecraftServer server) {
        // debe haber pasado de "no inicializado" a "inicializado" en este mismo arranque
        if (!creating || !server.getWorldData().overworldData().isInitialized() || !NaturalWorldgen.regionsActive(server)) return;
        loadFiles(server);
        if (origin.status() != ArcFiles.Status.ABSENT) return;
        if (!writeOrigin(server, ArcOrigin.Kind.NEW))
            System.out.println("[mzcheckpoint] este mundo nuevo quedó sin registro de origen: solo podrá entrar con /zeroarco migrar");
    }

    private static boolean writeOrigin(MinecraftServer server, ArcOrigin.Kind kind) {
        String mod = modVersion();
        if (!ArcOrigin.compatible(mod)) {
            System.out.println("[mzcheckpoint] versión " + mod + " no declarada compatible con la campaña: no se registra el origen");
            return false;
        }
        ArcOrigin next = new ArcOrigin(kind, mod, System.currentTimeMillis(), server.overworld().getSeed());
        try {
            ArcFiles.write(file(server, "origen.properties"), next.write());
        } catch (IOException e) {
            System.out.println("[mzcheckpoint] no se pudo guardar origen.properties: " + e);
            return false;
        }
        origin = ArcFiles.Loaded.ok(next);
        return true;
    }

    private static String modVersion() {
        return FabricLoader.getInstance().getModContainer("mzcheckpoint")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("desconocida");
    }

    // ------------------------------------------------------------------ campaña

    private static Block never(String reason) { return new Block(reason, true); }
    private static Block later(String reason) { return new Block(reason, false); }

    /** Por qué este mundo no admite la campaña, o null si la admite. No escribe nada. */
    private static Block refusal(MinecraftServer server) {
        loadFiles(server);
        if (campaign.status() == ArcFiles.Status.BLOCKED) return never(campaign.error() + "; no se sobrescribe.");
        if (origin.status() == ArcFiles.Status.BLOCKED) return never(origin.error() + "; no se sobrescribe.");
        if (!NaturalWorldgen.regionsActive(server)) return never("este mundo no usa las regiones de RezeroMap.");
        // se resuelve con /zeroarco migrar
        if (origin.status() == ArcFiles.Status.ABSENT) return later("el mundo no se creó con esta versión. Revisa /zeroarco migrar.");
        ArcFiles.Loaded<ArcVillage> v = village(server);
        // puede estar a medio escribir: se vuelve a leer
        if (v.status() == ArcFiles.Status.BLOCKED) return later(v.error() + ".");
        if (v.status() == ArcFiles.Status.ABSENT) return later("Valdoria todavía no está registrada.");
        if (!v.value().placed()) return never("este mundo no tiene Valdoria.");
        if (campaign.status() == ArcFiles.Status.OK) {
            ArcState.Places at = campaign.value().places;
            if (at.villageX() != v.value().x() || at.villageY() != v.value().y() || at.villageZ() != v.value().z())
                return never("arco1.properties y valdoria.properties no coinciden en el sitio del pueblo.");
        } else if (origin.value().kind() == ArcOrigin.Kind.NEW && !v.value().forestSpawn()) {
            return later("la aparición en el Gran Bosque no quedó fijada en este mundo.");
        }
        return null;
    }

    /** Guarda y solo entonces adopta el estado. */
    private static boolean commit(MinecraftServer server, ArcState next) {
        try {
            ArcFiles.write(file(server, "arco1.properties"), next.write());
        } catch (IOException e) {
            System.out.println("[mzcheckpoint] no se pudo guardar arco1.properties: " + e);
            retryAt = ticks + RETRY_TICKS;
            return false;
        }
        campaign = ArcFiles.Loaded.ok(next);
        return true;
    }

    private static boolean able(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && p.level().dimension() == Level.OVERWORLD;
    }

    /** Estado de la campaña, o uno nuevo todavía sin guardar. Solo tras comprobar refusal. */
    private static ArcState current(MinecraftServer server) {
        if (campaign.status() == ArcFiles.Status.OK) return campaign.value();
        ArcVillage v = village(server).value();
        return new ArcState(System.currentTimeMillis(), ArcState.Places.of(v.x(), v.y(), v.z()));
    }

    private static Awaken awaken(MinecraftServer server, ServerPlayer p) {
        Block block = refusal(server);
        if (block != null) return block.permanent() ? Awaken.NEVER : Awaken.RETRY;
        if (campaign.status() == ArcFiles.Status.OK && campaign.value().awakened(p.getUUID())) return Awaken.DONE;
        if (!able(p)) return Awaken.RETRY;
        return commit(server, current(server).awaken(p.getUUID(), System.currentTimeMillis())) ? Awaken.DONE : Awaken.RETRY;
    }

    private static void explore(MinecraftServer server) {
        if (ticks < retryAt) return;
        for (Iterator<UUID> it = pending.iterator(); it.hasNext();) {
            ServerPlayer p = server.getPlayerList().getPlayer(it.next());
            // desconectado: volverá a quedar pendiente al entrar
            if (p == null || awaken(server, p) != Awaken.RETRY) it.remove();
        }
        if (refusal(server) != null || campaign.status() != ArcFiles.Status.OK) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            // llegar es pisar el pueblo por su pie: ni montado, ni volando, ni cayendo o flotando
            if (!able(p) || p.isPassenger() || p.getAbilities().flying || p.isFallFlying() || !p.onGround()) continue;
            ArcState now = campaign.value();
            if (!now.places.inVillage(p.getX(), p.getY(), p.getZ())) continue;
            ArcState next = now.discover(p.getUUID(), System.currentTimeMillis());
            if (next != now && commit(server, next)) p.displayClientMessage(Component.literal("Has descubierto Valdoria."), true);
        }
    }

    // ------------------------------------------------------------------ consultas de otros sistemas (hilo del servidor)

    public static boolean campaignStarted(MinecraftServer server) {
        return refusal(server) == null && campaign.status() == ArcFiles.Status.OK;
    }

    public static boolean discovered(MinecraftServer server, UUID player) {
        return campaignStarted(server) && campaign.value().discovered(player);
    }

    public static boolean awakened(MinecraftServer server, UUID player) {
        return campaignStarted(server) && campaign.value().awakened(player);
    }

    /** Punto de despertar {x, y, z}. Solo con la campaña iniciada. */
    public static int[] wake(MinecraftServer server) {
        ArcState.Places at = campaign.value().places;
        return new int[] {at.wakeX(), at.wakeY(), at.wakeZ()};
    }

    // ------------------------------------------------------------------ comandos

    /** Inicia o consulta. Nunca mueve al jugador. */
    private static int start(CommandSourceStack source, ServerPlayer p) {
        MinecraftServer server = source.getServer();
        Block why = refusal(server);
        if (why != null) return fail(source, "No se puede iniciar el arco 1: " + why.reason());
        String name = p.getName().getString();
        boolean existed = campaign.status() == ArcFiles.Status.OK;
        if (existed && campaign.value().discovered(p.getUUID()))
            return say(source, "La campaña ya está iniciada y " + name + " ya llegó a Valdoria. No se cambió nada.");
        if (existed && campaign.value().awakened(p.getUUID()))
            return say(source, "La campaña ya está iniciada. " + name + " despertó y todavía no llegó a Valdoria. No se cambió nada.");
        if (!able(p)) return fail(source, name + " debe estar vivo, en el mundo principal y fuera del modo espectador. No se cambió nada.");
        if (!commit(server, current(server).awaken(p.getUUID(), System.currentTimeMillis())))
            return fail(source, "No se pudo guardar la campaña; no se cambió nada. Revisa el registro del servidor.");
        return say(source, (existed ? "" : "Campaña iniciada. ") + "Despertar registrado para " + name + ". No se movió a nadie.");
    }

    /** La única orden que mueve a un jugador. */
    private static int recover(CommandSourceStack source, ServerPlayer p) {
        MinecraftServer server = source.getServer();
        Block why = refusal(server);
        if (why != null) return fail(source, "No se puede recuperar: " + why.reason());
        String name = p.getName().getString();
        if (campaign.status() != ArcFiles.Status.OK || !campaign.value().awakened(p.getUUID()))
            return fail(source, name + " todavía no tiene un despertar registrado. Usa /zeroarco start.");
        if (campaign.value().discovered(p.getUUID())) return fail(source, name + " ya llegó a Valdoria: no se le mueve.");
        if (!able(p)) return fail(source, name + " debe estar vivo, en el mundo principal y fuera del modo espectador.");
        Integer back = respawned.get(p.getUUID());
        if (back != null && ticks - back < AFTER_RESPAWN_TICKS) return fail(source, name + " reapareció hace instantes. Espera 10 segundos.");
        RbdProbe.State rbd = RbdProbe.query(server, p.getUUID());
        if (rbd == RbdProbe.State.RESTORING) return fail(source, "Return by Death está restaurando a " + name + ". Inténtalo en un momento.");
        if (rbd != RbdProbe.State.IDLE) return fail(source, "No se puede comprobar el estado de Return by Death: no se mueve a nadie.");
        ArcState.Places at = campaign.value().places;
        p.teleportTo(server.overworld(), at.wakeX() + 0.5, at.wakeY(), at.wakeZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
        p.fallDistance = 0;
        return say(source, name + " volvió al punto de despertar.");
    }

    /** Incorpora un mundo que ya existía. Sin "confirmar" solo diagnostica; nunca reemplaza un archivo existente. */
    private static int migrate(CommandSourceStack source, boolean confirm) {
        MinecraftServer server = source.getServer();
        loadFiles(server);
        if (origin.status() == ArcFiles.Status.OK)
            return say(source, "Este mundo ya tiene origen registrado (" + origin.value().kind().id + "). No se cambió nada.");
        if (origin.status() == ArcFiles.Status.BLOCKED) return fail(source, origin.error() + "; no se sobrescribe.");
        if (campaign.status() == ArcFiles.Status.BLOCKED) return fail(source, campaign.error() + "; no se sobrescribe.");
        if (!NaturalWorldgen.regionsActive(server)) return fail(source, "No se puede migrar: este mundo no usa las regiones de RezeroMap.");
        ArcFiles.Loaded<ArcVillage> v = village(server);
        if (v.status() == ArcFiles.Status.BLOCKED) return fail(source, "No se puede migrar: " + v.error() + ".");
        if (v.status() == ArcFiles.Status.ABSENT || !v.value().placed()) return fail(source, "No se puede migrar: este mundo no tiene Valdoria.");
        String found = "Valdoria en " + v.value().x() + " " + v.value().y() + " " + v.value().z()
            + (v.value().forestSpawn() ? ", con aparición en el bosque." : ", sin aparición en el bosque.");
        if (!confirm)
            return say(source, "Se puede migrar. " + found + " No se cambió nada. Para registrarlo como mundo migrado: /zeroarco migrar confirmar");
        if (!writeOrigin(server, ArcOrigin.Kind.MIGRATED)) return fail(source, "No se pudo guardar el origen; no se cambió nada.");
        // explore() los registra sin que tengan que salir y volver a entrar
        for (ServerPlayer p : server.getPlayerList().getPlayers()) pending.add(p.getUUID());
        return say(source, "Mundo registrado como migrado. " + found + " Los jugadores conectados se registran en unos segundos"
            + " si están vivos, en el mundo principal y fuera del modo espectador; los demás, cuando cumplan eso.");
    }

    private static int info(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        Block why = refusal(server);
        // con un identificador que no es de nadie, IDLE solo significa que la estructura se pudo verificar
        String rbd = " Lectura de Return by Death: " + RbdProbe.query(server, new UUID(0, 0)) + ".";
        if (why != null) return say(source, "Arco 1 no disponible: " + why.reason() + rbd);
        String kind = "Origen: " + origin.value().kind().id + ". ";
        if (campaign.status() != ArcFiles.Status.OK) return say(source, kind + "Campaña sin iniciar." + rbd);
        ArcState s = campaign.value();
        ArcState.Places at = s.places;
        return say(source, kind + "Arco 1 iniciado. Despertar: " + at.wakeX() + " " + at.wakeY() + " " + at.wakeZ()
            + ". Valdoria: " + at.villageX() + " " + at.villageY() + " " + at.villageZ()
            + ". Despertaron: " + s.awakenedCount() + ". Llegaron: " + s.discoveredCount() + "." + rbd);
    }

    private static int say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int fail(CommandSourceStack source, String text) {
        source.sendFailure(Component.literal(text));
        return 0;
    }
}
