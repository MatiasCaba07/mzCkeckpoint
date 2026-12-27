package com.mzcheckpoint.port;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Sounds of hahueuh 2.6.3 (NoiiLive, with permission). The files of third-party origin are not included. */
public class PortSounds implements ModInitializer {
    private static final String[] NAMES = {"lionsheart_activate", "lionsheart_deactivate", 
           
            "minya_summon", "minya_shoot", "minya_explode", "unseen_hand_summon", "unseen_hand_use", "invisible_providence_summon",
            "invisible_providence_use", "sekhmet_summon", "sekhmet_use", "material_freeze_air", "material_freeze_solid",
            "vision_of_danger", "vision_of_life", "mental_overload", "memories_toggle_off", "shamak_use", "el_shamak_use",
            "blackhole_summon", "blackhole_explode", "al_shamak_use", "al_shamak_release", "emm_activate",
            "door_crossing_open", "door_crossing_exit"};
    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();

    @Override
    public void onInitialize() {
        for (String name : NAMES) {
            Identifier id = Identifier.fromNamespaceAndPath("mzcheckpoint", "port." + name);
            EVENTS.put(name, Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static void play(Entity at, String name) {
        SoundEvent e = EVENTS.get(name);
        if (e != null) at.level().playSound(null, at.getX(), at.getY(), at.getZ(), e, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
