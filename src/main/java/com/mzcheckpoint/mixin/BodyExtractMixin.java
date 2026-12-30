package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.body.BodyRenderAccess;
import com.mzcheckpoint.client.body.DeathPoseClient;
import com.mzcheckpoint.client.body.LimbReactionClient;
import com.mzcheckpoint.client.body.BodyVisualClient;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Copies the lost-parts mask of the entity into its render state. Set every time (0 for everybody else), so a state is never left with a stale mask.
 * Descriptor CONFIRMED for 1.21.11: Fabric API's own LivingEntityRendererMixin (branch 1.21.11) targets exactly
 * extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V. A name-only target would also match the generic bridge method, whose
 * parameter types do not fit this handler. UNVERIFIED; with a wrong descriptor nothing is injected (require = 0) and every other Body* effect silently turns off.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class BodyExtractMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"), require = 0)
    private void mzcheckpoint$bodyMask(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        com.mzcheckpoint.diag.MixinProbe.hit(com.mzcheckpoint.diag.MixinProbe.Id.EXTRACT);
        BodyRenderAccess acc = (BodyRenderAccess) state;
        int mask = BodyVisualClient.mask(entity.getId());
        acc.mzcheckpoint$setLostMask(mask);
        acc.mzcheckpoint$setDeathPose(DeathPoseClient.pose(entity.getId(), entity.isDeadOrDying()));
        float rp = LimbReactionClient.progress(entity.getId());
        acc.mzcheckpoint$setReact(rp < 0f ? -1 : LimbReactionClient.part(entity.getId()), com.mzcheckpoint.body.LimbReaction.envelope(rp));
    }
}
