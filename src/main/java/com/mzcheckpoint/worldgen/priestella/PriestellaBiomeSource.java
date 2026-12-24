package com.mzcheckpoint.worldgen.priestella;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** Biomas vainilla sin cambios. Solo marca (y guarda en level.dat) un mundo de pruebas de Priestella. */
public final class PriestellaBiomeSource extends BiomeSource {
    public static final MapCodec<PriestellaBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i ->
        i.group(BiomeSource.CODEC.fieldOf("source").forGetter(s -> s.source)).apply(i, PriestellaBiomeSource::new));
    private final BiomeSource source;

    public PriestellaBiomeSource(BiomeSource source) { this.source = source; }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return source.possibleBiomes().stream(); }
    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) { return source.getNoiseBiome(x, y, z, sampler); }
}
