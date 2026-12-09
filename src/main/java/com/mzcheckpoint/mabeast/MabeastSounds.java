package com.mzcheckpoint.mabeast;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Sound events {@code mzcheckpoint:mabeast.<species>.<event>} (sounds.json -> sounds/mabeast/*.ogg, several variants per event, picked at random by the game).
 * Extra events: wolgarm growl/howl/attack, rat alert/flap/takeoff, wagpig warn/charge/impact. UNVERIFIED APIs: Registry.register(SoundEvent registry), SoundEvent.createVariableRangeEvent. */
public final class MabeastSounds {
    private MabeastSounds() {}
    public static SoundEvent WOLGARM_AMBIENT, WOLGARM_HURT, WOLGARM_DEATH, RAT_AMBIENT, RAT_HURT, RAT_DEATH, WAGPIG_AMBIENT, WAGPIG_HURT, WAGPIG_DEATH,
        WOLGARM_GROWL, WOLGARM_HOWL, WOLGARM_ATTACK, RAT_ALERT, RAT_FLAP, RAT_TAKEOFF, WAGPIG_WARN, WAGPIG_CHARGE, WAGPIG_IMPACT,
        WOLGARM_STEP_WALK, WOLGARM_STEP_RUN, WOLGARM_BRUSH, WOLGARM_HOWL_ANSWER, WOLGARM_HOWL_FAR, WOLGARM_ALERT,
        RAT_FLAP_FAST, RAT_CALL, RAT_REPLY, WAGPIG_STEP, WAGPIG_STEP_RUN, WAGPIG_ALERT;

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    /** Plays an event at the mob's position (server side only). */
    static void play(Mob m, SoundEvent e, float volume) {
        if (e != null && !m.level().isClientSide()) m.playSound(e, volume, 1.0F);
    }

    /** Running vs walking, relative to the creature's own speed (walk/stroll ~0.6-0.8 of it, chase ~1.25+). The 2.2 factor is an estimate: tune in game. */
    static boolean running(Mob m) {
        return m.getDeltaMovement().horizontalDistance() > 2.2 * m.getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    public static void init() {
        WOLGARM_AMBIENT = reg("mabeast.wolgarm.ambient"); WOLGARM_HURT = reg("mabeast.wolgarm.hurt"); WOLGARM_DEATH = reg("mabeast.wolgarm.death");
        RAT_AMBIENT = reg("mabeast.rat.ambient"); RAT_HURT = reg("mabeast.rat.hurt"); RAT_DEATH = reg("mabeast.rat.death");
        WAGPIG_AMBIENT = reg("mabeast.wagpig.ambient"); WAGPIG_HURT = reg("mabeast.wagpig.hurt"); WAGPIG_DEATH = reg("mabeast.wagpig.death");
        WOLGARM_GROWL = reg("mabeast.wolgarm.growl"); WOLGARM_HOWL = reg("mabeast.wolgarm.howl"); WOLGARM_ATTACK = reg("mabeast.wolgarm.attack");
        RAT_ALERT = reg("mabeast.rat.alert"); RAT_FLAP = reg("mabeast.rat.flap"); RAT_TAKEOFF = reg("mabeast.rat.takeoff");
        WAGPIG_WARN = reg("mabeast.wagpig.warn"); WAGPIG_CHARGE = reg("mabeast.wagpig.charge"); WAGPIG_IMPACT = reg("mabeast.wagpig.impact");
        WOLGARM_STEP_WALK = reg("mabeast.wolgarm.step_walk"); WOLGARM_STEP_RUN = reg("mabeast.wolgarm.step_run"); WOLGARM_BRUSH = reg("mabeast.wolgarm.brush");
        WOLGARM_HOWL_ANSWER = reg("mabeast.wolgarm.howl_answer"); WOLGARM_HOWL_FAR = reg("mabeast.wolgarm.howl_far"); WOLGARM_ALERT = reg("mabeast.wolgarm.alert");
        RAT_FLAP_FAST = reg("mabeast.rat.flap_fast"); RAT_CALL = reg("mabeast.rat.call"); RAT_REPLY = reg("mabeast.rat.reply");
        WAGPIG_STEP = reg("mabeast.wagpig.step"); WAGPIG_STEP_RUN = reg("mabeast.wagpig.step_run"); WAGPIG_ALERT = reg("mabeast.wagpig.alert");
    }
}
