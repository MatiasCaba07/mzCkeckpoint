package com.mzcheckpoint.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mzcheckpoint.client.cinematic.GardenIntroClient;
import com.mzcheckpoint.client.cinematic.ReviveCinematic;

/**
 * Camera of the cinematics: whale scenes, Garden entry / exit and the return-by-death head movement.
 * "detached" is forced where the real player model must be drawn.
 */
@Mixin(Camera.class)
public abstract class CameraCinematicMixin {

    @ModifyVariable(method = "setup", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean mzcheckpoint$forceDetached(boolean detached) {
        return detached || GardenIntroClient.wantsDetached() || com.mzcheckpoint.client.cinematic.GardenExitClient.wantsDetached()
            || com.mzcheckpoint.client.cinematic.SceneClient.active() || com.mzcheckpoint.client.cinematic.WhaleIntroClient.active();     // detached = the first-person hand/arm is not drawn during any whale scene
    }

    @Inject(method = "setup", at = @At("TAIL"), remap = true)
    private void mzcheckpoint$cinematicCamera(Level level, Entity entity, boolean detached, boolean thirdPersonReverse,
                                              float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        double[] sc = new double[5];
        if (com.mzcheckpoint.client.cinematic.SceneClient.pose(mc, partialTick, sc)) {          // whale cinematics (scene scripts)
            CameraAccessor sa = (CameraAccessor) (Object) this;
            sa.mzcheckpoint$setPosition(sc[2], sc[3], sc[4]);
            sa.mzcheckpoint$setRotation((float) sc[0], (float) sc[1]);
            com.mzcheckpoint.client.cinematic.SceneClient.applyRoll(this);
            return;
        }
        double[] wi = new double[5];
        if (com.mzcheckpoint.client.cinematic.WhaleIntroClient.pose(mc, partialTick, wi)) {   // whale appearance: only the view turns
            CameraAccessor wa = (CameraAccessor) (Object) this;
            wa.mzcheckpoint$setPosition(wi[2], wi[3], wi[4]);
            wa.mzcheckpoint$setRotation((float) wi[0], (float) wi[1]);
            return;
        }
        if (GardenIntroClient.isActive()) {                       // Garden entry cinematic: first-person fall / wake / rise
            double[] gp = new double[3];
            float[] gr = new float[2];
            if (GardenIntroClient.cameraPose(mc, partialTick, gp, gr)) {
                CameraAccessor ga = (CameraAccessor) (Object) this;
                ga.mzcheckpoint$setPosition(gp[0], gp[1], gp[2]);
                ga.mzcheckpoint$setRotation(gr[0], gr[1]);
            }
            return;
        }
        if (com.mzcheckpoint.client.cinematic.GardenExitClient.isActive()) {   // Garden exit: the camera leaves the table behind
            double[] ep = new double[3];
            float[] er = new float[2];
            if (com.mzcheckpoint.client.cinematic.GardenExitClient.cameraPose(mc, partialTick, ep, er)) {
                CameraAccessor ea = (CameraAccessor) (Object) this;
                ea.mzcheckpoint$setPosition(ep[0], ep[1], ep[2]);
                ea.mzcheckpoint$setRotation(er[0], er[1]);
            }
            return;
        }
        float[] off = new float[2];
        if (ReviveCinematic.cameraOffset(off)) {                   // Return by Death: the head jerks up on arrival
            ((CameraAccessor) this).mzcheckpoint$setRotation(entity.getViewYRot(partialTick) + off[0], entity.getViewXRot(partialTick) + off[1]);
        }
    }
}
