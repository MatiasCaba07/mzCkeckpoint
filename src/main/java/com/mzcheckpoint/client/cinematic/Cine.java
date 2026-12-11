package com.mzcheckpoint.client.cinematic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Small helpers shared by the Return by Death and Garden cinematics. */
final class Cine {
    private Cine() {}

    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }

    /** Plays assets/mzcheckpoint/sounds/cine/{name}.ogg (sounds.json "cine.{name}") without world attenuation. */
    static void play(Minecraft mc, String name, float volume, float pitch) {
        try {
            mc.getSoundManager().play(new SimpleSoundInstance(id("cine." + name), SoundSource.MASTER, volume, pitch,
                    RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] sonido " + name + ": " + t); }
    }

    /** Plays one of the mod's own death sounds (death_sfx, death_chime, loop_break) and returns it so it can be stopped. */
    static SimpleSoundInstance own(Minecraft mc, String name) {
        try {
            SimpleSoundInstance s = new SimpleSoundInstance(id(name), SoundSource.PLAYERS, 1.0f, 1.0f,
                    RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true);
            mc.getSoundManager().play(s);
            return s;
        } catch (Throwable t) { System.err.println("[ZeroCheckpoint] sonido " + name + ": " + t); return null; }
    }

    static int argb(float alpha, int rgb) { return ((int) (Math.max(0f, Math.min(1f, alpha)) * 255f) << 24) | (rgb & 0xFFFFFF); }
}
