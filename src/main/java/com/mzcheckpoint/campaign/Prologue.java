package com.mzcheckpoint.campaign;

import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.leviathan.SceneCamPayload;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.mabeast.MabeastEntities;
import com.mzcheckpoint.mabeast.Wolgarm;
import com.mzcheckpoint.worldgen.RezeroCommand;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Arco 1, prólogo: la primera muerte. Después de despertar, al alejarse por el bosque, unas Mabeastias rodean al protagonista
 * en una escena de la que no puede escapar; Return by Death lo devuelve al punto de despertar. Antes de la escena se fija ahí
 * el punto de regreso (con el inventario del momento), así que no se pierde nada. Se ve una vez por jugador; el registro está
 * en mzcheckpoint/prologo.properties y no retrocede.
 */
public final class Prologue implements ModInitializer {
    private static final String LOCK = "prologo", DIED = "muerte", SEEN = "vista";
    /** Distancia al despertar que dispara la escena, tiempo mínimo de exploración y máximo antes de que igual ocurra. */
    private static final int FAR = 45, TOO_FAR = 90, MIN_TICKS = 20 * 30, MAX_TICKS = 20 * 120, SCENE = 300;

    private static final class Encounter {
        int age;
        double x, y, z;
        final List<Wolgarm> wolves = new ArrayList<>();
    }

    private static final Map<UUID, Encounter> running = new HashMap<>();
    private static final Map<UUID, Integer> exploring = new HashMap<>(), waking = new HashMap<>();
    private static Path loaded;
    private static Properties state;
    private static int ticks;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> reset());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            running.values().forEach(Prologue::removeWolves);
            reset();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            try { tick(server); }
            catch (RuntimeException e) { System.out.println("[mzcheckpoint] prólogo: " + e); }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("zeroprologo").requires(RezeroCommand::allowed)
                .then(Commands.literal("repetir").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    boolean ok = remember(ctx.getSource().getServer(), p.getUUID(), null);
                    exploring.remove(p.getUUID());
                    ctx.getSource().sendSuccess(() -> Component.literal(ok
                        ? "El prólogo volverá a ocurrir si despertaste y todavía no llegaste a Valdoria."
                        : "No se pudo guardar el registro del prólogo."), false);
                    return 1;
                }))));
    }

    private static void reset() {
        running.clear();
        exploring.clear();
        waking.clear();
        loaded = null;
        state = null;
        ticks = 0;
        CheckpointLock.unlock(LOCK);
    }

    // ------------------------------------------------------------------ registro

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("mzcheckpoint").resolve("prologo.properties");
    }

    /** null si el archivo existe y no se puede leer: entonces no ocurre nada ni se sobrescribe. */
    private static Properties state(MinecraftServer server) {
        Path path = file(server);
        if (!path.equals(loaded)) {
            var result = ArcFiles.load(path, p -> p);
            state = result.status() == ArcFiles.Status.OK ? result.value()
                : result.status() == ArcFiles.Status.ABSENT ? new Properties() : null;
            loaded = path;
            if (state == null) System.out.println("[mzcheckpoint] " + result.error());
        }
        return state;
    }

    private static boolean remember(MinecraftServer server, UUID player, String value) {
        Properties current = state(server);
        if (current == null) return false;
        Properties next = new Properties();
        next.putAll(current);
        if (value == null) next.remove(player.toString());
        else next.setProperty(player.toString(), value);
        try {
            ArcFiles.write(file(server), next);
        } catch (IOException e) {
            System.out.println("[mzcheckpoint] no se pudo guardar prologo.properties: " + e);
            return false;
        }
        state = next;
        return true;
    }

    // ------------------------------------------------------------------ espera y disparo

    private static void tick(MinecraftServer server) {
        ticks++;
        for (Iterator<Map.Entry<UUID, Encounter>> it = running.entrySet().iterator(); it.hasNext();) {
            var e = it.next();
            if (!play(server, e.getKey(), e.getValue())) it.remove();
        }
        if (ticks % 20 != 0 || !ArcService.campaignStarted(server)) return;
        Properties saved = state(server);
        if (saved == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            String at = saved.getProperty(id.toString());
            if (DIED.equals(at)) awakenAgain(server, p);
            else if (at == null && !running.containsKey(id) && running.isEmpty()) consider(server, p);
        }
    }

    private static boolean able(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative() && p.level().dimension() == Level.OVERWORLD;
    }

    private static void consider(MinecraftServer server, ServerPlayer p) {
        UUID id = p.getUUID();
        ServerLevel level = server.overworld();
        // en pacífico no habría Mabeastias, y en extremo no hay regreso: no se hace
        if (!ArcService.awakened(server, id) || ArcService.discovered(server, id) || !able(p) || server.isHardcore()
                || level.getDifficulty() == Difficulty.PEACEFUL) return;
        int since = exploring.computeIfAbsent(id, k -> ticks);
        if (!p.onGround() || p.isPassenger() || ticks - since < MIN_TICKS) return;
        int[] wake = ArcService.wake(server);
        double distance = Math.hypot(p.getX() - wake[0], p.getZ() - wake[2]);
        // lejos del despertar no hay garantía de que aquella zona siga cargada para el punto de regreso
        if (distance > TOO_FAR || distance < FAR && ticks - since < MAX_TICKS) return;
        if (RbdProbe.query(server, id) != RbdProbe.State.IDLE) return;
        if (!ZeroCheckpoint.anchor(p, wake[0] + 0.5, wake[1], wake[2] + 0.5, 0.0F, 0.0F)) return;
        CheckpointLock.lock(LOCK);
        Encounter e = new Encounter();
        e.x = p.getX();
        e.y = p.getY();
        e.z = p.getZ();
        running.put(id, e);
        p.teleportTo(level, e.x, e.y, e.z, Set.of(), 0.0F, 0.0F, true); // mirando al sur, hacia donde apunta la escena
        if (ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) {
            SceneScript opening = scene(e.x, e.y, e.z);
            com.mzcheckpoint.cinematic.SceneShield.on(p, opening.total());
            ServerPlayNetworking.send(p, new SceneCamPayload(opening));
        }
        sound(level, e.x, e.y, e.z, "cine.wind", 1.0F, 0.8F);
    }

    // ------------------------------------------------------------------ escena

    /** Planos: el rostro, lo que se mueve entre los árboles, la bestia a ras de suelo, el cerco desde arriba y el final. */
    private static SceneScript scene(double x, double y, double z) {
        double eye = y + 1.62;
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(60).cam(x - 0.9, eye, z + 3.0, x - 0.4, eye, z + 2.0).look(x, eye, z, x, eye, z).fade(0.5F, 0.0F));
        s.add(new SceneScript.Shot(60).cam(x - 1.3, eye + 0.4, z - 2.0, x - 0.9, eye + 0.3, z - 1.5).look(x, y + 1.2, z + 8, x, y + 0.8, z + 8));
        s.add(new SceneScript.Shot(60).cam(x - 2.2, y + 0.6, z + 9.0, x - 1.8, y + 0.6, z + 6.5).look(x, y + 0.6, z + 9.0, x, y + 0.6, z + 5.5)
            .shake(0.0F, 0.15F));
        s.add(new SceneScript.Shot(50).cam(x, y + 6.0, z - 4.0, x, y + 8.5, z - 5.0).look(x, y + 0.5, z, x, y + 0.5, z).shake(0.15F));
        s.add(new SceneScript.Shot(40).cam(x, eye, z + 2.0, x, eye, z + 1.1).look(x, eye, z, x, eye, z).shake(0.3F, 0.9F).fov(1.0F, 0.8F));
        s.add(new SceneScript.Shot(30).cam(x, eye, z + 1.1, x, eye, z + 0.9).look(x, eye, z, x, eye, z).shake(0.9F).fov(0.8F, 0.75F)
            .fade(0.0F, 1.0F).linear());
        return s;
    }

    /** false cuando la escena terminó o se interrumpió. */
    private static boolean play(MinecraftServer server, UUID id, Encounter e) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        ServerLevel level = server.overworld();
        if (p != null && !p.isAlive()) { // murió por otra causa en plena escena: cuenta igual
            finish(server, id, e);
            return false;
        }
        if (p == null || !able(p)) { // desconectado o cambió de modo: se cancela y volverá a intentarse
            removeWolves(e);
            CheckpointLock.unlock(LOCK);
            if (p != null && ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) {
                com.mzcheckpoint.cinematic.SceneShield.on(p, 0);
                ServerPlayNetworking.send(p, new SceneCamPayload(new SceneScript()));
            }
            exploring.remove(id);
            return false;
        }
        int t = ++e.age;
        switch (t) {
            case 20 -> think(p, "¿Hay alguien ahí?");
            case 50 -> sound(level, e.x, e.y, e.z + 14, "mabeast.wolgarm.howl_far", 2.0F, 0.9F);
            case 70 -> {
                spawn(level, e, e.x, e.z + 10);
                sound(level, e.x, e.y, e.z + 10, "mabeast.wolgarm.brush", 1.5F, 1.0F);
            }
            case 110 -> sound(level, e.x, e.y, e.z + 8, "mabeast.wolgarm.growl", 1.5F, 0.85F);
            case 130 -> {
                sound(level, e.x, e.y, e.z, "cine.chord", 1.0F, 0.6F);
                think(p, "Eso no es un perro...");
            }
            case 180 -> {
                spawn(level, e, e.x + 6, e.z - 6);
                spawn(level, e, e.x - 6, e.z - 6);
                sound(level, e.x, e.y, e.z - 6, "mabeast.wolgarm.howl_answer", 1.5F, 1.0F);
            }
            case 200, 225, 250 -> sound(level, e.x, e.y, e.z, "cine.heartbeat", 1.0F, t == 250 ? 1.3F : 1.0F);
            case 235 -> {
                think(p, "¡No, no, no!");
                sound(level, e.x, e.y, e.z, "mabeast.wolgarm.alert", 1.5F, 1.0F);
            }
            case 275 -> {
                sound(level, e.x, e.y, e.z, "mabeast.wolgarm.attack", 2.0F, 0.9F);
                sound(level, e.x, e.y, e.z, "cine.gasp", 1.0F, 1.0F);
            }
            default -> { }
        }
        approach(e);
        if (t < SCENE) return true;
        Wolgarm wolf = e.wolves.isEmpty() ? null : e.wolves.get(0);
        p.hurtServer(level, wolf == null ? level.damageSources().generic() : level.damageSources().mobAttack(wolf), 10000.0F);
        if (p.isAlive()) p.kill(level);
        finish(server, id, e);
        return false;
    }

    private static void finish(MinecraftServer server, UUID id, Encounter e) {
        removeWolves(e);
        CheckpointLock.unlock(LOCK);
        remember(server, id, DIED);
        waking.remove(id);
    }

    private static void spawn(ServerLevel level, Encounter e, double x, double z) {
        Wolgarm wolf = new Wolgarm(MabeastEntities.WOLGARM, level);
        wolf.setPos(x, ground(level, x, e.y, z), z);
        wolf.setNoAi(true);
        wolf.setInvulnerable(true);
        e.wolves.add(wolf);
        level.addFreshEntity(wolf);
    }

    /** Las bestias cierran el cerco: despacio al principio y de golpe al final. */
    private static void approach(Encounter e) {
        for (Wolgarm wolf : e.wolves) {
            if (!wolf.isAlive()) continue;
            double dx = e.x - wolf.getX(), dz = e.z - wolf.getZ(), d = Math.hypot(dx, dz);
            float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
            wolf.setYRot(yaw);
            wolf.setYBodyRot(yaw);
            wolf.setYHeadRot(yaw);
            double stop = e.age < 270 ? 2.6 : 0.6, step = e.age < 270 ? 0.04 : 0.35;
            if (d <= stop) continue;
            double x = wolf.getX() + dx / d * step, z = wolf.getZ() + dz / d * step;
            wolf.setPos(x, ground((ServerLevel) wolf.level(), x, wolf.getY(), z), z);
        }
    }

    /** El suelo más cercano a la altura dada, con sitio para estar de pie. */
    private static double ground(ServerLevel level, double x, double near, double z) {
        for (int dy = 2; dy >= -5; dy--) {
            BlockPos feet = BlockPos.containing(x, near + dy, z);
            if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty())
                return feet.getY();
        }
        return near;
    }

    private static void removeWolves(Encounter e) {
        e.wolves.forEach(Wolgarm::discard);
        e.wolves.clear();
    }

    // ------------------------------------------------------------------ el regreso

    private static void awakenAgain(MinecraftServer server, ServerPlayer p) {
        UUID id = p.getUUID();
        if (!p.isAlive() || RbdProbe.query(server, id) == RbdProbe.State.RESTORING) {
            waking.remove(id);
            return;
        }
        // deja terminar la transición de Return by Death antes de hablar
        int since = waking.computeIfAbsent(id, k -> ticks);
        int t = ticks - since;
        if (t == 160) think(p, "¿...Qué? Otra vez los árboles.");
        else if (t == 260) think(p, "Esas cosas me mataron. Lo sentí.");
        else if (t == 380) think(p, "Y aun así estoy aquí, como si nada hubiera pasado.");
        else if (t == 500) think(p, "No entiendo nada. Pero no pienso quedarme: hay un sendero hacia el sur.");
        if (t < 500) return;
        waking.remove(id);
        remember(server, id, SEEN);
    }

    private static void think(ServerPlayer p, String text) {
        String name = p.getName().getString();
        if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, 1, name, text, 80);
        else p.sendSystemMessage(Component.literal(name + ": " + text));
    }

    private static void sound(ServerLevel level, double x, double y, double z, String id, float volume, float pitch) {
        level.playSound(null, x, y, z, SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("mzcheckpoint", id)),
            SoundSource.HOSTILE, volume, pitch);
    }
}
