/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.List;

public final class BodyMesh {
   private final List<BodyMesh.Box> boxes;

   public BodyMesh(List<BodyMesh.Box> boxes) {
      if (boxes.size() != 8) {
         throw new IllegalArgumentException("Eight tissue regions");
      } else {
         this.boxes = List.copyOf(boxes);
      }
   }

   public List<BodyMesh.Box> boxes() {
      return this.boxes;
   }

   public Anatomy.Hit intersect(BodyMesh.Point start, BodyMesh.Point end) {
      double nearest = Double.POSITIVE_INFINITY;
      int part = -1;

      for (BodyMesh.Box box : this.boxes) {
         double fraction = box.intersection(start, end);
         if (fraction < nearest) {
            nearest = fraction;
            part = box.part;
         }
      }

      return part < 0 ? null : new Anatomy.Hit(part, nearest);
   }

   public int nearest(BodyMesh.Point point) {
      double best = Double.POSITIVE_INFINITY;
      int part = 4;

      for (BodyMesh.Box box : this.boxes) {
         double distance = box.distanceSquared(point);
         if (distance < best) {
            best = distance;
            part = box.part;
         }
      }

      return part;
   }

   public BodyMesh.Point[] bounds() {
      double x = Double.POSITIVE_INFINITY;
      double y = x;
      double z = x;
      double X = -x;
      double Y = -x;
      double Z = -x;

      for (BodyMesh.Box box : this.boxes) {
         for (BodyMesh.Point p : box.vertices()) {
            x = Math.min(x, p.x);
            y = Math.min(y, p.y);
            z = Math.min(z, p.z);
            X = Math.max(X, p.x);
            Y = Math.max(Y, p.y);
            Z = Math.max(Z, p.z);
         }
      }

      return new BodyMesh.Point[]{new BodyMesh.Point(x, y, z), new BodyMesh.Point(X, Y, Z)};
   }

   public record Box(int part, BodyMesh.Frame frame, BodyMesh.Point min, BodyMesh.Point max) {
      public BodyMesh.Point[] vertices() {
         BodyMesh.Point[] out = new BodyMesh.Point[8];

         for (int i = 0; i < 8; i++) {
            out[i] = this.frame
               .apply(
                  new BodyMesh.Point((i & 1) == 0 ? this.min.x : this.max.x, (i & 2) == 0 ? this.min.y : this.max.y, (i & 4) == 0 ? this.min.z : this.max.z)
               );
         }

         return out;
      }

      public BodyMesh.Point center() {
         return this.frame.apply(this.min.add(this.max).scale(0.5));
      }

      public double intersection(BodyMesh.Point start, BodyMesh.Point end) {
         BodyMesh.Point a = this.frame.inverse(start);
         BodyMesh.Point b = this.frame.inverse(end);
         double near = 0.0;
         double far = 1.0;
         if (Double.isFinite(a.lengthSquared()) && Double.isFinite(b.lengthSquared())) {
            double[] from = new double[]{a.x, a.y, a.z};
            double[] to = new double[]{b.x, b.y, b.z};
            double[] low = new double[]{this.min.x, this.min.y, this.min.z};
            double[] high = new double[]{this.max.x, this.max.y, this.max.z};

            for (int axis = 0; axis < 3; axis++) {
               double delta = to[axis] - from[axis];
               if (Math.abs(delta) < 1.0E-10) {
                  if (from[axis] < low[axis] || from[axis] > high[axis]) {
                     return Double.POSITIVE_INFINITY;
                  }
               } else {
                  double first = (low[axis] - from[axis]) / delta;
                  double last = (high[axis] - from[axis]) / delta;
                  near = Math.max(near, Math.min(first, last));
                  far = Math.min(far, Math.max(first, last));
               }
            }

            return near <= far ? near : Double.POSITIVE_INFINITY;
         } else {
            return Double.POSITIVE_INFINITY;
         }
      }

      public double distanceSquared(BodyMesh.Point p) {
         BodyMesh.Point local = this.frame.inverse(p);
         BodyMesh.Point close = new BodyMesh.Point(
            Math.max(this.min.x, Math.min(this.max.x, local.x)),
            Math.max(this.min.y, Math.min(this.max.y, local.y)),
            Math.max(this.min.z, Math.min(this.max.z, local.z))
         );
         return p.subtract(this.frame.apply(close)).lengthSquared();
      }
   }

   public static final class Frame {
      private final double[] m;

      public Frame(double[] matrix) {
         if (matrix.length != 16) {
            throw new IllegalArgumentException("4x4");
         } else {
            this.m = (double[])matrix.clone();
         }
      }

      public double[] elements() {
         return (double[])this.m.clone();
      }

      public static BodyMesh.Frame identity() {
         return new BodyMesh.Frame(new double[]{1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0});
      }

      public BodyMesh.Frame multiply(BodyMesh.Frame other) {
         double[] out = new double[16];

         for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
               for (int k = 0; k < 4; k++) {
                  out[r * 4 + c] = out[r * 4 + c] + this.m[r * 4 + k] * other.m[k * 4 + c];
               }
            }
         }

         return new BodyMesh.Frame(out);
      }

      public BodyMesh.Frame translate(double x, double y, double z) {
         return this.multiply(new BodyMesh.Frame(new double[]{1.0, 0.0, 0.0, x, 0.0, 1.0, 0.0, y, 0.0, 0.0, 1.0, z, 0.0, 0.0, 0.0, 1.0}));
      }

      public BodyMesh.Frame scale(double x, double y, double z) {
         return this.multiply(new BodyMesh.Frame(new double[]{x, 0.0, 0.0, 0.0, 0.0, y, 0.0, 0.0, 0.0, 0.0, z, 0.0, 0.0, 0.0, 0.0, 1.0}));
      }

      public BodyMesh.Frame rotateX(double a) {
         double c = Math.cos(a);
         double s = Math.sin(a);
         return this.multiply(new BodyMesh.Frame(new double[]{1.0, 0.0, 0.0, 0.0, 0.0, c, -s, 0.0, 0.0, s, c, 0.0, 0.0, 0.0, 0.0, 1.0}));
      }

      public BodyMesh.Frame rotateY(double a) {
         double c = Math.cos(a);
         double s = Math.sin(a);
         return this.multiply(new BodyMesh.Frame(new double[]{c, 0.0, s, 0.0, 0.0, 1.0, 0.0, 0.0, -s, 0.0, c, 0.0, 0.0, 0.0, 0.0, 1.0}));
      }

      public BodyMesh.Frame rotateZ(double a) {
         double c = Math.cos(a);
         double s = Math.sin(a);
         return this.multiply(new BodyMesh.Frame(new double[]{c, -s, 0.0, 0.0, s, c, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0}));
      }

      public BodyMesh.Frame invert() {
         double a = this.m[0];
         double b = this.m[1];
         double c = this.m[2];
         double d = this.m[4];
         double e = this.m[5];
         double f = this.m[6];
         double g = this.m[8];
         double h = this.m[9];
         double i = this.m[10];
         double c00 = e * i - f * h;
         double c01 = f * g - d * i;
         double c02 = d * h - e * g;
         double det = a * c00 + b * c01 + c * c02;
         if (det == 0.0) {
            return identity();
         } else {
            double s = 1.0 / det;
            double[] r = new double[]{
               c00 * s,
               (c * h - b * i) * s,
               (b * f - c * e) * s,
               0.0,
               c01 * s,
               (a * i - c * g) * s,
               (c * d - a * f) * s,
               0.0,
               c02 * s,
               (b * g - a * h) * s,
               (a * e - b * d) * s,
               0.0,
               0.0,
               0.0,
               0.0,
               1.0
            };

            for (int row = 0; row < 3; row++) {
               r[row * 4 + 3] = -(r[row * 4] * this.m[3] + r[row * 4 + 1] * this.m[7] + r[row * 4 + 2] * this.m[11]);
            }

            return new BodyMesh.Frame(r);
         }
      }

      public BodyMesh.Point apply(BodyMesh.Point p) {
         return new BodyMesh.Point(
            this.m[0] * p.x + this.m[1] * p.y + this.m[2] * p.z + this.m[3],
            this.m[4] * p.x + this.m[5] * p.y + this.m[6] * p.z + this.m[7],
            this.m[8] * p.x + this.m[9] * p.y + this.m[10] * p.z + this.m[11]
         );
      }

      public double minimumY(double x, double y, double z, double X, double Y, double Z) {
         return this.m[7] + this.m[4] * (this.m[4] >= 0.0 ? x : X) + this.m[5] * (this.m[5] >= 0.0 ? y : Y) + this.m[6] * (this.m[6] >= 0.0 ? z : Z);
      }

      public BodyMesh.Point inverse(BodyMesh.Point p) {
         double x = p.x - this.m[3];
         double y = p.y - this.m[7];
         double z = p.z - this.m[11];
         double a = this.m[0];
         double b = this.m[1];
         double c = this.m[2];
         double d = this.m[4];
         double e = this.m[5];
         double f = this.m[6];
         double g = this.m[8];
         double h = this.m[9];
         double i = this.m[10];
         double determinant = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
         return Math.abs(determinant) < 1.0E-15
            ? new BodyMesh.Point(Double.NaN, Double.NaN, Double.NaN)
            : new BodyMesh.Point(
               ((e * i - f * h) * x + (c * h - b * i) * y + (b * f - c * e) * z) / determinant,
               ((f * g - d * i) * x + (a * i - c * g) * y + (c * d - a * f) * z) / determinant,
               ((d * h - e * g) * x + (b * g - a * h) * y + (a * e - b * d) * z) / determinant
            );
      }
   }

   public record Point(double x, double y, double z) {
      public BodyMesh.Point add(BodyMesh.Point p) {
         return new BodyMesh.Point(this.x + p.x, this.y + p.y, this.z + p.z);
      }

      public BodyMesh.Point subtract(BodyMesh.Point p) {
         return new BodyMesh.Point(this.x - p.x, this.y - p.y, this.z - p.z);
      }

      public BodyMesh.Point scale(double s) {
         return new BodyMesh.Point(this.x * s, this.y * s, this.z * s);
      }

      public double lengthSquared() {
         return this.x * this.x + this.y * this.y + this.z * this.z;
      }
   }
}
