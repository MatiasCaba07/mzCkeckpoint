package com.mzcheckpoint.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mzcheckpoint.leviathan.BattleKeepOut;
import com.mzcheckpoint.worldgen.NaturalWorldgen;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * Keeps other structures (vanilla and other mods) away from the Great Tree arena and from the RezeroMap regions; structures of this mod are never touched.
 * Only chunks that have not been generated yet are affected (this runs while a chunk's structures are created).
 * {@code require = 0}: if the target ever changes the mixin does nothing instead of stopping the game.
 */
@Mixin(ChunkGenerator.class)
public abstract class StructureKeepOutMixin {
    @Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true, require = 0)
    private void mzcheckpoint$keepOut(StructureSet.StructureSelectionEntry entry, StructureManager sm, RegistryAccess ra, RandomState rs, StructureTemplateManager tm, long seed,
            ChunkAccess chunk, ChunkPos pos, SectionPos sec, ResourceKey<Level> dim, CallbackInfoReturnable<Boolean> cir) {
        if (BattleKeepOut.blocks(entry.structure().getRegisteredName(), pos.getMiddleBlockX(), pos.getMiddleBlockZ())) cir.setReturnValue(false);
        else if (dim == Level.OVERWORLD && NaturalWorldgen.atlasKeepsOut(entry.structure().getRegisteredName())) cir.setReturnValue(false);
        // only surface structures: strongholds, mineshafts and other underground ones keep generating under the regions
        else if (dim == Level.OVERWORLD && entry.structure().value().step() == GenerationStep.Decoration.SURFACE_STRUCTURES
                && NaturalWorldgen.regionKeepsOut(entry.structure().getRegisteredName(), pos.x, pos.z)) cir.setReturnValue(false);
    }
}
