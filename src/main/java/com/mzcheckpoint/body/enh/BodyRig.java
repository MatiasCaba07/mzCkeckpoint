/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.List;

public final class BodyRig {
   public static final double SCALE = 0.9375;
   public static final double MODEL_ORIGIN = 1.501;

   public static BodyMesh.Frame renderFrame(double tilt, double yaw, double phase, double weight, boolean unconscious) {
      double prone = Math.max(0.0, -tilt);
      double supine = Math.max(0.0, tilt);
      double sway = unconscious ? 0.0 : Math.sin(phase * 0.6662) * Math.min(1.0, weight) * prone * prone * 0.035;
      return BodyMesh.Frame.identity()
         .rotateY(Math.PI - yaw)
         .rotateZ(sway)
         .rotateX(tilt * Math.PI / 2.0)
         .translate(0.0, -1.05 * prone - 0.9375 * supine, 0.27 * prone - 0.25 * supine);
   }

   public static BodyMesh.Frame modelFrame(BodyMesh.Frame render) {
      return render.scale(-0.9375, -0.9375, 0.9375).translate(0.0, -1.501, 0.0);
   }

   public static BodyMesh.Frame groundedRender(double tilt, double yaw, double phase, double weight, boolean unconscious, BodyRig.Joint[] joints, boolean slim) {
      BodyMesh.Frame render = renderFrame(tilt, yaw, phase, weight, unconscious);
      BodyMesh.Frame root = modelFrame(render);
      double minimum = root.multiply(joints[0].frame()).minimumY(-0.25, -0.5, -0.25, 0.25, 0.0, 0.25);
      minimum = Math.min(minimum, root.multiply(joints[1].frame()).minimumY(-0.0625, -0.125, -0.125, (slim ? 2.0 : 3.0) / 16.0, 0.625, 0.125));
      minimum = Math.min(minimum, root.multiply(joints[5].frame()).minimumY((slim ? -2.0 : -3.0) / 16.0, -0.125, -0.125, 0.0625, 0.625, 0.125));

      for (int leg : new int[]{2, 3}) {
         minimum = Math.min(minimum, root.multiply(joints[leg].frame()).minimumY(-0.125, 0.0, -0.125, 0.125, 0.75, 0.125));
      }

      minimum = Math.min(minimum, root.multiply(joints[4].frame()).minimumY(-0.25, 0.0, -0.125, 0.25, 0.75, 0.125));
      return BodyMesh.Frame.identity().translate(0.0, -minimum, 0.0).multiply(render);
   }

   public static BodyMesh.Frame root(BodyRig.Posture posture, double yaw) {
      BodyMesh.Frame f = BodyMesh.Frame.identity().rotateY(Math.PI - yaw);
      if (posture == BodyRig.Posture.SUPINE) {
         f = f.rotateX(Math.PI / 2).translate(0.0, -0.9375, -0.25);
      }

      if (posture == BodyRig.Posture.PRONE) {
         f = f.rotateX(-Math.PI / 2).translate(0.0, -1.05, 0.27);
      }

      return f.scale(-0.9375, -0.9375, 0.9375).translate(0.0, -1.501, 0.0);
   }

   public static BodyRig.Joint[] neutral(boolean slim) {
      return new BodyRig.Joint[]{
         new BodyRig.Joint(0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
         new BodyRig.Joint(5.0, slim ? 2.5 : 2.0, 0.0, 0.0, 0.0, 0.0),
         new BodyRig.Joint(1.9, 12.0, 0.0, 0.0, 0.0, 0.0),
         new BodyRig.Joint(-1.9, 12.0, 0.0, 0.0, 0.0, 0.0),
         new BodyRig.Joint(0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
         new BodyRig.Joint(-5.0, slim ? 2.5 : 2.0, 0.0, 0.0, 0.0, 0.0)
      };
   }

   public static BodyMesh mesh(BodyMesh.Frame root, BodyRig.Joint[] bones, boolean slim) {
      BodyMesh.Frame[] frames = new BodyMesh.Frame[6];

      for (int i = 0; i < 6; i++) {
         frames[i] = root.multiply(bones[i].frame());
      }

      return mesh(frames, slim);
   }

   public static BodyMesh mesh(BodyMesh.Frame[] frames, boolean slim) {
      List<BodyMesh.Box> out = new ArrayList<>();
      out.add(box(0, frames[0], -4.0, -8.0, -4.0, 4.0, 0.0, 4.0));
      out.add(box(1, frames[1], -1.0, -2.0, -2.0, slim ? 2.0 : 3.0, 10.0, 2.0));
      out.add(box(2, frames[2], -2.0, 0.0, -2.0, 2.0, 8.0, 2.0));
      out.add(box(3, frames[2], -2.0, 8.0, -2.0, 2.0, 12.0, 2.0));
      out.add(box(4, frames[4], -4.0, 0.0, -2.0, 4.0, 12.0, 2.0));
      out.add(box(5, frames[5], slim ? -2.0 : -3.0, -2.0, -2.0, 1.0, 10.0, 2.0));
      out.add(box(6, frames[3], -2.0, 0.0, -2.0, 2.0, 8.0, 2.0));
      out.add(box(7, frames[3], -2.0, 8.0, -2.0, 2.0, 12.0, 2.0));
      return new BodyMesh(out);
   }

   private static BodyMesh.Box box(int part, BodyMesh.Frame frame, double x, double y, double z, double X, double Y, double Z) {
      return new BodyMesh.Box(part, frame, new BodyMesh.Point(x / 16.0, y / 16.0, z / 16.0), new BodyMesh.Point(X / 16.0, Y / 16.0, Z / 16.0));
   }

   public static BodyRig.Joint[] pose(
      BodyRig.Posture posture, boolean slim, double phase, double weight, double headYaw, double pitch, int support, boolean unconscious
   ) {
      BodyRig.Joint[] joints = neutral(slim);
      if (posture == BodyRig.Posture.SUPINE) {
         joints[0] = new BodyRig.Joint(0.0, 0.0, 0.0, 0.0, headYaw * 0.15, 0.0);
         joints[1] = new BodyRig.Joint(5.0, slim ? 2.5 : 2.0, 0.0, 0.0, 0.0, -0.1);
         joints[5] = new BodyRig.Joint(-5.0, slim ? 2.5 : 2.0, 0.0, 0.0, 0.0, 0.1);
         joints[2] = new BodyRig.Joint(1.9, 12.0, 0.0, 0.0, 0.0, -0.025);
         joints[3] = new BodyRig.Joint(-1.9, 12.0, 0.0, 0.0, 0.0, 0.025);
         return joints;
      } else if (posture == BodyRig.Posture.PRONE) {
         if (unconscious) {
            joints[0] = new BodyRig.Joint(0.0, 0.0, -2.4, -Math.PI / 2, headYaw * 0.3, 0.0);
            return joints;
         } else {
            double moving = Math.min(1.0, Math.max(0.0, weight));
            double stroke = Math.sin(phase * 0.6662) * moving;
            double left = Math.sin(phase * 0.6662);
            double right = -left;
            joints[0] = new BodyRig.Joint(0.0, 0.0, -2.8, (-Math.PI / 2) + 0.035 * stroke, headYaw * 0.35, -0.025 * stroke);
            joints[4] = new BodyRig.Joint(0.0, 0.0, 0.0, 0.015 * stroke, 0.0, 0.025 * stroke);
            joints[1] = new BodyRig.Joint(5.0, (slim ? 2.5 : 2.0) + 2.0 * stroke, 0.8 + Math.max(0.0, left) * moving, Math.PI, 0.0, 0.38 + 0.38 * stroke);
            joints[5] = new BodyRig.Joint(-5.0, (slim ? 2.5 : 2.0) - 2.0 * stroke, 0.8 + Math.max(0.0, right) * moving, Math.PI, 0.0, -0.38 + 0.38 * stroke);
            joints[2] = new BodyRig.Joint(1.9, 12.0, 0.0, 0.025 + 0.1 * Math.max(0.0, -stroke), 0.0, -0.04 - 0.05 * stroke);
            joints[3] = new BodyRig.Joint(-1.9, 12.0, 0.0, 0.025 + 0.1 * Math.max(0.0, stroke), 0.0, 0.04 - 0.05 * stroke);
            return joints;
         }
      } else {
         double walk = Math.cos(phase * 0.6662) * Math.min(1.0, weight);
         double other = Math.cos(phase * 0.6662 + Math.PI) * Math.min(1.0, weight);
         joints[0] = new BodyRig.Joint(0.0, 0.0, 0.0, pitch, headYaw, 0.0);
         joints[1] = new BodyRig.Joint(5.0, slim ? 2.5 : 2.0, 0.0, walk, 0.0, -0.035);
         joints[5] = new BodyRig.Joint(-5.0, slim ? 2.5 : 2.0, 0.0, other, 0.0, 0.035);
         joints[2] = new BodyRig.Joint(1.9, 12.0, 0.0, other * 1.4, 0.0, 0.0);
         joints[3] = new BodyRig.Joint(-1.9, 12.0, 0.0, walk * 1.4, 0.0, 0.0);
         if (posture == BodyRig.Posture.CROUCH) {
            joints[0] = new BodyRig.Joint(0.0, 4.2, 0.0, pitch, headYaw, 0.0);
            joints[4] = new BodyRig.Joint(0.0, 3.2, 0.0, 0.5, 0.0, 0.0);
            joints[1] = new BodyRig.Joint(5.0, 5.2, 0.0, walk + 0.4, 0.0, -0.035);
            joints[5] = new BodyRig.Joint(-5.0, 5.2, 0.0, other + 0.4, 0.0, 0.035);
            joints[2] = new BodyRig.Joint(1.9, 12.2, 4.0, other * 1.4, 0.0, 0.0);
            joints[3] = new BodyRig.Joint(-1.9, 12.2, 4.0, walk * 1.4, 0.0, 0.0);
         }

         LowerBodySupport.Kind bearing = LowerBodySupport.classify(support);
         if (bearing == LowerBodySupport.Kind.LIMP || bearing == LowerBodySupport.Kind.UNSTABLE) {
            int injured = (support & 5) != 0 ? 2 : 3;
            int healthy = injured == 2 ? 3 : 2;
            BodyRig.Joint j = joints[injured];
            BodyRig.Joint h = joints[healthy];
            double bend = bearing == LowerBodySupport.Kind.UNSTABLE ? 0.45 + j.rx() * 0.1 : j.rx() * 0.35;
            joints[injured] = new BodyRig.Joint(j.x(), j.y(), j.z(), bend, j.ry(), injured == 2 ? -0.05 : 0.05);
            joints[healthy] = new BodyRig.Joint(h.x(), h.y(), h.z(), h.rx() * 0.6, h.ry(), h.rz());
         }

         return joints;
      }
   }

   public static BodyRig.Joint[] motionPose(
      boolean slim, double phase, double weight, double headYaw, double pitch, int support, boolean unconscious, double tilt, boolean rising
   ) {
      return motionPose(BodyRig.Posture.UPRIGHT, slim, phase, weight, headYaw, pitch, support, unconscious, tilt, rising);
   }

   public static BodyRig.Joint[] motionPose(
      BodyRig.Posture vertical,
      boolean slim,
      double phase,
      double weight,
      double headYaw,
      double pitch,
      int support,
      boolean unconscious,
      double tilt,
      boolean rising
   ) {
      if (vertical != BodyRig.Posture.UPRIGHT && vertical != BodyRig.Posture.CROUCH) {
         throw new IllegalArgumentException("Vertical posture required");
      } else {
         return motionPose(vertical == BodyRig.Posture.CROUCH ? 1.0 : 0.0, slim, phase, weight, headYaw, pitch, support, unconscious, tilt, rising);
      }
   }

   public static BodyRig.Joint[] verticalPose(double crouch, boolean slim, double phase, double weight, double headYaw, double pitch, int support) {
      double amount = unit(crouch);
      BodyRig.Joint[] upright = pose(BodyRig.Posture.UPRIGHT, slim, phase, weight, headYaw, pitch, support, false);
      if (amount == 0.0) {
         return upright;
      } else {
         BodyRig.Joint[] crouched = pose(BodyRig.Posture.CROUCH, slim, phase, weight, headYaw, pitch, support, false);
         if (amount == 1.0) {
            return crouched;
         } else {
            for (int i = 0; i < 6; i++) {
               upright[i] = blend(upright[i], crouched[i], amount);
            }

            return upright;
         }
      }
   }

   public static BodyRig.Joint[] motionPose(
      double crouch, boolean slim, double phase, double weight, double headYaw, double pitch, int support, boolean unconscious, double tilt, boolean rising
   ) {
      return motionPose(
         verticalPose(crouch, slim, phase, weight, headYaw, pitch, support), slim, phase, weight, headYaw, pitch, support, unconscious, tilt, rising
      );
   }

   public static BodyRig.Joint[] motionPose(
      BodyRig.Joint[] upright,
      boolean slim,
      double phase,
      double weight,
      double headYaw,
      double pitch,
      int support,
      boolean unconscious,
      double tilt,
      boolean rising
   ) {
      if (upright.length != 6) {
         throw new IllegalArgumentException("Six player joints required");
      } else {
         BodyRig.Joint[] lying = pose(tilt > 0.0 ? BodyRig.Posture.SUPINE : BodyRig.Posture.PRONE, slim, phase, weight, headYaw, pitch, support, unconscious);
         double amount = Math.min(1.0, Math.abs(tilt));
         BodyRig.Joint[] out = new BodyRig.Joint[6];

         for (int i = 0; i < 6; i++) {
            out[i] = blend(upright[i], lying[i], amount);
         }

         double brace = Math.sin(Math.PI * amount);
         if (amount > 0.0 && amount < 1.0) {
            for (int i : new int[]{1, 5}) {
               BodyRig.Joint j = out[i];
               double side = i == 1 ? 1.0 : -1.0;
               double arm = j.rx() + (tilt < 0.0 ? -0.65 : 0.35) * brace;
               out[i] = new BodyRig.Joint(j.x(), j.y(), j.z() + brace, arm, j.ry(), j.rz() + side * 0.18 * brace);
            }

            for (int i : new int[]{2, 3}) {
               BodyRig.Joint j = out[i];
               out[i] = new BodyRig.Joint(j.x(), j.y(), j.z(), j.rx() + brace * 0.4, j.ry(), j.rz());
            }

            BodyRig.Joint head = out[0];
            out[0] = new BodyRig.Joint(head.x(), head.y(), head.z(), head.rx() - 0.12 * brace, head.ry(), head.rz());
         }

         return out;
      }
   }

   public static BodyMesh.Frame verticalRender(double crouch, double yaw) {
      return BodyMesh.Frame.identity().translate(0.0, -0.125 * unit(crouch), 0.0).rotateY(Math.PI - yaw);
   }

   public static BodyMesh.Frame motionRender(
      double tilt, double yaw, double phase, double weight, boolean unconscious, BodyRig.Joint[] joints, boolean slim, BodyRig.Joint[] vertical, double crouch
   ) {
      BodyMesh.Frame render = groundedRender(tilt, yaw, phase, weight, unconscious, joints, slim);
      BodyMesh.Frame end = groundedRender(0.0, yaw, phase, weight, false, vertical, slim);
      double t = 1.0 - Math.min(1.0, Math.abs(tilt));
      double blend = t * t * t * (10.0 + t * (-15.0 + 6.0 * t));
      double shift = (verticalRender(crouch, yaw).elements()[7] - end.elements()[7]) * blend;
      return BodyMesh.Frame.identity().translate(0.0, shift, 0.0).multiply(render);
   }

   private static double unit(double value) {
      return Double.isFinite(value) ? Math.max(0.0, Math.min(1.0, value)) : 0.0;
   }

   private static BodyRig.Joint blend(BodyRig.Joint a, BodyRig.Joint b, double t) {
      return new BodyRig.Joint(
         a.x() + (b.x() - a.x()) * t,
         a.y() + (b.y() - a.y()) * t,
         a.z() + (b.z() - a.z()) * t,
         a.rx() + (b.rx() - a.rx()) * t,
         a.ry() + (b.ry() - a.ry()) * t,
         a.rz() + (b.rz() - a.rz()) * t
      );
   }

   public record Joint(double x, double y, double z, double rx, double ry, double rz) {
      public BodyMesh.Frame frame() {
         return BodyMesh.Frame.identity().translate(this.x / 16.0, this.y / 16.0, this.z / 16.0).rotateZ(this.rz).rotateY(this.ry).rotateX(this.rx);
      }
   }

   public static enum Posture {
      UPRIGHT,
      CROUCH,
      PRONE,
      SUPINE;
   }
}
