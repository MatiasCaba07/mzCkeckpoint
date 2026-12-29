package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.body.BodyVisualClient;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First person: no arm to draw when the main arm is lost and the off hand is empty. Same target and style as DirectorHandMixin (which is unrelated and
 * untouched); require = 0 so a mismatch only leaves the hand visible.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class BodyFirstPersonMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true, require = 0)
    private void mzcheckpoint$noLostHand(CallbackInfo ci) {
        com.mzcheckpoint.diag.MixinProbe.hit(com.mzcheckpoint.diag.MixinProbe.Id.FIRST_PERSON);
        if (BodyVisualClient.hideFirstPersonHand()) ci.cancel();
    }
}
