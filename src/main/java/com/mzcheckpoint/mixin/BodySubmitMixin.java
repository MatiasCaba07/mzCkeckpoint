package com.mzcheckpoint.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mzcheckpoint.body.BodyMask;
import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.client.body.BodyEquipment;
import com.mzcheckpoint.client.body.BodyRenderAccess;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Empties the item drawn in the hand of a lost arm just before the entity is submitted for drawing, i.e. after the render state was completely extracted (the hand items are
 * extracted by the subclasses AFTER LivingEntityRenderer#extractRenderState, so clearing there would be too early) and before the hand layer reads them.
 * Parameter types copied from WhaleRayRenderer#submit (compiled in CI) with the living-entity state; explicit descriptor to avoid the generic bridge.
 * CONFIRMED for 1.21.11 (NeoForge's patch of LivingEntityRenderer shows `public void submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)` declared there). Still UNVERIFIED:
 * the hand-item field names used by BodyEquipment (BodyModelMixin also clears them, later, as a second chance); require = 0, counted by MixinProbe.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class BodySubmitMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
            at = @At("HEAD"), require = 0)
    private void mzcheckpoint$noFloatingItem(LivingEntityRenderState state, PoseStack ps, SubmitNodeCollector c, CameraRenderState cam, CallbackInfo ci) {
        com.mzcheckpoint.diag.MixinProbe.hit(com.mzcheckpoint.diag.MixinProbe.Id.SUBMIT);
        int m = state instanceof BodyRenderAccess a ? a.mzcheckpoint$getLostMask() : 0;
        if (m == 0) return;
        if (BodyMask.has(m, BodyPart.ARM_R)) BodyEquipment.clearHandItem(state, true);
        if (BodyMask.has(m, BodyPart.ARM_L)) BodyEquipment.clearHandItem(state, false);
    }
}
