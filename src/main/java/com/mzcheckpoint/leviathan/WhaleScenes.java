package com.mzcheckpoint.leviathan;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import com.mojang.brigadier.arguments.StringArgumentType;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the whale cinematics: sends each player their OWN camera script (multiplayer: every player gets a camera built from their own position),
 * locks movement only for the length of the script (transient attribute modifiers, released by a timer, on death, on disconnect and at shutdown: never permanent),
 * plays the original sounds ({@link WhaleSounds}) spatially, and keeps the skip settings.
 * Skipping: only camera, fades, titles and movement locks are skipped (per player with /zeroescenas saltar, or for everybody with /zeroescenas global on);
 * the server timeline, health, phases and progress are identical, so skipping can never skip or change a phase. Late joiners miss the camera of a scene in progress
 * but see the state of the phase (fog, wound, whale) because that lives in entities and fog, not in the scene.
 * UNVERIFIED: PayloadTypeRegistry.playS2C, ServerPlayNetworking.canSend, Level#playSound(Player,x,y,z,SoundEvent,SoundSource,float,float).
 */
public final class WhaleScenes implements ModInitializer {
    private static final Set<UUID> skip = new HashSet<>();
    private static boolean globalSkip;
    private static final Map<UUID, Long> lockUntil = new HashMap<>();
    private static MinecraftServer srv;
    private static Path file;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(SceneCamPayload.TYPE, SceneCamPayload.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { srv = s; file = s.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("scenes.txt"); load(); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { releaseAll(); save(); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { srv = null; file = null; lockUntil.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { try { tickLocks(s); } catch (Throwable t) { System.out.println("[mzcheckpoint] escenas: " + t); } });
        CommandRegistrationCallback.EVENT.register((d, r, e) -> d.register(Commands.literal("zeroescenas")
            .then(Commands.literal("estado").executes(c -> {
                ServerPlayer p = c.getSource().getPlayer();
                boolean mine = p != null && skip.contains(p.getUUID());
                c.getSource().sendSuccess(() -> Component.literal("Cinematicas de la Ballena: global " + (globalSkip ? "OMITIDAS" : "activas") + ", las tuyas " + (mine ? "OMITIDAS" : "activas") + ". Omitir no cambia fases, vida ni progreso."), false);
                return 1; }))
            .then(Commands.literal("saltar").executes(c -> {
                ServerPlayer p = c.getSource().getPlayer(); if (p == null) return 0;
                boolean now = !skip.remove(p.getUUID()); if (now) skip.add(p.getUUID()); save();
                c.getSource().sendSuccess(() -> Component.literal(now ? "Cinematicas omitidas para vos (el combate sigue igual)." : "Cinematicas activadas para vos."), false); return 1; }))
            .then(Commands.literal("global").requires(s -> Commands.hasPermission(Commands.LEVEL_ADMINS).test(s))
                .then(Commands.argument("v", StringArgumentType.word()).executes(c -> {
                    String v = StringArgumentType.getString(c, "v");
                    if (!v.equals("on") && !v.equals("off")) { c.getSource().sendFailure(Component.literal("Usa: on | off")); return 0; }
                    globalSkip = v.equals("on"); save();
                    c.getSource().sendSuccess(() -> Component.literal("Cinematicas globales " + (globalSkip ? "omitidas" : "activas") + "."), true); return 1; })))
            .then(Commands.literal("probar").requires(s -> Commands.hasPermission(Commands.LEVEL_ADMINS).test(s))
                .then(Commands.argument("escena", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayer(); if (p == null) return 0;
                    SceneScript sc = preview(StringArgumentType.getString(c, "escena"), p);
                    if (sc == null) { c.getSource().sendFailure(Component.literal("Escenas: intro retirada reveal ojo herida tragar interior valvula nucleo apagado arbol cuna qte retroceso caida")); return 0; }
                    play(List.of(p), q -> sc, true);
                    return 1; })))));
    }

    // ------------------------------------------------------------------------------------------ play / stop
    public static boolean skipped(ServerPlayer p) { return globalSkip || skip.contains(p.getUUID()); }

    /** Sends a per-player script; locks movement for its length when {@code lock}. Players who skip, cannot receive it or are dead get nothing. @return number of players who got it. */
    public static int play(Collection<ServerPlayer> ps, Function<ServerPlayer, SceneScript> f, boolean lock) {
        int n = 0;
        for (ServerPlayer p : new ArrayList<>(ps)) {
            try {
                if (p == null || !p.isAlive() || skipped(p) || !ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) continue;
                SceneScript s = f.apply(p);
                if (s == null || s.shots.isEmpty()) continue;
                SceneStyle.trailer(s);
                ServerPlayNetworking.send(p, new SceneCamPayload(s)); n++;
                if (lock && srv != null) { LeviathanIntro.lock(p, true); lockUntil.put(p.getUUID(), (long) srv.getTickCount() + s.total() + 5); }
            } catch (Throwable t) { System.out.println("[mzcheckpoint] escena: " + t); }
        }
        return n;
    }

    public static void stop(Collection<ServerPlayer> ps) {
        for (ServerPlayer p : new ArrayList<>(ps)) {
            try { if (ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) ServerPlayNetworking.send(p, new SceneCamPayload(new SceneScript())); unlock(p); } catch (Throwable ignored) { }
        }
    }

    private static void unlock(ServerPlayer p) { lockUntil.remove(p.getUUID()); LeviathanIntro.lock(p, false); }

    private static void tickLocks(MinecraftServer s) {
        if (lockUntil.isEmpty()) return;
        long now = s.getTickCount();
        for (UUID id : new ArrayList<>(lockUntil.keySet())) {
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p == null) { lockUntil.remove(id); continue; }                       // disconnected: the modifier was transient and is gone
            if (!p.isAlive() || now >= lockUntil.get(id)) unlock(p);
        }
    }

    private static void releaseAll() {
        if (srv == null) return;
        for (UUID id : new ArrayList<>(lockUntil.keySet())) { ServerPlayer p = srv.getPlayerList().getPlayer(id); if (p != null) LeviathanIntro.lock(p, false); }
        lockUntil.clear();
    }

    // ------------------------------------------------------------------------------------------ sounds
    /** Plays at a point {@code dist} blocks from the player in direction {@code ang} (radians), {@code up} blocks above: distant, spatial. */
    public static void farSound(ServerPlayer p, SoundEvent e, double ang, double dist, double up, float vol, float pitch) {
        if (e == null || !(p.level() instanceof ServerLevel sl)) return;
        sl.playSound(null, p.getX() + Math.cos(ang) * dist, p.getY() + up, p.getZ() + Math.sin(ang) * dist, e, SoundSource.HOSTILE, vol, pitch);
    }
    public static void at(ServerLevel sl, double x, double y, double z, SoundEvent e, float vol, float pitch) { if (e != null) sl.playSound(null, x, y, z, e, SoundSource.HOSTILE, vol, pitch); }
    public static void at(ServerLevel sl, Vec3 v, SoundEvent e, float vol, float pitch) { at(sl, v.x, v.y, v.z, e, vol, pitch); }

    // ------------------------------------------------------------------------------------------ preview (admin test aid)
    private static SceneScript preview(String name, ServerPlayer p) {
        Vec3 e = p.getEyePosition(); double yaw = p.getYRot();
        double fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
        double wx = e.x + fx * 70, wy = e.y + 30, wz = e.z + fz * 70, hx = wx + fx * 20, hy = wy + 6, hz = wz + fz * 20;
        double[][] valves = { { e.x + 14, e.y + 4, e.z }, { e.x - 14, e.y + 4, e.z }, { e.x, e.y + 4, e.z + 14 } };
        return switch (name) {
            case "intro" -> SceneBuilder.intro(e.x, e.y, e.z, yaw, fz, -fx);
            case "retirada" -> SceneBuilder.withdraw(wx, wy, wz, e.x, e.y, e.z);
            case "reveal" -> SceneBuilder.reveal(e.x + 40, e.y + 6, e.z, 1, 0, e.x, e.y, e.z, yaw + 180, hx, hy, hz, hx, hy + 3, hz);
            case "ojo" -> SceneBuilder.eyeHit(0, wx, wy, wz, hx, hy + 3, hz, yaw + 180, e.x, e.y, e.z);
            case "herida" -> SceneBuilder.wounded(yaw + 180, hx, hy + 3, hz, wx, wy, wz);
            case "tragar" -> SceneBuilder.swallow(yaw + 180, wx, wy, wz, hx, hy, hz);
            case "interior" -> SceneBuilder.interior(e.x, e.y - 1.6, e.z, valves, e.x, e.y + 8, e.z + 10);
            case "valvula" -> SceneBuilder.valve(e.x, e.y, e.z, valves[0][0], valves[0][1], valves[0][2]);
            case "nucleo" -> SceneBuilder.coreExposed(e.x, e.y, e.z, e.x, e.y + 8, e.z + 10);
            case "apagado" -> SceneBuilder.coreDown(e.x, e.y, e.z, e.x, e.y + 8, e.z + 10);
            case "arbol" -> SceneBuilder.treeIntro(e.x + fx * 30, e.y - 1.6, e.z + fz * 30, e.y + 120, wx, wy, wz, e.x, e.y, e.z);
            case "cuna" -> SceneBuilder.wedge(e.x + fx * 6, e.y - 1.6, e.z + fz * 6, e.x, e.y, e.z, wx, wy, wz);
            case "qte" -> SceneBuilder.qteRound(e.x + fx * 6, e.y - 1.6, e.z + fz * 6, e.x, e.y, e.z, 0.6F);
            case "retroceso" -> SceneBuilder.qtePullback(e.x + fx * 6, e.y - 1.6, e.z + fz * 6, e.y + 120, e.x, e.y, e.z);
            case "caida" -> SceneBuilder.treeFall(e.x + fx * 30, e.y - 1.6, e.z + fz * 30, e.y + 120, wx, wy, wz, e.x, e.y, e.z);
            default -> null;
        };
    }

    // ------------------------------------------------------------------------------------------ settings file
    private static void load() {
        skip.clear(); globalSkip = false;
        try {
            if (file == null || !Files.exists(file)) return;
            for (String l : Files.readAllLines(file)) {
                l = l.trim();
                if (l.equals("global=1")) globalSkip = true;
                else if (!l.isEmpty() && !l.startsWith("global")) { try { skip.add(UUID.fromString(l)); } catch (IllegalArgumentException ignored) { } }
            }
        } catch (Exception e) { System.out.println("[mzcheckpoint] escenas: no se pudo leer la configuracion (" + e + "), se usan los valores por defecto"); }
    }

    private static void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            List<String> l = new ArrayList<>(); l.add("global=" + (globalSkip ? 1 : 0)); for (UUID u : skip) l.add(u.toString());
            Path tmp = file.resolveSibling("scenes.txt.tmp"); Files.write(tmp, l);
            Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) { System.out.println("[mzcheckpoint] escenas: no se pudo guardar (" + e + ")"); }
    }
}
