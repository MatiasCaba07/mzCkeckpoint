package com.mzcheckpoint.fauna;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Own sound events {@code mzcheckpoint:fauna.<species>.<event>} (sounds.json -> sounds/fauna/&lt;species&gt;_&lt;event&gt;_&lt;n&gt;.ogg, several variants each, picked at random by the game).
 * The .ogg files are synthesised from scratch by tools/art/gen_fauna_sounds.py. Events: ambient, hurt, death, alert, step, eat, rest, and attack only for the fox and the dragon.
 * Same registration pattern as MabeastSounds (Registry.register on BuiltInRegistries.SOUND_EVENT + SoundEvent.createVariableRangeEvent).
 */
public final class FaunaSounds {
    private FaunaSounds() { }

    public enum Ev { AMBIENT, HURT, DEATH, ALERT, STEP, EAT, REST, ATTACK;
        String key() { return name().toLowerCase(java.util.Locale.ROOT); } }

    private static final Map<Species, Map<Ev, SoundEvent>> EVENTS = new EnumMap<>(Species.class);

    public static void init() {
        for (Species sp : Species.values()) {
            Map<Ev, SoundEvent> m = new EnumMap<>(Ev.class);
            for (Ev ev : Ev.values()) {
                if (ev == Ev.ATTACK && sp != Species.ASH_FOX && sp != Species.LAND_DRAGON) continue;
                Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "fauna." + sp.id + "." + ev.key());
                m.put(ev, Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
            }
            EVENTS.put(sp, m);
        }
    }

    /** The event of a species, or null when it has none (attack of the peaceful species). */
    public static SoundEvent get(Species sp, Ev ev) { Map<Ev, SoundEvent> m = EVENTS.get(sp); return m == null ? null : m.get(ev); }
}
