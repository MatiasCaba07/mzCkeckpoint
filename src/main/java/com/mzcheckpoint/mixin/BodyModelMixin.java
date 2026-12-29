package com.mzcheckpoint.mixin;

import com.mzcheckpoint.body.BodyMask;
import com.mzcheckpoint.body.BodyPart;
import com.mzcheckpoint.cinematic.DeathScene;
import com.mzcheckpoint.client.body.BodyEquipment;
import com.mzcheckpoint.client.body.BodyRenderAccess;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws lost limbs: a lost arm or leg is hidden (its sleeve, pants and armor with it: armor models are HumanoidModels fed with the same state), a lost foot
 * shortens the leg to a stump and damps its swing (limp). Only the parts this mixin itself changed are ever restored, so healthy players, other mods and
 * the shared model instance are not affected. UNVERIFIED: HumanoidModel#setupAnim(HumanoidRenderState) and the public part fields; require = 0.
 */
@Mixin(HumanoidModel.class)
public abstract class BodyModelMixin {
    @Shadow public ModelPart rightArm;
    @Shadow public ModelPart leftArm;
    @Shadow public ModelPart rightLeg;
    @Shadow public ModelPart leftLeg;
    @Shadow public ModelPart body;
    @Unique private boolean mzcheckpoint$swayed;
    @Unique private static final float[] mzcheckpoint$tmp = new float[2];

    @Unique private boolean mzcheckpoint$hidRArm, mzcheckpoint$hidLArm, mzcheckpoint$hidRLeg, mzcheckpoint$hidLLeg;
    @Unique private boolean mzcheckpoint$cutRLeg, mzcheckpoint$cutLLeg;

    @Inject(method = "setupAnim", at = @At("TAIL"), require = 0)
    private void mzcheckpoint$lostLimbs(HumanoidRenderState state, CallbackInfo ci) {
        int m = state instanceof BodyRenderAccess a ? a.mzcheckpoint$getLostMask() : 0;
        int pose = state instanceof BodyRenderAccess a2 ? a2.mzcheckpoint$getDeathPose() : 0;
        if (m != 0) {                                                  // an item in the hand of a lost arm would float where the arm was
            if (BodyMask.has(m, BodyPart.ARM_R)) BodyEquipment.clearHandItem(state, true);
            if (BodyMask.has(m, BodyPart.ARM_L)) BodyEquipment.clearHandItem(state, false);
        }
        if (m == 0 && pose == 0 && !mzcheckpoint$swayed && !(mzcheckpoint$hidRArm || mzcheckpoint$hidLArm || mzcheckpoint$hidRLeg || mzcheckpoint$hidLLeg || mzcheckpoint$cutRLeg || mzcheckpoint$cutLLeg)) return;   // healthy and untouched: nothing to do
        mzcheckpoint$hidRArm = mzcheckpoint$hide(rightArm, BodyMask.has(m, BodyPart.ARM_R), mzcheckpoint$hidRArm);
        mzcheckpoint$hidLArm = mzcheckpoint$hide(leftArm, BodyMask.has(m, BodyPart.ARM_L), mzcheckpoint$hidLArm);
        boolean legR = BodyMask.has(m, BodyPart.LEG_R), legL = BodyMask.has(m, BodyPart.LEG_L);
        mzcheckpoint$hidRLeg = mzcheckpoint$hide(rightLeg, legR, mzcheckpoint$hidRLeg);
        mzcheckpoint$hidLLeg = mzcheckpoint$hide(leftLeg, legL, mzcheckpoint$hidLLeg);
        mzcheckpoint$cutRLeg = mzcheckpoint$stump(rightLeg, !legR && BodyMask.has(m, BodyPart.FOOT_R), mzcheckpoint$cutRLeg);
        mzcheckpoint$cutLLeg = mzcheckpoint$stump(leftLeg, !legL && BodyMask.has(m, BodyPart.FOOT_L), mzcheckpoint$cutLLeg);
        if (pose != 0) mzcheckpoint$deathPose(pose, m);
        else mzcheckpoint$balance(state, m);
    }

    /** Pose of a dying body (same for every viewer). Only parts that still exist are posed: a lost arm or leg is hidden and never touched. */
    @Unique
    private void mzcheckpoint$deathPose(int pose, int m) {
        float[] o = mzcheckpoint$tmp;
        if (!BodyMask.has(m, BodyPart.ARM_R)) { DeathScene.arm(pose, false, o); rightArm.xRot = o[0]; rightArm.zRot = o[1]; }
        if (!BodyMask.has(m, BodyPart.ARM_L)) { DeathScene.arm(pose, true, o); leftArm.xRot = o[0]; leftArm.zRot = o[1]; }
        if (!BodyMask.has(m, BodyPart.LEG_R)) { DeathScene.leg(pose, false, o); rightLeg.xRot = o[0]; rightLeg.zRot = o[1]; }
        if (!BodyMask.has(m, BodyPart.LEG_L)) { DeathScene.leg(pose, true, o); leftLeg.xRot = o[0]; leftLeg.zRot = o[1]; }
    }

    /**
     * Gait with missing limbs: with a lost leg or foot the torso sways to the rhythm of the server's limp (24-tick period, see BodyService), with a lost
     * arm it leans a little to that side, and the arm that is left opens outwards to balance. Absolute values, undone as soon as the player is whole.
     */
    @Unique
    private void mzcheckpoint$balance(HumanoidRenderState state, int m) {
        boolean legLost = BodyMask.has(m, BodyPart.LEG_L) || BodyMask.has(m, BodyPart.LEG_R) || BodyMask.has(m, BodyPart.FOOT_L) || BodyMask.has(m, BodyPart.FOOT_R);
        boolean armR = BodyMask.has(m, BodyPart.ARM_R), armL = BodyMask.has(m, BodyPart.ARM_L);
        if (!legLost && !armR && !armL) { if (mzcheckpoint$swayed) { body.zRot = 0f; mzcheckpoint$swayed = false; } return; }
        float sway = legLost ? 0.07f * (float) Math.sin(state.ageInTicks * (2 * Math.PI / 24.0)) : 0f;
        float lean = (armR ? 0.05f : 0f) - (armL ? 0.05f : 0f);
        body.zRot = sway + lean;
        mzcheckpoint$swayed = true;
        if (legLost) {                                                 // the remaining arms open outwards to balance
            if (!armR) rightArm.zRot += 0.18f;
            if (!armL) leftArm.zRot -= 0.18f;
        }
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
}
