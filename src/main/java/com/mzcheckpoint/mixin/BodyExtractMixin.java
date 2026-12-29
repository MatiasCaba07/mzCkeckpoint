package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.body.BodyRenderAccess;
import com.mzcheckpoint.client.body.DeathPoseClient;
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
 * UNVERIFIED: LivingEntityRenderer#extractRenderState(T, S, float) (the repo overrides it the same way in its own renderers); require = 0.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class BodyExtractMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void mzcheckpoint$bodyMask(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        BodyRenderAccess acc = (BodyRenderAccess) state;
        int mask = BodyVisualClient.mask(entity.getId());
        acc.mzcheckpoint$setLostMask(mask);
        acc.mzcheckpoint$setDeathPose(DeathPoseClient.pose(entity.getId(), entity.isDeadOrDying()));
    }
}
