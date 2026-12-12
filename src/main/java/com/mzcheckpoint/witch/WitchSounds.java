package com.mzcheckpoint.witch;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Original sounds of the Witch's presence (M6), synthesized by tools/audio/gen_witch_audio.py. Declared in sounds.json (additive). */
public final class WitchSounds {
    private WitchSounds() {}
    public static SoundEvent PRESENCE_LOW, PRESENCE_HIGH, HEARTBEAT, SHADOW_STEP, SHADOW_GONE, SHADOW_HUSH;

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
        PRESENCE_LOW = reg("witch.presence_low");
        PRESENCE_HIGH = reg("witch.presence_high");
        HEARTBEAT = reg("witch.heartbeat");
        SHADOW_STEP = reg("witch.shadow_step");
        SHADOW_GONE = reg("witch.shadow_gone");
        SHADOW_HUSH = reg("witch.shadow_hush");
    }
}
