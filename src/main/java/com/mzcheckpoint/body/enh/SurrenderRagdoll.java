/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public final class SurrenderRagdoll {
   public static final double GRAVITY = 0.08;
   public static final int TICKS = 40;
   public static final int SUB = 4;
   static final double[][] BOXES = new double[][]{
      {-4.0, -8.0, -4.0, 4.0, 0.0, 4.0},
      {-1.0, -2.0, -2.0, 3.0, 10.0, 2.0},
      {-2.0, 0.0, -2.0, 2.0, 12.0, 2.0},
      {-2.0, 0.0, -2.0, 2.0, 12.0, 2.0},
      {-4.0, 0.0, -2.0, 4.0, 12.0, 2.0},
      {-3.0, -2.0, -2.0, 1.0, 10.0, 2.0}
   };
   private static final Map<String, SurrenderRagdoll.Track> CACHE = Collections.synchronizedMap(
      new LinkedHashMap<String, SurrenderRagdoll.Track>(32, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, SurrenderRagdoll.Track> eldest) {
            return this.size() > 96;
         }
      }
   );
   static final double BLEND = 2.5;

   private SurrenderRagdoll() {
   }

   public static SurrenderRagdoll.Track track(
      String key, SurrenderPose before, SurrenderPose start, SurrenderSetup setup, SurrenderRagdoll.Push push, SurrenderRagdoll.Mode mode
   ) {
      return track(key, before, start, setup, push, mode, false);
   }

   public static SurrenderRagdoll.Track track(
      String key, SurrenderPose before, SurrenderPose start, SurrenderSetup setup, SurrenderRagdoll.Push push, SurrenderRagdoll.Mode mode, boolean carry
   ) {
      SurrenderSetup s = setup == null ? SurrenderSetup.DEFAULT : setup;
      SurrenderRagdoll.Push p = push == null ? SurrenderRagdoll.Push.NONE : push;
      String full = key + "|" + mode + "|" + p.key() + "|" + carry + "|" + s.encode();
      SurrenderRagdoll.Track cached = CACHE.get(full);
      if (cached != null) {
         return cached;
      } else {
         SurrenderRagdoll.Track built = new SurrenderBody(before == null ? start : before, start, s, p, mode).run();
         if (carry) {
            blend(built.frames, before == null ? start : before, start, s.ground());
         }

         CACHE.put(full, built);
         return built;
      }
   }

   static double[] relative(SurrenderPose pose, int joint) {
      double[] body = SurrenderRig.rotation(pose.joint(4));
      return SurrenderRig.mul(transpose(body), SurrenderRig.rotation(pose.joint(joint)));
   }

   static double sink(SurrenderPose pose, SurrenderGround ground) {
      double need = 0.0;

      for (int part = 0; part < 6; part++) {
         need = Math.max(need, sink(pose, part, ground));
      }

      return need;
   }

   static double sink(SurrenderPose pose, int part, SurrenderGround ground) {
      double need = 0.0;
      double base = ground.floor(pose.root().x(), pose.root().z());
      double[] box = BOXES[part];
      double grow = part == 0 ? 0.45 : 0.0;
      BodyMesh.Frame frame = SurrenderRig.partFrame(pose.root(), pose.joint(part));

      for (int i = 0; i < 8; i++) {
         BodyMesh.Point corner = frame.apply(
            new BodyMesh.Point(
               ((i & 1) == 0 ? box[0] - grow : box[3] + grow) / 16.0,
               ((i & 2) == 0 ? box[1] - grow : box[4] + grow) / 16.0,
               ((i & 4) == 0 ? box[2] - grow : box[5] + grow) / 16.0
            )
         );
         double level = ground.floor(corner.x(), corner.z());
         if (level - base > 0.55) {
            level = base;
         }

         need = Math.max(need, level - corner.y());
      }

      return need;
   }

   static void blend(SurrenderPose[] frames, SurrenderPose before, SurrenderPose start, SurrenderGround ground) {
      int[] parts = new int[]{0, 1, 5, 2, 3};
      double[][] from = new double[6][];
      double[][] step = new double[6][];

      for (int part : parts) {
         from[part] = relative(start, part);
         step[part] = SurrenderRig.mul(transpose(relative(before, part)), from[part]);
      }

      int count = Math.min(frames.length - 1, (int)Math.ceil(10.0));

      for (int k = 1; k <= count; k++) {
         double e = k / 4.0;
         double w = smooth(e / 2.5);
         double ahead = e * (1.0 - e / 5.0);
         SurrenderPose frame = frames[k];
         BodyRig.Joint[] joints = (BodyRig.Joint[])frame.joints().clone();
         double[] body = SurrenderRig.rotation(joints[4]);

         for (int part : parts) {
            double[] carried = SurrenderRig.mul(from[part], SurrenderRig.slerp(SurrenderRig.IDENTITY, step[part], Math.min(1.0, ahead)));
            double[] own = relative(frame, part);
            BodyRig.Joint old = joints[part];
            BodyMesh.Point pivot = new BodyMesh.Point(old.x(), old.y(), old.z());
            double floor = Math.max(0.0, sink(frame, part, ground));
            double weight = w;

            for (int pass = 0; pass < 2; pass++) {
               joints[part] = SurrenderRig.joint(pivot, SurrenderRig.mul(body, SurrenderRig.slerp(carried, own, weight)));
               double deeper = sink(frame.withJoints(joints), part, ground) - floor;
               if (deeper <= 0.002) {
                  break;
               }

               weight = Math.max(weight, Math.min(1.0, w + deeper / 0.03));
            }
         }

         SurrenderPose mixed = frame.withJoints(joints);
         double extra = sink(mixed, ground) - sink(frame, ground);
         frames[k] = extra > 1.0E-6 ? mixed.withRoot(mixed.root().moved(0.0, extra, 0.0)) : mixed;
      }
   }

   public static SurrenderPose.Root base(SurrenderPose pose, boolean slim) {
      SurrenderPose.Root r = pose.root();
      double lift = r.ground() ? SurrenderRig.groundShift(pose, slim) : 0.0;
      return new SurrenderPose.Root(r.x(), r.y() + lift, r.z(), r.pitch(), r.yaw(), r.roll(), false);
   }

   public static SurrenderPose.Grip stuck(SurrenderPose start, SurrenderPose now, boolean leftHand, int part) {
      SurrenderPose.Grip startGrip = leftHand ? start.left() : start.right();
      if (startGrip != null && startGrip.visible()) {
         int hand = leftHand ? 1 : 5;
         BodyMesh.Frame item = start.joint(hand).frame().multiply(gripFrame(startGrip));
         BodyMesh.Frame anchor0 = part < 0 ? BodyMesh.Frame.identity() : start.joint(part).frame();
         BodyMesh.Frame anchor = part < 0 ? BodyMesh.Frame.identity() : now.joint(part).frame();
         BodyMesh.Frame target = anchor.multiply(anchor0.invert()).multiply(item);
         BodyMesh.Frame local = now.joint(hand).frame().invert().multiply(target);
         BodyMesh.Point o = local.apply(new BodyMesh.Point(0.0, 0.0, 0.0));
         BodyMesh.Point ax = local.apply(new BodyMesh.Point(1.0, 0.0, 0.0));
         BodyMesh.Point ay = local.apply(new BodyMesh.Point(0.0, 1.0, 0.0));
         BodyMesh.Point az = local.apply(new BodyMesh.Point(0.0, 0.0, 1.0));
         double[] m = new double[]{
            ax.x() - o.x(), ay.x() - o.x(), az.x() - o.x(), ax.y() - o.y(), ay.y() - o.y(), az.y() - o.y(), ax.z() - o.z(), ay.z() - o.z(), az.z() - o.z()
         };
         double[] a = SurrenderRig.angles(m);
         return new SurrenderPose.Grip(true, o.x() * 16.0, o.y() * 16.0, o.z() * 16.0, a[0], a[1], a[2]);
      } else {
         return SurrenderPose.Grip.HIDDEN;
      }
   }

   public static SurrenderPose rebase(SurrenderPose pose, SurrenderPose.Root target, boolean slim) {
      SurrenderPose.Root from = base(pose, slim);
      BodyMesh.Frame frame = SurrenderRig.rootFrame(target);
      BodyRig.Joint[] joints = new BodyRig.Joint[6];

      for (int i = 0; i < 6; i++) {
         BodyRig.Joint j = pose.joint(i);
         BodyMesh.Point o = model(frame, SurrenderRig.point(from, j, new BodyMesh.Point(0.0, 0.0, 0.0)));
         BodyMesh.Point ax = model(frame, SurrenderRig.point(from, j, new BodyMesh.Point(16.0, 0.0, 0.0)));
         BodyMesh.Point ay = model(frame, SurrenderRig.point(from, j, new BodyMesh.Point(0.0, 16.0, 0.0)));
         BodyMesh.Point az = model(frame, SurrenderRig.point(from, j, new BodyMesh.Point(0.0, 0.0, 16.0)));
         double[] m = new double[]{
            (ax.x() - o.x()) / 16.0,
            (ay.x() - o.x()) / 16.0,
            (az.x() - o.x()) / 16.0,
            (ax.y() - o.y()) / 16.0,
            (ay.y() - o.y()) / 16.0,
            (az.y() - o.y()) / 16.0,
            (ax.z() - o.z()) / 16.0,
            (ay.z() - o.z()) / 16.0,
            (az.z() - o.z()) / 16.0
         };
         joints[i] = SurrenderRig.joint(o, orthonormal(m));
      }

      return new SurrenderPose(joints, target, pose.left(), pose.right(), pose.camera());
   }

   static BodyMesh.Point model(BodyMesh.Frame root, BodyMesh.Point body) {
      return SurrenderRig.toModel(root.inverse(body));
   }

   static BodyMesh.Frame gripFrame(SurrenderPose.Grip g) {
      return BodyMesh.Frame.identity().translate(g.x() / 16.0, g.y() / 16.0, g.z() / 16.0).rotateZ(g.rz()).rotateY(g.ry()).rotateX(g.rx());
   }

   static double[] transpose(double[] m) {
      return new double[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
   }

   static double[] rootRotation(SurrenderPose.Root r) {
      return SurrenderRig.mul(SurrenderRig.rotY(r.yaw()), SurrenderRig.mul(SurrenderRig.rotZ(-r.roll()), SurrenderRig.rotX(r.pitch())));
   }

   static double[] column(double[] m, int c) {
      return new double[]{m[c], m[3 + c], m[6 + c]};
   }

   static double[] columns(double[] x, double[] y, double[] z) {
      return new double[]{x[0], y[0], z[0], x[1], y[1], z[1], x[2], y[2], z[2]};
   }

   static double[] apply(double[] m, double[] v) {
      return new double[]{m[0] * v[0] + m[1] * v[1] + m[2] * v[2], m[3] * v[0] + m[4] * v[1] + m[5] * v[2], m[6] * v[0] + m[7] * v[1] + m[8] * v[2]};
   }

   static double dot(double[] a, double[] b) {
      return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
   }

   static double[] cross(double[] a, double[] b) {
      return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
   }

   static double[] sub(double[] a, double[] b) {
      return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
   }

   static double[] add(double[] a, double[] b) {
      return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]};
   }

   static double[] scale(double[] a, double k) {
      return new double[]{a[0] * k, a[1] * k, a[2] * k};
   }

   static double length(double[] a) {
      return Math.sqrt(dot(a, a));
   }

   static double[] normalized(double[] a) {
      double l = length(a);
      return l < 1.0E-12 ? new double[]{0.0, 1.0, 0.0} : scale(a, 1.0 / l);
   }

   static double[] minimal(double[] u, double[] v) {
      double[] k = cross(u, v);
      double c = dot(u, v);
      if (c < -0.999999) {
         double[] axis = Math.abs(u[0]) < 0.9 ? normalized(cross(u, new double[]{1.0, 0.0, 0.0})) : normalized(cross(u, new double[]{0.0, 1.0, 0.0}));
         double x = axis[0];
         double y = axis[1];
         double z = axis[2];
         return new double[]{
            2.0 * x * x - 1.0, 2.0 * x * y, 2.0 * x * z, 2.0 * x * y, 2.0 * y * y - 1.0, 2.0 * y * z, 2.0 * x * z, 2.0 * y * z, 2.0 * z * z - 1.0
         };
      } else {
         double[] K = new double[]{0.0, -k[2], k[1], k[2], 0.0, -k[0], -k[1], k[0], 0.0};
         double[] K2 = SurrenderRig.mul(K, K);
         double f = 1.0 / (1.0 + c);
         double[] out = new double[9];

         for (int i = 0; i < 9; i++) {
            out[i] = (i % 4 == 0 ? 1 : 0) + K[i] + K2[i] * f;
         }

         return out;
      }
   }

   static double[] orthonormal(double[] m) {
      double[] x = normalized(column(m, 0));
      double[] y = column(m, 1);
      y = normalized(sub(y, scale(x, dot(x, y))));
      double[] z = cross(x, y);
      return columns(x, y, z);
   }

   static double smooth(double x) {
      double t = Math.max(0.0, Math.min(1.0, x));
      return t * t * (3.0 - 2.0 * t);
   }

   public static enum Mode {
      DEAD,
      COLLAPSE;
   }

   public record Push(double x, double y, double z, int part, double leanX, double leanZ, double delay) {
      public static final SurrenderRagdoll.Push NONE = new SurrenderRagdoll.Push(0.0, 0.0, 0.0, 4, 0.0, 0.0, 0.0);

      public static SurrenderRagdoll.Push toward(double x, double z, double speed, int part) {
         double l = Math.sqrt(x * x + z * z);
         return l < 1.0E-9 ? NONE : new SurrenderRagdoll.Push(x / l * speed, 0.0, z / l * speed, part, x / l, z / l, 1.5);
      }

      public static SurrenderRagdoll.Push lean(double x, double z, double delay) {
         double l = Math.sqrt(x * x + z * z);
         return l < 1.0E-9 ? NONE : new SurrenderRagdoll.Push(0.0, 0.0, 0.0, 4, x / l, z / l, delay);
      }

      public SurrenderRagdoll.Push impulse(double dx, double dy, double dz, int at) {
         return new SurrenderRagdoll.Push(this.x + dx, this.y + dy, this.z + dz, at, this.leanX, this.leanZ, this.delay);
      }

      public boolean leaning() {
         return Math.abs(this.leanX) + Math.abs(this.leanZ) > 1.0E-6;
      }

      String key() {
         return Math.round(this.x * 1000.0)
            + ":"
            + Math.round(this.y * 1000.0)
            + ":"
            + Math.round(this.z * 1000.0)
            + ":"
            + this.part
            + ":"
            + Math.round(this.leanX * 1000.0)
            + ":"
            + Math.round(this.leanZ * 1000.0)
            + ":"
            + Math.round(this.delay * 100.0);
      }
   }

   public static final class Track {
      final SurrenderPose[] frames;
      final int impact;
      final int settled;
      final double lowest;

      Track(SurrenderPose[] frames, int impact, int settled, double lowest) {
         this.frames = frames;
         this.impact = impact;
         this.settled = settled;
         this.lowest = lowest;
      }

      public int impact() {
         return this.impact;
      }

      public int settled() {
         return this.settled;
      }

      public int length() {
         return (this.frames.length - 1) / 4;
      }

      public double lowest() {
         return this.lowest;
      }

      public SurrenderPose first() {
         return this.frames[0];
      }

      public SurrenderPose last() {
         return this.frames[this.frames.length - 1];
      }

      public SurrenderPose sample(double elapsed) {
         double e = Double.isFinite(elapsed) ? Math.max(0.0, Math.min((double)(this.frames.length - 1), elapsed * 4.0)) : 0.0;
         int i = (int)Math.floor(e);
         if (i >= this.frames.length - 1) {
            return this.frames[this.frames.length - 1];
         } else {
            double w = e - i;
            if (w < 1.0E-9) {
               return this.frames[i];
            } else {
               SurrenderPose a = this.frames[i];
               SurrenderPose b = this.frames[i + 1];
               SurrenderPose blended = SurrenderPose.blend(a, b, w);
               return blended.withGrips(a.left(), a.right()).withCamera(SurrenderPose.camera(a.camera(), b.camera(), w));
            }
         }
      }
   }
}
