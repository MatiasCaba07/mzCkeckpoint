/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public final class SurrenderCollapse {
   public static final int TICKS = 20;
   public static final int COLLAPSE = 26;
   public static final int CARRY = 3;
   public static final double SAFE_TURN = 2.5;
   private static final Map<String, Double> LIMITS = Collections.synchronizedMap(new LinkedHashMap<String, Double>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, Double> eldest) {
         return this.size() > 256;
      }
   });

   private SurrenderCollapse() {
   }

   public static SurrenderPose rest(SurrenderSetup setup) {
      boolean slim = setup.slim();

      return switch (setup.posture()) {
         case PRONE -> new SurrenderPose(BodyRig.pose(BodyRig.Posture.PRONE, slim, 0.0, 0.0, 0.0, 0.0, 0, false), SurrenderPose.Root.PRONE);
         case SUPINE -> new SurrenderPose(BodyRig.pose(BodyRig.Posture.SUPINE, slim, 0.0, 0.0, 0.0, 0.0, 0, false), SurrenderPose.Root.SUPINE);
         default -> SurrenderPose.standing(slim);
      };
   }

   public static double crouch(SurrenderSetup setup) {
      SurrenderSetup.Posture posture = setup.posture();
      return !setup.lying() && posture != SurrenderSetup.Posture.SWIM && posture != SurrenderSetup.Posture.CLIMB
         ? SurrenderCurves.clamp((1.95 - setup.headroom()) / 0.32)
         : 0.0;
   }

   public static SurrenderRig.Body crouch(SurrenderRig.Body b, double amount) {
      return b.spine(0.65 * amount, 0.0, 0.0).head(-0.55 * amount, 0.0, 0.0).hip(0.0, 5.5 * amount, 0.0);
   }

   public static SurrenderPose crouched(SurrenderSetup setup) {
      double k = crouch(setup);
      return k <= 0.0 ? rest(setup) : crouch(new SurrenderRig.Body(setup.slim()), k).pose();
   }

   public static int facing(SurrenderPose pose) {
      BodyMesh.Point front = SurrenderRig.point(pose, 4, new BodyMesh.Point(0.0, 6.0, -2.0))
         .subtract(SurrenderRig.point(pose, 4, new BodyMesh.Point(0.0, 6.0, 2.0)));
      double length = Math.sqrt(front.lengthSquared());
      if (!(length > 1.0E-9)) {
         return 0;
      } else {
         double y = front.y() / length;
         return y < -0.5 ? -1 : (y > 0.5 ? 1 : 0);
      }
   }

   public static SurrenderPose lying(SurrenderSetup setup, boolean faceDown) {
      boolean slim = setup.slim();
      return faceDown
         ? new SurrenderPose(BodyRig.pose(BodyRig.Posture.PRONE, slim, 0.0, 0.0, 0.0, 0.0, 0, true), SurrenderPose.Root.PRONE)
         : new SurrenderPose(BodyRig.pose(BodyRig.Posture.SUPINE, slim, 0.0, 0.0, 0.0, 0.0, 0, true), SurrenderPose.Root.SUPINE);
   }

   public static SurrenderPose side(SurrenderSetup setup, boolean left) {
      SurrenderRig.Body b = new SurrenderRig.Body(setup.slim());
      double s = left ? 1.0 : -1.0;
      b.root(new SurrenderPose.Root(0.0, 0.0, 0.0, 0.05, 0.0, s * Math.PI / 2.0, true));
      b.spine(0.22, 0.0, 0.0).head(0.35, -s * 0.25, -s * 0.2);
      b.arm(true, -0.55 - (left ? 0.45 : 0.0), 0.0, left ? -0.3 : 0.25).arm(false, -0.55 - (left ? 0.0 : 0.45), 0.0, left ? -0.25 : 0.3);
      b.leg(true, -0.55 + (left ? 0.0 : -0.35), 0.0, 0.0).leg(false, -0.55 + (left ? -0.35 : 0.0), 0.0, 0.0);
      return b.pose();
   }

   static double distance(SurrenderPose a, SurrenderPose b) {
      double total = 0.0;

      for (int i = 0; i < 6; i++) {
         total = Math.max(total, SurrenderRig.angleBetween(SurrenderRig.rotation(a.joint(i)), SurrenderRig.rotation(b.joint(i))));
      }

      SurrenderPose.Root ra = a.root();
      SurrenderPose.Root rb = b.root();
      total = Math.max(total, Math.abs(ra.pitch() - rb.pitch()) + Math.abs(ra.roll() - rb.roll()));
      return total + Math.sqrt(Math.pow(ra.x() - rb.x(), 2.0) + Math.pow(ra.y() - rb.y(), 2.0) + Math.pow(ra.z() - rb.z(), 2.0)) * 3.0;
   }

   static double carry(double elapsed) {
      return 3.0 * (1.0 - Math.exp(-Math.max(0.0, elapsed) / 3.0));
   }

   static double turn(SurrenderPose a, SurrenderPose b) {
      double worst = 0.0;

      for (int i = 0; i < 6; i++) {
         worst = Math.max(worst, SurrenderRig.angleBetween(SurrenderRig.rotation(a.joint(i)), SurrenderRig.rotation(b.joint(i))));
      }

      return worst;
   }

   public static double carryLimit(SurrenderClip clip, double from, SurrenderSetup setup, SurrenderPose end, String target) {
      double limit = Math.max(from, Math.min(clip.carryLimit(from, setup), from + 3.0));
      if (!(limit > from)) {
         return from;
      } else {
         String key = clip.id() + "|" + target + "|" + from + "|" + setup.encode();
         Double cached = LIMITS.get(key);
         if (cached != null) {
            return cached;
         } else {
            double safe = from;

            for (double t = from; !(turn(clip.sample(t, setup), end) > 2.5); t = Math.min(limit, t + 0.25)) {
               safe = t;
               if (t >= limit) {
                  break;
               }
            }

            LIMITS.put(key, safe);
            return safe;
         }
      }
   }

   public static double carried(SurrenderClip clip, double from, double elapsed, SurrenderSetup setup, SurrenderPose end, String target) {
      return Math.max(from, Math.min(carryLimit(clip, from, setup, end, target), from + carry(elapsed)));
   }

   public static int recoverTicks(SurrenderClip clip, double from, SurrenderSetup setup) {
      double spread = distance(clip.sample(from, setup), clip.rest(setup));
      return (int)Math.round(Math.max(12.0, Math.min(40.0, 10.0 + spread * 9.0)));
   }

   public static SurrenderPose recover(SurrenderClip clip, double from, double elapsed, SurrenderSetup setup) {
      int ticks = clip.recoverTicks(from, setup);
      SurrenderPose rest = clip.rest(setup);
      SurrenderPose moving = clip.sample(carried(clip, from, elapsed, setup, rest, "rest"), setup);
      SurrenderPose pose = SurrenderPose.blend(moving, rest, SurrenderCurves.smooth(elapsed / ticks));
      return elapsed >= ticks ? rest : pose.withCamera(SurrenderPose.camera(moving.camera(), rest.camera(), SurrenderCurves.smooth(elapsed / ticks)));
   }

   public static SurrenderRagdoll.Push push(SurrenderSetup setup, double strength) {
      if (setup.lying()) {
         return SurrenderRagdoll.Push.NONE;
      } else {
         double k = Math.max(0.0, strength);
         if (setup.clearBack() >= 1.5) {
            return SurrenderRagdoll.Push.toward(setup.random(71) * 0.4 - 0.2, -1.0, 0.03 * k, 4);
         } else {
            return Math.max(setup.clearLeft(), setup.clearRight()) >= 1.2
               ? SurrenderRagdoll.Push.toward(setup.sideSign(), setup.random(72) * 0.3, 0.035 * k, 4)
               : SurrenderRagdoll.Push.toward(setup.random(73) * 0.3 - 0.15, 1.0, 0.015 * k, 4);
         }
      }
   }

   public static SurrenderRagdoll.Track ragdoll(SurrenderClip clip, double from, SurrenderSetup setup, SurrenderRagdoll.Push push, SurrenderRagdoll.Mode mode) {
      double f = Math.max(0.0, from);
      return SurrenderRagdoll.track(
         clip.id() + "@" + Math.round(f * 1000.0), clip.sample(Math.max(0.0, f - 1.0), setup), clip.sample(f, setup), setup, push, mode, true
      );
   }

   public static SurrenderPose fall(SurrenderClip clip, double from, double elapsed, SurrenderSetup setup, boolean faceDown) {
      boolean down = faceDown || setup.lying() && setup.posture() == SurrenderSetup.Posture.PRONE;
      SurrenderPose end = lying(setup, down);
      int ticks = clip.collapseTicks(from, setup);
      double settle = settle(ticks);
      SurrenderRagdoll.Push push = setup.lying() ? SurrenderRagdoll.Push.NONE : SurrenderRagdoll.Push.toward(0.0, down ? 1.0 : -1.0, 0.025, 4);
      SurrenderRagdoll.Track track = ragdoll(clip, from, setup, push, SurrenderRagdoll.Mode.COLLAPSE);
      SurrenderPose pose = track.sample(Math.min(Math.max(0.0, elapsed), settle));
      double w = settling(ticks, elapsed);
      if (w <= 0.0) {
         return pose;
      } else {
         SurrenderPose target = SurrenderRagdoll.rebase(end, pose.root(), setup.slim());
         SurrenderPose blended = SurrenderPose.blend(pose, target, w).withCamera(SurrenderPose.camera(pose.camera(), end.camera(), w));
         double low = SurrenderRig.lowest(blended, setup.slim());
         return low < 0.0 ? blended.withRoot(blended.root().moved(0.0, -low, 0.0)) : blended;
      }
   }

   static double settle(int ticks) {
      return Math.max(1, ticks - 9);
   }

   public static double settling(int ticks, double elapsed) {
      double settle = settle(ticks);
      return elapsed <= settle ? 0.0 : SurrenderCurves.smooth(Math.min(1.0, (elapsed - settle) / Math.max(1.0E-6, ticks - settle)));
   }

   public static SurrenderPose dead(SurrenderClip clip, double from, double elapsed, SurrenderSetup setup) {
      return ragdoll(clip, from, setup, push(setup, 1.0), SurrenderRagdoll.Mode.DEAD).sample(elapsed);
   }

   public static SurrenderPose slump(SurrenderSetup setup) {
      SurrenderRig.Body b = new SurrenderRig.Body(setup.slim());
      b.leg(true, 1.48, 0.0, -0.08).leg(false, 1.46, 0.0, 0.08);
      b.spine(0.75, 0.04, 0.0).head(0.6, 0.2, 0.1);
      b.arm(true, -0.25, 0.0, 0.05).arm(false, -0.2, 0.0, -0.05);
      b.root(new SurrenderPose.Root(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, true));
      return b.pose();
   }

   public static SurrenderPose drop(SurrenderPose start, SurrenderPose end, double elapsed, int ticks, long seed) {
      double t = SurrenderCurves.clamp(elapsed / Math.max(1, ticks));
      double buckle = SurrenderCurves.smooth(t / 0.45);
      double fall = SurrenderCurves.accelerate(t, 2.2);
      double bounce = t > 0.82 ? Math.exp(-(t - 0.82) * 22.0) * Math.sin((t - 0.82) * 40.0) * 0.06 : 0.0;
      SurrenderPose.Root s = start.root();
      SurrenderPose.Root e = end.root();
      SurrenderPose.Root root = new SurrenderPose.Root(
         SurrenderCurves.lerp(s.x(), e.x(), fall),
         SurrenderCurves.lerp(s.y(), e.y(), fall),
         SurrenderCurves.lerp(s.z(), e.z(), fall),
         SurrenderCurves.lerp(s.pitch(), e.pitch(), fall) - Math.signum(e.pitch() - s.pitch()) * bounce,
         SurrenderCurves.lerp(s.yaw(), e.yaw(), fall),
         SurrenderCurves.lerp(s.roll(), e.roll(), fall),
         true
      );
      BodyRig.Joint[] joints = new BodyRig.Joint[6];
      double limp = SurrenderCurves.smooth(t / 0.8);

      for (int i = 0; i < 6; i++) {
         joints[i] = SurrenderRig.blend(start.joint(i), end.joint(i), i != 2 && i != 3 ? limp : fall);
      }

      double knees = buckle * (1.0 - fall) * 0.55;

      for (int i : new int[]{2, 3}) {
         BodyRig.Joint j = joints[i];
         joints[i] = new BodyRig.Joint(j.x(), j.y(), j.z() + knees * 2.5, j.rx() + knees, j.ry(), j.rz());
      }

      BodyRig.Joint head = joints[0];
      double nod = buckle * (1.0 - t) * 0.25 + SurrenderCurves.noise(seed, elapsed * 0.7) * 0.02 * (1.0 - t);
      joints[0] = new BodyRig.Joint(head.x(), head.y(), head.z(), head.rx() + nod, head.ry(), head.rz());
      SurrenderPose.Camera from = start.camera();
      double settle = SurrenderCurves.smooth(t);
      SurrenderPose.Camera camera = new SurrenderPose.Camera(
         from.distance() + 0.5 * settle,
         from.yaw(),
         from.pitch() + 0.22 * settle,
         from.x() * (1.0 - settle),
         SurrenderCurves.lerp(from.y(), 0.45, settle),
         from.z() * (1.0 - settle)
      );
      return new SurrenderPose(joints, root, start.left(), start.right(), camera);
   }
}
