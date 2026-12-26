package com.mzcheckpoint.worldgen.priestella;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Biomas vainilla salvo en la ciudad. Ademas marca (y guarda en level.dat) un mundo de pruebas de Priestella. */
public final class PriestellaBiomeSource extends BiomeSource {
    public static final MapCodec<PriestellaBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i ->
        i.group(BiomeSource.CODEC.fieldOf("source").forGetter(s -> s.source),
            Biome.CODEC.optionalFieldOf("city").forGetter(s -> s.city)).apply(i, PriestellaBiomeSource::new));
    private final BiomeSource source;
    private final Optional<Holder<Biome>> city;

    public PriestellaBiomeSource(BiomeSource source, Optional<Holder<Biome>> city) {
        this.source = source;
        this.city = city;
    }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return Stream.concat(source.possibleBiomes().stream(), city.stream()); }
    /** x, y, z en celdas de 4 bloques. Dentro de la franja y su dique va el bioma de la ciudad (agua turquesa, sin apariciones ni nieve). */
    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        if (city.isPresent() && PriestellaTerrain.distance(x * 4 + 2, z * 4 + 2) <= PriestellaTerrain.DIKE) return city.get();
        return source.getNoiseBiome(x, y, z, sampler);
    }
}
