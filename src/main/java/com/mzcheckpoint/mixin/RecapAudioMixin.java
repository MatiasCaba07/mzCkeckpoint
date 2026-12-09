package com.mzcheckpoint.mixin;

import com.mzcheckpoint.compat.RecapSoundsAccessor;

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
public abstract class RecapAudioMixin {

    @Redirect(
        method = "finishReplay(Lnet/minecraft/class_310;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/dialingspoon/respawnrecap/client/RecapSounds;stop(Lnet/minecraft/class_310;)V"
        ),
        remap = false
    )
    private static void mzcheckpoint$preserveAudioDuringCinematic(
        Minecraft client
    ) {
        if (ReviveCinematic.isActive()) {
            // keep Recap's audio alive; the cinematic replays this stop when it ends or is cancelled
            ReviveCinematic.noteDeferredSoundStop();
        } else {
            RecapSoundsAccessor.mzcheckpoint$invokeStop(client);
        }
    }
}
