package com.mzcheckpoint.client.witch;

import com.mzcheckpoint.witch.WitchAudioMix;
import com.mzcheckpoint.witch.WitchSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * Client side of the Witch's adaptive audio (M6): two quiet looping layers (sub-bass drone, ghost choir) in the AMBIENT category
 * (so the player's own volume slider applies), not positional, driven by {@link WitchAudioMix}. Only this player's scent is used.
 * They fade out in combat, cinematics, Echidna's Garden and while the Witch's hand rises (intentional silence), and stop completely
 * when inaudible. Client volume 0 (/zerosonido 0) disables them without touching the scent system.
 */
final class WitchAudio {
    private WitchAudio() {}

    private static final class Loop extends AbstractTickableSoundInstance {
        Loop(SoundEvent e) {
            super(e, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.volume = 0.0001F;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }
        void level(float v) { this.volume = v; }
        @Override public void tick() { }
    }

    private static Loop low, high;
    private static float lowV, highV;

    /** @param userVolume 0..100 (the client setting); @param muted combat/cinematic/garden/hand: fade to silence. */
    static void tick(Minecraft mc, long gameTick, int total, boolean muted, int userVolume, int salt) {
        boolean quiet = muted || userVolume <= 0 || WitchAudioMix.silence(gameTick, total, salt);
        float k = userVolume / 100F;
        lowV = WitchAudioMix.step(lowV, quiet ? 0F : WitchAudioMix.lowTarget(total) * k);
        highV = WitchAudioMix.step(highV, quiet ? 0F : WitchAudioMix.highTarget(total) * k);
        low = drive(mc, low, WitchSounds.PRESENCE_LOW, lowV);
        high = drive(mc, high, WitchSounds.PRESENCE_HIGH, highV);
    }

    private static Loop drive(Minecraft mc, Loop cur, SoundEvent e, float v) {
        if (cur != null && cur.isStopped()) cur = null;
        if (v < 0.002F) {
            if (cur != null) { mc.getSoundManager().stop(cur); cur = null; }
            return cur;
        }
        if (cur == null) { cur = new Loop(e); mc.getSoundManager().play(cur); }
        cur.level(v);
        return cur;
    }

    static void reset(Minecraft mc) {
        try {
            if (low != null) mc.getSoundManager().stop(low);
            if (high != null) mc.getSoundManager().stop(high);
        } catch (Throwable ignored) { }
        low = high = null; lowV = highV = 0F;
    }
}
