package com.mzcheckpoint.body.mc;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Registers {@code mzcheckpoint:detached_limb} (unsaved, not summonable). Same builder calls as LeviathanEntities#RAY. */
public final class LimbEntities implements ModInitializer {
    public static EntityType<DetachedLimb> LIMB;

    @Override
    public void onInitialize() {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "detached_limb"));
        LIMB = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
            EntityType.Builder.<DetachedLimb>of(DetachedLimb::new, MobCategory.MISC).sized(0.5F, 0.5F).noSave().noSummon().clientTrackingRange(8).updateInterval(1).build(key));
    }
}
