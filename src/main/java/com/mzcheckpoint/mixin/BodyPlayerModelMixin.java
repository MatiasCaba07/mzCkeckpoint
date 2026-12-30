package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.body.BodyEquipment;
import com.mzcheckpoint.client.body.BodyRenderContext;
import net.minecraft.client.model.player.PlayerModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs at the end of PlayerModel's own setupAnim, i.e. after it re-shows the sleeves / pants from the render state, and hides those of lost limbs
 * (mask taken from BodyRenderContext, set a moment before by BodyModelMixin in the same call chain). Callback-only handler: matches whatever parameter type
 * PlayerModel#setupAnim has in this version (and its bridges: the work is idempotent). UNVERIFIED: that PlayerModel overrides setupAnim; if it does not, nothing is injected (require = 0)
 * and the sleeves of a lost arm are whatever the version does with them.
 */
@Mixin(PlayerModel.class)
public abstract class BodyPlayerModelMixin {
    @Inject(method = "setupAnim", at = @At("TAIL"), require = 0)
    private void mzcheckpoint$outerLayers(CallbackInfo ci) {
        com.mzcheckpoint.diag.MixinProbe.hit(com.mzcheckpoint.diag.MixinProbe.Id.PLAYER_MODEL);
        BodyEquipment.outerLayers(this, BodyRenderContext.mask);
    }
}
