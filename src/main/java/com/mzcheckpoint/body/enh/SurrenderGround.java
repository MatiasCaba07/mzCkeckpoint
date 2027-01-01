/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Arrays;
import java.util.Locale;

public final class SurrenderGround {
   public static final int RADIUS = 2;
   public static final int SIZE = 5;
   public static final double LOW = -4.0;
   public static final double HIGH = 4.0;
   public static final double STEP = 0.0625;
   public static final SurrenderGround FLAT = flat(4.0);
   private final double fx;
   private final double fz;
   private final double yaw;
   private final double[] floor;
   private final double[] ceiling;
   private String encoded;

   private SurrenderGround(double fx, double fz, double yaw, double[] floor, double[] ceiling) {
      this.fx = clamp(fx, 0.0, 1.0);
      this.fz = clamp(fz, 0.0, 1.0);
      this.yaw = Double.isFinite(yaw) ? yaw : 0.0;
      this.floor = floor;
      this.ceiling = ceiling;
   }

   private static double clamp(double value, double min, double max) {
      return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : min;
   }

   static double quantize(double value) {
      return Math.rint(clamp(value, -4.0, 4.0) / 0.0625) * 0.0625;
   }

   public static SurrenderGround flat(double ceiling) {
      double[] f = new double[25];
      double[] c = new double[25];
      Arrays.fill(c, quantize(ceiling));
      return new SurrenderGround(0.5, 0.5, 0.0, f, c);
   }

   public static SurrenderGround of(double fx, double fz, double yawDegrees, double[] floor, double[] ceiling) {
      if (floor != null && ceiling != null && floor.length == 25 && ceiling.length == 25) {
         double[] f = new double[25];
         double[] c = new double[25];

         for (int i = 0; i < f.length; i++) {
            f[i] = quantize(floor[i]);
            c[i] = Math.max(f[i], quantize(ceiling[i]));
         }

         return new SurrenderGround(
            Math.rint(clamp(fx, 0.0, 1.0) * 1000.0) / 1000.0,
            Math.rint(clamp(fz, 0.0, 1.0) * 1000.0) / 1000.0,
            Math.rint(Double.isFinite(yawDegrees) ? yawDegrees * 10.0 : 0.0) / 10.0,
            f,
            c
         );
      } else {
         return FLAT;
      }
   }

   public static SurrenderGround virtual(double front, double frontHeight, double clearLeft, double clearRight, double clearBack, double ceiling) {
      double[] f = new double[25];
      double[] c = new double[25];
      int row = front > 0.0 && front < 2.0 ? (int)Math.ceil(front - 1.0E-9) : 3;
      double fz = row <= 2 ? row - front : 0.5;
      int left = clearLeft < 1.0 ? 1 : (clearLeft < 2.0 ? 2 : 3);
      int right = clearRight < 1.0 ? -1 : (clearRight < 2.0 ? -2 : -3);
      int back = clearBack < fz + 1.0 ? -1 : (clearBack < fz + 2.0 ? -2 : -3);

      for (int dz = -2; dz <= 2; dz++) {
         for (int dx = -2; dx <= 2; dx++) {
            int i = index(dx, dz);
            double h = 0.0;
            if (dz >= row) {
               h = frontHeight;
            }

            if (dx >= left || dx <= right) {
               h = Math.max(h, 3.0);
            }

            if (dz <= back) {
               h = Math.max(h, 3.0);
            }

            f[i] = h;
            c[i] = Math.max(h, ceiling);
         }
      }

      return of(0.5, fz, 0.0, f, c);
   }

   public double fx() {
      return this.fx;
   }

   public double fz() {
      return this.fz;
   }

   public double yaw() {
      return this.yaw;
   }

   public boolean flat() {
      return this == FLAT || this.encode().equals(FLAT.encode());
   }

   public double floorAt(int dx, int dz) {
      return Math.abs(dx) <= 2 && Math.abs(dz) <= 2
         ? this.floor[index(dx, dz)]
         : this.floor[index(Math.max(-2, Math.min(2, dx)), Math.max(-2, Math.min(2, dz)))];
   }

   public double ceilingAt(int dx, int dz) {
      return Math.abs(dx) <= 2 && Math.abs(dz) <= 2
         ? this.ceiling[index(dx, dz)]
         : this.ceiling[index(Math.max(-2, Math.min(2, dx)), Math.max(-2, Math.min(2, dz)))];
   }

   static int index(int dx, int dz) {
      return (dz + 2) * 5 + dx + 2;
   }

   public int[] column(double bodyX, double bodyZ) {
      double r = Math.toRadians(this.yaw);
      double c = StrictMath.cos(r);
      double s = StrictMath.sin(r);
      double wx = bodyX * c - bodyZ * s;
      double wz = bodyX * s + bodyZ * c;
      return new int[]{(int)Math.floor(this.fx + wx), (int)Math.floor(this.fz + wz)};
   }

   public double inset(double bodyX, double bodyZ) {
      double r = Math.toRadians(this.yaw);
      double c = StrictMath.cos(r);
      double s = StrictMath.sin(r);
      double gx = this.fx + bodyX * c - bodyZ * s;
      double gz = this.fz + bodyX * s + bodyZ * c;
      int cx = (int)Math.floor(gx);
      int cz = (int)Math.floor(gz);
      double here = this.floorAt(cx, cz) - 0.01;
      double best = Double.POSITIVE_INFINITY;
      if (this.floorAt(cx - 1, cz) < here) {
         best = Math.min(best, gx - cx);
      }

      if (this.floorAt(cx + 1, cz) < here) {
         best = Math.min(best, cx + 1 - gx);
      }

      if (this.floorAt(cx, cz - 1) < here) {
         best = Math.min(best, gz - cz);
      }

      if (this.floorAt(cx, cz + 1) < here) {
         best = Math.min(best, cz + 1 - gz);
      }

      return best;
   }

   public double[] escape(double bodyX, double bodyZ) {
      double r = Math.toRadians(this.yaw);
      double c = StrictMath.cos(r);
      double s = StrictMath.sin(r);
      double gx = this.fx + bodyX * c - bodyZ * s;
      double gz = this.fz + bodyX * s + bodyZ * c;
      int cx = (int)Math.floor(gx);
      int cz = (int)Math.floor(gz);
      double here = this.floorAt(cx, cz) - 0.01;
      double best = Double.POSITIVE_INFINITY;
      double nx = 0.0;
      double nz = 0.0;
      if (this.floorAt(cx - 1, cz) < here && gx - cx < best) {
         best = gx - cx;
         nx = -1.0;
         nz = 0.0;
      }

      if (this.floorAt(cx + 1, cz) < here && cx + 1 - gx < best) {
         best = cx + 1 - gx;
         nx = 1.0;
         nz = 0.0;
      }

      if (this.floorAt(cx, cz - 1) < here && gz - cz < best) {
         best = gz - cz;
         nx = 0.0;
         nz = -1.0;
      }

      if (this.floorAt(cx, cz + 1) < here && cz + 1 - gz < best) {
         best = cz + 1 - gz;
         nx = 0.0;
         nz = 1.0;
      }

      for (int sx = -1; sx <= 1; sx += 2) {
         for (int sz = -1; sz <= 1; sz += 2) {
            if (this.floorAt(cx + sx, cz + sz) < here) {
               double ex = sx < 0 ? gx - cx : cx + 1 - gx;
               double ez = sz < 0 ? gz - cz : cz + 1 - gz;
               double d = Math.sqrt(ex * ex + ez * ez);
               if (d < best && d > 1.0E-9) {
                  best = d;
                  nx = sx * ex / d;
                  nz = sz * ez / d;
               }
            }
         }
      }

      return new double[]{best, nx * c + nz * s, -nx * s + nz * c};
   }

   public double floor(double bodyX, double bodyZ) {
      int[] c = this.column(bodyX, bodyZ);
      return this.floorAt(c[0], c[1]);
   }

   public double ceiling(double bodyX, double bodyZ) {
      int[] c = this.column(bodyX, bodyZ);
      return this.ceilingAt(c[0], c[1]);
   }

   public String encode() {
      String cached = this.encoded;
      if (cached != null) {
         return cached;
      } else {
         StringBuilder out = new StringBuilder(108);
         out.append(String.format(Locale.ROOT, "%d/%d/%d/", Math.round(this.fx * 1000.0), Math.round(this.fz * 1000.0), Math.round(this.yaw * 10.0)));

         for (int i = 0; i < this.floor.length; i++) {
            out.append(hex(this.floor[i])).append(hex(this.ceiling[i]));
         }

         this.encoded = out.toString();
         return this.encoded;
      }
   }

   private static String hex(double value) {
      int q = (int)Math.round((quantize(value) - -4.0) / 0.0625);
      String h = Integer.toHexString(Math.max(0, Math.min(255, q)));
      return h.length() == 1 ? "0" + h : h;
   }

   public static SurrenderGround decode(String text) {
      if (text != null && !text.isEmpty()) {
         String[] parts = text.split("/", -1);
         if (parts.length == 4 && parts[3].length() == 100) {
            try {
               double fx = Integer.parseInt(parts[0]) / 1000.0;
               double fz = Integer.parseInt(parts[1]) / 1000.0;
               double yaw = Integer.parseInt(parts[2]) / 10.0;
               double[] f = new double[25];
               double[] c = new double[25];

               for (int i = 0; i < f.length; i++) {
                  f[i] = -4.0 + Integer.parseInt(parts[3].substring(i * 4, i * 4 + 2), 16) * 0.0625;
                  c[i] = -4.0 + Integer.parseInt(parts[3].substring(i * 4 + 2, i * 4 + 4), 16) * 0.0625;
               }

               return of(fx, fz, yaw, f, c);
            } catch (NumberFormatException var11) {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Override
   public boolean equals(Object other) {
      return other instanceof SurrenderGround ground && ground.encode().equals(this.encode());
   }

   @Override
   public int hashCode() {
      return this.encode().hashCode();
   }
}
