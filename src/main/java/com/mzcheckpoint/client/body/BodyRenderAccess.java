package com.mzcheckpoint.client.body;

/** Added to LivingEntityRenderState by BodyRenderStateMixin: the lost-parts mask of the entity being drawn (0 = healthy). */
public interface BodyRenderAccess {
    int mzcheckpoint$getLostMask();
    void mzcheckpoint$setLostMask(int mask);
    /** Death pose of the body (DeathScene.POSE_*, 0 = none). */
    int mzcheckpoint$getDeathPose();
    void mzcheckpoint$setDeathPose(int pose);
    /** Reaction to a limb just lost: the part ordinal (-1 = none) and the envelope 0..1 of the pose (see LimbReaction). */
    int mzcheckpoint$getReactPart();
    float mzcheckpoint$getReactEnv();
    void mzcheckpoint$setReact(int part, float env);
}
