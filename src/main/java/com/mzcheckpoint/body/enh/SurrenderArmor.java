/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.DoubleFunction;

public final class SurrenderArmor {
   public static final String HEAD = "armor_head";
   public static final String CHEST = "armor_chest";
   public static final String MAIN = "held_main";
   public static final String OFF = "held_off";
   public static final int HELMET_TICKS = 36;
   public static final int CHEST_TICKS = 42;
   static final double STEP = 0.25;
   private static final Map<String, SurrenderArmor.Swing> SWINGS = Collections.synchronizedMap(
      new LinkedHashMap<String, SurrenderArmor.Swing>(32, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, SurrenderArmor.Swing> eldest) {
            return this.size() > 128;
         }
      }
   );

   private SurrenderArmor() {
   }

   public static boolean head(SurrenderSetup setup) {
      return setup.param("armor_head", 0.0) > 0.5;
   }

   public static boolean chest(SurrenderSetup setup) {
      return setup.param("armor_chest", 0.0) > 0.5;
   }

   public static boolean any(SurrenderSetup setup) {
      return head(setup) || chest(setup);
   }

   public static int ticks(SurrenderSetup setup) {
      return (head(setup) ? 36 : 0) + (chest(setup) ? 42 : 0);
   }

   static boolean mainBusy(SurrenderSetup setup) {
      return setup.param("held_main", 0.0) > 0.5;
   }

   static boolean offBusy(SurrenderSetup setup) {
      return setup.param("held_off", 0.0) > 0.5;
   }

   public static boolean twoHanded(SurrenderSetup setup) {
      return !mainBusy(setup) && !offBusy(setup) && setup.usableArms() >= 2 && setup.posture() != SurrenderSetup.Posture.CLIMB && !setup.lying();
   }

   static boolean broken(SurrenderSetup setup, boolean left) {
      return (setup.broken() & (left ? 1 : 2)) != 0;
   }

   public static boolean leftCarry(SurrenderSetup setup) {
      boolean left = (offBusy(setup) && !mainBusy(setup)) == setup.leftHanded();
      if (broken(setup, left) && !broken(setup, !left)) {
         left = !left;
      }

      return left;
   }

   public static boolean mainCarry(SurrenderSetup setup) {
      return leftCarry(setup) == setup.leftHanded();
   }

   public static boolean hidden(SurrenderSetup setup) {
      return mainCarry(setup) ? mainBusy(setup) : offBusy(setup);
   }

   public static List<SurrenderEvent> events(SurrenderSetup setup) {
      List<SurrenderEvent> out = new ArrayList<>();
      int hand = leftCarry(setup) ? 1 : 2;
      int t = 0;
      if (head(setup)) {
         out.add(SurrenderEvent.of(t + 8, SurrenderEvent.Type.SOUND, 0, 0.5, "armor_grab"));
         out.add(SurrenderEvent.item(t + 14, hand, "armor_off:head"));
         out.add(SurrenderEvent.of(t + 15, SurrenderEvent.Type.SOUND, 0, 0.6, "armor_off"));
         out.add(SurrenderEvent.item(t + 29, hand, "armor_stash:head"));
         out.add(SurrenderEvent.of(t + 29, SurrenderEvent.Type.SOUND, 4, 0.4, "armor_stash"));
         t += 36;
      }

      if (chest(setup)) {
         out.add(SurrenderEvent.of(t + 10, SurrenderEvent.Type.SOUND, 4, 0.4, "armor_buckle"));
         out.add(SurrenderEvent.of(t + 13, SurrenderEvent.Type.SOUND, 4, 0.4, "armor_buckle"));
         out.add(SurrenderEvent.item(t + 25, hand, "armor_off:chest"));
         out.add(SurrenderEvent.of(t + 26, SurrenderEvent.Type.SOUND, 4, 0.7, "armor_off"));
         out.add(SurrenderEvent.item(t + 36, hand, "armor_stash:chest"));
         out.add(SurrenderEvent.of(t + 36, SurrenderEvent.Type.SOUND, 4, 0.4, "armor_stash"));
      }

      return out;
   }

   public static SurrenderPose pose(SurrenderPose rest, SurrenderSetup setup, double tick) {
      double t = Double.isFinite(tick) ? Math.max(0.0, tick) : 0.0;
      if (head(setup)) {
         if (t < 36.0) {
            return helmet(rest, setup, t);
         }

         t -= 36.0;
      }

      return chest(setup) && t < 42.0 ? chestplate(rest, setup, t) : rest;
   }

   static BodyMesh.Point at(BodyRig.Joint joint, double x, double y, double z) {
      BodyMesh.Point p = joint.frame().apply(new BodyMesh.Point(x / 16.0, y / 16.0, z / 16.0));
      return new BodyMesh.Point(p.x() * 16.0, p.y() * 16.0, p.z() * 16.0);
   }

   static BodyMesh.Point mix(BodyMesh.Point a, BodyMesh.Point b, double w) {
      return new BodyMesh.Point(a.x() + (b.x() - a.x()) * w, a.y() + (b.y() - a.y()) * w, a.z() + (b.z() - a.z()) * w);
   }

   static BodyRig.Joint aim(BodyRig.Joint arm, BodyMesh.Point target, double weight, double twist) {
      double[] rest = SurrenderRig.rotation(arm);
      double dx = target.x() - arm.x();
      double dy = target.y() - arm.y();
      double dz = target.z() - arm.z();
      double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(d < 1.0E-6) && !(weight <= 0.0)) {
         double[] y = new double[]{dx / d, dy / d, dz / d};
         double[] x = new double[]{rest[0], rest[3], rest[6]};
         double along = x[0] * y[0] + x[1] * y[1] + x[2] * y[2];
         x = new double[]{x[0] - y[0] * along, x[1] - y[1] * along, x[2] - y[2] * along};
         double xl = Math.sqrt(x[0] * x[0] + x[1] * x[1] + x[2] * x[2]);
         if (xl < 1.0E-6) {
            x = Math.abs(y[0]) < 0.9 ? new double[]{1.0, 0.0, 0.0} : new double[]{0.0, 0.0, 1.0};
         } else {
            x = new double[]{x[0] / xl, x[1] / xl, x[2] / xl};
         }

         double c = Math.cos(twist);
         double s = Math.sin(twist);
         double[] z = new double[]{x[1] * y[2] - x[2] * y[1], x[2] * y[0] - x[0] * y[2], x[0] * y[1] - x[1] * y[0]};
         double[] xt = new double[]{x[0] * c + z[0] * s, x[1] * c + z[1] * s, x[2] * c + z[2] * s};
         double[] zt = new double[]{xt[1] * y[2] - xt[2] * y[1], xt[2] * y[0] - xt[0] * y[2], xt[0] * y[1] - xt[1] * y[0]};
         double[] m = new double[]{xt[0], y[0], zt[0], xt[1], y[1], zt[1], xt[2], y[2], zt[2]};
         double[] r = SurrenderRig.slerp(rest, m, Math.max(0.0, Math.min(1.0, weight)));
         return SurrenderRig.joint(new BodyMesh.Point(arm.x(), arm.y(), arm.z()), r);
      } else {
         return arm;
      }
   }

   static BodyRig.Joint nod(BodyRig.Joint head, double pitch, double yaw, double roll) {
      double[] r = SurrenderRig.mul(SurrenderRig.rotation(head), SurrenderRig.euler(pitch, yaw, roll));
      return SurrenderRig.joint(new BodyMesh.Point(head.x(), head.y(), head.z()), r);
   }

   static double reach(double t, double start, double end) {
      return SurrenderCurves.smooth((t - start) / Math.max(1.0E-6, end - start));
   }

   static BodyMesh.Point front(BodyRig.Joint body, double side, SurrenderSetup setup) {
      return setup.posture() == SurrenderSetup.Posture.PRONE ? at(body, side * 7.2, 6.4, 1.8) : at(body, side * 6.6, 6.2, -4.4);
   }

   static BodyMesh.Point hip(BodyRig.Joint body, double side, SurrenderSetup setup) {
      return switch (setup.posture()) {
         case PRONE -> at(body, side * 7.4, 11.6, 1.8);
         case SUPINE -> at(body, side * 7.4, 11.6, -0.5);
         default -> at(body, side * 6.1, 12.4, 1.8);
      };
   }

   static BodyMesh.Point mid(BodyRig.Joint body, double side, SurrenderSetup setup, double y) {
      return switch (setup.posture()) {
         case PRONE -> at(body, side * 11.0, y, 3.0);
         case CLIMB -> at(body, side * 10.0, y, -1.0);
         default -> at(body, side * 6.5, y, -9.5);
      };
   }

   static BodyMesh.Point aside(BodyRig.Joint body, double side, SurrenderSetup setup) {
      return switch (setup.posture()) {
         case PRONE -> at(body, side * 11.0, 4.0, 3.0);
         case SUPINE -> at(body, side * 11.0, 4.0, -1.0);
         default -> at(body, side * 7.0, 4.0, -8.5);
      };
   }

   static BodyMesh.Point slerp(BodyMesh.Point pivot, BodyMesh.Point a, BodyMesh.Point b, double u) {
      BodyMesh.Point da = a.subtract(pivot);
      BodyMesh.Point db = b.subtract(pivot);
      double la = Math.sqrt(da.lengthSquared());
      double lb = Math.sqrt(db.lengthSquared());
      if (!(la < 1.0E-6) && !(lb < 1.0E-6)) {
         BodyMesh.Point ua = da.scale(1.0 / la);
         BodyMesh.Point ub = db.scale(1.0 / lb);
         double dot = Math.max(-1.0, Math.min(1.0, ua.x() * ub.x() + ua.y() * ub.y() + ua.z() * ub.z()));
         double angle = Math.acos(dot);
         double length = la + (lb - la) * u;
         if (angle < 1.0E-4) {
            return pivot.add(mix(ua, ub, u).scale(length));
         } else {
            double s = Math.sin(angle);
            double wa = Math.sin((1.0 - u) * angle) / s;
            double wb = Math.sin(u * angle) / s;
            return pivot.add(ua.scale(wa).add(ub.scale(wb)).scale(length));
         }
      } else {
         return mix(a, b, u);
      }
   }

   static double angle(BodyMesh.Point pivot, BodyMesh.Point a, BodyMesh.Point b) {
      BodyMesh.Point da = a.subtract(pivot);
      BodyMesh.Point db = b.subtract(pivot);
      double la = Math.sqrt(da.lengthSquared());
      double lb = Math.sqrt(db.lengthSquared());
      return !(la < 1.0E-6) && !(lb < 1.0E-6)
         ? Math.acos(Math.max(-1.0, Math.min(1.0, (da.x() * db.x() + da.y() * db.y() + da.z() * db.z()) / (la * lb))))
         : 0.0;
   }

   static BodyMesh.Point pivot(BodyRig.Joint arm) {
      return new BodyMesh.Point(arm.x(), arm.y(), arm.z());
   }

   static BodyMesh.Point hand(BodyRig.Joint arm) {
      return at(arm, 0.0, 10.0, 0.0);
   }

   static double low(SurrenderPose.Root root, BodyRig.Joint joint, int index, boolean slim) {
      double[] b = SurrenderRig.box(index, slim);
      if (index == 0) {
         for (int k = 0; k < 3; k++) {
            b[k] -= 0.45;
            b[k + 3] = b[k + 3] + 0.45;
         }
      }

      return SurrenderRig.partFrame(root, joint).minimumY(b[0] / 16.0, b[1] / 16.0, b[2] / 16.0, b[3] / 16.0, b[4] / 16.0, b[5] / 16.0);
   }

   static BodyRig.Joint keep(SurrenderPose rest, SurrenderSetup setup, int index, DoubleFunction<BodyRig.Joint> make) {
      BodyRig.Joint full = make.apply(1.0);
      if (!setup.lying()) {
         return full;
      } else {
         SurrenderPose.Root root = rest.root();
         boolean slim = setup.slim();
         double base = low(root, rest.joint(index), index, slim);
         double floor = Math.min(base, 0.0) - 0.025;
         double l1 = low(root, full, index, slim);
         if (l1 >= floor) {
            return full;
         } else {
            double k = (base - floor) / Math.max(1.0E-9, base - l1);

            for (int i = 0; i < 4; i++) {
               double lk = low(root, make.apply(k), index, slim);
               if (lk >= floor - 1.0E-4) {
                  break;
               }

               k *= (base - floor) / Math.max(1.0E-9, base - lk);
            }

            return make.apply(Math.max(0.0, Math.min(1.0, k)));
         }
      }
   }

   static double face(SurrenderSetup setup) {
      return setup.posture() == SurrenderSetup.Posture.PRONE ? -0.8 : 1.0;
   }

   static double room(SurrenderSetup setup) {
      return setup.lying() ? 1.0 : SurrenderCurves.clamp((setup.headroom() - 1.55) / 0.45);
   }

   static double breath(SurrenderSetup setup, double t) {
      double phase = setup.random(611) * Math.PI * 2.0;
      return StrictMath.sin(t * Math.PI * 2.0 / (34.0 + 8.0 * setup.random(612)) + phase);
   }

   static BodyRig.Joint idle(BodyRig.Joint arm, SurrenderSetup setup, double t, double side, double counter) {
      double sway = SurrenderCurves.noise(setup.seed() ^ 521L, t, 11.0) * 0.035;
      double[] r = SurrenderRig.mul(SurrenderRig.rotation(arm), SurrenderRig.euler(-0.07 * counter + sway, 0.0, side * 0.05 * counter));
      return SurrenderRig.joint(new BodyMesh.Point(arm.x(), arm.y(), arm.z()), r);
   }

   static double ramp(double t, double end) {
      return reach(t, 0.0, 1.5) * (1.0 - reach(t, end - 1.5, end));
   }

   static BodyMesh.Point shake(BodyMesh.Point p, double dx, double dy, double dz) {
      return new BodyMesh.Point(p.x() + dx, p.y() + dy, p.z() + dz);
   }

   static BodyMesh.Point unit(BodyMesh.Point p, BodyMesh.Point fallback) {
      double l = Math.sqrt(p.lengthSquared());
      return l < 1.0E-9 ? fallback : p.scale(1.0 / l);
   }

   static double[] turn(BodyMesh.Point a, BodyMesh.Point b) {
      double cx = a.y() * b.z() - a.z() * b.y();
      double cy = a.z() * b.x() - a.x() * b.z();
      double cz = a.x() * b.y() - a.y() * b.x();
      double s = Math.sqrt(cx * cx + cy * cy + cz * cz);
      double c = a.x() * b.x() + a.y() * b.y() + a.z() * b.z();
      if (s < 1.0E-12) {
         if (c > 0.0) {
            return new double[]{1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0};
         }

         BodyMesh.Point k = unit(
            Math.abs(a.x()) < 0.9 ? new BodyMesh.Point(0.0, -a.z(), a.y()) : new BodyMesh.Point(-a.y(), a.x(), 0.0), new BodyMesh.Point(0.0, 0.0, 1.0)
         );
         cx = k.x();
         cy = k.y();
         cz = k.z();
         s = 0.0;
         c = -1.0;
      } else {
         cx /= s;
         cy /= s;
         cz /= s;
      }

      double v = 1.0 - c;
      return new double[]{
         c + cx * cx * v,
         cx * cy * v - cz * s,
         cx * cz * v + cy * s,
         cy * cx * v + cz * s,
         c + cy * cy * v,
         cy * cz * v - cx * s,
         cz * cx * v - cy * s,
         cz * cy * v + cx * s,
         c + cz * cz * v
      };
   }

   static double[] transpose(double[] m) {
      return new double[]{m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]};
   }

   static String key(SurrenderPose rest, SurrenderSetup setup, String what) {
      StringBuilder b = new StringBuilder(what).append('|').append(setup.encode()).append('|').append(rest.root());

      for (int i = 0; i < 6; i++) {
         b.append('|').append(rest.joint(i));
      }

      return b.toString();
   }

   static SurrenderArmor.Swing swing(BodyRig.Joint arm, DoubleFunction<BodyMesh.Point> target, double end) {
      double[] rest = SurrenderRig.rotation(arm);
      BodyMesh.Point pivot = pivot(arm);
      BodyMesh.Point prev = unit(new BodyMesh.Point(rest[1], rest[4], rest[7]), new BodyMesh.Point(0.0, 1.0, 0.0));
      int n = (int)Math.ceil(end / 0.25);
      double[][] rotations = new double[n + 1][];
      BodyMesh.Point[] directions = new BodyMesh.Point[n + 1];
      rotations[0] = rest;
      directions[0] = prev;
      double[] r = rest;

      for (int i = 1; i <= n; i++) {
         BodyMesh.Point d = unit(target.apply(Math.min(end, i * 0.25)).subtract(pivot), prev);
         r = SurrenderRig.mul(turn(prev, d), r);
         prev = d;
         rotations[i] = r;
         directions[i] = d;
      }

      double[] close = SurrenderRig.mul(transpose(r), rest);
      return new SurrenderArmor.Swing(rotations, directions, Math.atan2(close[2], close[0]));
   }

   static double[] follow(String key, BodyRig.Joint arm, DoubleFunction<BodyMesh.Point> target, double t, double end) {
      SurrenderArmor.Swing swing = SWINGS.get(key);
      if (swing == null) {
         swing = swing(arm, target, end);
         SWINGS.put(key, swing);
      }

      double clamped = Math.max(0.0, Math.min(end, t));
      int k = Math.min(swing.rotations().length - 1, (int)Math.floor(clamped / 0.25));
      BodyMesh.Point prev = swing.directions()[k];
      BodyMesh.Point now = unit(target.apply(clamped).subtract(pivot(arm)), prev);
      double[] out = SurrenderRig.mul(turn(prev, now), swing.rotations()[k]);
      return SurrenderRig.mul(out, SurrenderRig.rotY(swing.phi() * clamped / Math.max(1.0E-6, end)));
   }

   static BodyRig.Joint toward(BodyRig.Joint arm, double[] aimed, double weight, double twist) {
      double[] r = twist == 0.0 ? aimed : SurrenderRig.mul(aimed, SurrenderRig.rotY(twist));
      return SurrenderRig.joint(pivot(arm), SurrenderRig.slerp(SurrenderRig.rotation(arm), r, Math.max(0.0, Math.min(1.0, weight))));
   }

   static BodyRig.Joint helmetHead(SurrenderPose rest, SurrenderSetup setup, double t) {
      boolean leftCarry = leftCarry(setup);
      boolean both = twoHanded(setup);
      double up = reach(t, 0.0, 7.5);
      double lift = reach(t, 12.0, 18.5);
      double home = reach(t, 29.5, 35.5);
      double pitch = ((0.12 - 0.1 * lift) * up + 0.26 * SurrenderCurves.pulse(t, 12.0, 15.0, 20.0)) * (1.0 - home)
         + (0.025 * breath(setup, t) + 0.05 * SurrenderCurves.pulse(t, 20.0, 24.0, 30.0)) * ramp(t, 36.0);
      double roll = (leftCarry ? -1 : 1)
         * (0.1 * SurrenderCurves.pulse(t, 18.0, 23.0, 31.0) + (both ? 0.0 : 0.08 * SurrenderCurves.pulse(t, 11.0, 15.0, 20.0)));
      double yaw = (leftCarry ? 1 : -1) * 0.16 * SurrenderCurves.pulse(t, 22.0, 26.0, 32.0);
      double p = pitch * face(setup);
      return keep(rest, setup, 0, k -> nod(rest.joint(0), p * k, yaw * k, roll * k));
   }

   static BodyMesh.Point helmetTarget(SurrenderPose rest, SurrenderSetup setup, boolean left, double s) {
      boolean both = twoHanded(setup);
      boolean carry = left == leftCarry(setup);
      long seed = setup.seed();
      double side = left ? 1.0 : -1.0;
      double room = room(setup);
      double reachHigh = 0.6 + 0.5 * setup.random(613);
      BodyRig.Joint head = helmetHead(rest, setup, s);
      BodyRig.Joint body = rest.joint(4);
      BodyRig.Joint arm = rest.joint(left ? 1 : 5);
      double grip = reach(s, 7.0, 11.0);
      BodyMesh.Point hold = both ? at(head, side * (4.75 - 0.35 * grip), -7.2, -0.5) : at(head, side * 1.6, -8.8, -0.6);
      BodyMesh.Point high = both ? at(head, side * 4.5, -9.6 - 3.2 * room * reachHigh, -3.0) : at(head, side * 2.3, -9.8 - 3.6 * room * reachHigh, -3.4);
      SurrenderArmor.Path path = new SurrenderArmor.Path(pivot(arm), hand(arm))
         .via(mid(body, side, setup, -1.0))
         .stop(7.5, hold)
         .stop(11.0, hold)
         .stop(18.5, high, 1.25);
      if (carry) {
         path.via(mid(body, side, setup, 1.0)).via(front(body, side, setup)).stop(29.5, hip(body, side, setup)).stop(35.5, hand(arm));
      } else {
         path.via(aside(body, side, setup)).stop(26.5, hand(arm));
      }

      double dip = SurrenderCurves.pulse(s, 3.0, 5.5, 7.5) * 1.2;
      double over = SurrenderCurves.pulse(s, 17.0, 19.0, 22.0) * 1.1 * room;
      double tug = SurrenderCurves.pulse(s, 9.5, 11.0, 12.5) * 0.7;
      double settle = 1.0 - reach(s, 18.5, 21.0);
      double jitter = SurrenderCurves.noise(seed ^ 501L, s, 9.0) * 0.25;
      double tremble = SurrenderCurves.noise(seed ^ 509L, s, 2.3) * 0.18;
      return shake(path.at(s), 0.0, (dip + tug + tremble * grip) * settle - over, jitter * settle);
   }

   static SurrenderPose helmet(SurrenderPose rest, SurrenderSetup setup, double t) {
      boolean leftCarry = leftCarry(setup);
      boolean both = twoHanded(setup);
      BodyRig.Joint[] joints = (BodyRig.Joint[])rest.joints().clone();
      joints[0] = helmetHead(rest, setup, t);
      double home = reach(t, 29.5, 35.5);

      for (boolean left : new boolean[]{true, false}) {
         int index = left ? 1 : 5;
         double side = left ? 1.0 : -1.0;
         boolean carry = left == leftCarry;
         BodyRig.Joint arm = rest.joint(index);
         if (!both && !carry) {
            joints[index] = idle(arm, setup, t, side, SurrenderCurves.pulse(t, 11.0, 15.0, 22.0));
         } else {
            double end = carry ? 35.5 : 26.5;
            double[] aimed = follow(key(rest, setup, left ? "helmet_l" : "helmet_r"), arm, s -> helmetTarget(rest, setup, left, s), t, end);
            double weight = ramp(t, end);
            double twist = carry ? -0.25 * reach(t, 19.0, 25.0) * (1.0 - home) : 0.0;
            joints[index] = keep(rest, setup, index, k -> toward(arm, aimed, weight * k, twist * k));
         }
      }

      return new SurrenderPose(joints, rest.root(), rest.left(), rest.right(), rest.camera());
   }

   static BodyRig.Joint chestHead(SurrenderPose rest, SurrenderSetup setup, double t) {
      boolean leftCarry = leftCarry(setup);
      boolean both = twoHanded(setup);
      double up = reach(t, 0.0, 8.0);
      double home = reach(t, 36.5, 42.0);
      double duck = SurrenderCurves.pulse(t, 17.0, 22.0, 28.0);
      double pitch = 0.18 * up * (1.0 - home) + 0.3 * duck + (0.03 * breath(setup, t) - 0.07 * SurrenderCurves.pulse(t, 28.0, 31.0, 38.0)) * ramp(t, 42.0);
      double yaw = (leftCarry ? 1 : -1) * (both ? 0.05 : 0.14) * SurrenderCurves.pulse(t, 14.0, 18.0, 24.0);
      double p = pitch * face(setup);
      return keep(rest, setup, 0, k -> nod(rest.joint(0), p * k, yaw * k, 0.0));
   }

   static BodyMesh.Point chestTarget(SurrenderPose rest, SurrenderSetup setup, boolean left, double s) {
      boolean both = twoHanded(setup);
      boolean carry = left == leftCarry(setup);
      long seed = setup.seed();
      double side = left ? 1.0 : -1.0;
      double room = room(setup);
      BodyRig.Joint head = chestHead(rest, setup, s);
      BodyRig.Joint body = rest.joint(4);
      BodyRig.Joint arm = rest.joint(left ? 1 : 5);
      BodyMesh.Point belt = at(body, side * 4.3, 7.2, -1.4);
      BodyMesh.Point high = both ? at(head, side * 4.1, -8.6 - 3.6 * room, -2.2) : at(head, side * 1.2, -8.8 - 3.7 * room, -4.6);
      SurrenderArmor.Path path = new SurrenderArmor.Path(pivot(arm), hand(arm)).stop(8.0, belt).stop(14.5, belt);
      if (both) {
         path.stop(17.5, at(body, side * 3.7, 11.9, -3.1)).via(mid(body, side, setup, 2.0)).stop(26.5, high, 1.35);
      } else if (setup.posture() == SurrenderSetup.Posture.PRONE) {
         path.via(mid(body, side, setup, 2.0)).stop(26.5, at(body, side * 9.5, 1.0, 2.5), 1.35);
      } else if (setup.lying()) {
         path.via(mid(body, side, setup, 0.0)).stop(26.5, high, 1.35);
      } else {
         path.via(mid(body, side, setup, 0.0)).stop(21.0, at(body, side * 2.5, -7.0, 3.5)).stop(26.5, high, 1.35);
      }

      if (carry) {
         path.via(mid(body, side, setup, 1.0)).via(front(body, side, setup)).stop(35.5, hip(body, side, setup)).stop(42.0, hand(arm));
      } else {
         path.via(aside(body, side, setup)).stop(33.0, hand(arm));
      }

      double tug = SurrenderCurves.pulse(s, 9.0, 10.5, 12.0) + SurrenderCurves.pulse(s, 12.5, 13.5, 15.0) * 0.8;
      double snag = SurrenderCurves.pulse(s, 21.0, 22.5, 24.0) * 0.9;
      double jitter = SurrenderCurves.noise(seed ^ 503L, s, 7.0) * 0.3 * (1.0 - reach(s, 28.0, 34.0));
      double tremble = SurrenderCurves.noise(seed ^ 507L, s, 2.1) * 0.2 * reach(s, 15.0, 17.0) * (1.0 - reach(s, 27.0, 30.0));
      return shake(path.at(s), side * 1.2 * tug, -0.8 * tug + snag + tremble, jitter);
   }

   static SurrenderPose chestplate(SurrenderPose rest, SurrenderSetup setup, double t) {
      boolean leftCarry = leftCarry(setup);
      boolean both = twoHanded(setup);
      BodyRig.Joint body = rest.joint(4);
      BodyRig.Joint[] joints = (BodyRig.Joint[])rest.joints().clone();
      joints[0] = chestHead(rest, setup, t);

      for (boolean left : new boolean[]{true, false}) {
         int index = left ? 1 : 5;
         double side = left ? 1.0 : -1.0;
         boolean carry = left == leftCarry;
         BodyRig.Joint arm = rest.joint(index);
         if (!both && !carry) {
            BodyMesh.Point slip = at(body, side * 9.0, 5.0, -5.0);
            double out = setup.posture() == SurrenderSetup.Posture.CLIMB ? 0.0 : 0.3 * SurrenderCurves.pulse(t, 16.0, 22.0, 29.0);
            BodyRig.Joint idle = idle(arm, setup, t, side, SurrenderCurves.pulse(t, 8.0, 11.0, 15.0) * 0.6);
            joints[index] = keep(rest, setup, index, k -> aim(idle, slip, out * k, 0.0));
         } else {
            double end = carry ? 42.0 : 33.0;
            double[] aimed = follow(key(rest, setup, left ? "chest_l" : "chest_r"), arm, s -> chestTarget(rest, setup, left, s), t, end);
            double weight = ramp(t, end);
            joints[index] = keep(rest, setup, index, k -> toward(arm, aimed, weight * k, 0.0));
         }
      }

      return new SurrenderPose(joints, rest.root(), rest.left(), rest.right(), rest.camera());
   }

   static final class Path {
      final BodyMesh.Point pivot;
      final List<Double> times = new ArrayList<>();
      final List<Double> powers = new ArrayList<>();
      final List<BodyMesh.Point> points = new ArrayList<>();
      final List<Boolean> stops = new ArrayList<>();

      Path(BodyMesh.Point pivot, BodyMesh.Point start) {
         this.pivot = pivot;
         this.stop(0.0, start);
      }

      SurrenderArmor.Path stop(double t, BodyMesh.Point p) {
         return this.key(t, p, true, 1.0);
      }

      SurrenderArmor.Path stop(double t, BodyMesh.Point p, double power) {
         return this.key(t, p, true, power);
      }

      SurrenderArmor.Path via(BodyMesh.Point p) {
         return this.key(Double.NaN, p, false, 1.0);
      }

      SurrenderArmor.Path key(double t, BodyMesh.Point p, boolean stop, double power) {
         this.times.add(t);
         this.points.add(p);
         this.stops.add(stop);
         this.powers.add(power);
         return this;
      }

      BodyMesh.Point at(double t) {
         int from = 0;

         for (int k = 1; k < this.points.size(); k++) {
            if (this.stops.get(k)) {
               double t0 = this.times.get(from);
               double t1 = this.times.get(k);
               if (t <= t1) {
                  if (t <= t0) {
                     return this.points.get(from);
                  }

                  double u = (t - t0) / Math.max(1.0E-6, t1 - t0);
                  double power = this.powers.get(k);
                  u = power == 1.0 ? SurrenderCurves.smooth(u) : SurrenderCurves.smooth(SurrenderCurves.accelerate(u, power));
                  double total = 0.0;

                  for (int j = from + 1; j <= k; j++) {
                     total += SurrenderArmor.angle(this.pivot, this.points.get(j - 1), this.points.get(j));
                  }

                  double s = u * total;

                  for (int j = from + 1; j <= k; j++) {
                     double a = SurrenderArmor.angle(this.pivot, this.points.get(j - 1), this.points.get(j));
                     if (s <= a || j == k) {
                        return SurrenderArmor.slerp(this.pivot, this.points.get(j - 1), this.points.get(j), a < 1.0E-9 ? u : Math.min(1.0, s / a));
                     }

                     s -= a;
                  }
               }

               from = k;
            }
         }

         return this.points.get(from);
      }
   }

   record Swing(double[][] rotations, BodyMesh.Point[] directions, double phi) {
   }

   public static enum Target {
      NONE,
      HEAD,
      CHEST;
   }
}
