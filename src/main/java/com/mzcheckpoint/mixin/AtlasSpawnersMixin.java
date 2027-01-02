package com.mzcheckpoint.mixin;

import com.mzcheckpoint.worldgen.NaturalWorldgen;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** En un mundo de atlas no hay patrullas, phantoms, mercader errante, asedios ni gatos vainilla. */
@Mixin(ServerLevel.class)
public abstract class AtlasSpawnersMixin {
    @Inject(method = "tickCustomSpawners", at = @At("HEAD"), cancellable = true, require = 0)
    private void mzcheckpoint$noVanillaSpawners(CallbackInfo ci) {
        if (NaturalWorldgen.atlas(((ServerLevel) (Object) this).getServer()) != null) ci.cancel();
    }
}
