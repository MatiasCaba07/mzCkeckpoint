package com.mzcheckpoint.petelgeuse;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Sonidos originales (sintetizados por tools/petelgeuse/sounds.py). */
final class PetelSounds {
    static final SoundEvent LAUGH = of("laugh"), MURMUR = of("murmur"), SCREAM = of("scream"), ROAR = of("roar"), CRACK = of("crack"),
        WHOOSH = of("hand_whoosh"), SLAM = of("hand_slam"), APPEAR = of("hand_appear"), BREAK = of("hand_break"),
        MUSIC_1 = of("music_1"), MUSIC_2 = of("music_2"), MUSIC_3 = of("music_3");

    private static SoundEvent of(String name) {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "petel." + name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    /** Fuerza el registro al iniciar. */
    static void init() { }
}
