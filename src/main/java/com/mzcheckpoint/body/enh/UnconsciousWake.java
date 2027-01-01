/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

public final class UnconsciousWake {
   public static final int LEFT = 1;
   public static final int RIGHT = 2;
   static final int[] UPPER = new int[]{4, 0, 1, 5};
   static final int[] ALL = new int[]{0, 1, 2, 3, 4, 5};

   private UnconsciousWake() {
   }

   static double window(double e, double from, double to) {
      if (to > from && !(e <= from) && !(e >= to)) {
         double s = Math.sin(Math.PI * (e - from) / (to - from));
         return s * s;
      } else {
         return 0.0;
      }
   }

   static double[] frame(BodyRig.Joint j) {
      double[] q = SurrenderRig.quaternion(SurrenderRig.rotation(j));
      return new double[]{j.x(), j.y(), j.z(), q[0], q[1], q[2], q[3]};
   }

   static BodyRig.Joint joint(double[] f) {
      return SurrenderRig.joint(new BodyMesh.Point(f[0], f[1], f[2]), SurrenderRig.matrix(new double[]{f[3], f[4], f[5], f[6]}));
   }

   static double[] mix(double[] a, double[] b, double t) {
      double[] out = new double[7];

      for (int i = 0; i < 3; i++) {
         out[i] = a[i] + (b[i] - a[i]) * t;
      }

      double dot = a[3] * b[3] + a[4] * b[4] + a[5] * b[5] + a[6] * b[6];
      double wa = 1.0 - t;
      double wb = t;
      if (dot < 0.9995) {
         double theta = Math.acos(Math.max(-1.0, Math.min(1.0, dot)));
         double sin = Math.sin(theta);
         if (sin > 1.0E-6) {
            wa = Math.sin((1.0 - t) * theta) / sin;
            wb = Math.sin(t * theta) / sin;
         }
      }

      double n = 0.0;

      for (int i = 3; i < 7; i++) {
         out[i] = a[i] * wa + b[i] * wb;
         n += out[i] * out[i];
      }

      n = Math.sqrt(n);

      for (int i = 3; i < 7; i++) {
         out[i] /= n;
      }

      return out;
   }

   static void turn(BodyRig.Joint[] j, int part, double[] m) {
      j[part] = SurrenderRig.joint(new BodyMesh.Point(j[part].x(), j[part].y(), j[part].z()), SurrenderRig.mul(m, SurrenderRig.rotation(j[part])));
   }

   static void around(BodyRig.Joint[] j, int[] parts, BodyMesh.Point center, double[] m) {
      for (int part : parts) {
         BodyMesh.Point p = new BodyMesh.Point(j[part].x(), j[part].y(), j[part].z()).subtract(center);
         j[part] = SurrenderRig.joint(center.add(SurrenderRig.apply(m, p)), SurrenderRig.mul(m, SurrenderRig.rotation(j[part])));
      }
   }

   static BodyMesh.Point end(BodyRig.Joint j, double length) {
      return new BodyMesh.Point(j.x(), j.y(), j.z()).add(SurrenderRig.apply(SurrenderRig.rotation(j), new BodyMesh.Point(0.0, length, 0.0)));
   }

   static void upper(BodyRig.Joint[] j, double[] m) {
      around(j, UPPER, end(j[4], 12.0), m);
   }

   static void whole(BodyRig.Joint[] j, double[] m) {
      around(j, ALL, end(j[2], 12.0).add(end(j[3], 12.0)).scale(0.5), m);
   }

   static SurrenderSetup setup(boolean slim) {
      return SurrenderSetup.builder(0L).slim(slim).headroom(3.0).clear(2.5, 2.5, 2.5).build();
   }

   static SurrenderPose align(SurrenderPose pose, boolean slim, double[] center) {
      SurrenderPose p = UnconsciousPoses.explicit(pose, slim);
      p = UnconsciousPoses.turned(p, -UnconsciousPoses.heading(p, slim));
      p = UnconsciousPoses.centered(p, slim, center[0], center[1]);
      return UnconsciousPoses.grounded(p, slim, 0.0);
   }

   static SurrenderPose prone(boolean slim) {
      return UnconsciousPoses.grounded(UnconsciousPoses.explicit(SurrenderCollapse.lying(setup(slim), true), slim), slim, 0.0);
   }

   static double[] hips(SurrenderPose pose) {
      BodyMesh.Point l = SurrenderRig.point(pose, 2, new BodyMesh.Point(0.0, 0.0, 0.0));
      BodyMesh.Point r = SurrenderRig.point(pose, 3, new BodyMesh.Point(0.0, 0.0, 0.0));
      return new double[]{(l.x() + r.x()) / 2.0, (l.z() + r.z()) / 2.0};
   }

   static double side(boolean left) {
      return left ? 1.0 : -1.0;
   }

   static void guard(SurrenderRig.Body b, boolean left, boolean lying) {
      if (lying) {
         b.arm(left, 0.14, 0.0, -side(left) * 0.14);
      } else {
         b.arm(left, -0.55, 0.0, side(left) * 0.42);
      }
   }

   static SurrenderPose palms(boolean slim, SurrenderPose prone, UnconsciousWake.Style style, double lift, double head, double forward, double out) {
      SurrenderPose.Root r = prone.root();
      SurrenderRig.Body b = new SurrenderRig.Body(slim);
      b.root(new SurrenderPose.Root(r.x(), r.y(), r.z(), r.pitch() - lift, r.yaw(), 0.0, false));
      boolean one = style.arm(true) != style.arm(false);
      double twist = one ? (style.arm(true) ? -0.2 : 0.2) * Math.min(1.0, lift / 0.34) : 0.0;
      b.head(head, 0.0, 0.0).spine(-0.08, 0.0, twist).floor(0.0);
      BodyMesh.Point l = b.shoulder(true);
      BodyMesh.Point rr = b.shoulder(false);
      double mx = (l.x() + rr.x()) / 2.0;

      for (boolean left : new boolean[]{true, false}) {
         if (style.arm(left)) {
            guard(b, left, true);
         } else {
            BodyMesh.Point s = left ? l : rr;
            double x = one ? mx + (s.x() - mx) * (0.35 + out * 0.4) : s.x() + (s.x() - mx) * out;
            b.reach(left, new BodyMesh.Point(x, 0.0, s.z() + forward), 0.0);
         }
      }

      return UnconsciousPoses.grounded(b.pose(), slim, 0.0);
   }

   static SurrenderPose quad(boolean slim, double[] at, UnconsciousWake.Style style) {
      SurrenderRig.Body b = new SurrenderRig.Body(slim);
      b.root(new SurrenderPose.Root(at[0], 0.0, at[1], 0.0, 0.0, 0.0, false));
      b.leg(true, 0.85, 0.0, -0.09).leg(false, 0.95, 0.0, 0.09);
      b.groundLegs();
      boolean none = style.arm(true) && style.arm(false);
      boolean one = style.arm(true) != style.arm(false);
      b.spine(none ? 0.62 : (one ? 1.22 : 1.38), one ? (style.arm(true) ? -0.1 : 0.1) : 0.0, 0.0).head(none ? -0.3 : -1.05, 0.0, 0.0).floor(0.0);
      BodyMesh.Point l = b.shoulder(true);
      BodyMesh.Point r = b.shoulder(false);
      double mx = (l.x() + r.x()) / 2.0;

      for (boolean left : new boolean[]{true, false}) {
         if (style.arm(left)) {
            guard(b, left, false);
         } else {
            BodyMesh.Point s = left ? l : r;
            double x = one ? mx + (s.x() - mx) * 0.4 : s.x();
            b.reach(left, new BodyMesh.Point(x, 0.0, s.z() + 0.03), 0.0);
         }
      }

      return UnconsciousPoses.grounded(b.pose(), slim, 0.0);
   }

   static BodyMesh.Point knee(SurrenderRig.Body b, boolean lead, double along) {
      return SurrenderRig.point(b.root(), b.joints()[lead ? 2 : 3], new BodyMesh.Point(0.0, along, -2.4)).add(new BodyMesh.Point(0.0, 0.03, 0.0));
   }

   static SurrenderPose kneel(boolean slim, double[] at, UnconsciousWake.Style style, boolean lead, boolean hand) {
      SurrenderRig.Body b = new SurrenderRig.Body(slim);
      b.root(new SurrenderPose.Root(at[0], 0.0, at[1], 0.0, 0.0, 0.0, false));
      b.leg(lead, 0.74, 0.0, -side(lead) * 0.07).leg(!lead, 1.48, 0.0, side(lead) * 0.06);
      b.groundLegs();
      b.spine(0.42, -side(lead) * 0.05, 0.0).head(-0.28, 0.0, 0.0).floor(0.0);
      boolean grab = hand && !style.arm(lead);
      boolean other = hand && style.arm(lead) && !style.arm(!lead);

      for (boolean left : new boolean[]{true, false}) {
         if (style.arm(left)) {
            guard(b, left, false);
         } else if ((left != lead || !grab) && (left == lead || !other)) {
            b.arm(left, -0.42, 0.0, side(left) * -0.12);
         } else {
            b.reach(left, knee(b, lead, 3.5), 0.0);
         }
      }

      return UnconsciousPoses.grounded(b.pose(), slim, 0.0);
   }

   static SurrenderPose stoop(boolean slim, double[] at, UnconsciousWake.Style style, boolean lead, int hands, double bend) {
      SurrenderRig.Body b = new SurrenderRig.Body(slim);
      b.root(new SurrenderPose.Root(at[0], 0.0, at[1], 0.0, 0.0, 0.0, false));
      b.leg(lead, -0.2, 0.0, -side(lead) * 0.06).leg(!lead, 0.1, 0.0, side(lead) * 0.05);
      b.groundLegs();
      b.spine(bend, 0.0, 0.0).head(-0.5, 0.0, 0.0).floor(0.0);

      for (boolean left : new boolean[]{true, false}) {
         if (style.arm(left)) {
            guard(b, left, false);
         } else {
            boolean grab = hands == 2 || hands == 1 && left == lead != style.arm(lead);
            if (grab) {
               b.reach(left, knee(b, left, 5.5), 0.0);
            } else {
               b.arm(left, -bend * 0.8, 0.0, -side(left) * 0.12);
            }
         }
      }

      return UnconsciousPoses.grounded(b.pose(), slim, 0.0);
   }

   static SurrenderPose stagger(boolean slim, double[] at, UnconsciousWake.Style style, boolean toward) {
      SurrenderRig.Body b = new SurrenderRig.Body(slim);
      b.root(new SurrenderPose.Root(at[0], 0.0, at[1], 0.0, 0.0, 0.0, false));
      double s = side(toward);
      b.leg(true, -0.06, 0.0, -0.11).leg(false, 0.08, 0.0, 0.11);
      b.groundLegs();
      b.spine(0.2, s * 0.17, 0.0).head(-0.12, 0.0, -s * 0.14);

      for (boolean left : new boolean[]{true, false}) {
         if (style.arm(left)) {
            guard(b, left, false);
         } else if (left == toward) {
            b.arm(left, -0.3, 0.0, -side(left) * 0.62);
         } else {
            b.arm(left, -0.15, 0.0, -side(left) * 0.22);
         }
      }

      return UnconsciousPoses.grounded(b.pose(), slim, 0.0);
   }

   static double nod(SurrenderPose pose, boolean slim) {
      BodyRig.Joint[] up = (BodyRig.Joint[])pose.joints().clone();
      BodyRig.Joint[] down = (BodyRig.Joint[])pose.joints().clone();
      turn(up, 0, SurrenderRig.rotX(0.3));
      turn(down, 0, SurrenderRig.rotX(-0.3));
      return bottom(new SurrenderPose(up, pose.root()), 0, slim) >= bottom(new SurrenderPose(down, pose.root()), 0, slim) ? 1.0 : -1.0;
   }

   static double bottom(SurrenderPose pose, int part, boolean slim) {
      double[] b = SurrenderRig.box(part, slim);
      return SurrenderRig.partFrame(pose.root(), pose.joint(part)).minimumY(b[0] / 16.0, b[1] / 16.0, b[2] / 16.0, b[3] / 16.0, b[4] / 16.0, b[5] / 16.0);
   }

   static SurrenderPose spread(SurrenderPose pose, boolean slim, UnconsciousWake.Style style) {
      BodyRig.Joint[] j = (BodyRig.Joint[])pose.joints().clone();
      double nod = nod(pose, slim);
      turn(j, 0, SurrenderRig.rotX(nod * 0.38));
      double mid = (j[1].x() + j[5].x()) / 2.0;

      for (int part : new int[]{1, 5}) {
         if (!style.arm(part == 1)) {
            BodyRig.Joint[] a = (BodyRig.Joint[])j.clone();
            BodyRig.Joint[] b = (BodyRig.Joint[])j.clone();
            turn(a, part, SurrenderRig.rotY(1.4));
            turn(b, part, SurrenderRig.rotY(-1.4));
            double ha = Math.abs(end(a[part], 10.0).x() - mid);
            double hb = Math.abs(end(b[part], 10.0).x() - mid);
            j[part] = ha >= hb ? a[part] : b[part];
         }
      }

      return new SurrenderPose(j, pose.root());
   }

   static SurrenderPose placed(SurrenderPose pose, double yaw, double[] shift) {
      return UnconsciousPoses.moved(UnconsciousPoses.turned(pose, yaw), shift[0], 0.0, shift[1]);
   }

   static double[] rotate(double[] p, double yaw) {
      double c = Math.cos(yaw);
      double s = Math.sin(yaw);
      return new double[]{p[0] * c + p[1] * s, -p[0] * s + p[1] * c};
   }

   public static UnconsciousWake.Plan plan(SurrenderPose from, UnconsciousRecord.Wake kind, SurrenderPose end, double target, boolean slim, double levelTo) {
      return plan(from, kind, end, target, slim, levelTo, UnconsciousWake.Style.CALM);
   }

   public static UnconsciousWake.Plan plan(
      SurrenderPose from, UnconsciousRecord.Wake kind, SurrenderPose end, double target, boolean slim, double levelTo, UnconsciousWake.Style style
   ) {
      if (style == null) {
         style = UnconsciousWake.Style.CALM;
      }

      Random random = new Random(style.seed() * -7046029254386353131L + 7146057691288625177L);
      double tempo = (0.88 + 0.24 * random.nextDouble()) * (1.0 + 0.3 * style.pain() + 0.15 * style.dizzy());
      double[] phase = new double[11];

      for (int i = 0; i < phase.length; i++) {
         phase[i] = random.nextDouble() * Math.PI * 2.0;
      }

      boolean lead = random.nextBoolean();
      boolean hand = style.pain() + style.dizzy() > 0.35 || random.nextDouble() < 0.55;
      boolean wobble = style.dizzy() > 0.3 || random.nextDouble() < 0.3;
      boolean toward = random.nextBoolean();
      SurrenderPose start = UnconsciousPoses.explicit(from, slim);
      double[] origin = UnconsciousPoses.center(start, slim);
      SurrenderPose prone = prone(slim);
      double[] c0 = UnconsciousPoses.center(prone, slim);
      SurrenderPose supine = align(SurrenderCollapse.lying(setup(slim), false), slim, c0);
      SurrenderPose left = align(SurrenderCollapse.side(setup(slim), true), slim, c0);
      SurrenderPose right = align(SurrenderCollapse.side(setup(slim), false), slim, c0);
      double[] r0 = rotate(c0, target);
      double[] shift = new double[]{origin[0] - r0[0], origin[1] - r0[1]};
      SurrenderPose.Root common = new SurrenderPose.Root(origin[0], 0.0, origin[1], 0.0, target, 0.0, false);
      List<SurrenderPose> keys = new ArrayList<>();
      List<Integer> ticks = new ArrayList<>();
      keys.add(UnconsciousPoses.common(start, common, slim));
      int facing = SurrenderCollapse.facing(start);
      SurrenderPose side = left;
      if (facing >= 0) {
         SurrenderPose l = UnconsciousPoses.common(placed(left, target, shift), common, slim);
         SurrenderPose r = UnconsciousPoses.common(placed(right, target, shift), common, slim);
         double dl = UnconsciousPoses.distance(keys.get(0), l);
         double dr = UnconsciousPoses.distance(keys.get(0), r);
         side = Math.abs(dl - dr) < 0.05 ? (random.nextBoolean() ? left : right) : (dl <= dr ? left : right);
      }

      if (facing > 0) {
         add(keys, ticks, placed(supine, target, shift), common, slim, time(12.0, tempo, random));
         add(keys, ticks, placed(side, target, shift), common, slim, time(10.0, tempo, random));
         add(keys, ticks, placed(prone, target, shift), common, slim, time(7.0, tempo, random));
      } else if (facing == 0) {
         add(keys, ticks, placed(side, target, shift), common, slim, time(12.0, tempo, random));
         add(keys, ticks, placed(prone, target, shift), common, slim, time(8.0, tempo, random));
      } else {
         add(keys, ticks, placed(prone, target, shift), common, slim, time(12.0, tempo, random));
      }

      double stir = ticks.get(0) + 5;
      double effortFrom = total(ticks);
      boolean none = style.arm(true) && style.arm(false);
      double riseFrom;
      double[] anchor;
      double effortTo;
      if (kind == UnconsciousRecord.Wake.RISE) {
         double[] h = hips(prone);
         if (!none) {
            keys.add(spread(keys.get(keys.size() - 1), slim, style));
            ticks.add(time(8.0, tempo, random));
            add(
               keys,
               ticks,
               placed(palms(slim, prone, style, 0.19, -0.5, 0.0, 0.25), target, shift),
               common,
               slim,
               time(10.0, tempo * (1.0 + 0.3 * style.pain()), random)
            );
            add(keys, ticks, placed(palms(slim, prone, style, 0.36, -0.55, -0.04, 0.0), target, shift), common, slim, time(6.0, tempo, random));
         }

         add(keys, ticks, placed(quad(slim, h, style), target, shift), common, slim, time(none ? 12.0 : 8.0, tempo, random));
         effortTo = total(ticks);
         riseFrom = effortTo - 2.0;
         add(keys, ticks, placed(kneel(slim, h, style, lead, hand), target, shift), common, slim, time(9.0, tempo, random));
         add(
            keys,
            ticks,
            placed(stoop(slim, h, style, lead, hand ? (style.pain() > 0.5 ? 2 : 1) : 0, 0.78 + 0.2 * random.nextDouble()), target, shift),
            common,
            slim,
            time(9.0, tempo, random)
         );
         if (wobble) {
            add(keys, ticks, placed(stagger(slim, h, style, toward), target, shift), common, slim, time(8.0, tempo, random));
         }

         anchor = h;
         ticks.add(time(10.0, tempo, random));
      } else {
         keys.add(spread(keys.get(keys.size() - 1), slim, style));
         ticks.add(time(9.0, tempo, random));
         effortTo = total(ticks) + 10.0;
         riseFrom = total(ticks);
         SurrenderPose std = UnconsciousPoses.turned(UnconsciousPoses.explicit(end, slim), -target);
         double[] ec = UnconsciousPoses.center(std, slim);
         anchor = new double[]{c0[0] - ec[0], c0[1] - ec[1]};
         ticks.add(time(13.0, tempo, random));
      }

      double[] a = rotate(anchor, target);
      double[] to = new double[]{shift[0] + a[0], shift[1] + a[1]};
      keys.add(UnconsciousPoses.common(UnconsciousPoses.moved(UnconsciousPoses.explicit(end, slim), to[0], 0.0, to[1]), common, slim));
      int[] t = new int[ticks.size()];
      int length = 0;

      for (int i = 0; i < t.length; i++) {
         t[i] = ticks.get(i);
         length += t[i];
      }

      double stand = length;
      boolean rise = kind == UnconsciousRecord.Wake.RISE;
      length += rise ? time(18.0, 1.0 + 0.5 * style.dizzy(), random) : 6;
      double[][][] frames = new double[keys.size()][6][];

      for (int k = 0; k < keys.size(); k++) {
         for (int i = 0; i < 6; i++) {
            frames[k][i] = frame(keys.get(k).joint(i));
            if (k > 0
               && frames[k][i][3] * frames[k - 1][i][3]
                     + frames[k][i][4] * frames[k - 1][i][4]
                     + frames[k][i][5] * frames[k - 1][i][5]
                     + frames[k][i][6] * frames[k - 1][i][6]
                  < 0.0) {
               for (int c = 3; c < 7; c++) {
                  frames[k][i][c] = -frames[k][i][c];
               }
            }
         }
      }

      UnconsciousWake.Motion motion = new UnconsciousWake.Motion(
         stir,
         effortFrom,
         Math.min(effortTo, (double)length),
         riseFrom,
         stand,
         0.018 + 0.015 * style.pain() + 0.006 * style.dizzy(),
         0.014 + 0.024 * style.pain(),
         rise ? 0.05 + 0.09 * style.dizzy() + 0.015 * style.pain() : 0.0,
         2.0 + 2.5 * style.dizzy(),
         16.0 + 6.0 * random.nextDouble(),
         nod(keys.get(0), slim),
         phase
      );
      return new UnconsciousWake.Plan(
         keys.toArray(new SurrenderPose[0]),
         t,
         origin,
         to,
         UnconsciousPoses.lowest(start, slim),
         levelTo + UnconsciousPoses.lowest(end, slim),
         length,
         motion,
         frames
      );
   }

   static void add(List<SurrenderPose> keys, List<Integer> ticks, SurrenderPose pose, SurrenderPose.Root common, boolean slim, int duration) {
      keys.add(UnconsciousPoses.common(pose, common, slim));
      ticks.add(duration);
   }

   static int time(double base, double tempo, Random random) {
      return Math.max(3, (int)Math.round(base * tempo * (0.88 + 0.24 * random.nextDouble())));
   }

   static double total(List<Integer> ticks) {
      double t = 0.0;

      for (int v : ticks) {
         t += v;
      }

      return t;
   }

   record Motion(
      double stir,
      double effortFrom,
      double effortTo,
      double riseFrom,
      double stand,
      double breath,
      double tremor,
      double sway,
      double lag,
      double period,
      double nod,
      double[] phase
   ) {
   }

   public record Plan(
      SurrenderPose[] keys,
      int[] ticks,
      double[] from,
      double[] to,
      double levelFrom,
      double levelTo,
      int length,
      UnconsciousWake.Motion motion,
      double[][][] frames
   ) {
      public double progress(double elapsed) {
         return SurrenderCurves.smooth(Math.max(0.0, Math.min(1.0, elapsed / Math.max(1, this.length))));
      }

      public double[] reference(double elapsed) {
         double s = this.progress(elapsed);
         return new double[]{this.from[0] + (this.to[0] - this.from[0]) * s, this.from[1] + (this.to[1] - this.from[1]) * s};
      }

      public double knot(int index) {
         double t = 0.0;

         for (int i = 0; i < Math.min(index, this.ticks.length); i++) {
            t += this.ticks[i];
         }

         return t;
      }

      public SurrenderPose pose(double elapsed, boolean slim) {
         double e = Math.max(0.0, Math.min((double)this.length, elapsed));
         BodyRig.Joint[] joints = new BodyRig.Joint[6];

         for (int i = 0; i < 6; i++) {
            joints[i] = this.sample(i, e);
         }

         double late = UnconsciousWake.window(e, this.motion.riseFrom, this.length);
         if (this.motion.lag > 0.0 && late > 0.0) {
            BodyRig.Joint head = joints[0];
            BodyRig.Joint turned = this.sample(0, e - this.motion.lag * late);
            joints[0] = new BodyRig.Joint(head.x(), head.y(), head.z(), turned.rx(), turned.ry(), turned.rz());
         }

         this.layer(joints, e);
         SurrenderPose pose = new SurrenderPose(joints, this.keys[0].root());
         return UnconsciousPoses.grounded(pose, slim, this.levelFrom + (this.levelTo - this.levelFrom) * this.progress(elapsed));
      }

      public SurrenderPose pose(double elapsed, boolean slim, SurrenderPose end, double level) {
         SurrenderPose current = this.pose(elapsed, slim);
         double amount = this.progress(elapsed);
         if (amount == 0.0) {
            return current;
         } else {
            SurrenderPose desired = UnconsciousPoses.common(
               UnconsciousPoses.moved(UnconsciousPoses.explicit(end, slim), this.to[0], 0.0, this.to[1]), this.keys[0].root(), slim
            );
            SurrenderPose fixed = this.keys[this.keys.length - 1];
            BodyRig.Joint[] joints = current.joints();

            for (int i = 0; i < 6; i++) {
               BodyRig.Joint a = fixed.joint(i);
               BodyRig.Joint b = SurrenderRig.blend(a, desired.joint(i), amount);
               BodyRig.Joint j = joints[i];
               double[] r = SurrenderRig.rotation(a);
               double[] inverse = new double[]{r[0], r[3], r[6], r[1], r[4], r[7], r[2], r[5], r[8]};
               double[] correction = SurrenderRig.mul(SurrenderRig.rotation(b), inverse);
               joints[i] = SurrenderRig.joint(
                  new BodyMesh.Point(j.x() + b.x() - a.x(), j.y() + b.y() - a.y(), j.z() + b.z() - a.z()),
                  SurrenderRig.mul(correction, SurrenderRig.rotation(j))
               );
            }

            double targetLevel = level + UnconsciousPoses.lowest(end, slim);
            return UnconsciousPoses.grounded(current.withJoints(joints), slim, this.levelFrom + (targetLevel - this.levelFrom) * amount);
         }
      }

      BodyRig.Joint sample(int part, double t) {
         int n = this.ticks.length;
         int k = 0;

         double start;
         for (start = 0.0; k < n - 1 && t > start + this.ticks[k]; k++) {
            start += this.ticks[k];
         }

         double span = Math.max(1, this.ticks[k]);
         double u = Math.max(0.0, Math.min(1.0, (t - start) / span));
         if (n == 1) {
            u = u * u * (3.0 - 2.0 * u);
         } else if (k == 0) {
            u = u * u * (2.0 - u);
         } else if (k == n - 1) {
            u *= 1.0 + u - u * u;
         }

         if (u <= 0.0) {
            return this.keys[k].joint(part);
         } else if (u >= 1.0) {
            return this.keys[k + 1].joint(part);
         } else {
            double before = k == 0 ? span : Math.max(1, this.ticks[k - 1]);
            double after = k == n - 1 ? span : Math.max(1, this.ticks[k + 1]);
            double[] p0 = this.frames[Math.max(0, k - 1)][part];
            double[] p1 = this.frames[k][part];
            double[] p2 = this.frames[k + 1][part];
            double[] p3 = this.frames[Math.min(n, k + 2)][part];
            double x = u * span;
            double t3 = span + after;
            double[] a1 = UnconsciousWake.mix(p0, p1, (x + before) / before);
            double[] a2 = UnconsciousWake.mix(p1, p2, x / span);
            double[] a3 = UnconsciousWake.mix(p2, p3, (x - span) / after);
            double[] b1 = UnconsciousWake.mix(a1, a2, (x + before) / (span + before));
            double[] b2 = UnconsciousWake.mix(a2, a3, x / t3);
            return UnconsciousWake.joint(UnconsciousWake.mix(b1, b2, x / span));
         }
      }

      void layer(BodyRig.Joint[] j, double e) {
         UnconsciousWake.Motion m = this.motion;
         double[] ph = m.phase;
         double stir = UnconsciousWake.window(e, 0.0, m.stir);
         if (stir > 0.0) {
            UnconsciousWake.turn(j, 0, SurrenderRig.rotX(m.nod * 0.42 * stir));
            UnconsciousWake.upper(j, SurrenderRig.rotX(-0.08 * UnconsciousWake.window(e, 0.0, m.stir * 0.7)));

            for (int side = 0; side < 2; side++) {
               double wave = Math.sin(e * 0.9 + ph[side]) * 0.6 + Math.sin(e * 1.45 + ph[side + 2]) * 0.4;
               UnconsciousWake.turn(j, side == 0 ? 1 : 5, SurrenderRig.rotY(0.26 * stir * wave));
            }
         }

         double breathe = UnconsciousWake.window(e, 0.0, this.length) * m.breath * Math.sin((Math.PI * 2) * e / 19.0 + ph[4]);
         if (breathe != 0.0) {
            UnconsciousWake.upper(j, SurrenderRig.rotX(-breathe));
         }

         double effort = UnconsciousWake.window(e, m.effortFrom, m.effortTo);
         if (effort > 0.0) {
            double shake = Math.sin(e * 2.3 + ph[5]) * 0.6 + Math.sin(e * 3.6 + ph[6]) * 0.4;
            UnconsciousWake.upper(j, SurrenderRig.rotX(m.tremor * effort * shake));
            UnconsciousWake.turn(j, 1, SurrenderRig.rotZ(m.tremor * 0.8 * effort * Math.sin(e * 2.9 + ph[7])));
            UnconsciousWake.turn(j, 5, SurrenderRig.rotZ(m.tremor * 0.8 * effort * Math.sin(e * 3.3 + ph[8])));
         }

         double sway = UnconsciousWake.window(e, m.stand - 8.0, this.length);
         if (sway > 0.0 && m.sway > 0.0) {
            double a = m.sway * sway;
            double w = (Math.PI * 2) * (e - m.stand) / m.period;
            double roll = a * Math.sin(w + ph[9]);
            double pitch = a * 0.55 * Math.sin(w * 0.63 + ph[10]);
            UnconsciousWake.whole(j, SurrenderRig.mul(SurrenderRig.rotZ(roll), SurrenderRig.rotX(pitch)));
            UnconsciousWake.upper(j, SurrenderRig.rotZ(-0.45 * a * Math.sin(w - 0.9 + ph[9])));
            UnconsciousWake.turn(j, 1, SurrenderRig.rotZ(-2.2 * a * (0.6 + 0.4 * Math.sin(w + ph[9]))));
            UnconsciousWake.turn(j, 5, SurrenderRig.rotZ(2.2 * a * (0.6 - 0.4 * Math.sin(w + ph[9]))));
         }
      }
   }

   public static final class Session {
      private Object owner;
      private UnconsciousWake.Plan cached;

      public synchronized UnconsciousWake.Plan plan(Object session, Supplier<UnconsciousWake.Plan> factory) {
         if (this.cached == null || this.owner != session) {
            this.cached = factory.get();
            this.owner = session;
         }

         return this.cached;
      }
   }

   public record Style(long seed, int broken, double pain, double dizzy) {
      public static final UnconsciousWake.Style CALM = new UnconsciousWake.Style(0L, 0, 0.0, 0.0);

      public Style(long seed, int broken, double pain, double dizzy) {
         broken &= 3;
         pain = Double.isFinite(pain) ? Math.max(0.0, Math.min(1.0, pain)) : 0.0;
         dizzy = Double.isFinite(dizzy) ? Math.max(0.0, Math.min(1.0, dizzy)) : 0.0;
         this.seed = seed;
         this.broken = broken;
         this.pain = pain;
         this.dizzy = dizzy;
      }

      public boolean arm(boolean left) {
         return (this.broken & (left ? 1 : 2)) != 0;
      }

      public int pack() {
         return this.broken | (int)Math.round(this.pain * 15.0) << 2 | (int)Math.round(this.dizzy * 15.0) << 6;
      }

      public static UnconsciousWake.Style unpack(long seed, int bits) {
         return new UnconsciousWake.Style(seed, bits & 3, (bits >> 2 & 15) / 15.0, (bits >> 6 & 15) / 15.0);
      }
   }
}
