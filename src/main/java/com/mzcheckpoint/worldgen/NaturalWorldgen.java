package com.mzcheckpoint.worldgen;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;

/** Natural generation (prototype). Only worlds created with the preset mzcheckpoint:rezero_proto are affected. */
public final class NaturalWorldgen implements ModInitializer {
    private static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("mzcheckpoint", "rezero_proto"));

    public static boolean active(MinecraftServer server) {
        return server.overworld().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream().anyMatch(h -> h.is(BIOME));
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.FEATURE, Identifier.fromNamespaceAndPath("mzcheckpoint", "petelgeuse_slice"), new PetelgeuseSliceFeature());
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (!active(server)) return;
            int[] o = ProtoLayout.get(server, server.overworld().getSeed());
            System.out.println("[mzcheckpoint] prototipo natural: templo de Petelgeuse en x=" + o[0] + " y=" + ProtoPlan.SURFACE_Y + " z=" + o[1]);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ProtoLayout.forget());
    }
}
