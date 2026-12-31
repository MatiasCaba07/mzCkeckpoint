package com.mzcheckpoint.npc;

import com.mzcheckpoint.CheckpointLock;
import com.mzcheckpoint.ZeroCheckpoint;
import com.mzcheckpoint.dialogue.DialogueNet;
import com.mzcheckpoint.leviathan.SceneCamPayload;
import com.mzcheckpoint.leviathan.SceneScript;
import com.mzcheckpoint.mabeast.BarkBeast;
import com.mzcheckpoint.mabeast.MabeastEntities;
import com.mzcheckpoint.valdoria.ValdoriaSite;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Arco 1: las huellas al oeste y la defensa del pueblo. Morir no es obligatorio; si ocurre, Return by Death vuelve al momento
 * anterior al combate. No coloca ni rompe bloques.
 */
final class ThreatFight {
    private ThreatFight() {}

    /** El camino del oeste, pasando el cruce (relativo a la plaza). La bestia sale un poco más allá. */
    private static final int SPOT_X = -80, SPOT_Z = 6, FROM_X = -94;
    private static final int INTRO = 200;
    private static final String LOCK = "mabeast";

    private static BarkBeast beast;
    private static UUID hero;
    private static int age, ticks, hint;

    /** Termina el combate sin victoria: Return by Death, desconexión, huida o cierre del mundo. */
    static void reset() {
        if (beast != null && beast.isAlive()) beast.discard();
        beast = null;
        hero = null;
        CheckpointLock.unlock(LOCK);
    }

    /** Se llama cada tick. */
    static void tick(MinecraftServer server) {
        ticks++;
        if (beast != null) {
            fight(server);
            return;
        }
        if (ticks % 20 != 0) return;
        NpcData data = NpcStore.get(server);
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (data == null || site == null) return;
        ServerLevel level = server.overworld();
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator()) continue;
            int stage = data.story(p.getUUID());
            double d = Math.hypot(p.getX() - (site.x() + SPOT_X), p.getZ() - (site.z() + SPOT_Z));
            if (stage == 16) tracks(server, level, site, p, d);
            else if (stage == 20 && d <= 10 && start(server, level, site, p)) return;
        }
    }

    private static int ground(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static void tracks(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p, double d) {
        if (d > 40) return;
        var dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
        // dos hileras de pisadas anchas que se alejan hacia el bosque
        for (int i = 0; i < 7; i++) {
            int x = site.x() + SPOT_X + 3 - i * 3, z = site.z() + SPOT_Z + (i % 2 == 0 ? -1 : 2);
            if (level.hasChunk(x >> 4, z >> 4))
                level.sendParticles(dirt, x + 0.5, ground(level, x, z) + 0.1, z + 0.5, 14, 0.5, 0.05, 0.4, 0.0);
        }
        if (d > 8 || !NpcStore.update(server, x -> x.story(p.getUUID(), 17))) return;
        think(p, "Estas huellas son más anchas que yo. Y son recientes... Maelis tiene que ver esto.");
        p.displayClientMessage(Component.literal("Huellas encontradas. Habla con Maelis."), true);
    }

    private static boolean start(MinecraftServer server, ServerLevel level, ValdoriaSite.Site site, ServerPlayer p) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            p.displayClientMessage(Component.literal("En pacífico la Mabeastia no puede aparecer."), true);
            return false;
        }
        int x = site.x() + FROM_X, z = site.z() + SPOT_Z;
        if (!level.hasChunk(x >> 4, z >> 4)) return false;
        if (!ZeroCheckpoint.anchor(p, p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot())) return false;
        CheckpointLock.lock(LOCK);
        BarkBeast b = new BarkBeast(MabeastEntities.BARK_BEAST, level);
        b.owned = true;
        b.setPos(x + 0.5, ground(level, x, z), z + 0.5);
        b.setYRot(-90.0F);
        b.setYBodyRot(-90.0F);
        b.setYHeadRot(-90.0F);
        b.setNoAi(true);
        b.setInvulnerable(true);
        b.setCustomName(Component.literal("Mabeastia desconocida"));
        if (!level.addFreshEntity(b)) {
            CheckpointLock.unlock(LOCK);
            return false;
        }
        beast = b;
        hero = p.getUUID();
        age = 0;
        hint = 0;
        camera(p, b);
        return true;
    }

    private static void camera(ServerPlayer p, BarkBeast b) {
        if (!ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE)) return;
        double x = b.getX(), y = b.getY(), z = b.getZ();
        SceneScript s = new SceneScript();
        s.add(new SceneScript.Shot(60).cam(x + 6, y + 0.6, z + 3, x + 5, y + 0.6, z + 2.5).look(x, y + 0.5, z, x, y + 0.8, z)
            .fade(1.0F, 0.0F).shake(0.0F, 0.2F));
        s.add(new SceneScript.Shot(70).cam(x + 7, y + 1.5, z - 4, x + 8, y + 3.0, z - 5).look(x, y + 1.2, z, x, y + 2.4, z).shake(0.3F));
        s.add(new SceneScript.Shot(70).cam(p.getX() + 2.5, p.getEyeY() + 0.8, p.getZ() + 1.5, p.getX() + 2.0, p.getEyeY() + 0.5, p.getZ() + 1.0)
            .look(x, y + 2.0, z, x, y + 2.0, z).fov(1.0F, 0.85F));
        com.mzcheckpoint.cinematic.SceneShield.on(p, s.total());
        ServerPlayNetworking.send(p, new SceneCamPayload(s));
    }

    private static void fight(MinecraftServer server) {
        ServerPlayer p = server.getPlayerList().getPlayer(hero);
        ServerLevel level = server.overworld();
        if (beast.isDeadOrDying()) {
            victory(server, level);
            return;
        }
        if (beast.isRemoved() || p == null || !p.isAlive() || p.isSpectator() || p.level() != level || p.distanceToSqr(beast) > 48 * 48) {
            if (p != null && p.isAlive() && ServerPlayNetworking.canSend(p, SceneCamPayload.TYPE) && age < INTRO) {
                com.mzcheckpoint.cinematic.SceneShield.on(p, 0);
                ServerPlayNetworking.send(p, new SceneCamPayload(new SceneScript()));
            }
            reset();
            return;
        }
        age++;
        if (age == 10) sound(level, "mabeast.wolgarm.brush", 3.0F, 0.4F);
        if (age == 70) {
            beast.pose("roar", 60);
            sound(level, "mabeast.wolgarm.howl_far", 4.0F, 0.4F);
            sound(level, "cine.chord", 2.0F, 0.5F);
        }
        if (age == 150) say(p, "serah", "¡No conozco esa cosa! ¡Fuera de las calles, todos!");
        if (age == INTRO) {
            beast.setNoAi(false);
            beast.setInvulnerable(false);
            beast.setTarget(p);
            say(p, "daren", "¡La brea! ¡Pégasela encima y que arda!");
        }
        if (age < INTRO) return;
        if (age % 20 == 0) rally(server, level, p);
        // los golpes en la corteza enseñan qué falta
        if (!beast.open() && beast.glancing >= 3 && ticks - hint > 200) {
            hint = ticks;
            say(p, "serah", "¡La corteza no cede! ¡Préndala primero! (Usa la brea sobre la bestia.)");
        }
        NpcEntity serah = find(server, level, "serah");
        if (age % 60 == 0 && beast.open() && serah != null && serah.distanceToSqr(beast) < 16 * 16) {
            serah.gesture("point", 30);
            beast.hurtServer(level, level.damageSources().mobAttack(serah), 6.0F);
        }
    }

    /** El pueblo responde: todos a resguardo y la guardia al frente. */
    private static void rally(MinecraftServer server, ServerLevel level, ServerPlayer p) {
        ValdoriaSite.Site site = ValdoriaSite.get(server);
        if (site == null) return;
        List<String> guards = new ArrayList<>(List.of("serah", "hugo", "nadia"));
        for (NpcProfile profile : NpcProfiles.ALL) {
            NpcEntity npc = NpcSites.isMathers(profile) ? null : find(server, level, profile.id());
            if (npc == null) continue;
            int g = guards.indexOf(profile.id());
            if (g < 0) npc.hearAlarm();
            else npc.order(new NpcProfile.Spot(SPOT_X + 6, 1, SPOT_Z - 3 + g * 3, 90.0F, List.of()), 100);
        }
    }

    private static void victory(MinecraftServer server, ServerLevel level) {
        ServerPlayer p = server.getPlayerList().getPlayer(hero);
        List<ServerPlayer> heroes = level.players().stream()
            .filter(x -> x.distanceToSqr(beast) < 48 * 48 || x == p).toList();
        NpcStore.update(server, d -> heroes.forEach(x -> { if (d.story(x.getUUID()) == 20) d.story(x.getUUID(), 21); }));
        NpcEntity serah = find(server, level, "serah");
        if (serah != null) NpcService.record(server, VillageLog.Type.THREAT, "una Mabeastia enorme", NpcService.witnesses(serah));
        sound(level, "mabeast.wolgarm.howl_answer", 3.0F, 0.35F);
        for (ServerPlayer x : heroes) {
            say(x, "serah", "Cayó. Cuenten a todos. ...A todos.");
            x.displayClientMessage(Component.literal("El pueblo resiste. Habla con Alden."), true);
        }
        beast = null;
        hero = null;
        CheckpointLock.unlock(LOCK);
    }

    private static NpcEntity find(MinecraftServer server, ServerLevel level, String id) {
        UUID uuid = NpcStore.get(server).entities.get(id);
        return uuid != null && level.getEntity(uuid) instanceof NpcEntity npc && npc.isAlive() ? npc : null;
    }

    private static void say(ServerPlayer p, String who, String text) {
        String speaker = NpcProfiles.byId(who).name();
        if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, 2, speaker, text, 70);
        else p.sendSystemMessage(Component.literal(speaker + ": " + text));
    }

    private static void think(ServerPlayer p, String text) {
        String name = p.getName().getString();
        if (DialogueNet.hasSubtitles(p)) DialogueNet.subtitle(p, 1, name, text, 90);
        else p.sendSystemMessage(Component.literal(name + ": " + text));
    }

    private static void sound(ServerLevel level, String id, float volume, float pitch) {
        level.playSound(null, beast.getX(), beast.getY(), beast.getZ(),
            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("mzcheckpoint", id)), SoundSource.HOSTILE, volume, pitch);
    }
}
