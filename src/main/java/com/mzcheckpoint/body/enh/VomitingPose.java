/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class VomitingPose {
   private VomitingPose() {
   }

   public static double envelope(VomitingPoseSignal signal, long tick, double partial) {
      if (!signal.active(tick, partial)) {
         return 0.0;
      } else {
         double elapsed = signal.elapsed(tick, partial);
         return smooth(Math.min(elapsed / 6.0, (signal.durationTicks() - elapsed) / 8.0));
      }
   }

   public static VomitingPose.Motion sample(VomitingPoseSignal signal, long tick, double partial, double horizontalAmount, boolean unconscious) {
      double t = tick + Math.max(0.0, Math.min(1.0, Double.isFinite(partial) ? partial : 0.0));
      double elapsed = signal.elapsed(tick, partial);
      double envelope = 0.0;
      double pulse = 0.0;
      if (signal.active(tick, partial)) {
         envelope = envelope(signal, tick, partial);
         double cycle = Math.max(0.0, elapsed - 8.0) * 2.0 * Math.PI / (26.0 - 8.0 * signal.severity());
         double pulseEnvelope = smooth((signal.durationTicks() - elapsed - 8.0) / 4.0);
         pulse = Math.pow(Math.max(0.0, Math.sin(cycle)), 4.0) * envelope * pulseEnvelope * signal.severity();
      }

      double lying = Math.max(0.0, Math.min(1.0, Math.abs(horizontalAmount)));
      double brace = envelope * (0.75 + 0.25 * signal.severity()) * (1.0 - lying) * (unconscious ? 0 : 1);
      double bend = (envelope * (0.24 + 0.38 * signal.severity()) + 0.22 * pulse) * (1.0 - 0.9 * lying);
      if (unconscious) {
         bend *= 0.18;
      }

      double shaking = signal.tremor() * (unconscious ? 0.15 : 1.0) * (1.0 - 0.65 * lying);
      return new VomitingPose.Motion(
         bend,
         brace,
         pulse,
         Math.sin(t * 1.7) * 0.15 * shaking,
         Math.sin(t * 1.31 + 0.8) * 0.1 * shaking,
         Math.sin(t * 1.91) * 0.018 * shaking,
         signal.bloody()
      );
   }

   private static double smooth(double value) {
      double x = Math.max(0.0, Math.min(1.0, value));
      return x * x * (3.0 - 2.0 * x);
   }

   public static BodyRig.Joint[] apply(BodyRig.Joint[] base, boolean slim, VomitingPose.Motion motion) {
      if (base.length != 6) {
         throw new IllegalArgumentException("Six player joints required");
      } else {
         BodyRig.Joint[] out = (BodyRig.Joint[])base.clone();
         if (!motion.visible()) {
            return out;
         } else {
            BodyRig.Joint chest = base[4];
            BodyMesh.Point hip = chest.frame().apply(new BodyMesh.Point(0.0, 0.75, 0.0));
            BodyMesh.Frame turn = BodyMesh.Frame.identity().rotateZ(motion.shakeRoll()).rotateX(motion.bend());
            BodyMesh.Frame bend = BodyMesh.Frame.identity().translate(hip.x(), hip.y(), hip.z()).multiply(turn).translate(-hip.x(), -hip.y(), -hip.z());

            for (int index : new int[]{0, 1, 4, 5}) {
               BodyRig.Joint joint = base[index];
               BodyMesh.Point pivot = bend.apply(new BodyMesh.Point(joint.x() / 16.0, joint.y() / 16.0, joint.z() / 16.0));
               double rx = joint.rx();
               double ry = joint.ry();
               double rz = joint.rz();
               if (index == 0) {
                  rx = joint.rx() * (1.0 - 0.6 * motion.grip()) + 0.13 * motion.grip();
               }

               if (index == 1 || index == 5) {
                  double side = index == 1 ? 1.0 : -1.0;
                  double grip = motion.grip();
                  rx += (chest.rx() - 0.25 - joint.rx()) * grip;
                  ry *= 1.0 - grip;
                  rz += (side * (slim ? 0.54 : 0.59) - joint.rz()) * grip;
               }

               double[] rotation = turn.rotateZ(rz).rotateY(ry).rotateX(rx).elements();
               ry = Math.asin(Math.max(-1.0, Math.min(1.0, -rotation[8])));
               if (Math.abs(Math.cos(ry)) > 1.0E-8) {
                  rx = Math.atan2(rotation[9], rotation[10]);
                  rz = Math.atan2(rotation[4], rotation[0]);
               } else {
                  rx = 0.0;
                  rz = Math.atan2(-rotation[1], rotation[5]);
               }

               out[index] = new BodyRig.Joint(pivot.x() * 16.0 + motion.shakeX(), pivot.y() * 16.0, pivot.z() * 16.0 + motion.shakeZ(), rx, ry, rz);
            }

            return out;
         }
      }
   }

   public static VomitingPose.Mouth mouth(BodyRig.Joint[] joints, BodyMesh.Frame root) {
      BodyMesh.Frame head = root.multiply(joints[0].frame());
      BodyMesh.Point origin = head.apply(new BodyMesh.Point(0.0, -0.125, -0.2625));
      BodyMesh.Point forward = head.apply(new BodyMesh.Point(0.0, -0.125, -0.325)).subtract(origin);
      double length = Math.sqrt(forward.lengthSquared());
      return new VomitingPose.Mouth(origin, forward.scale(length > 1.0E-12 ? 1.0 / length : 0.0));
   }

   public record Motion(double bend, double grip, double retch, double shakeX, double shakeZ, double shakeRoll, boolean bloody) {
      public static final VomitingPose.Motion NONE = new VomitingPose.Motion(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, false);

      public boolean visible() {
         return this.bend != 0.0 || this.grip != 0.0 || this.shakeX != 0.0 || this.shakeZ != 0.0 || this.shakeRoll != 0.0;
      }
   }

   public record Mouth(BodyMesh.Point origin, BodyMesh.Point direction) {
   }
}
