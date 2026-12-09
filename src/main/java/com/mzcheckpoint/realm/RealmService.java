package com.mzcheckpoint.realm;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mzcheckpoint.memory.MemoryBook;
import com.mzcheckpoint.memory.MemoryService;
import com.mzcheckpoint.realm.RealmRules.Phase;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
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
import net.minecraft.world.level.storage.LevelResource;

/**
 * Stage 6.1 (server): each player's own progress towards the Sanctuary. Reads the MemoryBook (never changes it)
 * and stores {@link RealmProgress} per player per world. Later stages (barrier, forest, garden, Echidna) ask this
 * class for the config and the progress of a player.
 *
 * Config: {@code config/mzcheckpoint-sanctuary.properties} (created with defaults if missing).
 * Commands: /zerorealm status  |  /zerorealm phase <0-4> (debug, single-player only)
 *           /zerorealm reset [player]  (own progress: single-player or admin; another player: admin only)
 */
public final class RealmService implements ModInitializer {
    private static final int CHECK_TICKS = 20 * 5, FLUSH_TICKS = 20 * 60;
    private static RealmService instance;

    private RealmConfig config = RealmConfig.defaults();
    private RealmStore store;
    private final Map<UUID, RealmProgress> progress = new HashMap<>();

    public static RealmConfig config() { return instance == null ? RealmConfig.defaults() : instance.config; }
    public static RealmProgress progressOf(UUID id) { return instance == null ? null : instance.progress.get(id); }

    @Override
    public void onInitialize() {
        instance = this;
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            reset();
            loadConfig();
            try { store = new RealmStore(server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("realm")); }
            catch (Throwable t) { log("sin almacenamiento: " + t); }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> saveAll());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> reset());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> safe(() -> {
            if (store != null) progress.put(handler.getPlayer().getUUID(), store.load(handler.getPlayer().getUUID()));
        }));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> safe(() -> {
            UUID id = handler.getPlayer().getUUID();
            RealmProgress p = progress.remove(id);
            if (p != null && store != null && p.isDirty()) store.save(id, p);
        }));
        ServerTickEvents.END_SERVER_TICK.register(server -> safe(() -> onTick(server)));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zerorealm")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    RealmProgress rp = progress.get(p.getUUID());
                    if (rp == null) return 0;
                    RealmRules.Stats s = RealmRules.Stats.of(MemoryService.bookOf(p.getUUID()), rp);
                    String msg = "Fase: " + rp.phase() + " | barrera: " + rp.barrierPassed() + " | puerta: " + rp.gateOpened()
                        + (rp.hasBaseline() ? " | reinicios: " + rp.resets() + " (se cuenta desde el ultimo)" : "")
                        + " | " + s + " | falta: " + RealmRules.unmet(s, config);
                    ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                    return 1;
                }))
                .then(Commands.literal("reset")
                    .executes(ctx -> reset(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("phase").then(Commands.argument("n", IntegerArgumentType.integer(0, 4)).executes(ctx -> {
                    if (!ctx.getSource().getServer().isSingleplayer()) {
                        ctx.getSource().sendFailure(Component.literal("Solo disponible en mundos de un jugador."));
                        return 0;
                    }
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    RealmProgress rp = progress.get(p.getUUID());
                    if (rp == null) return 0;
                    Phase target = Phase.of(IntegerArgumentType.getInteger(ctx, "n"));
                    rp.advanceTo(target);
                    ctx.getSource().sendSuccess(() -> Component.literal("Fase = " + rp.phase() + " (solo sube)"), false);
                    return 1;
                })))));
    }

    // ------------------------------------------------------------------ reset

    /** Administrator check, kept in ONE place (the permission API changed in 1.21.9+; adjust only here if needed). */
    private static boolean isAdmin(CommandSourceStack src) { return Commands.hasPermission(Commands.LEVEL_ADMINS).test(src); }

    /**
     * Server-side only. Own progress: single-player or admin. Someone else's: admin only. The target is an ONLINE
     * ServerPlayer resolved by the game (EntityArgument), so its UUID is never parsed from text.
     */
    private int reset(CommandSourceStack src, ServerPlayer target) {
        MinecraftServer server = src.getServer();
        ServerPlayer self = src.getPlayer();
        boolean own = self != null && self.getUUID().equals(target.getUUID());
        boolean allowed = own ? (server.isSingleplayer() || isAdmin(src)) : isAdmin(src);
        if (!allowed) {
            src.sendFailure(Component.literal(own ? "Solo un administrador puede reiniciar el progreso en multijugador."
                : "Solo un administrador puede reiniciar el progreso de otro jugador."));
            return 0;
        }
        UUID id = target.getUUID();
        RealmProgress rp = progress.get(id);
        MemoryBook b = MemoryService.bookOf(id);
        if (rp == null || b == null || store == null) {
            src.sendFailure(Component.literal("El progreso de " + target.getName().getString() + " todavia no esta cargado."));
            return 0;
        }
        rp.resetProgress(b);                      // the MemoryBook is only read
        boolean saved = store.save(id, rp);       // now, not at the next flush: a crash must not bring the old permission back
        log(src.getTextName() + " reinicio el progreso de " + target.getName().getString() + " (reinicio #" + rp.resets() + ", guardado=" + saved + ")");
        String who = own ? "Tu progreso" : "El progreso de " + target.getName().getString();
        src.sendSuccess(() -> Component.literal(who + " en el Santuario fue reiniciado. La barrera volvera a rechazar; los requisitos se cuentan desde ahora."
            + (saved ? "" : " (aviso: no se pudo guardar todavia, se reintentara)")), true);
        if (!own) target.sendSystemMessage(Component.literal("Tu progreso en el Santuario fue reiniciado."));
        return 1;
    }

    private void onTick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % CHECK_TICKS == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                RealmProgress rp = progress.get(p.getUUID());
                MemoryBook b = MemoryService.bookOf(p.getUUID());
                if (rp == null || b == null) continue;
                Phase next = rp.advanceTo(RealmRules.phaseOf(RealmRules.Stats.of(b, rp), config));
                if (next != null) log(p.getName().getString() + " alcanzo la fase " + next);
            }
        }
        if (now % FLUSH_TICKS == 0) saveAll();
    }

    private void loadConfig() {
        try {
            Path f = FabricLoader.getInstance().getConfigDir().resolve("mzcheckpoint-sanctuary.properties");
            if (Files.isRegularFile(f)) config = RealmConfig.parse(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
            else {
                config = RealmConfig.defaults();
                Files.createDirectories(f.getParent());
                Files.write(f, config.toText().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable t) {
            config = RealmConfig.defaults();
            log("config: " + t);
        }
    }

    private void saveAll() {
        if (store == null) return;
        for (Map.Entry<UUID, RealmProgress> e : progress.entrySet()) if (e.getValue().isDirty()) store.save(e.getKey(), e.getValue());
    }

    private void reset() { progress.clear(); store = null; }
    private static void safe(Runnable r) { try { r.run(); } catch (Throwable t) { log("error: " + t); } }
    private static void log(String s) { System.out.println("[mzcheckpoint] santuario: " + s); }
}
