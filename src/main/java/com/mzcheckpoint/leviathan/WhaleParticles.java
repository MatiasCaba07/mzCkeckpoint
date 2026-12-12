package com.mzcheckpoint.leviathan;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Own particle types of the whale fight (textures in textures/particle): SHOCK = ground wave ring wisp (howl, tail), ACID = stomach acid motes, SPARK = violet horn energy. Client providers: client/leviathan/WhaleParticlesClient. */
public final class WhaleParticles implements ModInitializer {
    public static final SimpleParticleType SHOCK = FabricParticleTypes.simple(), ACID = FabricParticleTypes.simple(), SPARK = FabricParticleTypes.simple();

    @Override public void onInitialize() {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "whale_shock"), SHOCK);
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "whale_acid"), ACID);
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath("mzcheckpoint", "whale_spark"), SPARK);
    }
}
