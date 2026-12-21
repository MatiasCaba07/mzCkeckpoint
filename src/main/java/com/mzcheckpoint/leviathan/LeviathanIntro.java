package com.mzcheckpoint.leviathan;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mzcheckpoint.lifaus.LifausFog;
import com.mzcheckpoint.lifaus.LifausService;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Stage 3 (server): the appearance sequence, ~13 s. The mist closes in on the participants (ramp 0 -> 1, see LifausFog), distant roars and thunder
 * come from the sky, then the whale is created high above the tree (hidden by the mist) and keeps circling there. No camera takeover: players keep control.
 * Guards: one run at a time, refused while a whale already exists. Cancelled (fog off) if the site is lost, a player list empties or on any error.
 * Combat (stage 4) is NOT started here. UNVERIFIED: Player#displayClientMessage(Component,boolean), Level#playSound(Player,x,y,z,SoundEvent,SoundSource,float,float).
 */
public final class LeviathanIntro {
    private LeviathanIntro() {}

    private static final int FOG_RAMP = 100, SHOT_AT = 30, CINE_AT = 110, SWAP_AT = 260, END = 370, ASSEMBLE = 90;     // camera script (SceneBuilder.intro, 330 ticks) starts at SHOT_AT; the stand-in is assembled during its first ASSEMBLE ticks
    private static final double CINE_V = 0.6;           // blocks/tick of the stand-in (a giant: slow)
    private static net.minecraft.world.phys.Vec3 cineStart, cineDir;
    private static LeviathanEntity cineWhale;
    private static final net.minecraft.resources.Identifier LOCK_MOVE = net.minecraft.resources.Identifier.fromNamespaceAndPath("mzcheckpoint", "intro_lock_move"), LOCK_JUMP = net.minecraft.resources.Identifier.fromNamespaceAndPath("mzcheckpoint", "intro_lock_jump");
    private static ServerLevel srvLevel;
    private static boolean running;
    private static int t;
    private static final List<UUID> players = new ArrayList<>();

    private static boolean prevRain, stormOn;
    private static LeviathanEntity spawned;     // the whale created by this run: invulnerable until the appearance ends, then the fight starts

    private static java.nio.file.Path flag(ServerLevel l) {
        return l.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("mzcheckpoint").resolve("lifaus").resolve("intro.done");
    }
    public static boolean done(ServerLevel l) { return java.nio.file.Files.exists(flag(l)); }
    /** Forgets that the appearance already happened (admin only). */
    public static void resetDone(ServerLevel l) { try { java.nio.file.Files.deleteIfExists(flag(l)); } catch (java.io.IOException e) { System.out.println("[mzcheckpoint] intro: " + e); } }
    private static void markDone(ServerLevel l) {
        try { java.nio.file.Files.createDirectories(flag(l).getParent()); java.nio.file.Files.writeString(flag(l), "1"); } catch (java.io.IOException e) { System.out.println("[mzcheckpoint] intro: " + e); }
    }

    public static boolean running() { return running; }

    /** Grey sky: rain (no thunder, so no lightning strikes) for the whole encounter; the vanilla weather fades it in gradually. */
    private static java.nio.file.Path stormFile(ServerLevel l) { return l.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("mzcheckpoint").resolve("lifaus").resolve("storm.prev"); }
    private static void storm(ServerLevel ow) {
        if (!stormOn) { prevRain = ow.isRaining(); stormOn = true; try { java.nio.file.Files.createDirectories(stormFile(ow).getParent()); java.nio.file.Files.writeString(stormFile(ow), prevRain ? "1" : "0"); } catch (Exception ignored) { } }   // persisted: a restart in the middle of the fight can still restore the weather
        ow.setWeatherParameters(0, 20 * 60 * 30, true, false);
    }

    /** Back to the weather the world had before the encounter (called when the fight ends or the intro is cancelled). */
    public static void restoreWeather(ServerLevel ow) {
        boolean marker = java.nio.file.Files.exists(stormFile(ow));
        if (!stormOn && !marker) return;                   // nothing of ours to undo: foreign weather is never touched
        if (!stormOn) { try { prevRain = "1".equals(java.nio.file.Files.readString(stormFile(ow)).trim()); } catch (Exception e) { prevRain = false; } }
        stormOn = false;
        try { java.nio.file.Files.deleteIfExists(stormFile(ow)); } catch (Exception ignored) { }
        if (prevRain) ow.setWeatherParameters(0, 20 * 60 * 5, true, false); else ow.setWeatherParameters(20 * 60 * 10, 0, false, false);
    }

    /** @return null when started, otherwise the reason it was refused. */
    public static String start(ServerLevel level, List<LeviathanEntity> existing, boolean force) {
        if (running) return "La aparicion ya esta en curso.";
        if (!force && done(level)) return "La aparicion ya ocurrio en este mundo (usa /zeroleviathan intro force, o intro reset).";
        if (!existing.isEmpty()) return "Ya hay una ballena en esta dimension (/zeroleviathan clear para quitarla).";
        BlockPos c = LifausService.centre();
        if (c == null) return "El sitio del encuentro aun no esta listo (mira /zerocheckpoint biome info).";
        players.clear();
        for (ServerPlayer p : level.players())
            if (p.isAlive() && Math.hypot(p.getX() - c.getX(), p.getZ() - c.getZ()) <= LifausService.ENCOUNTER_RADIUS && LifausService.addParticipant(p)) players.add(p.getUUID());
        if (players.isEmpty()) return "Ningun jugador esta a menos de " + LifausService.ENCOUNTER_RADIUS + " bloques del arbol.";
        LifausService.setEventFog(0);
        srvLevel = level;
        storm(level);
        t = 0; running = true;
        return null;
    }

    public static void cancel() { if (running) finish(false); }

    private static void finish(boolean ok) {
        if (srvLevel != null) for (UUID id : players) { ServerPlayer p = srvLevel.getServer().getPlayerList().getPlayer(id); if (p != null) { if (!ok) WhaleScenes.stop(List.of(p)); lock(p, false); } }
        if (cineWhale != null && !cineWhale.isRemoved()) cineWhale.discard();
        cineWhale = null;
        if (ok && spawned != null && !spawned.isRemoved()) spawned.startCombat();
        else if (spawned != null && !spawned.isRemoved()) spawned.setInvulnerable(false);
        spawned = null;
        running = false; players.clear();
        if (!ok) { LifausService.endEncounter(); if (srvLevel != null) restoreWeather(srvLevel); }
    }

    public static void tick(MinecraftServer srv) {
        if (!running) return;
        try {
            ServerLevel ow = srv.overworld();
            BlockPos c = LifausService.centre();
            List<ServerPlayer> ps = new ArrayList<>();
            for (UUID id : players) { ServerPlayer p = srv.getPlayerList().getPlayer(id); if (p != null && p.level() == ow && p.isAlive()) ps.add(p); }
            if (c == null || ps.isEmpty()) { finish(false); return; }
            if (t % 4 == 0) LifausService.setEventFog(fog(t));
            switch (t) {
                case 0 -> { msg(ps, "El aire se vuelve denso..."); cutMusic(ps); }
                case 8 -> farAll(ps, WhaleSounds.WARNING, 70, 12, 3.0F, 1.0F);                 // strange distant warning: it cuts off abruptly (the file itself ends at full level)
                case SHOT_AT -> { msg(ps, "Algo enorme se mueve sobre la niebla."); startShot(ps); }
                case 40, 52, 62, 70 -> farAll(ps, WhaleSounds.CORE_PULSE, 8, 0, 1.6F + (t - 40) * 0.02F, 0.6F + (t - 40) * 0.006F);   // heartbeat that speeds up inside the silence, before the roar
                case 75 -> farAll(ps, WhaleSounds.ROAR_FAR, 120, 45, 5.0F, 1.0F);                // after the silence: deep distant roar
                case 100 -> farAll(ps, WhaleSounds.MIST_MOVE, 50, 20, 2.0F, 1.0F);
                case CINE_AT -> startCine(ow);                                                // stand-in starts far away inside the mist (nothing real is spawned yet)
                case 150 -> farAll(ps, WhaleSounds.ROAR, 60, 40, 5.0F, 1.0F);
                case 195 -> farAll(ps, WhaleSounds.ROAR, 20, 30, 7.0F, 0.85F);                // close roar during the pass overhead
                case SWAP_AT -> swap(ow, ps);                                                 // real whale takes over the stand-in's exact pose and speed (already fully assembled)
                case 330 -> msg(ps, "La Ballena Blanca ha despertado.");
                default -> { }
            }
            if (cineWhale != null && !cineWhale.isRemoved()) {
                cineWhale.setReveal((t - CINE_AT) / (float) ASSEMBLE);                          // body assembled in real time (model parts appear in turn)
                if (t % 8 == 0) LeviathanClones.shadow(ow, cineWhale, true);
            }
            if (++t >= END) finish(true);
        } catch (Throwable e) {
            System.out.println("[mzcheckpoint] intro: error " + e);
            finish(false);
        }
    }

    /** Starts the camera scene (SceneBuilder.intro, third person, one script per player) and fixes the stand-in's flight path; movement is locked only for the length of the scene (WhaleScenes). */
    private static void startShot(List<ServerPlayer> ps) {
        ServerPlayer lead = ps.get(0);
        net.minecraft.world.phys.Vec3 look = lead.getLookAngle(), eye = lead.getEyePosition();
        double hl = Math.max(1.0E-3, Math.sqrt(look.x * look.x + look.z * look.z));
        var f = new net.minecraft.world.phys.Vec3(look.x / hl, 0, look.z / hl); var r = new net.minecraft.world.phys.Vec3(-f.z, 0, f.x);
        cineStart = eye.add(f.scale(45)).subtract(r.scale(30)).add(0, 20, 0);                        // starts ~54 blocks away (hidden by the mist) ...
        cineDir = eye.subtract(f.scale(35)).add(r.scale(10)).add(0, 14, 0).subtract(cineStart).normalize();   // ... and passes ~14 blocks above the player (inside the 70% mist, so head, body and tail show up one after the other)
        final double cdx = cineDir.x, cdz = cineDir.z;
        WhaleScenes.play(ps, p -> { var e = p.getEyePosition(); return SceneBuilder.intro(e.x, e.y, e.z, p.getYRot(), cdx, cdz); }, true);   // own camera per player; skippers get nothing
    }

    static void lock(ServerPlayer p, boolean on) {
        var mv = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        var jp = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH);
        var op = net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        if (mv != null) { mv.removeModifier(LOCK_MOVE); if (on) mv.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(LOCK_MOVE, -1.0, op)); }
        if (jp != null) { jp.removeModifier(LOCK_JUMP); if (on) jp.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(LOCK_JUMP, -1.0, op)); }
    }


    private static void msg(List<ServerPlayer> ps, String s) { for (ServerPlayer p : ps) p.displayClientMessage(Component.literal(s), true); }

    /** Spatial original sound, {@code dist} blocks from each player in a random direction. */
    /** The silence: stops the music category on the players' clients (the game restarts it by itself later). */
    private static void cutMusic(List<ServerPlayer> ps) {
        for (ServerPlayer p : ps) p.connection.send(new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(null, net.minecraft.sounds.SoundSource.MUSIC));
    }

    private static void farAll(List<ServerPlayer> ps, SoundEvent s, int dist, int up, float vol, float pitch) {
        for (ServerPlayer p : ps) WhaleScenes.farSound(p, s, p.getRandom().nextDouble() * Math.PI * 2, dist, up, vol, pitch);
    }

    /** Mist density: closes in until it reaches the encounter level (LifausFog.ENCOUNTER_DENSITY = 70%) and then stays there for the whole sequence. */
    private static double fog(int t) { if (!EncounterDirector.FOG_ENABLED) return 0.0; return Math.min(1.0, t / (double) FOG_RAMP) * LifausFog.ENCOUNTER_DENSITY; }

    private static void startCine(ServerLevel ow) {
        if (cineStart == null || cineDir == null) return;
        LeviathanEntity e = new LeviathanEntity(LeviathanEntities.LEVIATHAN, ow);
        e.setPos(cineStart.x, cineStart.y, cineStart.z);
        e.startCine(cineDir, CINE_V);
        e.setReveal(0F);
        if (!ow.addFreshEntity(e)) { System.out.println("[mzcheckpoint] intro: no se pudo crear la representacion"); finish(false); return; }
        cineWhale = e;
        markDone(ow);
    }

    private static void swap(ServerLevel ow, List<ServerPlayer> ps) {
        if (cineWhale == null || cineWhale.isRemoved()) { finish(false); return; }
        LeviathanEntity e = new LeviathanEntity(LeviathanEntities.LEVIATHAN, ow);
        e.setPos(cineWhale.getX(), cineWhale.getY(), cineWhale.getZ());
        e.setYRot(cineWhale.getYRot()); e.setXRot(cineWhale.getXRot()); e.yBodyRot = e.getYRot(); e.yHeadRot = e.getYRot();
        e.setReveal(1F);
        e.setFlightSpeed(CINE_V);
        e.setDeltaMovement(cineDir.scale(CINE_V));
        if (!ow.addFreshEntity(e)) { System.out.println("[mzcheckpoint] intro: no se pudo crear la ballena"); finish(false); return; }
        e.setInvulnerable(true); spawned = e;       // invulnerable until the sequence ends; combat starts only then
        cineWhale.discard(); cineWhale = null;
    }
}
