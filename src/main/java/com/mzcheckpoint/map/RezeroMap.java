package com.mzcheckpoint.map;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Base world system. The Re:Zero map is installed as an independent copy of the world (see WorldInstaller / MUNDO_BASE.md), so the
 * game itself loads and upgrades its chunks: there is no chunk import and no work per chunk or per tick. This class only detects
 * the installer marker and runs the one-time preparation, recording it in {@code mzcheckpoint/world_init.properties}.
 */
public final class RezeroMap implements ModInitializer {
    private static volatile boolean active;

    /** True in a Re:Zero world. The older builders (Sanctuary, barrier, forest, plains, dens, cult sites) pause there until later stages move them. */
    public static boolean active() { return active || MapFrame.regions(); }

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(s -> { try { decide(s); } catch (Throwable t) { active = false; System.out.println("[mzcheckpoint] mundo base: fallo al detectar la plantilla: " + t); } });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { try { MapFrame.init(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] RezeroMap regiones: fallo al ubicar Santuario/arbol: " + t); } try { prepare(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] mundo base: fallo de inicializacion (el jugador entra igual): " + t); } });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { active = false; MapFrame.reset(); MapCleanup.stop(); });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> { try { MapCleanup.tick(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] limpieza del mapa: " + t); MapCleanup.stop(); } });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zeromap").requires(RezeroMap::admin)
                .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
                .then(Commands.literal("tp").then(Commands.argument("lugar", StringArgumentType.word())
                    .suggests((c, b) -> { MapPlaces.ALL.forEach(p -> b.suggest(p.id())); return b.buildFuture(); })
                    .executes(ctx -> tp(ctx.getSource(), StringArgumentType.getString(ctx, "lugar")))))));
    }

    /** Null safe: Brigadier evaluates {@code requires} also while the command tree is sent to a joining player, with a source whose server can be null. */
    /** Public read-only view of the statue whitelist of {@link MapCleanup} (which stays package-private). */
    public static boolean isStatueBlock(net.minecraft.world.level.block.Block b) { return MapCleanup.STATUE.contains(b); }

    public static boolean admin(CommandSourceStack s) {
        MinecraftServer srv = s.getServer();
        return (srv != null && srv.isSingleplayer()) || Commands.hasPermission(Commands.LEVEL_ADMINS).test(s);
    }

    private static Path dir(MinecraftServer server) { return server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint"); }

    private static void decide(MinecraftServer server) {
        active = MapRules.active(Files.isRegularFile(dir(server).resolve("template.json")));
        System.out.println("[mzcheckpoint] Mundo base Re:Zero: " + (active ? "ACTIVO" : "inactivo (mundo normal)"));
    }

    private static int stored(Path file) {
        try (var in = Files.newBufferedReader(file)) {
            Properties p = new Properties(); p.load(in);
            return Integer.parseInt(p.getProperty("migration", "0").trim());
        } catch (java.io.IOException | NumberFormatException e) { return 0; }
    }

    /** One time per world, each migration step in order; a step is recorded only when it is complete. Later steps hook in here under a higher MIGRATION number. */
    private static void prepare(MinecraftServer server) {
        if (active) { try { SanctuaryRoom.runOnce(server); } catch (Throwable t) { System.out.println("[mzcheckpoint] sala del Santuario fallida (se reintenta al abrir el mundo): " + t); } }
        Path file = dir(server).resolve("world_init.properties");
        int cur = Files.isRegularFile(file) ? stored(file) : 0;
        if (!MapRules.needsInit(active, cur)) return;
        if (cur < 2) {                                                          // migration 2: pendant chamber in the real Sanctuary (backup first)
            try { SanctuaryBuilder.build(server); }
            catch (Throwable t) { System.out.println("[mzcheckpoint] migracion 2 fallida, el mundo sigue sin cuadrado (se reintenta al abrirlo): " + t); t.printStackTrace(); return; }
            if (!writeVersion(server, 2)) return;
        }
        if (cur < 3) MapCleanup.start(server);                                  // migration 3: whale statue + command blocks; writes version 3 itself when finished
    }

    static boolean writeVersion(MinecraftServer server, int v) {
        try {
            Path file = dir(server).resolve("world_init.properties");
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("world_init.properties.tmp");
            Files.writeString(tmp, "migration=" + v + "\n");
            Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            System.out.println("[mzcheckpoint] Mundo base Re:Zero preparado (migracion " + v + ")");
            return true;
        } catch (java.io.IOException e) {
            System.out.println("[mzcheckpoint] no se pudo guardar la inicializacion del mundo (se reintenta): " + e);
            return false;
        }
    }

    private static int info(CommandSourceStack src) {
        src.sendSuccess(() -> Component.literal("Mundo base Re:Zero " + (active ? "ACTIVO" : "inactivo en este mundo")
            + " | migracion guardada: " + stored(dir(src.getServer()).resolve("world_init.properties"))), false);
        for (MapPlaces.Place p : MapPlaces.ALL)
            src.sendSuccess(() -> Component.literal(p.id() + ": " + p.name() + " | " + p.dim() + " " + p.x() + " " + p.y() + " " + p.z()
                + (p.verified() ? "" : " | nombre deducido")), false);
        return 1;
    }

    private static int tp(CommandSourceStack src, String id) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        MapPlaces.Place p = MapPlaces.byId(id);
        if (p == null || !active) { src.sendFailure(Component.literal(p == null ? "Lugar desconocido." : "Este mundo no usa el mapa.")); return 0; }
        ServerPlayer pl = src.getPlayerOrException();
        ServerLevel lv = src.getServer().getLevel(p.dim().equals("nether") ? Level.NETHER : Level.OVERWORLD);
        if (!pl.isCreative() && !pl.isSpectator()) { src.sendFailure(Component.literal("Usa creativo o espectador: algunos destinos estan en el aire.")); return 0; }
        pl.teleportTo(lv, p.x() + 0.5, p.y(), p.z() + 0.5, Set.of(), pl.getYRot(), pl.getXRot(), true);
        return 1;
    }
}
