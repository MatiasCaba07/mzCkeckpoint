package com.mzcheckpoint.worldgen.atlas;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mzcheckpoint.worldgen.NaturalWorldgen;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Viaje en carruaje entre postas. Una posta se descubre al pasar cerca; solo se viaja estando en una y hacia otra descubierta,
 * y nunca en combate. Los caminos y las distancias no cambian.
 */
public final class AtlasTravel {
    private AtlasTravel() {}
    private static final int REACH = 8, SEE = 32, CALM_TICKS = 200;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(AtlasTravel::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
            Commands.literal("posta")
                .executes(ctx -> { menu(ctx.getSource().getPlayerOrException()); return 1; })
                .then(Commands.literal("viajar").then(Commands.argument("destino", StringArgumentType.word())
                    .executes(ctx -> travel(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "destino")))))));
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        Atlas atlas = NaturalWorldgen.atlas(server);
        if (atlas == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level().dimension() != Level.OVERWORLD) continue;
            for (Atlas.Landmark m : atlas.landmarks()) {
                if (!m.kind().equals("posta") || !near(p, m, SEE)) continue;
                Set<String> known = known(server, p);
                if (known.add(m.id())) {
                    save(server, p, known);
                    p.sendSystemMessage(Component.literal("Posta descubierta: " + m.name() + ". Acércate a su poste y usa /posta para viajar."));
                }
            }
        }
    }

    private static boolean near(ServerPlayer p, Atlas.Landmark m, int distance) {
        return Math.abs(p.getX() - m.x()) <= distance && Math.abs(p.getZ() - m.z()) <= distance && Math.abs(p.getY() - m.y()) <= 16;
    }

    private static Atlas.Landmark here(ServerPlayer p, Atlas atlas) {
        if (atlas == null || p.level().dimension() != Level.OVERWORLD) return null;
        return atlas.landmarks().stream().filter(m -> m.kind().equals("posta") && near(p, m, REACH)).findFirst().orElse(null);
    }

    private static void menu(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        Atlas atlas = NaturalWorldgen.atlas(server);
        Atlas.Landmark from = here(p, atlas);
        if (from == null) {
            p.sendSystemMessage(Component.literal("Necesitas estar en una posta para pedir un carruaje."));
            return;
        }
        Set<String> known = known(server, p);
        p.sendSystemMessage(Component.literal("Carruajes desde " + from.name() + ":"));
        boolean any = false;
        for (Atlas.Landmark m : atlas.landmarks()) {
            if (!m.kind().equals("posta") || m.id().equals(from.id()) || !known.contains(m.id())) continue;
            any = true;
            p.sendSystemMessage(Component.literal("  » " + m.name())
                .withStyle(s -> s.withUnderlined(true).withClickEvent(new ClickEvent.RunCommand("/posta viajar " + m.id()))));
        }
        if (!any) p.sendSystemMessage(Component.literal("Todavía no descubriste otra posta."));
    }

    private static int travel(ServerPlayer p, String id) {
        MinecraftServer server = p.level().getServer();
        Atlas atlas = NaturalWorldgen.atlas(server);
        Atlas.Landmark from = here(p, atlas);
        if (from == null || !known(server, p).contains(id)) {
            p.sendSystemMessage(Component.literal("Ese viaje no está disponible desde aquí."));
            return 0;
        }
        if (p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < CALM_TICKS) {
            p.sendSystemMessage(Component.literal("Ningún carruaje se acerca mientras estás en combate."));
            return 0;
        }
        for (Atlas.Landmark m : atlas.landmarks()) {
            if (!m.kind().equals("posta") || !m.id().equals(id)) continue;
            p.stopRiding();
            p.teleportTo(server.overworld(), m.x() + 1.5, m.y() + 1.0, m.z() + 1.5, Set.of(), p.getYRot(), p.getXRot(), true);
            p.sendSystemMessage(Component.literal("El carruaje te deja en " + m.name() + "."));
            return 1;
        }
        return 0;
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("postas.properties");
    }

    private static Properties load(Path f) {
        Properties p = new Properties();
        if (Files.isRegularFile(f))
            try (var in = Files.newBufferedReader(f)) { p.load(in); }
            catch (IOException e) { throw new UncheckedIOException("[mzcheckpoint] postas ilegibles: " + f, e); }
        return p;
    }

    private static Set<String> known(MinecraftServer server, ServerPlayer player) {
        return new LinkedHashSet<>(Arrays.asList(load(file(server)).getProperty(player.getStringUUID(), "").split(",")));
    }

    private static void save(MinecraftServer server, ServerPlayer player, Set<String> known) {
        Path f = file(server);
        Properties p = load(f);
        p.setProperty(player.getStringUUID(), String.join(",", known));
        try {
            Files.createDirectories(f.getParent());
            try (var out = Files.newBufferedWriter(f)) { p.store(out, "ZeroCheckpoint postas descubiertas"); }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
}
