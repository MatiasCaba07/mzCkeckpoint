package com.mzcheckpoint.mixin;

import com.mzcheckpoint.client.body.BodyRenderAccess;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Adds the lost-parts mask to the render state (the state is what the model receives, so it is the only safe place to carry it). */
@Mixin(LivingEntityRenderState.class)
public abstract class BodyRenderStateMixin implements BodyRenderAccess {
    @Unique private int mzcheckpoint$lostMask;
    @Unique private int mzcheckpoint$deathPose;
    @Unique private int mzcheckpoint$reactPart = -1;
    @Unique private float mzcheckpoint$reactEnv;

    @Override public int mzcheckpoint$getLostMask() { return mzcheckpoint$lostMask; }
    @Override public void mzcheckpoint$setLostMask(int mask) { mzcheckpoint$lostMask = mask; }
    @Override public int mzcheckpoint$getDeathPose() { return mzcheckpoint$deathPose; }
    @Override public void mzcheckpoint$setDeathPose(int pose) { mzcheckpoint$deathPose = pose; }
    @Override public int mzcheckpoint$getReactPart() { return mzcheckpoint$reactPart; }
    @Override public float mzcheckpoint$getReactEnv() { return mzcheckpoint$reactEnv; }
    @Override public void mzcheckpoint$setReact(int part, float env) { mzcheckpoint$reactPart = part; mzcheckpoint$reactEnv = env; }
}
