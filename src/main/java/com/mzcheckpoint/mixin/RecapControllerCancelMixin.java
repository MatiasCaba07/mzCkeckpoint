package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
    targets = "net.dialingspoon.respawnrecap.client.RecapController",
    remap = false
)
public abstract class RecapControllerCancelMixin {

    @Inject(
        method = "keyboardInput(II)V",
        at = @At("HEAD"),
        remap = false
    )
    private static void mzcheckpoint$cancelOnEscape(
        int key,
        int action,
        CallbackInfo ci
    ) {
        if (key == 256 && action == 1) {
            ReviveCinematic.cancel(Minecraft.getInstance());
        }
    }

    @Inject(
        method = "shouldSkip()Z",
        at = @At("RETURN"),
        cancellable = true,
        remap = false
    )
    private static void mzcheckpoint$cancelOnConfirmedSkip(
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            ReviveCinematic.cancel(Minecraft.getInstance());
        }
    }
}
