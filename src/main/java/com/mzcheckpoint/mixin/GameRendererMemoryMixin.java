package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.cinematic.GardenIntroClient;
import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMemoryMixin {

    @Shadow @Final
    private Minecraft minecraft;

    @Shadow @Final
    GuiRenderState guiRenderState;

    @Inject(
        method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V",
            shift = At.Shift.BEFORE
        )
    )
    private void mzcheckpoint$renderMemoryPreview(
        DeltaTracker deltaTracker,
        boolean advanceGameTime,
        CallbackInfo ci
    ) {
        ReviveCinematic.render(minecraft, guiRenderState);
        GardenIntroClient.render(minecraft, guiRenderState);
        com.mzcheckpoint.client.cinematic.GardenExitClient.render(minecraft, guiRenderState);
        com.mzcheckpoint.client.cinematic.WhaleIntroClient.render(minecraft, guiRenderState);
        com.mzcheckpoint.client.cinematic.SceneClient.render(minecraft, guiRenderState);
        com.mzcheckpoint.client.leviathan.LeviathanBarClient.render(minecraft, guiRenderState);
        com.mzcheckpoint.client.leviathan.LeviathanRideClient.render(minecraft, guiRenderState);
    }
}