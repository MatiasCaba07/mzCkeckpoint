package com.mzcheckpoint.leviathan;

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
 * Registers {@code mzcheckpoint:leviathan} (MISC category: it never spawns naturally and is not removed in Peaceful; it is summoned by /zeroleviathan for now).
 * Main box 16 x 11 blocks = terrain movement only (not pickable); the real hit zones are the multi-part sub-boxes of LeviathanHitboxes/LeviathanPart, which cover the whole 62-block model. UNVERIFIED APIs: same as EchidnaEntities
 * (EntityType.Builder#build(ResourceKey), FabricDefaultAttributeRegistry.register) plus EntityType.Builder#fireImmune.
 */
public final class LeviathanEntities implements ModInitializer {
    public static EntityType<LeviathanEntity> LEVIATHAN;
    /** Invisible, unsaved selection zone of the whale (see LeviathanPart). */
    public static EntityType<LeviathanPart> PART;
    /** Invisible carrier of the stomach core's green ray (see WhaleRay). */
    public static EntityType<WhaleRay> RAY;

    @Override
    public void onInitialize() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "leviathan"));
        LEVIATHAN = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
            EntityType.Builder.of(LeviathanEntity::new, MobCategory.MISC).sized(16.0F, 11.0F).fireImmune().clientTrackingRange(24).updateInterval(2).build(key));
        FabricDefaultAttributeRegistry.register(LEVIATHAN, LeviathanEntity.attributes());
        ResourceKey<EntityType<?>> pk = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "leviathan_part"));
        PART = Registry.register(BuiltInRegistries.ENTITY_TYPE, pk,
            EntityType.Builder.<LeviathanPart>of(LeviathanPart::new, MobCategory.MISC).sized(1.0F, 1.0F).noSave().noSummon().fireImmune().clientTrackingRange(16).updateInterval(2).build(pk));
        ResourceKey<EntityType<?>> rk = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "whale_ray"));
        RAY = Registry.register(BuiltInRegistries.ENTITY_TYPE, rk,
            EntityType.Builder.<WhaleRay>of(WhaleRay::new, MobCategory.MISC).sized(44.0F, 6.0F).noSave().noSummon().fireImmune().clientTrackingRange(16).updateInterval(1).build(rk));
    }
}
