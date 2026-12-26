package com.mzcheckpoint.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.GameRenderer;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mzcheckpoint.client.video.GardenVideoClient;

/** Punto de captura del prototipo: el mundo ya esta dibujado y la interfaz todavia no. */
@Mixin(GameRenderer.class)
public abstract class GardenVideoCaptureMixin {

    @Shadow @Final
    private Minecraft minecraft;

    @Shadow @Final
    GuiRenderState guiRenderState;

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", shift = At.Shift.BEFORE))
    private void mzcheckpoint$videoFrame(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
        GardenVideoClient.beforeGui(minecraft, guiRenderState);
    }
}
