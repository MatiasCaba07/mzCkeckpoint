package com.mzcheckpoint.worldgen;

import com.mzcheckpoint.mixin.MultiNoiseParametersAccessor;
import com.mzcheckpoint.worldgen.atlas.Atlas;
import com.mzcheckpoint.worldgen.atlas.AtlasBiomeSource;
import com.mzcheckpoint.worldgen.atlas.AtlasChunkGenerator;
import com.mzcheckpoint.worldgen.atlas.AtlasExpansions;
import com.mzcheckpoint.worldgen.atlas.AtlasTravel;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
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
        return source instanceof RezeroBiomeSource || regionsActive(server);
    }

    /** Only the full RezeroMap regions preset. */
    public static boolean regionsActive(MinecraftServer server) {
        var source = server.overworld().getChunkSource().getGenerator().getBiomeSource();
        if (source instanceof AtlasBiomeSource) return true;   // mundo de atlas: mismas regiones y sistemas, en posiciones fijas
        if (source instanceof RezeroRegionsBiomeSource) return true;   // worlds created before the preset used a plain multi_noise source
        // Newer worlds: a real MultiNoiseBiomeSource (TerraBlender only adds modded biomes to that class), marked by its parameter list.
        return source instanceof MultiNoiseBiomeSource
            && ((MultiNoiseParametersAccessor) source).mzcheckpoint$parameters().right().map(list -> list.is(REGIONS_PARAMETERS)).orElse(false);
    }

    /** The atlas of this world, or null when it was not created with an atlas preset. */
    public static Atlas atlas(MinecraftServer server) {
        var source = server.overworld().getChunkSource().getGenerator().getBiomeSource();
        return source instanceof AtlasBiomeSource a ? a.atlas() : null;
    }

    /** In an atlas world only this mod's own structures may start: the geography is authored and the End portal is in the Umbral. */
    public static boolean atlasKeepsOut(String structureId) {
        MinecraftServer server = current;
        return server != null && server.overworld() != null && structureId != null && !structureId.startsWith("mzcheckpoint:") && atlas(server) != null;
    }

    private static final ResourceKey<MultiNoiseBiomeSourceParameterList> REGIONS_PARAMETERS = ResourceKey.create(
        Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST, Identifier.fromNamespaceAndPath("mzcheckpoint", "overworld_regions"));

    private static volatile MinecraftServer current;

    /** True when a surface structure of another mod (or vanilla) must not start in this overworld chunk because a region stands there. Worldgen threads. */
    public static boolean regionKeepsOut(String structureId, int chunkX, int chunkZ) {
        MinecraftServer server = current;
        if (server == null || server.overworld() == null) return false;
        // ni sobre la cueva de Petelgeuse (tambien en mundos sin regiones)
        var cave = com.mzcheckpoint.cave.CaveSite.get(server);
        if (cave != null && cave.contains((chunkX << 4) + 8, (chunkZ << 4) + 8)) return true;
        // ni dentro de Valdoria y su bosque
        var valdoria = com.mzcheckpoint.valdoria.ValdoriaSite.get(server);
        if (valdoria != null && valdoria.contains((chunkX << 4) + 8, (chunkZ << 4) + 8, 32)) return true;
        if (!regionsActive(server)) return false;
        RegionLayout.ensure(server);   // structure starts run before any feature: the sites must already be decided
        if (RegionKeepOut.blocks(structureId, chunkX, chunkZ, RegionLayout.groups(), RegionLayout::placement)) return true;
        // tampoco dentro de Priestella
        return IntegrationConfig.get().keepOut() && structureId != null && !structureId.startsWith("mzcheckpoint:")
            && com.mzcheckpoint.worldgen.priestella.PriestellaSite.covers(server, chunkX, chunkZ);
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
        IntegrationConfig.load(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
        RezeroCommand.register();
        AtlasTravel.register();
        AtlasExpansions.register();
        Registry.register(BuiltInRegistries.BIOME_SOURCE, Identifier.fromNamespaceAndPath("mzcheckpoint", "atlas"), AtlasBiomeSource.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath("mzcheckpoint", "atlas"), AtlasChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.FEATURE, Identifier.fromNamespaceAndPath("mzcheckpoint", "zz_atlas_roads"), new AtlasRoadFeature());
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
            ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath("mzcheckpoint", "zz_atlas_roads")));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> current = server);
        // Last step: vanilla terrain, structures and this chunk's vegetation are already there.
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION,
            ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath("mzcheckpoint", "petelgeuse_slice")));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!active(server) || atlas(server) != null) return;
            int[] o = ProtoLayout.get(server.overworld());
            System.out.println("[mzcheckpoint] prototipo natural: templo de Petelgeuse en x=" + o[0] + " y=" + (o[1] + ProtoPlan.GROUND_IN_TEMPLATE) + " z=" + o[2]);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> { if (regionsActive(server)) RegionLayout.ensure(server); });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { current = null; ProtoLayout.forget(); RegionLayout.forget(); });
    }
}
