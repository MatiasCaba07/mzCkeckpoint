package com.mzcheckpoint.client.body;

/** Added to LivingEntityRenderState by BodyRenderStateMixin: the lost-parts mask of the entity being drawn (0 = healthy). */
public interface BodyRenderAccess {
    int mzcheckpoint$getLostMask();
    void mzcheckpoint$setLostMask(int mask);
    /** Death pose of the body (DeathScene.POSE_*, 0 = none). */
    int mzcheckpoint$getDeathPose();
    void mzcheckpoint$setDeathPose(int pose);
}
