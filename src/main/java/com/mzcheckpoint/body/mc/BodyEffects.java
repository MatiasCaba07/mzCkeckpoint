package com.mzcheckpoint.body.mc;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Sonidos de la medicina (uso de vendas, pastillas, inyección, desfibrilador, latidos y tinnitus). Registrarlos con {@link #init()} antes que los ítems.
 */
public final class BodyEffects {
    private BodyEffects() {}

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath("mzcheckpoint", n); }

    public static SoundEvent USE_BANDAGE, TAKE_PILLS, INJECTION, DEFIBRILLATOR, HEARTBEAT, TINNITUS;
    private static boolean done;

    private static SoundEvent sound(String n) {
        Identifier i = id(n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, i, SoundEvent.createVariableRangeEvent(i));
    }

    public static void init() {
        if (done) return;
        done = true;
        USE_BANDAGE = sound("body.use_bandage");
        TAKE_PILLS = sound("body.take_pills");
        INJECTION = sound("body.injection");
        DEFIBRILLATOR = sound("body.defibrillator_use");
        HEARTBEAT = sound("body.heartbeat");
        TINNITUS = sound("body.tinnitus");
    }
}
