package com.mzcheckpoint.client.spirit;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** What the spirit animations need to know each frame. */
public final class SpiritRenderState extends LivingEntityRenderState {
    public boolean moving, grounded, sitting;
    public final AnimationState running = new AnimationState();
}
