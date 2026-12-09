package com.mzcheckpoint.echidna;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Registers {@code mzcheckpoint:echidna}. UNVERIFIED APIs: EntityType.Builder#build(ResourceKey), FabricDefaultAttributeRegistry.register. */
public final class EchidnaEntities implements ModInitializer {
    public static EntityType<EchidnaEntity> ECHIDNA;

    @Override
    public void onInitialize() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "echidna"));
        ECHIDNA = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
            EntityType.Builder.of(EchidnaEntity::new, MobCategory.MISC).sized(0.65F, 1.85F).clientTrackingRange(10).updateInterval(20).build(key));
        FabricDefaultAttributeRegistry.register(ECHIDNA, EchidnaEntity.attributes());
    }
}
