package com.mzcheckpoint.mixin.lifaus;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Empty on purpose, like {@link LifausFogMarkerMixin}: makes {@link LifausFogPlugin} edit Sodium's world renderer. Ignored without Sodium. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class LifausSodiumFogMarkerMixin {
}
