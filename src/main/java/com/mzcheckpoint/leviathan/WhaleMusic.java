package com.mzcheckpoint.leviathan;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Battle music of the White Whale (original themes, sounds/whale/music/*.ogg, see tools/generar_sonidos_combate.py).
 * Server-driven and per player: each fighter gets the track of the current phase as a loop (it is restarted when it ends) and the previous track is cut when the phase changes.
 * Plays on the MUSIC channel, so the player's music slider controls it.
 */
final class WhaleMusic {
    private WhaleMusic() {}
    private record Now(String key, long until) {}
    private static final Map<UUID, Now> NOW = new HashMap<>();

    /** Plays {@code track} (length {@code ticks}) to the player; call every tick, it only acts when the track changes or the loop ends. */
    static void play(ServerLevel sl, ServerPlayer p, String key, SoundEvent track, int ticks) {
        long gt = sl.getGameTime(); Now n = NOW.get(p.getUUID());
        if (n != null && n.key.equals(key) && gt < n.until) return;
        if (n != null && !n.key.equals(key)) stop(p);
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(track), SoundSource.MUSIC, p.getX(), p.getY(), p.getZ(), 0.9F, 1.0F, sl.getRandom().nextLong()));
        NOW.put(p.getUUID(), new Now(key, gt + ticks - 4));
    }

    static void stop(ServerPlayer p) {
        Now n = NOW.remove(p.getUUID());
        if (n == null) return;
        try { p.connection.send(new ClientboundStopSoundPacket(null, SoundSource.MUSIC)); } catch (Throwable t) { System.out.println("[mzcheckpoint] musica: " + t); }
    }

    /** Players that were listening and are no longer in the fight (or the fight ended). */
    static void release(ServerLevel sl, java.util.Collection<ServerPlayer> keep) {
        java.util.Set<UUID> k = new java.util.HashSet<>(); for (ServerPlayer p : keep) k.add(p.getUUID());
        for (UUID id : new java.util.ArrayList<>(NOW.keySet())) if (!k.contains(id)) { ServerPlayer p = sl.getServer().getPlayerList().getPlayer(id); NOW.remove(id); if (p != null) { try { p.connection.send(new ClientboundStopSoundPacket(null, SoundSource.MUSIC)); } catch (Throwable t) { } } }
    }

    /** Fight outside: phase 1 / 2 / (3 and the tree finale). */
    static void combat(ServerLevel sl, LeviathanEntity w) {
        if (w.stage() >= 7) return;                                                  // interior: WhaleFinale drives it
        java.util.List<ServerPlayer> near = new java.util.ArrayList<>();
        for (ServerPlayer p : sl.players()) if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(w) < 170.0 * 170.0) near.add(p);
        for (ServerPlayer p : near) switch (w.stage()) {
            case 4 -> play(sl, p, "m1", WhaleSounds.MUSIC_1, 1200);
            case 5 -> play(sl, p, "m2", WhaleSounds.MUSIC_2, 990);
            default -> play(sl, p, "mf", WhaleSounds.MUSIC_FINAL, 870);
        }
        release(sl, near);
    }

    static void inside(ServerLevel sl, java.util.Collection<ServerPlayer> ps) {
        for (ServerPlayer p : ps) play(sl, p, "mi", WhaleSounds.MUSIC_INSIDE, 1600);
        release(sl, ps);
    }
}
