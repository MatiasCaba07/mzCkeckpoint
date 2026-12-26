package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.direct.DirectorClient;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the first-person hand / held item while a cinematic-engine scene plays (the camera is not at the player's eyes). Only acts when DirectorClient is active.
 * UNVERIFIED target ItemInHandRenderer#renderHandsWithItems (matched by name, any signature); require = 0 so a mismatch only leaves the hand visible.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class DirectorHandMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true, require = 0)
    private void mzcheckpoint$directorHideHand(CallbackInfo ci) {
        if (DirectorClient.handHidden()) ci.cancel();
    }
}
