package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.direct.DirectorClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FOV of the cinematic engine: while a scene plays the vertical FOV is the one the engine computes. UNVERIFIED target GameRenderer#getFov; require = 0 so a mismatch only disables zoom. */
@Mixin(GameRenderer.class)
public abstract class DirectorFovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void mzcheckpoint$directorFov(CallbackInfoReturnable<Float> cir) {
        float f = DirectorClient.fovOverride();
        if (!Float.isNaN(f)) cir.setReturnValue(f);
    }
}
