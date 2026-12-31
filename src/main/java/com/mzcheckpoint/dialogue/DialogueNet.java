package com.mzcheckpoint.dialogue;

import com.mzcheckpoint.echidna.DialogueMenuPayload;
import com.mzcheckpoint.echidna.SubtitlePayload;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server -> client helpers shared by every conversation. The two payload types are registered once, by TeaCeremony.
 * Clients without the mod get nothing from here: the caller uses the chat instead.
 */
public final class DialogueNet {
    private DialogueNet() {}

    public static boolean hasMenuUi(ServerPlayer p) {
        try { return ServerPlayNetworking.canSend(p, DialogueMenuPayload.TYPE); } catch (Throwable t) { return false; }
    }

    public static boolean hasSubtitles(ServerPlayer p) {
        try { return ServerPlayNetworking.canSend(p, SubtitlePayload.TYPE); } catch (Throwable t) { return false; }
    }

    public static void closeMenu(ServerPlayer p) {
        try { if (p != null && hasMenuUi(p)) ServerPlayNetworking.send(p, DialogueMenuPayload.close()); }
        catch (Throwable t) { System.out.println("[mzcheckpoint] menu de dialogo: " + t); }
    }

    /** El jugador sigue conversando: su cliente lo mantiene quieto {@code ticks} más ({@link TalkPayload}). */
    public static void hold(ServerPlayer p, int ticks, boolean leave) {
        try { if (p != null && ServerPlayNetworking.canSend(p, TalkPayload.TYPE)) ServerPlayNetworking.send(p, new TalkPayload(ticks, leave)); }
        catch (Throwable t) { System.out.println("[mzcheckpoint] charla: " + t); }
    }

    /** La charla terminó (o se cortó): el jugador vuelve a moverse. */
    public static void release(ServerPlayer p) { hold(p, 0, false); }

    /** {@code who}: 0 = Echidna, 1 = the player, 2 = another character. */
    public static void subtitle(ServerPlayer p, int who, String speaker, String text, int ticks) {
        try { if (hasSubtitles(p)) ServerPlayNetworking.send(p, new SubtitlePayload(who, speaker, text, ticks)); }
        catch (Throwable t) { System.out.println("[mzcheckpoint] subtitulo: " + t); }
    }
}
