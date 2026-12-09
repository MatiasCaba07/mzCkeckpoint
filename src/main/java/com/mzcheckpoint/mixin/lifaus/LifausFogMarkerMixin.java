package com.mzcheckpoint.mixin.lifaus;

import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.client.renderer.fog.FogRenderer;

/**
 * Empty on purpose: it only makes Mixin load {@link LifausFogPlugin} for the fog renderer class. The real work is the plugin's ASM edit, which
 * checks the method descriptor first. The target is a CLASS LITERAL (not a String) on purpose: Loom remaps class literals to the runtime
 * (intermediary) names when it builds the jar, while a String target such as "net.minecraft.client.renderer.fog.FogRenderer" is NOT remapped
 * and never matches in a normal (non-dev) game, so the hook was silently never applied (the cause of "only particles" in the first stage-2 delivery).
 * Config is "required": false, so a refused edit never stops the game.
 */
@Mixin(FogRenderer.class)
public abstract class LifausFogMarkerMixin {
}
