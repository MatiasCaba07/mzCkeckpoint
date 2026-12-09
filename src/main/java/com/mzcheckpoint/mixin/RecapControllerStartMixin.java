package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
    targets = "net.dialingspoon.respawnrecap.client.RecapController",
    remap = false
)
public abstract class RecapControllerStartMixin {

    @Inject(
        method = "startDeathReplay(Lnet/minecraft/class_310;)V",
        at = @At("HEAD"),
        remap = false
    )
    private static void mzcheckpoint$startMemoryPreview(
        Minecraft client,
        CallbackInfo ci
    ) {
        ReviveCinematic.onRecapDeathReplay(client);
    }
}