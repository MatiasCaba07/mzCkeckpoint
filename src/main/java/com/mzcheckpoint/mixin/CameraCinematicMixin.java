package com.mzcheckpoint.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mzcheckpoint.client.cinematic.CameraRig;
import com.mzcheckpoint.client.cinematic.GardenIntroClient;
import com.mzcheckpoint.client.cinematic.ReviveCinematic;

/**
 * Takes over the camera during the revive scene.
 *
 * 1. The "detached" flag of Camera#setup is forced to true: that is what makes the renderer draw the REAL
 *    player model (skin, armour, held items, animations). Without it the player is skipped as in first person
 *    and the scene looks like a first-person camera floating around an empty spot.
 * 2. Wide impact shot -> push-in to the face (CameraRig), kept out of blocks.
 */
@Mixin(Camera.class)
public abstract class CameraCinematicMixin {

    @ModifyVariable(method = "setup", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean mzcheckpoint$forceDetached(boolean detached) {
        return detached || ReviveCinematic.wantsDetachedCamera() || com.mzcheckpoint.client.cinematic.SceneClient.active() || com.mzcheckpoint.client.cinematic.WhaleIntroClient.active();     // detached = the first-person hand/arm is not drawn during any whale scene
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
        float p = ReviveCinematic.sceneProgress();
        if (p < 0f) return;
        if (mc.player == null) return;

        Vec3 pos = mc.player.getPosition(partialTick);
        CameraRig.Cam c = new CameraRig.Cam();
        CameraRig.compute(p, pos.x, pos.y, pos.z, ReviveCinematic.sceneYaw(), mc.player.getEyeHeight(), c);

        // do not put the camera inside blocks: pull it in front of the first block between the target and it
        Vec3 target = new Vec3(c.tx, c.ty, c.tz);
        Vec3 want = new Vec3(c.x, c.y, c.z);
        try {
            var hit = level.clip(new ClipContext(target, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.MISS) {
                Vec3 dir = want.subtract(target);
                double len = dir.length();
                double hitLen = hit.getLocation().subtract(target).length();
                if (len > 1.0E-4) {
                    double use = Math.max(0.35, hitLen - 0.25);
                    want = target.add(dir.scale(Math.min(len, use) / len));
                }
            }
        } catch (Throwable ignored) { }
        c.x = want.x; c.y = want.y; c.z = want.z;

        CameraAccessor acc = (CameraAccessor) (Object) this;
        acc.mzcheckpoint$setPosition(c.x, c.y, c.z);
        acc.mzcheckpoint$setRotation(CameraRig.yawTo(c) + c.shakeYaw, CameraRig.pitchTo(c) + c.shakePitch);
    }
}
