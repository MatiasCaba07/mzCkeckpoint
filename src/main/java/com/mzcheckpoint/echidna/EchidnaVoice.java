package com.mzcheckpoint.echidna;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Echidna's recorded voice. Every clip of {@link VoiceTimings} is registered as a sound event {@code mzcheckpoint:echidna.<category>.<clip>}
 * (sounds.json maps it to sounds/echidna/<category>/<clip>.ogg). Playback is sent only to the ceremony's player (a sound packet to that one connection),
 * so nobody else on the server hears the conversation. FUTURE clips are registered but nothing calls {@link #say}/{@link #stop} for them.
 * UNVERIFIED APIs (1.21.11 mojmap): Registry#registerForHolder, ClientboundSoundPacket(Holder,SoundSource,x,y,z,vol,pitch,seed), ClientboundStopSoundPacket(Identifier,SoundSource).
 */
public final class EchidnaVoice {
    private EchidnaVoice() {}

    private static final String NS = "mzcheckpoint";
    private static final Map<String, Holder.Reference<SoundEvent>> EVENTS = new HashMap<>();

    /** Register every clip. Call once from mod initialisation (before registries freeze). */
    public static void init() {
        VoiceTimings.CEREMONY.keySet().forEach(c -> reg("ceremony", c));
        VoiceTimings.FUTURE.keySet().forEach(c -> reg("future", c));
        VoiceTimings.PLAYER.keySet().forEach(c -> reg("player", c));
    }

    private static void reg(String cat, String clip) {
        Identifier id = Identifier.fromNamespaceAndPath(NS, "echidna." + cat + "." + clip);
        EVENTS.put(cat + "/" + clip, Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
    }

    /** Play a ceremony clip for this player only, coming from {@code at}. */
    public static void say(ServerPlayer p, String clip, BlockPos at) {
        Holder<SoundEvent> h = EVENTS.get("ceremony/" + clip);
        if (h == null) { System.out.println("[mzcheckpoint] Echidna: unknown voice clip " + clip); return; }
        p.connection.send(new ClientboundSoundPacket(h, SoundSource.VOICE, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 1.0F, 1.0F, p.level().getRandom().nextLong()));
    }

    /** Play a clip of the player's character for this player only, from his own position. */
    public static void sayPlayer(ServerPlayer p, String clip) {
        Holder<SoundEvent> h = EVENTS.get("player/" + clip);
        if (h == null) { System.out.println("[mzcheckpoint] Echidna: unknown player clip " + clip); return; }
        p.connection.send(new ClientboundSoundPacket(h, SoundSource.VOICE, p.getX(), p.getEyeY(), p.getZ(), 1.0F, 1.0F, p.level().getRandom().nextLong()));
    }

    /** Cut a player clip. */
    public static void stopPlayer(ServerPlayer p, String clip) {
        if (p == null || clip == null) return;
        Holder.Reference<SoundEvent> h = EVENTS.get("player/" + clip);
        if (h != null) p.connection.send(new ClientboundStopSoundPacket(h.key().identifier(), SoundSource.VOICE));
    }

    /** Cut the clip that is playing for this player (leaving, disconnect, new ceremony). */
    public static void stop(ServerPlayer p, String clip) {
        if (p == null || clip == null) return;
        Holder.Reference<SoundEvent> h = EVENTS.get("ceremony/" + clip);
        if (h != null) p.connection.send(new ClientboundStopSoundPacket(h.key().identifier(), SoundSource.VOICE));
    }
}
