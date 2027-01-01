/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class RagdollStance {
   public static final SurrenderPose.Root GROUND = new SurrenderPose.Root(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, true);
   public static final SurrenderPose.Camera CAMERA = new SurrenderPose.Camera(3.6, 0.55, 0.5, 0.0, 0.9, 0.0);

   private RagdollStance() {
   }

   public static SurrenderPose of(RagdollStance.Kind kind, boolean slim, double phase, double weight, double headYaw, double pitch) {
      double yaw = Double.isFinite(headYaw) ? Math.max(-Math.PI / 2, Math.min(Math.PI / 2, headYaw)) : 0.0;
      double look = Double.isFinite(pitch) ? Math.max(-Math.PI / 2, Math.min(Math.PI / 2, pitch)) : 0.0;
      double p = Double.isFinite(phase) ? phase : 0.0;
      double w = Double.isFinite(weight) ? Math.max(0.0, Math.min(1.0, weight)) : 0.0;
      RagdollStance.Kind k = kind == null ? RagdollStance.Kind.STAND : kind;

      return switch (k) {
         case CROUCH -> pose(BodyRig.pose(BodyRig.Posture.CROUCH, slim, p, w, yaw, look, 0, false), GROUND);
         case CRAWL, SWIM -> pose(BodyRig.pose(BodyRig.Posture.PRONE, slim, p, w, yaw, look, 0, false), SurrenderPose.Root.PRONE);
         case FLY -> fly(slim, yaw);
         case SLEEP, SUPINE -> pose(
            BodyRig.pose(BodyRig.Posture.SUPINE, slim, 0.0, 0.0, yaw, 0.0, 0, k == RagdollStance.Kind.SUPINE), SurrenderPose.Root.SUPINE
         );
         case SIT -> sit(slim, yaw, look);
         case PRONE -> pose(BodyRig.pose(BodyRig.Posture.PRONE, slim, 0.0, 0.0, yaw, 0.0, 0, true), SurrenderPose.Root.PRONE);
         default -> pose(BodyRig.pose(BodyRig.Posture.UPRIGHT, slim, p, w, yaw, look, 0, false), GROUND);
      };
   }

   public static SurrenderPose pose(BodyRig.Joint[] joints, SurrenderPose.Root root) {
      return new SurrenderPose(joints, root, SurrenderPose.Grip.NATIVE, SurrenderPose.Grip.NATIVE, CAMERA);
   }

   static SurrenderPose fly(boolean slim, double headYaw) {
      BodyRig.Joint[] j = BodyRig.neutral(slim);
      double shoulder = slim ? 2.5 : 2.0;
      j[0] = new BodyRig.Joint(0.0, 0.0, 0.0, -Math.PI / 4, headYaw * 0.4, 0.0);
      j[1] = new BodyRig.Joint(5.0, shoulder, 0.0, 0.0, 0.0, -0.26);
      j[5] = new BodyRig.Joint(-5.0, shoulder, 0.0, 0.0, 0.0, 0.26);
      j[2] = new BodyRig.Joint(1.9, 12.0, 0.0, 0.05, 0.0, -0.04);
      j[3] = new BodyRig.Joint(-1.9, 12.0, 0.0, 0.05, 0.0, 0.04);
      return pose(j, SurrenderPose.Root.PRONE);
   }

   static SurrenderPose sit(boolean slim, double headYaw, double pitch) {
      BodyRig.Joint[] j = BodyRig.pose(BodyRig.Posture.UPRIGHT, slim, 0.0, 0.0, headYaw, pitch, 0, false);
      double shoulder = slim ? 2.5 : 2.0;
      j[1] = new BodyRig.Joint(5.0, shoulder, 0.0, -Math.PI / 5, 0.0, -0.035);
      j[5] = new BodyRig.Joint(-5.0, shoulder, 0.0, -Math.PI / 5, 0.0, 0.035);
      j[2] = new BodyRig.Joint(1.9, 12.0, 0.0, -1.4137, -Math.PI / 10, -0.07);
      j[3] = new BodyRig.Joint(-1.9, 12.0, 0.0, -1.4137, Math.PI / 10, 0.07);
      return pose(j, GROUND);
   }

   public static enum Kind {
      STAND,
      CROUCH,
      CRAWL,
      SWIM,
      FLY,
      SLEEP,
      SIT,
      PRONE,
      SUPINE;
   }
}
