/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.function.DoubleFunction;

final class SurrenderWeaponFloor {
   static final double MARGIN = 0.02;
   static final double LIFT = 0.1;
   static final double RATE = 0.14;
   static final double RISE = 0.05;
   static final double SETTLE = 0.5;
   static final double RELAX = 1.0;

   private SurrenderWeaponFloor() {
   }

   static SurrenderWeaponFloor.Fixes sequence(double from, double to, double step, DoubleFunction<SurrenderWeaponFloor.Probe> probe) {
      int count = Math.max(1, (int)Math.ceil((to - from) / step) + 1);
      double[][] values = new double[count][];
      double[] previous = new double[4];

      for (int i = 0; i < count; i++) {
         SurrenderWeaponFloor.Probe p = probe.apply(from + i * step);
         previous = p == null ? new double[4] : solve(p, previous);
         values[i] = previous;
      }

      return new SurrenderWeaponFloor.Fixes(from, step, values);
   }

   static double[] solve(SurrenderWeaponFloor.Probe p, double[] previous) {
      double[] v = new double[]{previous[0], previous[1], previous[2]};
      double best = cost(p, v, previous);

      for (double step = 0.32; step > 0.004; step *= 0.5) {
         for (int guard = 0; guard < 16; guard++) {
            double[] pick = null;

            for (int axis = 0; axis < 3; axis++) {
               for (int sign = -1; sign <= 1; sign += 2) {
                  double[] w = (double[])v.clone();
                  w[axis] += sign * step;
                  if (!(Math.abs(w[axis] - previous[axis]) > 0.14)) {
                     double c = cost(p, w, previous);
                     if (c < best - 1.0E-9) {
                        best = c;
                        pick = w;
                     }
                  }
               }
            }

            if (pick == null) {
               break;
            }

            v = pick;
         }
      }

      BodyMesh.Frame turned = turn(p.pivot(), v).multiply(p.held());
      double deepest = 0.0;

      for (BodyMesh.Point l : p.local()) {
         BodyMesh.Point point = turned.apply(l);
         deepest = Math.min(deepest, point.y() + p.shift() - p.floor().at(point) - 0.02);
      }

      double lift = Math.max(Math.max(0.0, previous[3] - 0.05), Math.min(Math.min(0.1, previous[3] + 0.05), -deepest));
      return new double[]{v[0], v[1], v[2], lift};
   }

   static double cost(SurrenderWeaponFloor.Probe p, double[] v, double[] previous) {
      BodyMesh.Frame turned = turn(p.pivot(), v).multiply(p.held());
      double sum = 0.0;

      for (BodyMesh.Point l : p.local()) {
         BodyMesh.Point point = turned.apply(l);
         if (!(distance(point, p.pivot()) < p.near())) {
            double depth = point.y() + p.shift() - p.floor().at(point) - 0.02;
            sum += depth < 0.0 ? depth * depth * 400.0 : (p.limp() ? 0.5 * Math.min(depth, 0.5) : 0.0);
         }
      }

      double dx = v[0] - previous[0];
      double dy = v[1] - previous[1];
      double dz = v[2] - previous[2];
      return sum + 1.0 * (v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) + 6.0 * (dx * dx + dy * dy + dz * dz);
   }

   static BodyMesh.Frame placed(SurrenderWeaponFloor.Probe p, double[] fix) {
      BodyMesh.Frame turned = turn(p.pivot(), fix).multiply(p.held());
      return fix[3] > 1.0E-9 ? BodyMesh.Frame.identity().translate(0.0, fix[3], 0.0).multiply(turned) : turned;
   }

   static SurrenderPose.Grip grip(SurrenderWeaponFloor.Probe p, double[] fix) {
      return grip(p.hand(), placed(p, fix));
   }

   static boolean idle(double[] fix) {
      return Math.abs(fix[0]) + Math.abs(fix[1]) + Math.abs(fix[2]) + Math.abs(fix[3]) < 1.0E-9;
   }

   static BodyMesh.Frame turn(BodyMesh.Point pivot, double[] w) {
      double angle = Math.sqrt(w[0] * w[0] + w[1] * w[1] + w[2] * w[2]);
      if (angle < 1.0E-12) {
         return BodyMesh.Frame.identity();
      } else {
         double x = w[0] / angle;
         double y = w[1] / angle;
         double z = w[2] / angle;
         double cos = Math.cos(angle);
         double sin = Math.sin(angle);
         double t = 1.0 - cos;
         double[] r = new double[]{
            t * x * x + cos,
            t * x * y - sin * z,
            t * x * z + sin * y,
            t * x * y + sin * z,
            t * y * y + cos,
            t * y * z - sin * x,
            t * x * z - sin * y,
            t * y * z + sin * x,
            t * z * z + cos
         };
         BodyMesh.Frame m = new BodyMesh.Frame(new double[]{r[0], r[1], r[2], 0.0, r[3], r[4], r[5], 0.0, r[6], r[7], r[8], 0.0, 0.0, 0.0, 0.0, 1.0});
         return BodyMesh.Frame.identity().translate(pivot.x(), pivot.y(), pivot.z()).multiply(m).translate(-pivot.x(), -pivot.y(), -pivot.z());
      }
   }

   static BodyRig.Joint arm(BodyRig.Joint joint, boolean slim, boolean left) {
      return slim ? new BodyRig.Joint(joint.x() + (left ? -0.5 : 0.5), joint.y(), joint.z(), joint.rx(), joint.ry(), joint.rz()) : joint;
   }

   static SurrenderGround mirror(SurrenderGround ground) {
      int size = 5;
      int radius = 2;
      double[] floor = new double[size * size];
      double[] ceiling = new double[size * size];

      for (int dz = -radius; dz <= radius; dz++) {
         for (int dx = -radius; dx <= radius; dx++) {
            int i = (dz + radius) * size + dx + radius;
            floor[i] = ground.floorAt(-dx, dz);
            ceiling[i] = ground.ceilingAt(-dx, dz);
         }
      }

      return SurrenderGround.of(1.0 - ground.fx(), ground.fz(), -ground.yaw(), floor, ceiling);
   }

   static SurrenderPose.Grip grip(BodyMesh.Frame hand, BodyMesh.Frame held) {
      BodyMesh.Frame placed = hand.invert().multiply(held);
      BodyMesh.Point o = placed.apply(new BodyMesh.Point(0.0, 0.0, 0.0));
      BodyMesh.Point ax = placed.apply(new BodyMesh.Point(1.0, 0.0, 0.0));
      BodyMesh.Point ay = placed.apply(new BodyMesh.Point(0.0, 1.0, 0.0));
      BodyMesh.Point az = placed.apply(new BodyMesh.Point(0.0, 0.0, 1.0));
      double[] m = new double[]{
         ax.x() - o.x(), ay.x() - o.x(), az.x() - o.x(), ax.y() - o.y(), ay.y() - o.y(), az.y() - o.y(), ax.z() - o.z(), ay.z() - o.z(), az.z() - o.z()
      };
      double[] e = SurrenderRig.angles(m);
      return new SurrenderPose.Grip(true, o.x() * 16.0, o.y() * 16.0, o.z() * 16.0, e[0], e[1], e[2]);
   }

   static double distance(BodyMesh.Point a, BodyMesh.Point b) {
      double x = a.x() - b.x();
      double y = a.y() - b.y();
      double z = a.z() - b.z();
      return Math.sqrt(x * x + y * y + z * z);
   }

   static final class Fixes {
      final double from;
      final double step;
      final double[][] values;

      Fixes(double from, double step, double[][] values) {
         this.from = from;
         this.step = step;
         this.values = values;
      }

      double[] at(double t) {
         if (this.values.length == 0) {
            return new double[4];
         } else {
            double e = Math.max(0.0, (t - this.from) / this.step);
            int i = (int)Math.floor(e);
            if (i >= this.values.length - 1) {
               return this.values[this.values.length - 1];
            } else {
               double w = e - i;
               double[] a = this.values[i];
               double[] b = this.values[i + 1];
               double[] out = new double[4];

               for (int k = 0; k < 4; k++) {
                  out[k] = a[k] + (b[k] - a[k]) * w;
               }

               return out;
            }
         }
      }
   }

   interface Floor {
      double at(BodyMesh.Point var1);
   }

   record Probe(
      BodyMesh.Frame hand,
      BodyMesh.Frame held,
      BodyMesh.Point pivot,
      BodyMesh.Point[] local,
      SurrenderWeaponFloor.Floor floor,
      double shift,
      double near,
      boolean limp
   ) {
   }
}
