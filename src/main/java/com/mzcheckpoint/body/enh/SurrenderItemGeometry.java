/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Arrays;
import java.util.Locale;

public final class SurrenderItemGeometry {
   public static final int SIZE = 36;
   public static final int BINS = 10;
   public final SurrenderBladeRig.V butt;
   public final SurrenderBladeRig.V tip;
   public final SurrenderBladeRig.V edge;
   public final SurrenderBladeRig.V normal;
   public final double length;
   public final double handle;
   public final double head;
   public final double thickness;
   public final double offset;
   public final double span;
   final SurrenderBladeRig.V[] translation = new SurrenderBladeRig.V[2];
   final SurrenderBladeRig.V[] rotation = new SurrenderBladeRig.V[2];
   final SurrenderBladeRig.V[] scale = new SurrenderBladeRig.V[2];

   SurrenderItemGeometry(
      SurrenderBladeRig.V butt,
      SurrenderBladeRig.V tip,
      SurrenderBladeRig.V edge,
      SurrenderBladeRig.V normal,
      double length,
      double handle,
      double head,
      double thickness,
      double offset,
      double span,
      double[] display
   ) {
      this.butt = butt;
      this.tip = tip;
      this.edge = edge;
      this.normal = normal;
      this.length = length;
      this.handle = handle;
      this.head = head;
      this.thickness = thickness;
      this.offset = offset;
      this.span = span;

      for (int side = 0; side < 2; side++) {
         int o = side * 9;
         this.translation[side] = new SurrenderBladeRig.V(display[o], display[o + 1], display[o + 2]);
         this.rotation[side] = new SurrenderBladeRig.V(display[o + 3], display[o + 4], display[o + 5]);
         this.scale[side] = new SurrenderBladeRig.V(display[o + 6], display[o + 7], display[o + 8]);
      }
   }

   public static SurrenderItemGeometry measure(double[] points, double[] display) {
      if (points != null && display != null && display.length == 18 && points.length >= 9 && points.length % 3 == 0) {
         int n = points.length / 3;
         double cx = 0.0;
         double cy = 0.0;
         double cz = 0.0;

         for (int i = 0; i < n; i++) {
            cx += points[i * 3];
            cy += points[i * 3 + 1];
            cz += points[i * 3 + 2];
         }

         SurrenderBladeRig.V c = new SurrenderBladeRig.V(cx / n, cy / n, cz / n);
         double[] m = new double[9];

         for (int i = 0; i < n; i++) {
            double dx = points[i * 3] - c.x();
            double dy = points[i * 3 + 1] - c.y();
            double dz = points[i * 3 + 2] - c.z();
            double[] d = new double[]{dx, dy, dz};

            for (int r = 0; r < 3; r++) {
               for (int k = 0; k < 3; k++) {
                  m[r * 3 + k] = m[r * 3 + k] + d[r] * d[k] / n;
               }
            }
         }

         double zmin = Double.POSITIVE_INFINITY;
         double zmax = Double.NEGATIVE_INFINITY;

         for (int i = 0; i < n; i++) {
            zmin = Math.min(zmin, points[i * 3 + 2]);
            zmax = Math.max(zmax, points[i * 3 + 2]);
         }

         boolean flat = zmax - zmin <= 1.3;
         SurrenderBladeRig.V b;
         SurrenderBladeRig.V a;
         if (flat) {
            a = new SurrenderBladeRig.V(1.0, 1.0, 0.0).unit();
            b = new SurrenderBladeRig.V(-1.0, 1.0, 0.0).unit();
         } else {
            a = principal(m, new SurrenderBladeRig.V(0.6, 0.8, 0.05), null);
            if (a.length() < 0.5) {
               return null;
            }

            b = principal(m, new SurrenderBladeRig.V(-a.y(), a.x(), 0.03), a).reject(a).unit();
            if (b.length() < 0.5) {
               b = SurrenderBladeRig.orthogonal(a);
            }
         }

         SurrenderBladeRig.V z = a.cross(b).unit();
         double smin = Double.POSITIVE_INFINITY;
         double smax = Double.NEGATIVE_INFINITY;

         for (int i = 0; i < n; i++) {
            double s = point(points, i).sub(c).dot(a);
            smin = Math.min(smin, s);
            smax = Math.max(smax, s);
         }

         double length = smax - smin;
         if (!(length > 1.0)) {
            return null;
         } else {
            double[] lo = new double[10];
            double[] hi = new double[10];
            double[] mid = new double[10];
            double[] deep = new double[10];
            double[] top = new double[10];
            int[] count = new int[10];
            Arrays.fill(lo, Double.POSITIVE_INFINITY);
            Arrays.fill(hi, Double.NEGATIVE_INFINITY);
            Arrays.fill(deep, Double.POSITIVE_INFINITY);
            Arrays.fill(top, Double.NEGATIVE_INFINITY);

            for (int i = 0; i < n; i++) {
               SurrenderBladeRig.V d = point(points, i).sub(c);
               int bin = Math.max(0, Math.min(9, (int)Math.floor((d.dot(a) - smin) / length * 10.0)));
               double u = d.dot(b);
               double w = d.dot(z);
               lo[bin] = Math.min(lo[bin], u);
               hi[bin] = Math.max(hi[bin], u);
               deep[bin] = Math.min(deep[bin], w);
               top[bin] = Math.max(top[bin], w);
               mid[bin] += u;
               count[bin]++;
            }

            double[] width = new double[10];
            double thickness = 0.0;

            for (int k = 0; k < 10; k++) {
               if (count[k] == 0) {
                  width[k] = k > 0 ? width[k - 1] : 0.0;
                  lo[k] = k > 0 ? lo[k - 1] : 0.0;
                  hi[k] = k > 0 ? hi[k - 1] : 0.0;
               } else {
                  width[k] = hi[k] - lo[k] + 1.0;
                  mid[k] /= count[k];
                  thickness = Math.max(thickness, top[k] - deep[k]);
               }
            }

            double low = (width[0] + width[1]) / 2.0;
            double high = (width[9] + width[8]) / 2.0;
            SurrenderBladeRig.V endLow = c.add(a.scale(smin));
            SurrenderBladeRig.V endHigh = c.add(a.scale(smax));
            boolean flip;
            if (flat) {
               flip = low > 2.2 * high && low > 4.0;
            } else if (Math.abs(low - high) > 0.3 * Math.max(low, high)) {
               flip = high < low;
            } else {
               flip = endHigh.x() * endHigh.x() + endHigh.y() * endHigh.y() < endLow.x() * endLow.x() + endLow.y() * endLow.y();
            }

            if (flip) {
               a = a.scale(-1.0);
               b = b.scale(-1.0);
               double t = smin;
               smin = -smax;
               smax = -t;
               reverse(width);
               double[] nlo = new double[10];
               double[] nhi = new double[10];

               for (int kx = 0; kx < 10; kx++) {
                  nlo[kx] = -hi[9 - kx];
                  nhi[kx] = -lo[9 - kx];
               }

               lo = nlo;
               hi = nhi;
            }

            double handle = (width[0] + width[1] + width[2]) / 3.0;
            double head = 0.0;
            double side = 0.0;
            double weight = 0.0;
            double sk = 0.0;
            double sc = 0.0;
            double skk = 0.0;
            double skc = 0.0;

            for (int kx = 0; kx < 5; kx++) {
               double center = (hi[kx] + lo[kx]) * 0.5;
               sk += kx;
               sc += center;
               skk += kx * kx;
               skc += kx * center;
            }

            double slope = (5.0 * skc - sk * sc) / Math.max(1.0E-9, 5.0 * skk - sk * sk);
            double intercept = (sc - slope * sk) / 5.0;

            for (int kx = 6; kx < 10; kx++) {
               head = Math.max(head, width[kx]);
               side += ((hi[kx] + lo[kx]) * 0.5 - (intercept + slope * kx)) * width[kx];
               weight += width[kx];
            }

            double offset = weight > 0.0 ? side / weight : 0.0;
            SurrenderBladeRig.V butt = c.add(a.scale(smin)).add(b.scale(intercept));
            SurrenderBladeRig.V tip = c.add(a.scale(smax)).add(b.scale(intercept));
            if (offset < 0.0) {
               b = b.scale(-1.0);
               offset = -offset;
            }

            int span = 0;

            for (int kx = 5; kx < 10; kx++) {
               if (width[kx] >= 0.6 * head) {
                  span++;
               }
            }

            SurrenderBladeRig.V normal = a.cross(b).unit();
            return new SurrenderItemGeometry(butt, tip, b, normal, length, handle, head, thickness, offset, span, display);
         }
      } else {
         return null;
      }
   }

   static void reverse(double[] v) {
      int i = 0;

      for (int j = v.length - 1; i < j; j--) {
         double t = v[i];
         v[i] = v[j];
         v[j] = t;
         i++;
      }
   }

   static SurrenderBladeRig.V point(double[] p, int i) {
      return new SurrenderBladeRig.V(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
   }

   static SurrenderBladeRig.V times(double[] m, SurrenderBladeRig.V v) {
      return new SurrenderBladeRig.V(
         m[0] * v.x() + m[1] * v.y() + m[2] * v.z(), m[3] * v.x() + m[4] * v.y() + m[5] * v.z(), m[6] * v.x() + m[7] * v.y() + m[8] * v.z()
      );
   }

   static SurrenderBladeRig.V principal(double[] m, SurrenderBladeRig.V start, SurrenderBladeRig.V away) {
      SurrenderBladeRig.V v = start.unit();

      for (int i = 0; i < 64; i++) {
         if (away != null) {
            v = v.reject(away);
         }

         SurrenderBladeRig.V next = times(m, v);
         if (away != null) {
            next = next.reject(away);
         }

         if (next.length() < 1.0E-9) {
            return away == null ? SurrenderBladeRig.V.ZERO : v.unit();
         }

         v = next.unit();
      }

      return v;
   }

   public double scale() {
      return (Math.abs(this.scale[0].x()) + Math.abs(this.scale[0].y()) + Math.abs(this.scale[0].z())) / 3.0;
   }

   public double size() {
      return this.length * this.scale();
   }

   public SurrenderItemGeometry.Form form() {
      double size = this.size();
      double ratio = this.head / Math.max(0.5, this.handle);
      if (size >= 23.0 && ratio < 2.2) {
         return SurrenderItemGeometry.Form.POLE;
      } else if (ratio >= 2.2) {
         double sideways = this.offset / Math.max(1.0, this.head);
         if (sideways >= 0.08) {
            return SurrenderItemGeometry.Form.AXE;
         } else {
            return ratio >= 3.5 ? SurrenderItemGeometry.Form.PICK : SurrenderItemGeometry.Form.HEAVY;
         }
      } else if (ratio >= 1.5) {
         return SurrenderItemGeometry.Form.SPADE;
      } else if (size >= 13.0) {
         return SurrenderItemGeometry.Form.BLADE;
      } else {
         return size >= 7.0 ? SurrenderItemGeometry.Form.KNIFE : SurrenderItemGeometry.Form.SHARD;
      }
   }

   public SurrenderBladeShape shape() {
      return switch (this.form()) {
         case BLADE -> SurrenderBladeShape.SWORD;
         case KNIFE -> SurrenderBladeShape.KNIFE;
         case SHARD -> SurrenderBladeShape.SHARD;
         case POLE -> SurrenderBladeShape.SPEAR;
         case HEAVY -> SurrenderBladeShape.MACE;
         case AXE -> SurrenderBladeShape.AXE;
         case PICK -> SurrenderBladeShape.PICKAXE;
         case SPADE -> SurrenderBladeShape.SHOVEL;
      };
   }

   SurrenderBladeRig.X display(boolean left) {
      int side = left ? 1 : 0;
      SurrenderBladeRig.V r = this.rotation[side];
      double d = Math.PI / 180.0;
      return new SurrenderBladeRig.X(this.translation[side], SurrenderBladeRig.Q.xyz(r.x() * d, r.y() * d, r.z() * d));
   }

   SurrenderBladeRig.V local(SurrenderBladeRig.V model, boolean left) {
      return model.sub(new SurrenderBladeRig.V(8.0, 8.0, 8.0)).mul(this.scale[left ? 1 : 0]);
   }

   SurrenderBladeRig.V direction(SurrenderBladeRig.V model, boolean left) {
      return model.mul(this.scale[left ? 1 : 0]);
   }

   public SurrenderBladeRig.X frame(boolean left) {
      SurrenderBladeRig.X d = this.display(left);
      SurrenderBladeRig.V origin = d.apply(this.local(this.butt, left));
      SurrenderBladeRig.V axis = d.r().apply(this.direction(this.tip.sub(this.butt), left)).unit();
      SurrenderBladeRig.V side = d.r().apply(this.direction(this.edge, left)).reject(axis).unit();
      if (side.length() < 0.5) {
         side = SurrenderBladeRig.orthogonal(axis);
      }

      return new SurrenderBladeRig.X(origin, SurrenderBladeRig.Q.basis(axis, side, axis.cross(side)));
   }

   public static SurrenderBladeRig.X correction(SurrenderItemGeometry real, SurrenderItemGeometry reference, boolean left) {
      if (real != null && reference != null) {
         SurrenderBladeRig.X held = SurrenderBladeShape.hand(left);
         SurrenderBladeRig.X c = reference.frame(left).mul(real.frame(left).inverse());
         return held.mul(c).mul(held.inverse());
      } else {
         return null;
      }
   }

   public static SurrenderItemGeometry reference(SurrenderBladeShape shape) {
      SurrenderBladeRig.V butt = model(shape, shape.point(0.0));
      SurrenderBladeRig.V tip = model(shape, shape.point(1.0));
      SurrenderBladeRig.V edge = shape.edge().mul(inverse(shape.display.scale));
      double[] display = new double[18];

      for (int side = 0; side < 2; side++) {
         SurrenderBladeRig.X t = shape.display.transform(side == 1);
         SurrenderBladeRig.V r = side == 1 ? shape.display.leftRotation : shape.display.rightRotation;
         int o = side * 9;
         display[o] = t.t().x();
         display[o + 1] = t.t().y();
         display[o + 2] = t.t().z();
         display[o + 3] = r.x();
         display[o + 4] = r.y();
         display[o + 5] = r.z();
         display[o + 6] = shape.display.scale.x();
         display[o + 7] = shape.display.scale.y();
         display[o + 8] = shape.display.scale.z();
      }

      SurrenderBladeRig.V axis = tip.sub(butt).unit();
      SurrenderBladeRig.V side = edge.reject(axis).unit();
      return new SurrenderItemGeometry(butt, tip, side, axis.cross(side), tip.sub(butt).length(), 2.0, 2.0, 1.0, 0.0, 1.0, display);
   }

   static SurrenderBladeRig.V inverse(SurrenderBladeRig.V s) {
      return new SurrenderBladeRig.V(1.0 / s.x(), 1.0 / s.y(), 1.0 / s.z());
   }

   static SurrenderBladeRig.V model(SurrenderBladeShape shape, SurrenderBladeRig.V local) {
      SurrenderBladeRig.V unscaled = local.mul(inverse(shape.display.scale));
      return unscaled.add(new SurrenderBladeRig.V(8.0, 8.0, 8.0));
   }

   public double[] encode() {
      double[] out = new double[36];
      SurrenderBladeRig.V[] vs = new SurrenderBladeRig.V[]{this.butt, this.tip, this.edge, this.normal};

      for (int i = 0; i < 4; i++) {
         out[i * 3] = vs[i].x();
         out[i * 3 + 1] = vs[i].y();
         out[i * 3 + 2] = vs[i].z();
      }

      out[12] = this.length;
      out[13] = this.handle;
      out[14] = this.head;
      out[15] = this.thickness;
      out[16] = this.offset;
      out[35] = this.span;

      for (int side = 0; side < 2; side++) {
         int o = 17 + side * 9;
         out[o] = this.translation[side].x();
         out[o + 1] = this.translation[side].y();
         out[o + 2] = this.translation[side].z();
         out[o + 3] = this.rotation[side].x();
         out[o + 4] = this.rotation[side].y();
         out[o + 5] = this.rotation[side].z();
         out[o + 6] = this.scale[side].x();
         out[o + 7] = this.scale[side].y();
         out[o + 8] = this.scale[side].z();
      }

      return out;
   }

   public static SurrenderItemGeometry decode(double[] v) {
      if (v != null && v.length == 36) {
         for (double d : v) {
            if (!Double.isFinite(d) || Math.abs(d) > 4096.0) {
               return null;
            }
         }

         SurrenderBladeRig.V butt = new SurrenderBladeRig.V(v[0], v[1], v[2]);
         SurrenderBladeRig.V tip = new SurrenderBladeRig.V(v[3], v[4], v[5]);
         SurrenderBladeRig.V edge = new SurrenderBladeRig.V(v[6], v[7], v[8]).unit();
         SurrenderBladeRig.V normal = new SurrenderBladeRig.V(v[9], v[10], v[11]).unit();
         if (!(tip.sub(butt).length() < 1.0) && !(edge.length() < 0.5) && !(v[12] < 1.0) && !(v[12] > 256.0)) {
            double[] display = new double[18];
            System.arraycopy(v, 17, display, 0, 18);

            for (int side = 0; side < 2; side++) {
               for (int k = 6; k < 9; k++) {
                  if (Math.abs(display[side * 9 + k]) < 0.001 || Math.abs(display[side * 9 + k]) > 16.0) {
                     return null;
                  }
               }
            }

            return new SurrenderItemGeometry(
               butt,
               tip,
               edge,
               normal,
               v[12],
               Math.max(0.0, v[13]),
               Math.max(0.0, v[14]),
               Math.max(0.0, v[15]),
               Math.max(0.0, v[16]),
               Math.max(0.0, Math.min(10.0, v[35])),
               display
            );
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Override
   public String toString() {
      return String.format(
         Locale.ROOT,
         "geometry[length=%.2f handle=%.2f head=%.2f thick=%.2f offset=%.2f span=%.0f scale=%.2f form=%s]",
         this.length,
         this.handle,
         this.head,
         this.thickness,
         this.offset,
         this.span,
         this.scale(),
         this.form()
      );
   }

   public static enum Form {
      BLADE,
      KNIFE,
      SHARD,
      POLE,
      HEAVY,
      AXE,
      PICK,
      SPADE;
   }
}
