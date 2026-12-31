package com.mzcheckpoint.npc;

import java.util.LinkedHashMap;
import java.util.Map;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Registers the character NPCs. Emilia and Reinhard use models/textures from the mod "Hah! Ueuh~" by NoiiLive (see CREDITOS_MOD_AMIGO.md); the rest use skins given by the user.
 * No spawn rules and no spawn egg are registered, so they only appear with {@code /summon}.
 * UNVERIFIED APIs: EntityType.Builder#build(ResourceKey), FabricDefaultAttributeRegistry.register.
 */
public final class NpcEntities implements ModInitializer {
    /** Filled in onInitialize (key -> type); the client reads it afterwards. */
    public static final Map<String, EntityType<CharacterNpc>> TYPES = new LinkedHashMap<>();

    @Override
    public void onInitialize() {
        register("rem", 0.55F, 1.7F);
        register("ram", 0.55F, 1.7F);
        register("emilia", 0.55F, 1.8F);
        register("reinhard", 0.6F, 2.0F);
        register("felt", 0.4F, 1.2F);     // skin del usuario: tools/npc/skin_felt.png
        register("elsa", 0.6F, 1.8F);     // skin del usuario: tools/npc/skin_elsa.png
        register("rom", 1.8F, 2.8F);       // gigante; textura del usuario: tools/npc/rom_sheet.png
        register("royal_guard", 0.6F, 1.8F);   // guardia montada en los dragones de la entrada de la capital (fauna/AmbientDragons); skin dibujada por tools/npc/skin_guardia_real.py
        register("roswaal", 0.6F, 1.8F);   // textura aportada por el usuario: textures/entity/npc_roswaal.png (skin 64x64)
    }

    private static void register(String id, float w, float h) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", id));
        EntityType<CharacterNpc> t = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
            EntityType.Builder.of(CharacterNpc::new, MobCategory.MISC).sized(w, h).clientTrackingRange(10).updateInterval(3).build(key));
        FabricDefaultAttributeRegistry.register(t, CharacterNpc.attributes());
        TYPES.put(id, t);
    }
}
