package com.mzcheckpoint.mixin;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads which parameter list a multi_noise biome source uses. The method name is prefixed: TerraBlender adds its own accessor for the same field. */
@Mixin(MultiNoiseBiomeSource.class)
public interface MultiNoiseParametersAccessor {
    @Accessor("parameters")
    Either<Climate.ParameterList<Holder<Biome>>, Holder<MultiNoiseBiomeSourceParameterList>> mzcheckpoint$parameters();
}
