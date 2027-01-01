/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.function.DoublePredicate;

public final class SurrenderRig {
   public static final int HEAD = 0;
   public static final int LEFT_ARM = 1;
   public static final int LEFT_LEG = 2;
   public static final int RIGHT_LEG = 3;
   public static final int BODY = 4;
   public static final int RIGHT_ARM = 5;
   public static final double PIXEL = 0.05859375;
   public static final double HIP = 12.0;
   public static final double ARM = 10.0;
   public static final double LEG = 12.0;
   public static final double HAT = 0.45;
   public static final double PALM = 9.7;
   public static final double STAND_EYE = 1.6415624999999998;
   static final double[] IDENTITY = new double[]{1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0};
   private static final BodyMesh.Frame MODEL_TO_BODY = BodyMesh.Frame.identity().rotateY(Math.PI).scale(-0.9375, -0.9375, 0.9375).translate(0.0, -1.501, 0.0);
   private static final double[][] BOXES = new double[][]{
      {-4.0, -8.0, -4.0, 4.0, 0.0, 4.0},
      {-1.0, -2.0, -2.0, 3.0, 10.0, 2.0},
      {-2.0, 0.0, -2.0, 2.0, 12.0, 2.0},
      {-2.0, 0.0, -2.0, 2.0, 12.0, 2.0},
      {-4.0, 0.0, -2.0, 4.0, 12.0, 2.0},
      {-3.0, -2.0, -2.0, 1.0, 10.0, 2.0}
   };

   private SurrenderRig() {
   }

   public static double[] rotX(double a) {
      double c = Math.cos(a);
      double s = Math.sin(a);
      return new double[]{1.0, 0.0, 0.0, 0.0, c, -s, 0.0, s, c};
   }

   public static double[] rotY(double a) {
      double c = Math.cos(a);
      double s = Math.sin(a);
      return new double[]{c, 0.0, s, 0.0, 1.0, 0.0, -s, 0.0, c};
   }

   public static double[] rotZ(double a) {
      double c = Math.cos(a);
      double s = Math.sin(a);
      return new double[]{c, -s, 0.0, s, c, 0.0, 0.0, 0.0, 1.0};
   }

   public static double[] mul(double[] a, double[] b) {
      double[] out = new double[9];

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 3; c++) {
            out[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c];
         }
      }

      return out;
   }

   public static double[] euler(double rx, double ry, double rz) {
      return mul(rotZ(rz), mul(rotY(ry), rotX(rx)));
   }

   public static double[] rotation(BodyRig.Joint joint) {
      return euler(joint.rx(), joint.ry(), joint.rz());
   }

   public static double[] angles(double[] m) {
      double ry = Math.asin(Math.max(-1.0, Math.min(1.0, -m[6])));
      return Math.abs(Math.cos(ry)) > 1.0E-8
         ? new double[]{Math.atan2(m[7], m[8]), ry, Math.atan2(m[3], m[0])}
         : new double[]{0.0, ry, Math.atan2(-m[1], m[4])};
   }

   public static BodyMesh.Point apply(double[] m, BodyMesh.Point p) {
      return new BodyMesh.Point(
         m[0] * p.x() + m[1] * p.y() + m[2] * p.z(), m[3] * p.x() + m[4] * p.y() + m[5] * p.z(), m[6] * p.x() + m[7] * p.y() + m[8] * p.z()
      );
   }

   public static BodyRig.Joint joint(BodyMesh.Point pivot, double[] m) {
      double[] a = angles(m);
      return new BodyRig.Joint(pivot.x(), pivot.y(), pivot.z(), a[0], a[1], a[2]);
   }

   static double[] quaternion(double[] m) {
      double trace = m[0] + m[4] + m[8];
      double w;
      double x;
      double y;
      double z;
      if (trace > 0.0) {
         double s = Math.sqrt(trace + 1.0) * 2.0;
         w = s / 4.0;
         x = (m[7] - m[5]) / s;
         y = (m[2] - m[6]) / s;
         z = (m[3] - m[1]) / s;
      } else if (m[0] > m[4] && m[0] > m[8]) {
         double s = Math.sqrt(1.0 + m[0] - m[4] - m[8]) * 2.0;
         w = (m[7] - m[5]) / s;
         x = s / 4.0;
         y = (m[1] + m[3]) / s;
         z = (m[2] + m[6]) / s;
      } else if (m[4] > m[8]) {
         double s = Math.sqrt(1.0 + m[4] - m[0] - m[8]) * 2.0;
         w = (m[2] - m[6]) / s;
         x = (m[1] + m[3]) / s;
         y = s / 4.0;
         z = (m[5] + m[7]) / s;
      } else {
         double s = Math.sqrt(1.0 + m[8] - m[0] - m[4]) * 2.0;
         w = (m[3] - m[1]) / s;
         x = (m[2] + m[6]) / s;
         y = (m[5] + m[7]) / s;
         z = s / 4.0;
      }

      double n = Math.sqrt(w * w + x * x + y * y + z * z);
      return new double[]{w / n, x / n, y / n, z / n};
   }

   static double[] matrix(double[] q) {
      double w = q[0];
      double x = q[1];
      double y = q[2];
      double z = q[3];
      return new double[]{
         1.0 - 2.0 * (y * y + z * z),
         2.0 * (x * y - z * w),
         2.0 * (x * z + y * w),
         2.0 * (x * y + z * w),
         1.0 - 2.0 * (x * x + z * z),
         2.0 * (y * z - x * w),
         2.0 * (x * z - y * w),
         2.0 * (y * z + x * w),
         1.0 - 2.0 * (x * x + y * y)
      };
   }

   public static double[] slerp(double[] a, double[] b, double t) {
      double[] qa = quaternion(a);
      double[] qb = quaternion(b);
      double dot = qa[0] * qb[0] + qa[1] * qb[1] + qa[2] * qb[2] + qa[3] * qb[3];
      if (dot < 0.0) {
         dot = -dot;

         for (int i = 0; i < 4; i++) {
            qb[i] = -qb[i];
         }
      }

      double[] q = new double[4];
      if (dot > 0.9995) {
         for (int i = 0; i < 4; i++) {
            q[i] = qa[i] + (qb[i] - qa[i]) * t;
         }
      } else {
         double theta = Math.acos(Math.min(1.0, dot));
         double sin = Math.sin(theta);
         double wa = Math.sin((1.0 - t) * theta) / sin;
         double wb = Math.sin(t * theta) / sin;

         for (int i = 0; i < 4; i++) {
            q[i] = qa[i] * wa + qb[i] * wb;
         }
      }

      double n = Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]);

      for (int i = 0; i < 4; i++) {
         q[i] /= n;
      }

      return matrix(q);
   }

   public static double angleBetween(double[] a, double[] b) {
      double[] qa = quaternion(a);
      double[] qb = quaternion(b);
      double dot = Math.abs(qa[0] * qb[0] + qa[1] * qb[1] + qa[2] * qb[2] + qa[3] * qb[3]);
      return 2.0 * Math.acos(Math.min(1.0, dot));
   }

   public static BodyRig.Joint blend(BodyRig.Joint a, BodyRig.Joint b, double t) {
      if (t <= 0.0) {
         return a;
      } else {
         return t >= 1.0
            ? b
            : joint(
               new BodyMesh.Point(a.x() + (b.x() - a.x()) * t, a.y() + (b.y() - a.y()) * t, a.z() + (b.z() - a.z()) * t), slerp(rotation(a), rotation(b), t)
            );
      }
   }

   public static BodyMesh.Point toModel(BodyMesh.Point body) {
      return new BodyMesh.Point(body.x() / 0.05859375, (1.4071874999999998 - body.y()) / 0.05859375, -body.z() / 0.05859375);
   }

   public static BodyMesh.Point toBody(BodyMesh.Point model) {
      return new BodyMesh.Point(model.x() * 0.05859375, 1.4071874999999998 - model.y() * 0.05859375, -model.z() * 0.05859375);
   }

   public static BodyMesh.Frame rootFrame(SurrenderPose.Root root) {
      return BodyMesh.Frame.identity().translate(root.x(), root.y(), root.z()).rotateY(root.yaw()).rotateZ(-root.roll()).rotateX(root.pitch());
   }

   public static BodyMesh.Frame partFrame(SurrenderPose.Root root, BodyRig.Joint joint) {
      return rootFrame(root).multiply(MODEL_TO_BODY).multiply(joint.frame());
   }

   public static BodyMesh.Point point(SurrenderPose.Root root, BodyRig.Joint joint, BodyMesh.Point pixels) {
      return partFrame(root, joint).apply(pixels.scale(0.0625));
   }

   public static BodyMesh.Point point(SurrenderPose pose, int joint, BodyMesh.Point pixels) {
      return point(pose.root(), pose.joint(joint), pixels);
   }

   static double[] box(int joint, boolean slim) {
      double[] b = (double[])BOXES[joint].clone();
      if (slim && joint == 1) {
         b[3] = 2.0;
      }

      if (slim && joint == 5) {
         b[0] = -2.0;
      }

      return b;
   }

   public static double lowest(SurrenderPose.Root root, BodyRig.Joint[] joints, boolean slim) {
      double low = Double.POSITIVE_INFINITY;

      for (int i = 0; i < 6; i++) {
         double[] b = box(i, slim);
         if (i == 0) {
            for (int k = 0; k < 3; k++) {
               b[k] -= 0.45;
               b[k + 3] = b[k + 3] + 0.45;
            }
         }

         low = Math.min(low, partFrame(root, joints[i]).minimumY(b[0] / 16.0, b[1] / 16.0, b[2] / 16.0, b[3] / 16.0, b[4] / 16.0, b[5] / 16.0));
      }

      return low;
   }

   public static double lowest(SurrenderPose pose, boolean slim) {
      return lowest(pose.root(), pose.joints(), slim);
   }

   public static double groundShift(SurrenderPose pose, boolean slim) {
      return pose.root().ground() ? -lowest(pose, slim) : 0.0;
   }

   public static BodyMesh.Frame render(SurrenderPose pose, double yaw, boolean slim) {
      return BodyMesh.Frame.identity().rotateY(-yaw).translate(0.0, groundShift(pose, slim), 0.0).multiply(rootFrame(pose.root())).rotateY(Math.PI);
   }

   public static BodyMesh.Frame model(SurrenderPose pose, double yaw, boolean slim) {
      return BodyRig.modelFrame(render(pose, yaw, slim));
   }

   public static BodyMesh mesh(SurrenderPose pose, double yaw, boolean slim, double scale) {
      return BodyRig.mesh(BodyMesh.Frame.identity().scale(scale, scale, scale).multiply(model(pose, yaw, slim)), pose.joints(), slim);
   }

   public static BodyMesh.Point world(SurrenderPose pose, boolean slim, BodyMesh.Point body) {
      return new BodyMesh.Point(body.x(), body.y() + groundShift(pose, slim), body.z());
   }

   public static double solve(DoublePredicate contact, double low, double high, int steps) {
      if (contact.test(low)) {
         return low;
      } else if (!contact.test(high)) {
         return high;
      } else {
         for (int i = 0; i < steps; i++) {
            double mid = (low + high) / 2.0;
            if (contact.test(mid)) {
               high = mid;
            } else {
               low = mid;
            }
         }

         return (low + high) / 2.0;
      }
   }

   public static BodyMesh.Point onPlane(BodyMesh.Point from, BodyMesh.Point planePoint, BodyMesh.Point normal, BodyMesh.Point preferred, double reach) {
      double distance = from.subtract(planePoint).x() * normal.x() + from.subtract(planePoint).y() * normal.y() + from.subtract(planePoint).z() * normal.z();
      BodyMesh.Point foot = from.subtract(normal.scale(distance));
      double along = preferred.x() * normal.x() + preferred.y() * normal.y() + preferred.z() * normal.z();
      BodyMesh.Point direction = preferred.subtract(normal.scale(along));
      double length = Math.sqrt(direction.lengthSquared());
      if (length < 1.0E-9) {
         return foot;
      } else {
         direction = direction.scale(1.0 / length);
         double radius = Math.sqrt(Math.max(0.0, reach * reach - distance * distance));
         return foot.add(direction.scale(radius));
      }
   }

   public static BodyMesh.Point normalized(BodyMesh.Point p) {
      double length = Math.sqrt(p.lengthSquared());
      return length < 1.0E-12 ? new BodyMesh.Point(0.0, 0.0, 0.0) : p.scale(1.0 / length);
   }

   public static final class Body {
      private final boolean slim;
      private SurrenderPose.Root root = SurrenderPose.Root.IDENTITY;
      private double[] spine = SurrenderRig.IDENTITY;
      private double[] head = SurrenderRig.IDENTITY;
      private final double[][] arms = new double[][]{SurrenderRig.IDENTITY, SurrenderRig.IDENTITY};
      private final BodyMesh.Point[] targets = new BodyMesh.Point[2];
      private final double[] twists = new double[2];
      private final BodyRig.Joint[] legs = new BodyRig.Joint[2];
      private double hipX;
      private double hipY;
      private double hipZ;
      private double lift;
      private double breath;
      private double floor;

      public Body(boolean slim) {
         this.slim = slim;
         this.legs[0] = new BodyRig.Joint(1.9, 12.0, 0.0, 0.0, 0.0, 0.0);
         this.legs[1] = new BodyRig.Joint(-1.9, 12.0, 0.0, 0.0, 0.0, 0.0);
      }

      public boolean slim() {
         return this.slim;
      }

      public SurrenderPose.Root root() {
         return this.root;
      }

      public SurrenderRig.Body root(SurrenderPose.Root value) {
         this.root = value == null ? SurrenderPose.Root.IDENTITY : value;
         return this;
      }

      public SurrenderRig.Body spine(double pitch, double roll, double twist) {
         this.spine = SurrenderRig.mul(SurrenderRig.rotY(-twist), SurrenderRig.mul(SurrenderRig.rotZ(roll), SurrenderRig.rotX(pitch)));
         return this;
      }

      public SurrenderRig.Body spine(double[] rotation) {
         this.spine = (double[])rotation.clone();
         return this;
      }

      public SurrenderRig.Body head(double pitch, double yaw, double roll) {
         this.head = SurrenderRig.mul(SurrenderRig.rotY(-yaw), SurrenderRig.mul(SurrenderRig.rotZ(roll), SurrenderRig.rotX(pitch)));
         return this;
      }

      public SurrenderRig.Body arm(boolean left, double rx, double ry, double rz) {
         int side = left ? 0 : 1;
         this.arms[side] = SurrenderRig.euler(rx, ry, rz);
         this.targets[side] = null;
         return this;
      }

      public SurrenderRig.Body reach(boolean left, BodyMesh.Point body, double twist) {
         int side = left ? 0 : 1;
         this.targets[side] = body;
         this.twists[side] = twist;
         return this;
      }

      public SurrenderRig.Body leg(boolean left, double rx, double ry, double rz) {
         BodyRig.Joint old = this.legs[left ? 0 : 1];
         this.legs[left ? 0 : 1] = new BodyRig.Joint(old.x(), old.y(), old.z(), rx, ry, rz);
         return this;
      }

      public SurrenderRig.Body legAt(boolean left, double x, double y, double z) {
         BodyRig.Joint old = this.legs[left ? 0 : 1];
         this.legs[left ? 0 : 1] = new BodyRig.Joint(x, y, z, old.rx(), old.ry(), old.rz());
         return this;
      }

      public SurrenderRig.Body floor(double value) {
         this.floor = value;
         return this;
      }

      BodyMesh.Point above(BodyMesh.Point pivotModel, BodyMesh.Point target, double extra) {
         if (!Double.isFinite(this.floor)) {
            return target;
         } else {
            BodyMesh.Point from = this.toBody(pivotModel);
            double reach = 0.5859375;
            BodyMesh.Point d = SurrenderRig.normalized(target.subtract(from));
            if (d.lengthSquared() < 0.5) {
               return target;
            } else {
               for (int i = 0; i < 3; i++) {
                  double corner = 0.14648438F * Math.sqrt(Math.max(0.0, 1.0 - d.y() * d.y()));
                  double minimum = (this.floor + corner + extra - from.y()) / reach;
                  if (d.y() >= minimum || minimum >= 1.0 || minimum <= -1.0) {
                     break;
                  }

                  double horizontal = Math.sqrt(d.x() * d.x() + d.z() * d.z());
                  double keep = Math.sqrt(1.0 - minimum * minimum);
                  d = horizontal < 1.0E-6
                     ? new BodyMesh.Point(0.0, minimum, keep)
                     : new BodyMesh.Point(d.x() / horizontal * keep, minimum, d.z() / horizontal * keep);
               }

               return from.add(d.scale(reach));
            }
         }
      }

      public SurrenderRig.Body hip(double x, double y, double z) {
         this.hipX = x;
         this.hipY = y;
         this.hipZ = z;
         return this;
      }

      public SurrenderRig.Body shoulders(double pixels) {
         this.lift = pixels;
         return this;
      }

      public SurrenderRig.Body breath(double amount) {
         this.breath = amount;
         return this;
      }

      BodyMesh.Point hipPivot() {
         return new BodyMesh.Point(this.hipX, 12.0 + this.hipY, this.hipZ);
      }

      BodyMesh.Point fromHip(BodyMesh.Point rest) {
         BodyMesh.Point hip = this.hipPivot();
         return hip.add(SurrenderRig.apply(this.spine, rest.subtract(new BodyMesh.Point(0.0, 12.0, 0.0))));
      }

      public BodyMesh.Point shoulderModel(boolean left) {
         return this.fromHip(new BodyMesh.Point(left ? 5.0 : -5.0, (this.slim ? 2.5 : 2.0) - this.lift - this.breath * 0.35, 0.0));
      }

      public BodyMesh.Point toModel(BodyMesh.Point body) {
         return SurrenderRig.toModel(SurrenderRig.rootFrame(this.root).inverse(body));
      }

      public BodyMesh.Point toBody(BodyMesh.Point model) {
         return SurrenderRig.rootFrame(this.root).apply(SurrenderRig.toBody(model));
      }

      public BodyMesh.Point shoulder(boolean left) {
         return this.toBody(this.shoulderModel(left));
      }

      double[] aim(int side, BodyMesh.Point from, BodyMesh.Point target) {
         BodyMesh.Point d = SurrenderRig.normalized(target.subtract(from));
         if (d.lengthSquared() < 0.5) {
            return SurrenderRig.mul(this.spine, this.arms[side]);
         } else {
            double backward = d.y() + Math.abs(d.x());
            double down = -d.z();
            BodyMesh.Point hint = new BodyMesh.Point(0.0, down, backward);
            if (hint.lengthSquared() < 1.0E-6) {
               hint = new BodyMesh.Point(0.0, 0.0, 1.0);
            }

            double along = hint.x() * d.x() + hint.y() * d.y() + hint.z() * d.z();
            BodyMesh.Point z = SurrenderRig.normalized(hint.subtract(d.scale(along)));
            if (z.lengthSquared() < 0.5) {
               z = SurrenderRig.normalized(new BodyMesh.Point(0.0, 0.0, 1.0).subtract(d.scale(d.z())));
            }

            BodyMesh.Point x = new BodyMesh.Point(d.y() * z.z() - d.z() * z.y(), d.z() * z.x() - d.x() * z.z(), d.x() * z.y() - d.y() * z.x());
            double[] m = new double[]{x.x(), d.x(), z.x(), x.y(), d.y(), z.y(), x.z(), d.z(), z.z()};
            return this.twists[side] == 0.0 ? m : SurrenderRig.mul(m, SurrenderRig.rotY(this.twists[side]));
         }
      }

      public BodyRig.Joint[] joints() {
         BodyRig.Joint[] out = BodyRig.neutral(this.slim);
         BodyMesh.Point neck = this.fromHip(new BodyMesh.Point(0.0, 0.0, 0.0));
         double[] chest = SurrenderRig.mul(this.spine, SurrenderRig.rotX(-this.breath * 0.012));
         out[4] = SurrenderRig.joint(neck.add(new BodyMesh.Point(0.0, 0.0, this.breath * 0.08)), chest);
         out[0] = SurrenderRig.joint(neck, SurrenderRig.mul(this.spine, this.head));

         for (int side = 0; side < 2; side++) {
            BodyMesh.Point pivot = this.shoulderModel(side == 0);
            double[] rotation = this.targets[side] == null
               ? SurrenderRig.mul(this.spine, this.arms[side])
               : this.aim(side, pivot, this.toModel(this.above(pivot, this.targets[side], 0.0)));
            if (this.targets[side] != null && Double.isFinite(this.floor)) {
               double extra = 0.0;
               double[] b = SurrenderRig.box(side == 0 ? 1 : 5, this.slim);

               for (int i = 0; i < 4; i++) {
                  double low = SurrenderRig.partFrame(this.root, SurrenderRig.joint(pivot, rotation))
                     .minimumY(b[0] / 16.0, b[1] / 16.0, b[2] / 16.0, b[3] / 16.0, b[4] / 16.0, b[5] / 16.0);
                  if (low >= this.floor - 1.0E-4) {
                     break;
                  }

                  extra += this.floor - low + 1.0E-4;
                  rotation = this.aim(side, pivot, this.toModel(this.above(pivot, this.targets[side], extra)));
               }
            }

            out[side == 0 ? 1 : 5] = SurrenderRig.joint(pivot, rotation);
         }

         out[2] = this.legs[0];
         out[3] = this.legs[1];
         return out;
      }

      public SurrenderPose pose() {
         return new SurrenderPose(this.joints(), this.root);
      }

      public SurrenderPose pose(SurrenderPose.Grip left, SurrenderPose.Grip right, SurrenderPose.Camera camera) {
         return new SurrenderPose(this.joints(), this.root, left, right, camera);
      }

      public double headFront() {
         return this.headExtent(2, true);
      }

      public double headTop() {
         return this.headExtent(1, true);
      }

      public double headLow() {
         return this.headExtent(1, false);
      }

      double headExtent(int axis, boolean maximum) {
         BodyRig.Joint[] joints = this.joints();
         BodyMesh.Frame frame = SurrenderRig.partFrame(this.root, joints[0]);
         double best = maximum ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;

         for (int i = 0; i < 8; i++) {
            BodyMesh.Point corner = frame.apply(
               new BodyMesh.Point(((i & 1) == 0 ? -4.45 : 4.45) / 16.0, ((i & 2) == 0 ? -8.45 : 0.45) / 16.0, ((i & 4) == 0 ? -4.45 : 4.45) / 16.0)
            );
            double value = axis == 0 ? corner.x() : (axis == 1 ? corner.y() : corner.z());
            best = maximum ? Math.max(best, value) : Math.min(best, value);
         }

         return best;
      }

      public boolean headOnEdge(double height, double distance) {
         BodyRig.Joint[] joints = this.joints();
         BodyMesh.Frame frame = SurrenderRig.partFrame(this.root, joints[0]);

         for (int i = 0; i < 8; i++) {
            BodyMesh.Point corner = frame.apply(
               new BodyMesh.Point(((i & 1) == 0 ? -4.45 : 4.45) / 16.0, ((i & 2) == 0 ? -8.45 : 0.45) / 16.0, ((i & 4) == 0 ? -4.45 : 4.45) / 16.0)
            );
            if (corner.z() >= distance && corner.y() <= height) {
               return true;
            }
         }

         BodyMesh.Point local = frame.inverse(new BodyMesh.Point(0.0, height, distance)).scale(16.0);
         return Double.isFinite(local.y()) && local.y() >= -8.45 && local.y() <= 0.45 && local.z() >= -4.45 && local.z() <= 4.45;
      }

      public BodyMesh.Point forehead() {
         return SurrenderRig.point(this.root, this.joints()[0], new BodyMesh.Point(0.0, -6.6, -4.45));
      }

      public double lowest() {
         return SurrenderRig.lowest(this.root, this.joints(), this.slim);
      }

      public double lowestLegs() {
         double low = Double.POSITIVE_INFINITY;

         for (int side = 0; side < 2; side++) {
            low = Math.min(low, SurrenderRig.partFrame(this.root, this.legs[side]).minimumY(-0.125, 0.0, -0.125, 0.125, 0.75, 0.125));
         }

         return low;
      }

      public SurrenderRig.Body groundLegs() {
         double low = this.lowestLegs();
         this.root = this.root.moved(0.0, -low, 0.0);
         return this;
      }

      public BodyMesh.Point press(boolean left, BodyMesh.Point planePoint, BodyMesh.Point normal, BodyMesh.Point preferred) {
         BodyMesh.Point from = this.shoulder(left);
         double reach = 0.5859375;
         BodyMesh.Point offset = from.subtract(planePoint);
         double distance = offset.x() * normal.x() + offset.y() * normal.y() + offset.z() * normal.z();
         double x = Math.max(0.0, Math.min(1.0, (distance - reach * 0.8) / (reach * 0.2)));
         double gap = reach * 0.14 * x * x * (3.0 - 2.0 * x);
         BodyMesh.Point target = SurrenderRig.onPlane(from, planePoint.add(normal.scale(gap)), normal, preferred, reach);

         for (int i = 0; i < 2; i++) {
            BodyMesh.Point d = SurrenderRig.normalized(target.subtract(from));
            double cos = Math.abs(d.x() * normal.x() + d.y() * normal.y() + d.z() * normal.z());
            double standoff = 0.14648438F * Math.sqrt(Math.max(0.0, 1.0 - cos * cos));
            target = SurrenderRig.onPlane(from, planePoint.add(normal.scale(standoff + gap)), normal, preferred, reach);
         }

         return target;
      }

      public BodyMesh.Point hand(boolean left) {
         double side = this.slim ? 0.5 : 1.0;
         return SurrenderRig.point(this.root, this.joints()[left ? 1 : 5], new BodyMesh.Point(left ? side : -side, 9.7, 0.0));
      }

      public SurrenderRig.Body copy() {
         SurrenderRig.Body b = new SurrenderRig.Body(this.slim);
         b.root = this.root;
         b.spine = this.spine;
         b.head = this.head;
         b.arms[0] = this.arms[0];
         b.arms[1] = this.arms[1];
         b.targets[0] = this.targets[0];
         b.targets[1] = this.targets[1];
         b.twists[0] = this.twists[0];
         b.twists[1] = this.twists[1];
         b.legs[0] = this.legs[0];
         b.legs[1] = this.legs[1];
         b.hipX = this.hipX;
         b.hipY = this.hipY;
         b.hipZ = this.hipZ;
         b.lift = this.lift;
         b.breath = this.breath;
         b.floor = this.floor;
         return b;
      }
   }
}
