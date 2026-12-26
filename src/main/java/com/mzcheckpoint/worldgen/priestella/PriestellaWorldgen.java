package com.mzcheckpoint.worldgen.priestella;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Registro del prototipo de Priestella (preset mzcheckpoint:priestella_proto). */
public final class PriestellaWorldgen implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.BIOME_SOURCE, id("priestella_proto"), PriestellaBiomeSource.CODEC);
        Registry.register(BuiltInRegistries.FEATURE, id("priestella_terrain"), new PriestellaFeature());
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld().or(BiomeSelectors.includeByKey(ResourceKey.create(Registries.BIOME, id("priestella")))), GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
            ResourceKey.create(Registries.PLACED_FEATURE, id("priestella_terrain")));
        ServerTickEvents.END_SERVER_TICK.register(PriestellaLockService::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PriestellaLockService.forget());
    }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("mzcheckpoint", path); }
}
