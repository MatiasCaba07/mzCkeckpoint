/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class ConcussionRules {
   public static final float DEFAULT_HALF_RISK_DOSE = 0.4F;
   public static final float DEFAULT_MINIMUM_DOSE = 0.06F;
   public static final float DEFAULT_LOAD_WEIGHT = 0.25F;
   public static final int DEFAULT_LOAD_HALF_LIFE = 60;
   public static final int DEFAULT_RECOVERY_SECONDS = 120;
   public static final int MAX_BASE_RECOVERY_SECONDS = 86400;
   public static final float MAX_DOSE = 4.0F;
   public static final float MAX_LOAD = 4.0F;
   public static final float SYMPTOM_VULNERABILITY = 0.75F;
   public static final float LOAD_SATURATION = 0.5F;
   private static final float WIDTH = 0.19F;
   private static final float FULL_DOSE = 1.75F;

   private ConcussionRules() {
   }

   public static float headDose(BodyPart part, float appliedDamage, float maxHp, boolean physical, boolean thermal) {
      return part == BodyPart.HEAD && physical && !thermal && positive(appliedDamage) && positive(maxHp)
         ? (float)Math.min(4.0, (double)appliedDamage / maxHp)
         : 0.0F;
   }

   public static float vulnerability(float recentLoad, float current, float loadWeight) {
      float weight = Math.min(2.0F, nonNegative(loadWeight, 0.25F));
      double recent = 4.0F * weight * (1.0 - Math.exp(-bounded(recentLoad, 4.0F) / 0.5F));
      return (float)(recent + 0.75F * unit(current));
   }

   public static float effectiveDose(float dose, float recentLoad, float current, float loadWeight) {
      return Math.min(8.0F, bounded(dose, 4.0F) * (1.0F + vulnerability(recentLoad, current, loadWeight)));
   }

   public static float chance(float dose, float recentLoad, float current, float halfRiskDose, float minimumDose, float loadWeight) {
      float minimum = nonNegative(minimumDose, 0.06F);
      if (positive(dose) && !(dose < minimum)) {
         float half = positive(halfRiskDose) ? Math.min(4.0F, halfRiskDose) : 0.4F;
         double effective = effectiveDose(dose, recentLoad, current, loadWeight);
         double chance = 1.0 / (1.0 + Math.exp(-(effective - half) / (0.19F * half)));
         return (float)Math.max(0.0, Math.min(1.0, chance));
      } else {
         return 0.0F;
      }
   }

   public static float severity(float effectiveDose, float halfRiskDose, float minimumDose, float variation) {
      float half = positive(halfRiskDose) ? Math.min(4.0F, halfRiskDose) : 0.4F;
      float minimum = nonNegative(minimumDose, 0.06F);
      float span = Math.max(0.01F, half * 1.75F - minimum);
      float strength = unit((bounded(effectiveDose, 8.0F) - minimum) / span);
      float spread = 0.85F + 0.3F * (Float.isFinite(variation) ? unit(variation) : 0.5F);
      return Math.max(0.1F, Math.min(1.0F, (0.15F + 0.85F * strength) * spread));
   }

   public static float addLoad(float load, float dose) {
      return Math.min(4.0F, bounded(load, 4.0F) + bounded(dose, 4.0F));
   }

   public static float decayLoad(float load, int halfLifeSeconds) {
      load = bounded(load, 4.0F);
      if (load == 0.0F) {
         return 0.0F;
      } else {
         double next = load * Math.pow(0.5, 1.0 / Math.max(1, Math.min(86400, halfLifeSeconds)));
         return next < 1.0E-4 ? 0.0F : (float)next;
      }
   }

   public static float combine(float current, float incoming) {
      current = unit(current);
      incoming = unit(incoming);
      return current + (1.0F - current) * incoming;
   }

   public static float recoveryStep(float severity, int baseRecoverySeconds) {
      severity = unit(severity);
      int base = base(baseRecoverySeconds);
      return severity / (base * (0.5F + 1.5F * severity));
   }

   public static int base(int baseRecoverySeconds) {
      return Math.max(1, Math.min(86400, baseRecoverySeconds));
   }

   public static float recover(float current, float perSecondStep, float exertion) {
      current = unit(current);
      if (current == 0.0F) {
         return 0.0F;
      } else {
         float step = positive(perSecondStep) ? Math.min(1.0F, perSecondStep) : recoveryStep(current, 120);
         step = Math.max(step, recoveryStep(current, 86400));
         float heavyLoad = unit((unit(exertion) - 0.4F) / 0.6F);
         float decrement = step * (1.0F - 0.65F * heavyLoad);
         return current <= decrement + 1.0E-6F ? 0.0F : current - decrement;
      }
   }

   public static float visualSeverity(float current) {
      float severity = unit(current);
      return severity * severity * (3.0F - 2.0F * severity);
   }

   public static int level(float current) {
      float severity = unit(current);
      return severity == 0.0F ? 0 : (severity <= 0.33333334F ? 1 : (severity <= 0.6666667F ? 2 : 3));
   }

   public static float headImpactChance(float acuteSeverity, float current, float configuredMultiplier) {
      float acute = unit(acuteSeverity);
      if (!(acute <= 0.3F) && positive(configuredMultiplier)) {
         double chance = (acute - 0.3) / 0.7 * 0.45 * configuredMultiplier * (1.0 + 0.25 * unit(current));
         return (float)Math.min(0.45, Math.max(0.0, chance));
      } else {
         return 0.0F;
      }
   }

   private static boolean positive(float value) {
      return Float.isFinite(value) && value > 0.0F;
   }

   private static float nonNegative(float value, float fallback) {
      return Float.isFinite(value) && value >= 0.0F ? value : fallback;
   }

   private static float bounded(float value, float max) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(max, value)) : 0.0F;
   }

   static float unit(float value) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, value)) : 0.0F;
   }
}
