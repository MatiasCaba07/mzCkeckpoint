package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.cinematic.ReviveCinematic;
import net.minecraft.client.gui.screens.DeathScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While the world scene of a death plays, the vanilla death screen (red veil, title, buttons) is not drawn, so the camera work is visible. The screen itself stays open
 * (closing it while dead makes Minecraft open a new one). Callback-only handlers: valid for any void signature of {@code render} / {@code renderBackground}.
 * UNVERIFIED: that DeathScreen declares those methods itself (a method it only inherits is not found and the mixin does nothing: require = 0, the scene would then play under the veil).
 */
@Mixin(DeathScreen.class)
public abstract class DeathScreenHideMixin {
    @Inject(method = {"render", "renderBackground"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void mzcheckpoint$hideDuringScene(CallbackInfo ci) {
        com.mzcheckpoint.diag.MixinProbe.hit(com.mzcheckpoint.diag.MixinProbe.Id.DEATH_SCREEN);
        if (ReviveCinematic.hidesDeathScreen()) ci.cancel();
    }
}
