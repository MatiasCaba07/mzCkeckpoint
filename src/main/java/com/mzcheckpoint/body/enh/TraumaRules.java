/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class TraumaRules {
   public static final float SALINE_DOSE = 12.0F;
   public static final float MAX_SALINE_SUPPORT = 20.0F;
   public static final int SALINE_INFUSION_SECONDS = 20;
   public static final int SALINE_HOLD_SECONDS = 120;
   public static final int SALINE_COOLDOWN_SECONDS = 60;
   public static final float FALL_FRACTURE_ONSET = 0.1F;
   public static final float FALL_FRACTURE_CERTAIN = 0.8F;
   public static final float FALL_SEVERE_LOAD = 0.55F;
   public static final float[] BURN_AREA = new float[]{0.09F, 0.09F, 0.135F, 0.045F, 0.37F, 0.09F, 0.135F, 0.045F};

   private TraumaRules() {
   }

   public static double[] fallWeights(float impact, boolean horizontal) {
      if (horizontal) {
         return new double[]{0.2, 0.1, 0.0, 0.0, 0.6, 0.1, 0.0, 0.0};
      } else {
         double t = Math.max(0.0, Math.min(1.0, (impact - 4.0) / 20.0));
         double core = 0.08 + 0.42 * t * t * (3.0 - 2.0 * t);
         double legs = (1.0 - core) * 0.225;
         double feet = (1.0 - core) * 0.275;
         return new double[]{0.0, 0.0, legs, feet, core, 0.0, legs, feet};
      }
   }

   public static float fallLoad(float fraction, float healthBefore) {
      return bounded(fraction, 4.0F) * (1.0F + 0.6F * (1.0F - bounded(healthBefore, 1.0F)));
   }

   public static float fallFractureChance(float fraction, float healthBefore) {
      float x = (fallLoad(fraction, healthBefore) - 0.1F) / 0.7F;
      return x <= 0.0F ? 0.0F : (x >= 1.0F ? 1.0F : (float)Math.pow(x, 1.5));
   }

   public static int fallFracture(float fraction, float healthBefore, float roll) {
      float chance = fallFractureChance(fraction, healthBefore);
      if (chance > 0.0F && roll < chance) {
         return !(fraction >= 1.0F) && !(fallLoad(fraction, healthBefore) >= 0.55F) ? 1 : 2;
      } else {
         return 0;
      }
   }

   public static int bleedingLevel(float lossPerSecond) {
      return bleedingLevel(lossPerSecond, (new MedicalSettings()).bleedingThresholds);
   }

   public static int bleedingLevel(float lossPerSecond, float[] thresholds) {
      if (Float.isFinite(lossPerSecond) && !(lossPerSecond <= 0.0F)) {
         float previous = 0.0F;

         for (int i = 0; i < 9; i++) {
            float candidate = thresholds != null && i < thresholds.length ? thresholds[i] : 0.0F;
            float boundary = Float.isFinite(candidate) ? Math.max(previous + 0.001F, candidate) : previous + 0.001F;
            if (lossPerSecond <= boundary) {
               return i + 1;
            }

            previous = boundary;
         }

         return 10;
      } else {
         return 0;
      }
   }

   public static int bloodLossLevel(float reserve) {
      return reserve >= 85.0F ? 0 : (reserve >= 70.0F ? 1 : (reserve >= 60.0F ? 2 : (reserve >= 50.0F ? 3 : 4)));
   }

   public static float circulationCapacity(float reserve) {
      return Math.max(0.0F, Math.min(1.0F, (bounded(reserve, 100.0F) - 35.0F) / 50.0F));
   }

   public static float fatigue(float reserve) {
      return 0.5F * (1.0F - circulationCapacity(reserve));
   }

   public static float fatigue(float circulation, float blood) {
      return Math.max(fatigue(circulation), 0.6F * fatigue(blood));
   }

   public static float heartRate(float circulation, float pain, float stress, boolean exertion) {
      float c = bounded(circulation, 100.0F);
      float rate;
      if (c >= 85.0F) {
         rate = 72.0F + (100.0F - c) / 15.0F * 13.0F;
      } else if (c >= 70.0F) {
         rate = 85.0F + (85.0F - c) / 15.0F * 25.0F;
      } else if (c >= 60.0F) {
         rate = 110.0F + (70.0F - c) / 10.0F * 20.0F;
      } else if (c >= 47.0F) {
         rate = 130.0F + (60.0F - c) / 13.0F * 15.0F;
      } else {
         rate = 145.0F - (47.0F - c) / 12.0F * 85.0F;
      }

      if (c >= 47.0F) {
         rate += bounded(pain, 100.0F) * 0.15F + bounded(stress, 1.0F) * 30.0F + (exertion ? 35.0F : 0.0F);
      }

      return Math.max(40.0F, Math.min(180.0F, rate));
   }

   public static float burnedArea(float[] burns) {
      float area = 0.0F;

      for (int i = 0; i < BURN_AREA.length && i < burns.length; i++) {
         area += BURN_AREA[i] * bounded(burns[i], 1.0F);
      }

      return area;
   }

   public static float visualSeverity(float reserve) {
      return visualSeverity(reserve, 70.0F);
   }

   public static float visualSeverity(float reserve, float threshold) {
      return Math.max(0.0F, Math.min(1.0F, (bounded(threshold, 100.0F) - bounded(reserve, 100.0F)) / 35.0F));
   }

   public static float bounded(float value, float max) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(max, value)) : 0.0F;
   }

   public static float supportedCirculation(float blood, float fluid) {
      blood = bounded(blood, 100.0F);
      return Math.max(blood, Math.min(85.0F, blood + bounded(fluid, 20.0F)));
   }

   public static boolean fatalCirculation(float blood, float fluid) {
      return bounded(blood, 100.0F) <= 25.0F || supportedCirculation(blood, fluid) <= 35.0F;
   }

   public static float bloodAfterSecond(float blood, float external, float internal, boolean wellFed) {
      float loss = Math.max(0.0F, external) * 1.5F + Math.max(0.0F, internal) * 2.0F;
      float recovery = loss == 0.0F && wellFed ? 0.15F : 0.0F;
      return Math.max(0.0F, Math.min(100.0F, blood - loss + recovery));
   }
}
