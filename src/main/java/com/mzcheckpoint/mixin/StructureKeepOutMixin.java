package com.mzcheckpoint.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mzcheckpoint.leviathan.BattleKeepOut;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * No VANILLA structure (villages, outposts, ruins...) is generated around the Great Tree: the arena must stay clean. Only chunks that have not been generated yet are affected
 * (this runs while a chunk's structures are created), structures of this mod and of other mods are untouched. Signature checked with javap on the real 1.21.11 jar.
 * {@code require = 0}: if the target ever changes the mixin does nothing instead of stopping the game.
 */
@Mixin(ChunkGenerator.class)
public abstract class StructureKeepOutMixin {
    @Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true, require = 0)
    private void mzcheckpoint$keepOut(StructureSet.StructureSelectionEntry entry, StructureManager sm, RegistryAccess ra, RandomState rs, StructureTemplateManager tm, long seed,
            ChunkAccess chunk, ChunkPos pos, SectionPos sec, ResourceKey<Level> dim, CallbackInfoReturnable<Boolean> cir) {
        if (BattleKeepOut.blocks(entry.structure().getRegisteredName(), pos.getMiddleBlockX(), pos.getMiddleBlockZ())) cir.setReturnValue(false);
    }
}
