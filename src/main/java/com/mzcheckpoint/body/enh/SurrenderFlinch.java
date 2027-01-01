/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SurrenderFlinch {
   public static final double LENGTH = 10.0;

   private SurrenderFlinch() {
   }

   public static double envelope(double since) {
      if (since >= 0.0 && !(since >= 10.0)) {
         double rise = since / 1.4;
         double fade = 1.0 - since / 10.0;
         return rise * Math.exp(1.0 - rise) * fade * fade;
      } else {
         return 0.0;
      }
   }

   public static SurrenderPose apply(SurrenderPose pose, double since, double side, double strength) {
      double e = envelope(since) * Math.max(0.0, Math.min(1.5, strength));
      if (pose != null && !(e < 1.0E-4)) {
         BodyRig.Joint body = pose.joint(4);
         double[] torso = SurrenderRig.rotation(body);
         BodyMesh.Point hip = new BodyMesh.Point(body.x(), body.y(), body.z()).add(SurrenderRig.apply(torso, new BodyMesh.Point(0.0, 12.0, 0.0)));
         double[] turn = SurrenderRig.mul(SurrenderRig.rotZ(side * 0.07 * e), SurrenderRig.rotX(0.075 * e));
         BodyRig.Joint[] joints = (BodyRig.Joint[])pose.joints().clone();

         for (int i : new int[]{0, 1, 4, 5}) {
            BodyRig.Joint j = joints[i];
            BodyMesh.Point pivot = hip.add(SurrenderRig.apply(turn, new BodyMesh.Point(j.x(), j.y(), j.z()).subtract(hip)));
            double[] r = SurrenderRig.mul(turn, SurrenderRig.rotation(j));
            if (i == 0) {
               r = SurrenderRig.mul(r, SurrenderRig.rotX(0.12 * e));
            }

            joints[i] = SurrenderRig.joint(pivot, r);
         }

         return pose.withJoints(joints);
      } else {
         return pose;
      }
   }
}
