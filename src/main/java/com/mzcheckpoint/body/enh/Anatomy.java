/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class Anatomy {
   private Anatomy() {
   }

   public static int region(double left, double height, boolean crouching) {
      double head = crouching ? 0.75 : 0.8;
      double hips = crouching ? 0.4 : 0.46;
      if (Math.abs(left) > 0.78 && height >= hips && height <= head + 0.06) {
         return left >= 0.0 ? 1 : 5;
      } else if (height >= head) {
         return 0;
      } else if (height < 0.12) {
         return left >= 0.0 ? 3 : 7;
      } else if (height < hips) {
         return left >= 0.0 ? 2 : 6;
      } else if (Math.abs(left) > 0.78) {
         return left >= 0.0 ? 1 : 5;
      } else {
         return 4;
      }
   }

   public static int trace(double[] start, double[] end, boolean crouching) {
      Anatomy.Hit hit = intersect(start, end, crouching);
      return hit == null ? -1 : hit.part();
   }

   public static Anatomy.Hit intersect(double[] start, double[] end, boolean crouching) {
      double head = crouching ? 0.75 : 0.8;
      double hips = crouching ? 0.4 : 0.46;
      double[][] boxes = new double[][]{
         {-0.78, head, -0.78, 0.78, 1.0, 0.78},
         {0.78, hips, -0.4, 1.5625, head + 0.06, 0.4},
         {0.0, 0.12, -0.4, 0.78, hips, 0.4},
         {0.0, 0.0, -0.45, 0.78, 0.12, 0.45},
         {-0.78, hips, -0.4, 0.78, head, 0.4},
         {-1.5625, hips, -0.4, -0.78, head + 0.06, 0.4},
         {-0.78, 0.12, -0.4, 0.0, hips, 0.4},
         {-0.78, 0.0, -0.45, 0.0, 0.12, 0.45}
      };
      return intersectBoxes(start, end, boxes);
   }

   static int traceBoxes(double[] start, double[] end, double[][] boxes) {
      Anatomy.Hit hit = intersectBoxes(start, end, boxes);
      return hit == null ? -1 : hit.part();
   }

   static Anatomy.Hit intersectBoxes(double[] start, double[] end, double[][] boxes) {
      if (finitePoint(start) && finitePoint(end)) {
         double best = Double.POSITIVE_INFINITY;
         int result = -1;

         for (int part = 0; part < boxes.length; part++) {
            double near = 0.0;
            double far = 1.0;

            for (int axis = 0; axis < 3; axis++) {
               double direction = end[axis] - start[axis];
               double min = boxes[part][axis];
               double max = boxes[part][axis + 3];
               if (Math.abs(direction) < 1.0E-10) {
                  if (start[axis] < min || start[axis] > max) {
                     near = 2.0;
                     break;
                  }
               } else {
                  double a = (min - start[axis]) / direction;
                  double b = (max - start[axis]) / direction;
                  near = Math.max(near, Math.min(a, b));
                  far = Math.min(far, Math.max(a, b));
               }
            }

            if (near <= far && near < best) {
               best = near;
               result = part;
            }
         }

         return result < 0 ? null : new Anatomy.Hit(result, best);
      } else {
         return null;
      }
   }

   public static float poisonFloor(int maxHealth, boolean critical) {
      return critical ? Math.max(1.0F, maxHealth * 0.25F) : maxHealth * 0.5F;
   }

   public static double[] mobMeleeWeights(double lateral, double strikeHeight) {
      if (!Double.isFinite(lateral)) {
         lateral = 0.0;
      }

      if (!Double.isFinite(strikeHeight)) {
         strikeHeight = 1.0;
      }

      lateral = Math.max(-1.0, Math.min(1.0, lateral));
      double side = Math.abs(lateral);
      double t = Math.max(0.0, Math.min(1.0, (strikeHeight - 0.3) / 0.22));
      double upper = t * t * (3.0 - 2.0 * t);
      double lower = 1.0 - upper;
      return new double[]{
         0.0,
         upper * (0.2 * (1.0 - side) + 0.6 * Math.max(0.0, lateral)),
         lower * 0.4 * (1.0 + lateral),
         lower * 0.1 * (1.0 + lateral),
         upper * (0.6 - 0.2 * side),
         upper * (0.2 * (1.0 - side) + 0.6 * Math.max(0.0, -lateral)),
         lower * 0.4 * (1.0 - lateral),
         lower * 0.1 * (1.0 - lateral)
      };
   }

   public static float overflow(float unapplied, float factor) {
      return Float.isFinite(unapplied) && Float.isFinite(factor) ? Math.max(0.0F, unapplied) * Math.max(0.0F, Math.min(1.0F, factor)) : 0.0F;
   }

   private static boolean finitePoint(double[] point) {
      return point != null && point.length == 3 && Double.isFinite(point[0]) && Double.isFinite(point[1]) && Double.isFinite(point[2]);
   }

   public record Hit(int part, double fraction) {
   }
}
