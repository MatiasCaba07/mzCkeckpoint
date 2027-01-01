/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.List;

public final class SurrenderBladeRig {
   public static final double GROUND = 24.0;
   public static final double PROTRACT = 2.6;
   public static final double RETRACT = 2.2;
   public static final double PIXEL = 0.05859375;
   public static final double ORIGIN = 1.4071874999999998;

   private SurrenderBladeRig() {
   }

   public static double[] matrix(SurrenderBladeRig.Q q) {
      double w = q.w;
      double x = q.x;
      double y = q.y;
      double z = q.z;
      return new double[]{
         1.0 - 2.0 * (y * y + z * z),
         2.0 * (x * y - w * z),
         2.0 * (x * z + w * y),
         2.0 * (x * y + w * z),
         1.0 - 2.0 * (x * x + z * z),
         2.0 * (y * z - w * x),
         2.0 * (x * z - w * y),
         2.0 * (y * z + w * x),
         1.0 - 2.0 * (x * x + y * y)
      };
   }

   public static SurrenderBladeRig.V orthogonal(SurrenderBladeRig.V v) {
      SurrenderBladeRig.V a = Math.abs(v.x) < 0.6 ? SurrenderBladeRig.V.X : (Math.abs(v.y) < 0.6 ? SurrenderBladeRig.V.Y : SurrenderBladeRig.V.Z);
      return a.reject(v.unit()).unit();
   }

   public static double clamp(double v, double lo, double hi) {
      return v < lo ? lo : (v > hi ? hi : v);
   }

   public static double smooth(double t) {
      double x = clamp(t, 0.0, 1.0);
      return x * x * x * (x * (6.0 * x - 15.0) + 10.0);
   }

   public static SurrenderBladeRig.V shoulder(boolean left, boolean slim) {
      return new SurrenderBladeRig.V(left ? 5.0 : -5.0, slim ? 2.5 : 2.0, 0.0);
   }

   public static SurrenderBladeRig.V anchor(boolean left, boolean slim) {
      return new SurrenderBladeRig.V(left ? (slim ? 0.5 : 1.0) : (slim ? -0.5 : -1.0), 10.0, -2.0);
   }

   public static SurrenderBladeRig.V hand(boolean left, boolean slim) {
      return new SurrenderBladeRig.V(left ? (slim ? 0.5 : 1.0) : (slim ? -0.5 : -1.0), 9.5, 0.0);
   }

   private static SurrenderBladeRig.Reach reach(SurrenderBladeRig.V shoulder, SurrenderBladeRig.V target, SurrenderBladeRig.V local, SurrenderBladeRig.Q base) {
      SurrenderBladeRig.V v = target.sub(shoulder);
      double d = v.length();
      double length = local.length();
      if (d < 1.0E-6) {
         return new SurrenderBladeRig.Reach(shoulder, base, length);
      } else {
         double shift = clamp(d - length, -2.2, 2.6);
         SurrenderBladeRig.V pivot = shoulder.add(v.unit().scale(shift));
         SurrenderBladeRig.V dir = target.sub(pivot).unit();
         SurrenderBladeRig.Q rotation = SurrenderBladeRig.Q.between(base.apply(local).unit(), dir).mul(base);
         double error = target.sub(pivot.add(rotation.apply(local))).length();
         return new SurrenderBladeRig.Reach(pivot, rotation, error);
      }
   }

   private static double[] reference(SurrenderBladeRig.Q rotation) {
      SurrenderBladeRig.V d = rotation.apply(SurrenderBladeRig.V.Y);
      double rx = Math.atan2(d.z, d.y);
      if (d.y < -0.2 && d.z > 0.0) {
         rx -= Math.PI * 2;
      }

      return new double[]{rx, 0.0, 0.0};
   }

   public static BodyRig.Joint joint(SurrenderBladeRig.X bone, double[] reference) {
      double[] e = bone.r.euler(reference[0], reference[1], reference[2]);
      return new BodyRig.Joint(bone.t.x, bone.t.y, bone.t.z, e[0], e[1], e[2]);
   }

   private static SurrenderBladeRig.X space(SurrenderBladeRig.Space space, SurrenderBladeRig.X torso, SurrenderBladeRig.X head) {
      return space == SurrenderBladeRig.Space.HEAD ? head : (space == SurrenderBladeRig.Space.MODEL ? SurrenderBladeRig.X.I : torso);
   }

   public static SurrenderBladeRig.X itemFrame(SurrenderBladeShape shape, SurrenderBladeRig.V gripPoint, double hold, SurrenderBladeRig.Q r) {
      return new SurrenderBladeRig.X(gripPoint.sub(r.apply(shape.point(hold))), r);
   }

   public static SurrenderBladeRig.X targetFrame(SurrenderBladeShape shape, SurrenderBladeRig.V business, SurrenderBladeRig.Q r) {
      return new SurrenderBladeRig.X(business.sub(r.apply(shape.business())), r);
   }

   private static SurrenderBladeRig.X bodyFrame(SurrenderBladeRig.Item item, SurrenderBladeRig.X torso, SurrenderBladeRig.X head) {
      SurrenderBladeRig.X s = space(item.tipSpace, torso, head);
      SurrenderBladeRig.X frame = targetFrame(item.shape, s.apply(item.tip), s.r.mul(item.tipRotation));
      if (item.settle > 0.0) {
         SurrenderBladeRig.X t = space(item.settleSpace, torso, head);
         SurrenderBladeRig.X settled = targetFrame(item.shape, t.apply(item.settleTip), t.r.mul(item.settleRotation));
         frame = frame.lerp(settled, clamp(item.settle, 0.0, 1.0));
      }

      return frame;
   }

   private static SurrenderBladeRig.Solved solve(
      SurrenderBladeRig.Arm arm,
      SurrenderBladeRig.X free,
      SurrenderBladeRig.V local,
      SurrenderBladeRig.X torso,
      SurrenderBladeRig.X head,
      SurrenderBladeRig.V held,
      double phase,
      double shift
   ) {
      return solve(arm, free, local, torso, head, held, held == null ? 0.0 : clamp(arm.onItem, 0.0, 1.0), phase, shift);
   }

   static double slide(SurrenderBladeRig.X frame, SurrenderBladeRig.Item item, double wanted, SurrenderBladeRig.V shoulder, double length) {
      SurrenderBladeRig.V a = frame.apply(item.shape.point(0.0));
      SurrenderBladeRig.V d = frame.apply(item.shape.point(1.0)).sub(a);
      SurrenderBladeRig.V w = a.sub(shoulder);
      double dd = d.dot(d);
      if (dd < 1.0E-6) {
         return wanted;
      } else {
         double lo = length - 2.2 + 0.3;
         double hi = length + 2.6 - 0.3;
         double closest = -w.dot(d) / dd;
         double near = w.add(d.scale(closest)).length();
         double now = w.add(d.scale(wanted)).length();
         double f = wanted;
         if (now > hi) {
            f = near >= hi ? closest : closest + Math.signum(wanted - closest) * Math.sqrt((hi * hi - near * near) / dd);
         } else if (now < lo) {
            f = closest - Math.sqrt(Math.max(0.0, lo * lo - near * near) / dd);
         }

         f = clamp(f, wanted - 0.16, wanted + 0.16);
         if (!Double.isNaN(item.hold)) {
            f = wanted >= item.hold ? Math.max(f, Math.min(wanted, item.hold + 0.12)) : Math.min(f, Math.max(wanted, item.hold - 0.12));
         }

         return clamp(f, Math.min(wanted, 0.04), Math.max(wanted, 0.86));
      }
   }

   private static SurrenderBladeRig.V target(
      SurrenderBladeRig.Arm arm, SurrenderBladeRig.X torso, SurrenderBladeRig.X head, SurrenderBladeRig.V held, double wh
   ) {
      double wi = clamp(arm.ik, 0.0, 1.0);
      double wg = clamp(arm.groundWeight, 0.0, 1.0);
      SurrenderBladeRig.V own = held;
      if (wi + wg > 0.0) {
         own = space(arm.space, torso, head).apply(arm.target).scale(wi).add(arm.ground.scale(wg)).scale(1.0 / (wi + wg));
         if (wh > 0.0) {
            own = own.lerp(held, wh);
         }
      }

      return own;
   }

   private static SurrenderBladeRig.Solved solve(
      SurrenderBladeRig.Arm arm,
      SurrenderBladeRig.X free,
      SurrenderBladeRig.V local,
      SurrenderBladeRig.X torso,
      SurrenderBladeRig.X head,
      SurrenderBladeRig.V held,
      double wh,
      double phase,
      double shift
   ) {
      double wi = clamp(arm.ik, 0.0, 1.0);
      double wg = clamp(arm.groundWeight, 0.0, 1.0);
      double weight = Math.max(wi, Math.max(wg, wh));
      if (weight <= 0.0) {
         return new SurrenderBladeRig.Solved(free, 0.0, wh);
      } else {
         SurrenderBladeRig.V target = target(arm, torso, head, held, wh).add(tremor(phase, arm.tremor, shift));
         SurrenderBladeRig.Reach solved = reach(free.t, target, local, free.r);
         return new SurrenderBladeRig.Solved(
            free.lerp(new SurrenderBladeRig.X(solved.pivot, solved.rotation), weight), solved.error * Math.min(1.0, weight * 4.0), wh
         );
      }
   }

   public static SurrenderBladeRig.Result build(SurrenderBladeRig.Pose p, boolean mirror) {
      SurrenderBladeRig.X root = model(p.root);
      SurrenderBladeRig.X pelvis = root.mul(new SurrenderBladeRig.X(new SurrenderBladeRig.V(0.0, 12.0 + p.hip, 0.0).add(p.hipShift), p.pelvis));
      SurrenderBladeRig.X torso = pelvis.mul(new SurrenderBladeRig.X(SurrenderBladeRig.V.ZERO, p.bend))
         .mul(SurrenderBladeRig.X.at(new SurrenderBladeRig.V(0.0, -12.0, 0.0)));
      SurrenderBladeRig.X head = torso.mul(new SurrenderBladeRig.X(p.headOffset, p.head));
      SurrenderBladeRig.X[] bones = new SurrenderBladeRig.X[]{
         head,
         null,
         pelvis.mul(new SurrenderBladeRig.X(new SurrenderBladeRig.V(1.9, 0.0, 0.0), p.leftLeg)),
         pelvis.mul(new SurrenderBladeRig.X(new SurrenderBladeRig.V(-1.9, 0.0, 0.0), p.rightLeg)),
         torso,
         null
      };
      SurrenderBladeRig.V lift = new SurrenderBladeRig.V(0.0, -p.breath, 0.0);
      SurrenderBladeRig.Item item = p.item;
      boolean holding = item.visible && item.shape != null;
      SurrenderBladeRig.X body = !holding || !(item.driven > 0.0) && !(p.right.onItem > 0.0) ? null : bodyFrame(item, torso, head);
      SurrenderBladeRig.Arm main = p.right;
      SurrenderBladeRig.Arm off = p.left;
      SurrenderBladeRig.V mainLocal = anchor(false, p.slim);
      SurrenderBladeRig.X mainBone = new SurrenderBladeRig.X(torso.apply(shoulder(false, p.slim).add(lift)), torso.r.mul(main.free));
      double mainError = 0.0;
      double offError = 0.0;
      SurrenderBladeRig.V heldMain = body != null && !Double.isNaN(item.hold) ? body.apply(item.shape.point(item.hold)) : null;
      SurrenderBladeRig.Solved mainSolved = solve(main, mainBone, mainLocal, torso, head, heldMain, p.tremorPhase, 0.0);
      mainBone = mainSolved.bone;
      mainError = mainSolved.error;
      bones[5] = mainBone;
      SurrenderBladeRig.X itemFrame = null;
      if (holding) {
         SurrenderBladeRig.X s = space(item.space, torso, head);
         SurrenderBladeRig.X carried = item.shape.vanilla(mainBone, false, p.slim);
         if (!Double.isNaN(item.hold) && item.customWeight > 0.0) {
            SurrenderBladeRig.X custom = itemFrame(item.shape, mainBone.apply(mainLocal), item.hold, s.r.mul(item.carry));
            carried = item.customWeight >= 1.0 ? custom : carried.lerp(custom, item.customWeight);
         }

         itemFrame = body != null && !(item.driven <= 0.0) ? (item.driven >= 1.0 ? body : carried.lerp(body, item.driven)) : carried;
      }

      SurrenderBladeRig.V offLocal = off.onItem > 0.0 ? anchor(true, p.slim) : hand(true, p.slim);
      SurrenderBladeRig.X offBone = new SurrenderBladeRig.X(torso.apply(shoulder(true, p.slim).add(lift)), torso.r.mul(off.free));
      double offFraction = itemFrame != null ? slide(itemFrame, item, off.itemFraction, offBone.t, offLocal.length()) : off.itemFraction;
      SurrenderBladeRig.V heldOff = itemFrame != null ? itemFrame.apply(item.shape.point(offFraction)) : null;
      SurrenderBladeRig.Solved offSolved = solve(off, offBone, offLocal, torso, head, heldOff, p.tremorPhase, 1.7);
      offBone = offSolved.bone;
      offError = offSolved.error;
      bones[1] = offBone;
      double mainHold = 0.0;
      double offHold = 0.0;
      if (itemFrame != null && !Double.isNaN(item.hold) && main.onItem > 0.99) {
         mainHold = itemFrame.apply(item.shape.point(item.hold)).sub(bones[5].apply(mainLocal)).length();
      }

      if (itemFrame != null && off.onItem > 0.99 && offSolved.held > 0.99) {
         offHold = itemFrame.apply(item.shape.point(offFraction)).sub(bones[1].apply(offLocal)).length();
      }

      double lifted = 0.0;
      if (p.ground > 0.0) {
         lifted = (deepest(bones, p.slim) - 24.0) * clamp(p.ground, 0.0, 1.0);
         if (Math.abs(lifted) > 1.0E-9) {
            SurrenderBladeRig.X shift = SurrenderBladeRig.X.at(new SurrenderBladeRig.V(0.0, -lifted, 0.0));

            for (int i = 0; i < 6; i++) {
               bones[i] = shift.mul(bones[i]);
            }

            root = shift.mul(root);
            if (itemFrame != null) {
               double planted = item.settleSpace == SurrenderBladeRig.Space.MODEL ? clamp(item.settle, 0.0, 1.0) * clamp(item.driven, 0.0, 1.0) : 0.0;
               itemFrame = SurrenderBladeRig.X.at(new SurrenderBladeRig.V(0.0, -lifted * (1.0 - planted), 0.0)).mul(itemFrame);
            }
         }
      }

      if (mirror) {
         bones = new SurrenderBladeRig.X[]{bones[0].mirror(), bones[5].mirror(), bones[3].mirror(), bones[2].mirror(), bones[4].mirror(), bones[1].mirror()};
         root = root.mirror();
         if (itemFrame != null) {
            itemFrame = mirrorItem(itemFrame, item.shape.business().z());
         }
      }

      BodyRig.Joint[] joints = new BodyRig.Joint[6];
      SurrenderBladeRig.X unroot = root.inverse();

      for (int i = 0; i < 6; i++) {
         SurrenderBladeRig.X local = unroot.mul(bones[i]);
         joints[i] = joint(local, i != 1 && i != 5 ? new double[3] : reference(local.r));
      }

      int mainArm = mirror ? 1 : 5;
      SurrenderBladeRig.Grip grip = SurrenderBladeRig.Grip.NONE;
      SurrenderBladeRig.V tip = null;
      if (holding) {
         SurrenderBladeRig.X arm = root.mul(
            new SurrenderBladeRig.X(
               new SurrenderBladeRig.V(joints[mainArm].x(), joints[mainArm].y(), joints[mainArm].z()),
               SurrenderBladeRig.Q.zyx(joints[mainArm].rx(), joints[mainArm].ry(), joints[mainArm].rz())
            )
         );
         grip = item.shape.grip(arm, itemFrame, mirror, p.slim);
         tip = itemFrame.apply(item.shape.business());
      }

      return new SurrenderBladeRig.Result(joints, body(root, p.root, mirror), bones, grip, itemFrame, tip, mainError, offError, lifted, mainHold, offHold);
   }

   private static SurrenderBladeRig.Q flip(SurrenderBladeRig.Q q) {
      return new SurrenderBladeRig.Q(q.w(), q.x(), -q.y(), -q.z());
   }

   public static SurrenderBladeRig.X model(SurrenderPose.Root root) {
      SurrenderBladeRig.Q r = SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Y, root.yaw())
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Z, -root.roll()))
         .mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.X, root.pitch()));
      SurrenderBladeRig.V c = new SurrenderBladeRig.V(0.0, 1.4071874999999998, 0.0);
      SurrenderBladeRig.V t = new SurrenderBladeRig.V(root.x(), root.y(), root.z());
      SurrenderBladeRig.V shift = t.add(r.apply(c)).sub(c);
      return new SurrenderBladeRig.X(new SurrenderBladeRig.V(shift.x() / 0.05859375, -shift.y() / 0.05859375, -shift.z() / 0.05859375), flip(r));
   }

   public static SurrenderPose.Root body(SurrenderBladeRig.X model, SurrenderPose.Root reference, boolean mirror) {
      SurrenderBladeRig.Q r = flip(model.r());
      SurrenderBladeRig.V c = new SurrenderBladeRig.V(0.0, 1.4071874999999998, 0.0);
      SurrenderBladeRig.V t = new SurrenderBladeRig.V(model.t().x() * 0.05859375, -model.t().y() * 0.05859375, -model.t().z() * 0.05859375)
         .add(c)
         .sub(r.apply(c));
      double[] m = matrix(r);
      double b = Math.asin(clamp(m[3], -1.0, 1.0));
      double refYaw = mirror ? -reference.yaw() : reference.yaw();
      double refPitch = reference.pitch();
      double refRoll = mirror ? -reference.roll() : reference.roll();
      double yaw;
      double pitch;
      if (Math.abs(Math.cos(b)) < 1.0E-7) {
         pitch = refPitch;
         yaw = Math.atan2(m[2], m[8]) - (m[3] > 0.0 ? 1 : -1) * refPitch;
      } else {
         pitch = Math.atan2(-m[5], m[4]);
         yaw = Math.atan2(-m[6], m[0]);
      }

      double[] first = new double[]{yaw, -b, pitch};
      double[] second = new double[]{yaw + Math.PI, -(Math.PI - b), pitch + Math.PI};
      double[] ref = new double[]{refYaw, refRoll, refPitch};

      for (double[] option : new double[][]{first, second}) {
         for (int i = 0; i < 3; i++) {
            option[i] = ref[i] + Math.IEEEremainder(option[i] - ref[i], Math.PI * 2);
         }
      }

      double d1 = Math.abs(first[0] - ref[0]) + Math.abs(first[1] - ref[1]) + Math.abs(first[2] - ref[2]);
      double d2 = Math.abs(second[0] - ref[0]) + Math.abs(second[1] - ref[1]) + Math.abs(second[2] - ref[2]);
      double[] pick = d1 <= d2 ? first : second;
      yaw = pick[0];
      double roll = pick[1];
      pitch = pick[2];
      return new SurrenderPose.Root(t.x(), t.y(), t.z(), pitch, yaw, roll, false);
   }

   public static SurrenderBladeRig.X mirrorItem(SurrenderBladeRig.X frame, double plane) {
      return new SurrenderBladeRig.X(
         frame.t.add(frame.r.apply(new SurrenderBladeRig.V(0.0, 0.0, 2.0 * plane))).mirror(),
         frame.r.mirror().mul(SurrenderBladeRig.Q.axis(SurrenderBladeRig.V.Y, Math.PI))
      );
   }

   private static SurrenderBladeRig.V tremor(double phase, double amount, double shift) {
      if (amount <= 0.0) {
         return SurrenderBladeRig.V.ZERO;
      } else {
         double a = phase * 1.9 + shift;
         double b = phase * 2.7 + shift * 2.3;
         double c = phase * 3.4 + shift * 0.7;
         return new SurrenderBladeRig.V(
               Math.sin(a) * 0.6 + Math.sin(c * 1.3) * 0.4, Math.sin(b) * 0.5 + Math.sin(a * 1.7) * 0.5, Math.sin(c) * 0.6 + Math.sin(b * 0.8) * 0.4
            )
            .scale(amount);
      }
   }

   public static double deepest(SurrenderBladeRig.X[] bones, boolean slim) {
      double deepest = Double.NEGATIVE_INFINITY;

      for (SurrenderBladeRig.Box box : boxes(bones, slim)) {
         double margin = box.part() == 0 ? 0.45 : 0.0;

         for (SurrenderBladeRig.V v : new SurrenderBladeRig.Box(
               box.part(),
               box.frame(),
               box.min().sub(new SurrenderBladeRig.V(margin, margin, margin)),
               box.max().add(new SurrenderBladeRig.V(margin, margin, margin))
            )
            .corners()) {
            deepest = Math.max(deepest, v.y);
         }
      }

      return deepest;
   }

   public static List<SurrenderBladeRig.Box> boxes(SurrenderBladeRig.X[] bones, boolean slim) {
      List<SurrenderBladeRig.Box> out = new ArrayList<>();
      out.add(new SurrenderBladeRig.Box(0, bones[0], new SurrenderBladeRig.V(-4.0, -8.0, -4.0), new SurrenderBladeRig.V(4.0, 0.0, 4.0)));
      out.add(new SurrenderBladeRig.Box(1, bones[1], new SurrenderBladeRig.V(-1.0, -2.0, -2.0), new SurrenderBladeRig.V(slim ? 2.0 : 3.0, 10.0, 2.0)));
      out.add(new SurrenderBladeRig.Box(2, bones[2], new SurrenderBladeRig.V(-2.0, 0.0, -2.0), new SurrenderBladeRig.V(2.0, 8.0, 2.0)));
      out.add(new SurrenderBladeRig.Box(3, bones[2], new SurrenderBladeRig.V(-2.0, 8.0, -2.0), new SurrenderBladeRig.V(2.0, 12.0, 2.0)));
      out.add(new SurrenderBladeRig.Box(4, bones[4], new SurrenderBladeRig.V(-4.0, 0.0, -2.0), new SurrenderBladeRig.V(4.0, 12.0, 2.0)));
      out.add(new SurrenderBladeRig.Box(5, bones[5], new SurrenderBladeRig.V(slim ? -2.0 : -3.0, -2.0, -2.0), new SurrenderBladeRig.V(1.0, 10.0, 2.0)));
      out.add(new SurrenderBladeRig.Box(6, bones[3], new SurrenderBladeRig.V(-2.0, 0.0, -2.0), new SurrenderBladeRig.V(2.0, 8.0, 2.0)));
      out.add(new SurrenderBladeRig.Box(7, bones[3], new SurrenderBladeRig.V(-2.0, 8.0, -2.0), new SurrenderBladeRig.V(2.0, 12.0, 2.0)));
      return out;
   }

   public static SurrenderBladeRig.X[] bones(BodyRig.Joint[] joints) {
      SurrenderBladeRig.X[] out = new SurrenderBladeRig.X[6];

      for (int i = 0; i < 6; i++) {
         out[i] = new SurrenderBladeRig.X(
            new SurrenderBladeRig.V(joints[i].x(), joints[i].y(), joints[i].z()), SurrenderBladeRig.Q.zyx(joints[i].rx(), joints[i].ry(), joints[i].rz())
         );
      }

      return out;
   }

   public static final class Arm {
      public SurrenderBladeRig.Q free = SurrenderBladeRig.Q.I;
      public double ik;
      public SurrenderBladeRig.V target = SurrenderBladeRig.V.ZERO;
      public SurrenderBladeRig.Space space = SurrenderBladeRig.Space.TORSO;
      public SurrenderBladeRig.V ground = SurrenderBladeRig.V.ZERO;
      public double groundWeight;
      public double onItem;
      public double itemFraction;
      public SurrenderBladeRig.V front = new SurrenderBladeRig.V(0.0, 0.0, -1.0);
      public double tremor;
   }

   public record Box(int part, SurrenderBladeRig.X frame, SurrenderBladeRig.V min, SurrenderBladeRig.V max) {
      public SurrenderBladeRig.V[] corners() {
         SurrenderBladeRig.V[] out = new SurrenderBladeRig.V[8];

         for (int i = 0; i < 8; i++) {
            out[i] = this.frame
               .apply(
                  new SurrenderBladeRig.V(
                     (i & 1) == 0 ? this.min.x : this.max.x, (i & 2) == 0 ? this.min.y : this.max.y, (i & 4) == 0 ? this.min.z : this.max.z
                  )
               );
         }

         return out;
      }

      public boolean contains(SurrenderBladeRig.V point, double margin) {
         SurrenderBladeRig.V l = this.frame.inverse().apply(point);
         return l.x > this.min.x + margin
            && l.x < this.max.x - margin
            && l.y > this.min.y + margin
            && l.y < this.max.y - margin
            && l.z > this.min.z + margin
            && l.z < this.max.z - margin;
      }

      public SurrenderBladeRig.V surface(SurrenderBladeRig.V fraction) {
         return this.frame
            .apply(
               new SurrenderBladeRig.V(
                  this.min.x + (this.max.x - this.min.x) * fraction.x,
                  this.min.y + (this.max.y - this.min.y) * fraction.y,
                  this.min.z + (this.max.z - this.min.z) * fraction.z
               )
            );
      }

      public SurrenderBladeRig.V fraction(SurrenderBladeRig.V point) {
         SurrenderBladeRig.V l = this.frame.inverse().apply(point);
         return new SurrenderBladeRig.V(
            SurrenderBladeRig.clamp((l.x - this.min.x) / (this.max.x - this.min.x), 0.0, 1.0),
            SurrenderBladeRig.clamp((l.y - this.min.y) / (this.max.y - this.min.y), 0.0, 1.0),
            SurrenderBladeRig.clamp((l.z - this.min.z) / (this.max.z - this.min.z), 0.0, 1.0)
         );
      }
   }

   public record Grip(boolean visible, SurrenderBladeRig.V offset, SurrenderBladeRig.Q rotation, double[] euler) {
      public static final SurrenderBladeRig.Grip NONE = new SurrenderBladeRig.Grip(false, SurrenderBladeRig.V.ZERO, SurrenderBladeRig.Q.I, new double[3]);
      public static final SurrenderBladeRig.Grip VANILLA = new SurrenderBladeRig.Grip(true, SurrenderBladeRig.V.ZERO, SurrenderBladeRig.Q.I, new double[3]);
   }

   public static final class Item {
      public SurrenderBladeShape shape;
      public boolean visible;
      public double hold = Double.NaN;
      public SurrenderBladeRig.Q carry = SurrenderBladeRig.Q.I;
      public SurrenderBladeRig.Space space = SurrenderBladeRig.Space.TORSO;
      public double driven;
      public SurrenderBladeRig.V tip = SurrenderBladeRig.V.ZERO;
      public SurrenderBladeRig.Q tipRotation = SurrenderBladeRig.Q.I;
      public SurrenderBladeRig.Space tipSpace = SurrenderBladeRig.Space.TORSO;
      public double settle;
      public SurrenderBladeRig.V settleTip = SurrenderBladeRig.V.ZERO;
      public SurrenderBladeRig.Q settleRotation = SurrenderBladeRig.Q.I;
      public SurrenderBladeRig.Space settleSpace = SurrenderBladeRig.Space.MODEL;
      public boolean reverse;
      public double customWeight = 1.0;
   }

   public static final class Pose {
      public boolean slim;
      public SurrenderPose.Root root = SurrenderPose.Root.IDENTITY;
      public double hip;
      public SurrenderBladeRig.V hipShift = SurrenderBladeRig.V.ZERO;
      public SurrenderBladeRig.Q pelvis = SurrenderBladeRig.Q.I;
      public SurrenderBladeRig.Q bend = SurrenderBladeRig.Q.I;
      public double breath;
      public SurrenderBladeRig.Q head = SurrenderBladeRig.Q.I;
      public SurrenderBladeRig.V headOffset = SurrenderBladeRig.V.ZERO;
      public SurrenderBladeRig.Q leftLeg = SurrenderBladeRig.Q.I;
      public SurrenderBladeRig.Q rightLeg = SurrenderBladeRig.Q.I;
      public final SurrenderBladeRig.Arm left = new SurrenderBladeRig.Arm();
      public final SurrenderBladeRig.Arm right = new SurrenderBladeRig.Arm();
      public final SurrenderBladeRig.Item item = new SurrenderBladeRig.Item();
      public double ground;
      public double tremorPhase;
   }

   public record Q(double w, double x, double y, double z) {
      public static final SurrenderBladeRig.Q I = new SurrenderBladeRig.Q(1.0, 0.0, 0.0, 0.0);

      public static SurrenderBladeRig.Q axis(SurrenderBladeRig.V axis, double angle) {
         SurrenderBladeRig.V u = axis.unit();
         double s = Math.sin(angle / 2.0);
         return new SurrenderBladeRig.Q(Math.cos(angle / 2.0), u.x * s, u.y * s, u.z * s);
      }

      public static SurrenderBladeRig.Q zyx(double rx, double ry, double rz) {
         return axis(SurrenderBladeRig.V.Z, rz).mul(axis(SurrenderBladeRig.V.Y, ry)).mul(axis(SurrenderBladeRig.V.X, rx));
      }

      public static SurrenderBladeRig.Q xyz(double rx, double ry, double rz) {
         return axis(SurrenderBladeRig.V.X, rx).mul(axis(SurrenderBladeRig.V.Y, ry)).mul(axis(SurrenderBladeRig.V.Z, rz));
      }

      public static SurrenderBladeRig.Q basis(SurrenderBladeRig.V a, SurrenderBladeRig.V b, SurrenderBladeRig.V c) {
         double m00 = a.x;
         double m10 = a.y;
         double m20 = a.z;
         double m01 = b.x;
         double m11 = b.y;
         double m21 = b.z;
         double m02 = c.x;
         double m12 = c.y;
         double m22 = c.z;
         double trace = m00 + m11 + m22;
         SurrenderBladeRig.Q q;
         if (trace > 0.0) {
            double s = Math.sqrt(trace + 1.0) * 2.0;
            q = new SurrenderBladeRig.Q(0.25 * s, (m21 - m12) / s, (m02 - m20) / s, (m10 - m01) / s);
         } else if (m00 > m11 && m00 > m22) {
            double s = Math.sqrt(1.0 + m00 - m11 - m22) * 2.0;
            q = new SurrenderBladeRig.Q((m21 - m12) / s, 0.25 * s, (m01 + m10) / s, (m02 + m20) / s);
         } else if (m11 > m22) {
            double s = Math.sqrt(1.0 + m11 - m00 - m22) * 2.0;
            q = new SurrenderBladeRig.Q((m02 - m20) / s, (m01 + m10) / s, 0.25 * s, (m12 + m21) / s);
         } else {
            double s = Math.sqrt(1.0 + m22 - m00 - m11) * 2.0;
            q = new SurrenderBladeRig.Q((m10 - m01) / s, (m02 + m20) / s, (m12 + m21) / s, 0.25 * s);
         }

         return q.unit();
      }

      public static SurrenderBladeRig.Q frame(SurrenderBladeRig.V forward, SurrenderBladeRig.V up) {
         SurrenderBladeRig.V f = forward.unit();
         SurrenderBladeRig.V u = up.reject(f).unit();
         if (u.length() < 0.5) {
            u = SurrenderBladeRig.orthogonal(f);
         }

         return basis(f, u, f.cross(u));
      }

      public SurrenderBladeRig.Q mul(SurrenderBladeRig.Q o) {
         return new SurrenderBladeRig.Q(
            this.w * o.w - this.x * o.x - this.y * o.y - this.z * o.z,
            this.w * o.x + this.x * o.w + this.y * o.z - this.z * o.y,
            this.w * o.y - this.x * o.z + this.y * o.w + this.z * o.x,
            this.w * o.z + this.x * o.y - this.y * o.x + this.z * o.w
         );
      }

      public SurrenderBladeRig.Q conj() {
         return new SurrenderBladeRig.Q(this.w, -this.x, -this.y, -this.z);
      }

      public SurrenderBladeRig.Q unit() {
         double l = Math.sqrt(this.w * this.w + this.x * this.x + this.y * this.y + this.z * this.z);
         return l < 1.0E-12 ? I : new SurrenderBladeRig.Q(this.w / l, this.x / l, this.y / l, this.z / l);
      }

      public SurrenderBladeRig.V apply(SurrenderBladeRig.V v) {
         SurrenderBladeRig.V u = new SurrenderBladeRig.V(this.x, this.y, this.z);
         SurrenderBladeRig.V t = u.cross(v).scale(2.0);
         return v.add(t.scale(this.w)).add(u.cross(t));
      }

      public SurrenderBladeRig.Q mirror() {
         return new SurrenderBladeRig.Q(this.w, this.x, -this.y, -this.z);
      }

      public double dot(SurrenderBladeRig.Q o) {
         return this.w * o.w + this.x * o.x + this.y * o.y + this.z * o.z;
      }

      public SurrenderBladeRig.Q slerp(SurrenderBladeRig.Q o, double t) {
         double d = this.dot(o);
         SurrenderBladeRig.Q b = d < 0.0 ? new SurrenderBladeRig.Q(-o.w, -o.x, -o.y, -o.z) : o;
         d = Math.abs(d);
         if (d > 0.9995) {
            return new SurrenderBladeRig.Q(this.w + (b.w - this.w) * t, this.x + (b.x - this.x) * t, this.y + (b.y - this.y) * t, this.z + (b.z - this.z) * t)
               .unit();
         } else {
            double angle = Math.acos(Math.min(1.0, d));
            double s = Math.sin(angle);
            double a = Math.sin((1.0 - t) * angle) / s;
            double c = Math.sin(t * angle) / s;
            return new SurrenderBladeRig.Q(this.w * a + b.w * c, this.x * a + b.x * c, this.y * a + b.y * c, this.z * a + b.z * c).unit();
         }
      }

      public double angle(SurrenderBladeRig.Q o) {
         return 2.0 * Math.acos(Math.min(1.0, Math.abs(this.dot(o))));
      }

      public static SurrenderBladeRig.Q between(SurrenderBladeRig.V from, SurrenderBladeRig.V to) {
         SurrenderBladeRig.V a = from.unit();
         SurrenderBladeRig.V b = to.unit();
         double d = a.dot(b);
         if (d < -0.999999) {
            return axis(SurrenderBladeRig.orthogonal(a), Math.PI);
         } else {
            SurrenderBladeRig.V c = a.cross(b);
            return new SurrenderBladeRig.Q(1.0 + d, c.x, c.y, c.z).unit();
         }
      }

      public double[] euler(double rx0, double ry0, double rz0) {
         double r00 = 1.0 - 2.0 * (this.y * this.y + this.z * this.z);
         double r10 = 2.0 * (this.x * this.y + this.w * this.z);
         double r20 = 2.0 * (this.x * this.z - this.w * this.y);
         double r21 = 2.0 * (this.y * this.z + this.w * this.x);
         double r22 = 1.0 - 2.0 * (this.x * this.x + this.y * this.y);
         double r01 = 2.0 * (this.x * this.y - this.w * this.z);
         double r11 = 1.0 - 2.0 * (this.x * this.x + this.z * this.z);
         double ry = Math.asin(Math.max(-1.0, Math.min(1.0, -r20)));
         double[] first;
         double[] second;
         if (Math.abs(Math.cos(ry)) < 1.0E-7) {
            double rz = r20 < 0.0 ? rx0 + Math.atan2(-r01, r11) : Math.atan2(-r01, r11) - rx0;
            first = new double[]{rx0, ry, rz};
            second = first;
         } else {
            double rx = Math.atan2(r21, r22);
            double rz = Math.atan2(r10, r00);
            first = new double[]{rx, ry, rz};
            second = new double[]{rx + Math.PI, Math.PI - ry, rz + Math.PI};
         }

         double[] reference = new double[]{rx0, ry0, rz0};

         for (double[] candidate : new double[][]{first, second}) {
            for (int i = 0; i < 3; i++) {
               candidate[i] = near(candidate[i], reference[i]);
            }
         }

         return distance(first, reference) <= distance(second, reference) ? first : second;
      }

      private static double near(double angle, double reference) {
         return angle + Math.rint((reference - angle) / (Math.PI * 2)) * 2.0 * Math.PI;
      }

      private static double distance(double[] a, double[] b) {
         return Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) + Math.abs(a[2] - b[2]);
      }
   }

   private record Reach(SurrenderBladeRig.V pivot, SurrenderBladeRig.Q rotation, double error) {
   }

   public record Result(
      BodyRig.Joint[] joints,
      SurrenderPose.Root root,
      SurrenderBladeRig.X[] bones,
      SurrenderBladeRig.Grip main,
      SurrenderBladeRig.X item,
      SurrenderBladeRig.V tip,
      double mainError,
      double offError,
      double lift,
      double mainHold,
      double offHold
   ) {
   }

   private record Solved(SurrenderBladeRig.X bone, double error, double held) {
   }

   public static enum Space {
      TORSO,
      HEAD,
      MODEL;
   }

   public record V(double x, double y, double z) {
      public static final SurrenderBladeRig.V ZERO = new SurrenderBladeRig.V(0.0, 0.0, 0.0);
      public static final SurrenderBladeRig.V X = new SurrenderBladeRig.V(1.0, 0.0, 0.0);
      public static final SurrenderBladeRig.V Y = new SurrenderBladeRig.V(0.0, 1.0, 0.0);
      public static final SurrenderBladeRig.V Z = new SurrenderBladeRig.V(0.0, 0.0, 1.0);

      public SurrenderBladeRig.V add(SurrenderBladeRig.V o) {
         return new SurrenderBladeRig.V(this.x + o.x, this.y + o.y, this.z + o.z);
      }

      public SurrenderBladeRig.V sub(SurrenderBladeRig.V o) {
         return new SurrenderBladeRig.V(this.x - o.x, this.y - o.y, this.z - o.z);
      }

      public SurrenderBladeRig.V scale(double s) {
         return new SurrenderBladeRig.V(this.x * s, this.y * s, this.z * s);
      }

      public SurrenderBladeRig.V mul(SurrenderBladeRig.V o) {
         return new SurrenderBladeRig.V(this.x * o.x, this.y * o.y, this.z * o.z);
      }

      public double dot(SurrenderBladeRig.V o) {
         return this.x * o.x + this.y * o.y + this.z * o.z;
      }

      public SurrenderBladeRig.V cross(SurrenderBladeRig.V o) {
         return new SurrenderBladeRig.V(this.y * o.z - this.z * o.y, this.z * o.x - this.x * o.z, this.x * o.y - this.y * o.x);
      }

      public double length() {
         return Math.sqrt(this.dot(this));
      }

      public SurrenderBladeRig.V unit() {
         double l = this.length();
         return l < 1.0E-12 ? ZERO : this.scale(1.0 / l);
      }

      public SurrenderBladeRig.V lerp(SurrenderBladeRig.V o, double t) {
         return new SurrenderBladeRig.V(this.x + (o.x - this.x) * t, this.y + (o.y - this.y) * t, this.z + (o.z - this.z) * t);
      }

      public SurrenderBladeRig.V mirror() {
         return new SurrenderBladeRig.V(-this.x, this.y, this.z);
      }

      public SurrenderBladeRig.V reject(SurrenderBladeRig.V axis) {
         return this.sub(axis.scale(this.dot(axis)));
      }

      public boolean finite() {
         return Double.isFinite(this.x) && Double.isFinite(this.y) && Double.isFinite(this.z);
      }

      public static SurrenderBladeRig.V direction(double yaw, double pitch) {
         return new SurrenderBladeRig.V(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch));
      }
   }

   public record X(SurrenderBladeRig.V t, SurrenderBladeRig.Q r) {
      public static final SurrenderBladeRig.X I = new SurrenderBladeRig.X(SurrenderBladeRig.V.ZERO, SurrenderBladeRig.Q.I);

      public static SurrenderBladeRig.X at(SurrenderBladeRig.V t) {
         return new SurrenderBladeRig.X(t, SurrenderBladeRig.Q.I);
      }

      public SurrenderBladeRig.X mul(SurrenderBladeRig.X o) {
         return new SurrenderBladeRig.X(this.t.add(this.r.apply(o.t)), this.r.mul(o.r));
      }

      public SurrenderBladeRig.V apply(SurrenderBladeRig.V v) {
         return this.t.add(this.r.apply(v));
      }

      public SurrenderBladeRig.V rotate(SurrenderBladeRig.V v) {
         return this.r.apply(v);
      }

      public SurrenderBladeRig.X inverse() {
         SurrenderBladeRig.Q c = this.r.conj();
         return new SurrenderBladeRig.X(c.apply(this.t).scale(-1.0), c);
      }

      public SurrenderBladeRig.X lerp(SurrenderBladeRig.X o, double s) {
         return new SurrenderBladeRig.X(this.t.lerp(o.t, s), this.r.slerp(o.r, s));
      }

      public SurrenderBladeRig.X mirror() {
         return new SurrenderBladeRig.X(this.t.mirror(), this.r.mirror());
      }

      public BodyMesh.Frame frame() {
         double[] e = SurrenderBladeRig.matrix(this.r);
         return new BodyMesh.Frame(
            new double[]{e[0], e[1], e[2], this.t.x / 16.0, e[3], e[4], e[5], this.t.y / 16.0, e[6], e[7], e[8], this.t.z / 16.0, 0.0, 0.0, 0.0, 1.0}
         );
      }
   }
}
