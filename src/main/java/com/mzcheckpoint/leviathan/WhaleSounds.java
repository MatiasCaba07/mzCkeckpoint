package com.mzcheckpoint.leviathan;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Original sounds of the White Whale cinematics ({@code mzcheckpoint:whale.<name>} -> sounds/whale/*.ogg, synthesized by tools/generar_sonidos_ballena.py).
 * UNVERIFIED APIs: Registry.register(SoundEvent registry), SoundEvent.createVariableRangeEvent (same pattern as MabeastSounds). */
public final class WhaleSounds {
    private WhaleSounds() {}
    public static SoundEvent CALL, HOWL, CHARGE_ROAR, HURT, WING, TAIL_WHIP, IMPACT, ACID_BUBBLES, CONTRACT, MUSIC_1, MUSIC_2, MUSIC_INSIDE, MUSIC_FINAL, CORE_DOWN, CORE_PULSE, EYE_HIT, IMPACT_FINAL, INSIDE_AMBIENCE, MIST_MOVE, RESONANCE, ROAR, ROAR_FAR, ROAR_INNER, ROAR_PAIN, SKY_RUMBLE, SWALLOW, TREE_CRACK, TREE_CREAK, VALVE_BREAK, WARNING, WEDGE_PLACE, HORN_CHARGE, HORN_BEAM, HORN_IMPACT;
    private static boolean done;

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static synchronized void init() {
        if (done) return; done = true;
        CORE_DOWN = reg("whale.core_down");
        CORE_PULSE = reg("whale.core_pulse");
        EYE_HIT = reg("whale.eye_hit");
        IMPACT_FINAL = reg("whale.impact_final");
        INSIDE_AMBIENCE = reg("whale.inside_ambience");
        MIST_MOVE = reg("whale.mist_move");
        RESONANCE = reg("whale.resonance");
        ROAR = reg("whale.roar");
        ROAR_FAR = reg("whale.roar_far");
        ROAR_INNER = reg("whale.roar_inner");
        ROAR_PAIN = reg("whale.roar_pain");
        SKY_RUMBLE = reg("whale.sky_rumble");
        SWALLOW = reg("whale.swallow");
        TREE_CRACK = reg("whale.tree_crack");
        TREE_CREAK = reg("whale.tree_creak");
        VALVE_BREAK = reg("whale.valve_break");
        WARNING = reg("whale.warning");
        WEDGE_PLACE = reg("whale.wedge_place");
        HORN_CHARGE = reg("whale.horn_charge");
        HORN_BEAM = reg("whale.horn_beam");
        HORN_IMPACT = reg("whale.horn_impact");
        CALL = reg("whale.call"); HOWL = reg("whale.howl"); CHARGE_ROAR = reg("whale.charge_roar"); HURT = reg("whale.hurt"); WING = reg("whale.wing");
        TAIL_WHIP = reg("whale.tail_whip"); IMPACT = reg("whale.impact"); ACID_BUBBLES = reg("whale.acid_bubbles"); CONTRACT = reg("whale.contract");
        MUSIC_1 = reg("whale.music.battle_1"); MUSIC_2 = reg("whale.music.battle_2"); MUSIC_INSIDE = reg("whale.music.battle_inside"); MUSIC_FINAL = reg("whale.music.battle_final");
    }
}
