package com.mzcheckpoint.mixin;

import com.mzcheckpoint.body.BodyMask;
import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.body.LimbReaction;
import com.mzcheckpoint.cinematic.DeathScene;
import com.mzcheckpoint.client.body.BodyEquipment;
import com.mzcheckpoint.client.body.BodyRenderAccess;
import com.mzcheckpoint.client.body.BodyRenderContext;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws lost limbs and the poses around them for EVERY humanoid model (player body, armor models, other mods' humanoids): lost arm / leg hidden, lost foot = short stump,
 * limp / balance, reaction to a fresh loss, death pose. Healthy entities are not touched: the early return costs nothing, and only parts this mixin itself changed are ever restored.
 * No @Shadow: the parts are read as the public fields of the target through a cast, so a field this version does not have is a compile error instead of a start-up crash.
 * Explicit descriptor on setupAnim (erasure of T extends HumanoidRenderState): a name-only target also matches the synthetic bridge, whose parameter type does not fit the handler.
 * Public fields CONFIRMED (NeoForge's AvatarRenderer patch reads `this.model.rightArm` / `leftArm` from another package; HumanoidModel patch uses `this.head`). Descriptor: HumanoidModel is
 * generic in its render state (patches show `HumanoidModel<T extends HumanoidRenderState>`), so the erasure is HumanoidRenderState; not read directly from the class. require = 0, counted by MixinProbe
 * (/cuerpodiag): 0 hits while a humanoid is on screen means it was not applied.
 */
@Mixin(HumanoidModel.class)
public abstract class BodyModelMixin {
    @Unique private boolean mzcheckpoint$hidRArm, mzcheckpoint$hidLArm, mzcheckpoint$hidRLeg, mzcheckpoint$hidLLeg;
    @Unique private boolean mzcheckpoint$cutRLeg, mzcheckpoint$cutLLeg;
    @Unique private boolean mzcheckpoint$swayed;
    @Unique private static final float[] mzcheckpoint$tmp = new float[LimbReaction.SIZE];

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"), require = 0)
    private void mzcheckpoint$lostLimbs(HumanoidRenderState state, CallbackInfo ci) {
        com.mzcheckpoint.diag.MixinProbe.hit(com.mzcheckpoint.diag.MixinProbe.Id.MODEL);
        BodyRenderAccess acc = state instanceof BodyRenderAccess a ? a : null;
        int m = acc != null ? acc.mzcheckpoint$getLostMask() : 0;
        int pose = acc != null ? acc.mzcheckpoint$getDeathPose() : 0;
        float env = acc != null && acc.mzcheckpoint$getReactPart() >= 0 ? acc.mzcheckpoint$getReactEnv() : 0f;
        BodyRenderContext.mask = m;
        if (m == 0 && pose == 0 && env <= 0f && !mzcheckpoint$swayed
                && !(mzcheckpoint$hidRArm || mzcheckpoint$hidLArm || mzcheckpoint$hidRLeg || mzcheckpoint$hidLLeg || mzcheckpoint$cutRLeg || mzcheckpoint$cutLLeg)) return;   // healthy and untouched
        @SuppressWarnings("unchecked")
        HumanoidModel<HumanoidRenderState> hm = (HumanoidModel<HumanoidRenderState>) (Object) this;
        if (m != 0) {                                                  // an item in the hand of a lost arm would float where the arm was
            if (BodyMask.has(m, BodyPart.ARM_R)) BodyEquipment.clearHandItem(state, true);
            if (BodyMask.has(m, BodyPart.ARM_L)) BodyEquipment.clearHandItem(state, false);
        }
        mzcheckpoint$hidRArm = mzcheckpoint$hide(hm.rightArm, BodyMask.has(m, BodyPart.ARM_R), mzcheckpoint$hidRArm);
        mzcheckpoint$hidLArm = mzcheckpoint$hide(hm.leftArm, BodyMask.has(m, BodyPart.ARM_L), mzcheckpoint$hidLArm);
        boolean legR = BodyMask.has(m, BodyPart.LEG_R), legL = BodyMask.has(m, BodyPart.LEG_L);
        mzcheckpoint$hidRLeg = mzcheckpoint$hide(hm.rightLeg, legR, mzcheckpoint$hidRLeg);
        mzcheckpoint$hidLLeg = mzcheckpoint$hide(hm.leftLeg, legL, mzcheckpoint$hidLLeg);
        mzcheckpoint$cutRLeg = mzcheckpoint$stump(hm.rightLeg, !legR && BodyMask.has(m, BodyPart.FOOT_R), mzcheckpoint$cutRLeg);
        mzcheckpoint$cutLLeg = mzcheckpoint$stump(hm.leftLeg, !legL && BodyMask.has(m, BodyPart.FOOT_L), mzcheckpoint$cutLLeg);
        if (pose != 0) mzcheckpoint$deathPose(hm, pose, m);
        else { mzcheckpoint$balance(hm, state, m); if (env > 0f) mzcheckpoint$react(hm, acc.mzcheckpoint$getReactPart(), env, m); }
    }

    /** Hides when lost; shows again only if this mixin was the one that hid it. Returns the new "hidden by us" flag. */
    @Unique
    private static boolean mzcheckpoint$hide(ModelPart part, boolean lost, boolean hiddenByUs) {
        if (lost) { part.visible = false; return true; }
        if (hiddenByUs) part.visible = true;
        return false;
    }

    /** Lost foot: the leg is drawn two thirds long (the foot is a third of the leg) and swings less. Returns the new "cut by us" flag. */
    @Unique
    private static boolean mzcheckpoint$stump(ModelPart leg, boolean footLost, boolean cutByUs) {
        if (footLost) { leg.yScale = 0.67F; leg.xRot *= 0.4F; return true; }
        if (cutByUs) leg.yScale = 1.0F;
        return false;
    }

    /** Pose of a dying body (same for every viewer). Only parts that still exist are posed: a lost arm or leg is hidden and never touched. */
    @Unique
    private static void mzcheckpoint$deathPose(HumanoidModel<?> hm, int pose, int m) {
        float[] o = mzcheckpoint$tmp;
        if (!BodyMask.has(m, BodyPart.ARM_R)) { DeathScene.arm(pose, false, o); hm.rightArm.xRot = o[0]; hm.rightArm.zRot = o[1]; }
        if (!BodyMask.has(m, BodyPart.ARM_L)) { DeathScene.arm(pose, true, o); hm.leftArm.xRot = o[0]; hm.leftArm.zRot = o[1]; }
        if (!BodyMask.has(m, BodyPart.LEG_R)) { DeathScene.leg(pose, false, o); hm.rightLeg.xRot = o[0]; hm.rightLeg.zRot = o[1]; }
        if (!BodyMask.has(m, BodyPart.LEG_L)) { DeathScene.leg(pose, true, o); hm.leftLeg.xRot = o[0]; hm.leftLeg.zRot = o[1]; }
    }

    /**
     * Gait with missing limbs: with a lost leg or foot the torso sways to the rhythm of the server's limp (24-tick period, see BodyService), with a lost
     * arm it leans a little to that side, and the arms that are left open outwards to balance. Absolute torso value, undone as soon as the player is whole.
     */
    @Unique
    private void mzcheckpoint$balance(HumanoidModel<?> hm, HumanoidRenderState state, int m) {
        boolean legLost = BodyMask.has(m, BodyPart.LEG_L) || BodyMask.has(m, BodyPart.LEG_R) || BodyMask.has(m, BodyPart.FOOT_L) || BodyMask.has(m, BodyPart.FOOT_R);
        boolean armR = BodyMask.has(m, BodyPart.ARM_R), armL = BodyMask.has(m, BodyPart.ARM_L);
        if (!legLost && !armR && !armL) { if (mzcheckpoint$swayed) { hm.body.zRot = 0f; mzcheckpoint$swayed = false; } return; }
        float sway = legLost ? 0.07f * (float) Math.sin(state.ageInTicks * (2 * Math.PI / 24.0)) : 0f;
        float lean = (armR ? 0.05f : 0f) - (armL ? 0.05f : 0f);
        hm.body.zRot = sway + lean;
        mzcheckpoint$swayed = true;
        if (legLost) {
            if (!armR) hm.rightArm.zRot += 0.18f;
            if (!armL) hm.leftArm.zRot -= 0.18f;
        }
    }

    /** Reaction to a limb that has just come off (LimbReaction). Touches only parts that still exist. */
    @Unique
    private static void mzcheckpoint$react(HumanoidModel<?> hm, int part, float env, int m) {
        BodyPart lost = BodyPart.values()[Math.floorMod(part, BodyPart.values().length)];
        float[] o = mzcheckpoint$tmp;
        LimbReaction.compute(lost, env, o);
        hm.body.xRot += o[LimbReaction.BODY_X];
        hm.head.xRot += o[LimbReaction.HEAD_X];
        hm.head.zRot += o[LimbReaction.HEAD_Z];
        hm.body.zRot += o[LimbReaction.BODY_Z];
        boolean armR = !BodyMask.has(m, BodyPart.ARM_R), armL = !BodyMask.has(m, BodyPart.ARM_L);
        if (lost.isArm()) {                                            // the arm that is left clutches across the chest (inward = towards the body's middle)
            if (armR) { hm.rightArm.xRot = o[LimbReaction.ARM_X]; hm.rightArm.zRot -= o[LimbReaction.ARM_IN]; }
            if (armL) { hm.leftArm.xRot = o[LimbReaction.ARM_X]; hm.leftArm.zRot += o[LimbReaction.ARM_IN]; }
        } else {                                                       // balance: arms open, the standing leg lifts
            if (armR) hm.rightArm.zRot += o[LimbReaction.ARM_OUT];
            if (armL) hm.leftArm.zRot -= o[LimbReaction.ARM_OUT];
            if (!BodyMask.has(m, BodyPart.LEG_R) && !BodyMask.has(m, BodyPart.FOOT_R)) hm.rightLeg.xRot += o[LimbReaction.LEG_X];
            else if (!BodyMask.has(m, BodyPart.LEG_L) && !BodyMask.has(m, BodyPart.FOOT_L)) hm.leftLeg.xRot += o[LimbReaction.LEG_X];
        }
    }
}
