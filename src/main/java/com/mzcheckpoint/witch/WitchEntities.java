package com.mzcheckpoint.witch;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entities of the Witch's presence (M2). */
public final class WitchEntities {
    private WitchEntities() {}
    public static EntityType<ShadowFigure> SHADOW_FIGURE;

    public static void init() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "shadow_figure"));
        SHADOW_FIGURE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
            EntityType.Builder.of(ShadowFigure::new, MobCategory.MISC).sized(0.6F, 2.2F).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build(key));
        FabricDefaultAttributeRegistry.register(SHADOW_FIGURE, ShadowFigure.attributes());
    }
}
