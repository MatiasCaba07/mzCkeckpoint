package com.mzcheckpoint.mixin;

import com.mzcheckpoint.compat.RecapControllerAccessor;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(
    targets = "net.dialingspoon.respawnrecap.client.RecapController",
    remap = false
)
public abstract class RecapRespawnMixin {

    @Redirect(
        method = "finishRespawn(Lnet/minecraft/class_310;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/dialingspoon/respawnrecap/client/RecapController;stopPlayback(Lnet/minecraft/class_310;)V"
        ),
        remap = false
    )
    private static void mzcheckpoint$preserveAudio(
        Minecraft client
    ) {
        if (ReviveCinematic.isActive()) {
            // deferred: the cinematic calls stopPlayback itself when it finishes or is cancelled
            ReviveCinematic.noteDeferredStopPlayback();
            RecapControllerAccessor.mzcheckpoint$invokeResetSkipInput();
        } else {
            RecapControllerAccessor.mzcheckpoint$invokeStopPlayback(client);
        }
    }
}
