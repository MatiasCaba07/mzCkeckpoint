package com.mzcheckpoint.worldgen;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Natural generation (prototype). Only worlds created with the preset mzcheckpoint:rezero_proto are affected. */
public final class NaturalWorldgen implements ModInitializer {
    /** Any natural-generation preset: the temple prototype or the full regions. Used to keep LifausTerrain from levelling. */
    public static boolean active(MinecraftServer server) {
        var source = server.overworld().getChunkSource().getGenerator().getBiomeSource();
        return source instanceof RezeroBiomeSource || source instanceof RezeroRegionsBiomeSource;
    }

    /** Only the full RezeroMap regions preset. */
    public static boolean regionsActive(MinecraftServer server) {
        return server.overworld().getChunkSource().getGenerator().getBiomeSource() instanceof RezeroRegionsBiomeSource;
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.BIOME_SOURCE, Identifier.fromNamespaceAndPath("mzcheckpoint", "overworld"), RezeroBiomeSource.CODEC);
        Registry.register(BuiltInRegistries.FEATURE, Identifier.fromNamespaceAndPath("mzcheckpoint", "petelgeuse_slice"), new PetelgeuseSliceFeature());
        Registry.register(BuiltInRegistries.BIOME_SOURCE, Identifier.fromNamespaceAndPath("mzcheckpoint", "overworld_regions"), RezeroRegionsBiomeSource.CODEC);
        Registry.register(BuiltInRegistries.FEATURE, Identifier.fromNamespaceAndPath("mzcheckpoint", "region_slice"), new RegionFeature());
        ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> regionSlice = ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath("mzcheckpoint", "region_slice"));
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, regionSlice);
        BiomeModifications.addFeature(BiomeSelectors.foundInTheNether(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, regionSlice);
        RezeroCommand.register();
        // Last step: vanilla terrain, structures and this chunk's vegetation are already there.
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
            ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath("mzcheckpoint", "petelgeuse_slice")));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!active(server)) return;
            int[] o = ProtoLayout.get(server.overworld());
            System.out.println("[mzcheckpoint] prototipo natural: templo de Petelgeuse en x=" + o[0] + " y=" + (o[1] + ProtoPlan.GROUND_IN_TEMPLATE) + " z=" + o[2]);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> { if (regionsActive(server)) RegionLayout.ensure(server); });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { ProtoLayout.forget(); RegionLayout.forget(); });
    }
}
