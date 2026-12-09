package com.mzcheckpoint.client.cinematic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Audio of the final moment. The cinematic owns exactly one sound of its own, the revive chime
 * ({@code mzcheckpoint:death_chime}, already declared in sounds.json and registered by ZeroCheckpoint).
 *
 * Sequence, all triggered by the face close-up of the third-person scene:
 *   1. Recap's own end-of-sequence audio is ticked for the first time (RecapBridge.tickSounds). Before this
 *      moment it is deliberately NOT ticked during the wait / wide shot / push-in, which is what used to make
 *      it start early.
 *   2. The revive chime starts CHIME_DELAY_S later. Its first second is a quiet lead-in, so its swell lands
 *      while the eyelids open.
 *   3. Nothing is stopped while the camera changes: Recap's audio is only stopped after AUDIO_TAIL_TICKS
 *      once the cinematic is over.
 */
final class ReviveAudio {
    private ReviveAudio() {}

    private static final String CHIME = "death_chime";
    private static final float CHIME_VOLUME = 0.8f;

    private static SimpleSoundInstance chime;
    private static boolean chimePlayed;

    static boolean chimePlayed() { return chimePlayed; }

    static void playChime(Minecraft mc) {
        if (chimePlayed) return; // never twice
        try {
            Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", CHIME);
            SimpleSoundInstance s = new SimpleSoundInstance(id, SoundSource.MASTER, CHIME_VOLUME, 1.0f,
                    RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
            mc.getSoundManager().play(s);
            chime = s;
            chimePlayed = true;
        } catch (Throwable t) {
            System.err.println("[ZeroCheckpoint] No se pudo reproducir death_chime: " + t);
        }
    }

    /** Cancels whatever the cinematic itself started (used when the player cancels). */
    static void stopOwned(Minecraft mc) {
        if (chime != null) {
            try { mc.getSoundManager().stop(chime); } catch (Throwable ignored) { }
            chime = null;
        }
    }

    /** Forget the chime of the previous run. Called when a new cinematic starts. */
    static void reset() {
        chime = null;
        chimePlayed = false;
    }
}
