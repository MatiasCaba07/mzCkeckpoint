/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class RagdollGore {
   public static final int PARTS = 6;
   public static final int[] LIMBS = new int[]{0, 1, 5, 2, 3};
   public static final double THRESHOLD = 0.32;
   public static final double SCALE = 1.0;
   public static final double DESTROYED = 0.35;

   private RagdollGore() {
   }

   public static double severity(double[] load, double threshold) {
      if (load != null && load.length >= 6 && threshold > 0.0) {
         double torso = finite(load[4]);
         double peak = torso;

         for (int part : LIMBS) {
            peak = Math.max(peak, finite(load[part]));
         }

         double level = Math.max(torso, peak * 0.8);
         return level < threshold ? 0.0 : (level - threshold) / threshold;
      } else {
         return 0.0;
      }
   }

   public static int cut(double[] load, boolean[] destroyed, double threshold, double scale, long seed) {
      double k = Double.isFinite(scale) ? Math.max(0.0, Math.min(4.0, scale)) : 1.0;
      if (!(k <= 0.0) && load != null && load.length >= 6 && threshold > 0.0) {
         double over = severity(load, threshold);
         if (over <= 0.0) {
            return 0;
         } else {
            int mask = 0;
            int strongest = -1;
            double best = Double.NEGATIVE_INFINITY;

            for (int part : LIMBS) {
               double own = finite(load[part]);
               boolean gone = destroyed != null && destroyed.length > part && destroyed[part];
               double chance = Math.max(0.0, (own - threshold) / threshold) * k + over * 0.25 * k + (gone ? 0.35 * k : 0.0);
               if (over * k >= 1.5) {
                  chance = 1.0;
               }

               if (random(seed, part) < Math.min(1.0, chance)) {
                  mask |= 1 << part;
               }

               double score = own + (gone ? 1 : 0);
               if (score > best) {
                  best = score;
                  strongest = part;
               }
            }

            if (mask == 0 && strongest >= 0) {
               mask = 1 << strongest;
            }

            return mask;
         }
      } else {
         return 0;
      }
   }

   public static double[] box(int part, boolean slim) {
      return (double[])SurrenderRig.box(part, slim).clone();
   }

   public static double[] middle(int part, boolean slim) {
      double[] b = SurrenderRig.box(part, slim);
      return new double[]{(b[0] + b[3]) / 2.0, (b[1] + b[4]) / 2.0, (b[2] + b[5]) / 2.0};
   }

   public static int count(int mask) {
      int n = 0;

      for (int part : LIMBS) {
         if ((mask & 1 << part) != 0) {
            n++;
         }
      }

      return n;
   }

   public static boolean cut(int mask, int part) {
      return part >= 0 && part < 6 && part != 4 && (mask & 1 << part) != 0;
   }

   static double finite(double value) {
      return Double.isFinite(value) ? Math.max(0.0, value) : 0.0;
   }

   static double random(long seed, int salt) {
      long z = seed * -7046029254386353131L + (salt + 4051) * -4658895280553007687L;
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      z ^= z >>> 31;
      return (z >>> 11) * 1.110223E-16F;
   }
}
