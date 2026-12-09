package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = "net.dialingspoon.respawnrecap.client.RecapRenderer",
    remap = false
)
public abstract class RecapRendererGuardMixin {

    @Inject(
        method = "render(Lnet/minecraft/class_310;Lnet/minecraft/class_11684;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void mzcheckpoint$hideOriginalDuringPreview(CallbackInfo ci) {
        if (ReviveCinematic.shouldHideRecapRenderer()) {
            ci.cancel();
        }
    }
}