/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class SupineGeometry {
   public static final double PIXEL = 0.05859375;
   public static final double HALF_WIDTH = 0.47;
   public static final double HALF_LENGTH = 0.94;
   public static final double MODEL_TRANSLATE_Y = -0.9375;
   public static final double MODEL_TRANSLATE_Z = -0.25;
   private static final double LONGITUDINAL_ORIGIN = -0.4696874999999998;

   private SupineGeometry() {
   }

   private static double[] pixels(double[] point) {
      return new double[]{point[0] / 0.05859375, (point[1] - -0.4696874999999998) / 0.05859375, (0.25 - point[2]) / 0.05859375};
   }

   public static int region(double[] point) {
      double[] p = pixels(point);
      if (p[1] < 0.0) {
         return 0;
      } else if (p[1] >= 22.0) {
         return p[0] >= 0.0 ? 3 : 7;
      } else if (p[1] >= 12.0) {
         return p[0] >= 0.0 ? 2 : 6;
      } else if (p[0] > 4.0) {
         return 1;
      } else {
         return p[0] < -4.0 ? 5 : 4;
      }
   }

   public static int trace(double[] start, double[] end) {
      Anatomy.Hit hit = intersect(start, end);
      return hit == null ? -1 : hit.part();
   }

   public static Anatomy.Hit intersect(double[] start, double[] end) {
      double[][] boxes = new double[][]{
         {-4.0, -8.0, -4.0, 4.0, 0.0, 4.0},
         {4.0, 0.0, -2.0, 8.0, 12.0, 2.0},
         {0.0, 12.0, -2.0, 4.0, 22.0, 2.0},
         {0.0, 22.0, -2.0, 4.0, 24.0, 2.0},
         {-4.0, 0.0, -2.0, 4.0, 12.0, 2.0},
         {-8.0, 0.0, -2.0, -4.0, 12.0, 2.0},
         {-4.0, 12.0, -2.0, 0.0, 22.0, 2.0},
         {-4.0, 22.0, -2.0, 0.0, 24.0, 2.0}
      };
      return Anatomy.intersectBoxes(pixels(start), pixels(end), boxes);
   }
}
