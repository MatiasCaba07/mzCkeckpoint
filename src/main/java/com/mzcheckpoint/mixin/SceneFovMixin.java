package com.mzcheckpoint.mixin;

import net.minecraft.client.renderer.GameRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mzcheckpoint.client.cinematic.SceneClient;

/**
 * Zoom of the whale cinematics: multiplies the field of view while a scene runs. UNVERIFIED target: GameRenderer#getFov (matched by name). {@code require = 0}: if the method
 * does not exist in this version the mixin just does nothing (the scenes still play, only without zoom) instead of stopping the game at launch.
 */
@Mixin(GameRenderer.class)
public abstract class SceneFovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void mzcheckpoint$sceneFov(CallbackInfoReturnable<Float> cir) {
        float m = SceneClient.fovMul();
        if (m != 1F) cir.setReturnValue(cir.getReturnValue() * m);
    }
}
