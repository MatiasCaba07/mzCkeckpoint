/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class ActivitySymptoms {
   public static final float MILD = 0.15F;
   public static final float MODERATE = 0.4F;
   public static final float SEVERE = 0.7F;
   public static final float MIN_MINING_FACTOR = 0.5F;
   public static final float MIN_STACKED_MINING_FACTOR = 0.05F;
   public static final float VENTILATORY_THRESHOLD = 0.45F;
   public static final float VENTILATION_RISE_SECONDS = 30.0F;
   public static final float VENTILATION_RECOVERY_SECONDS = 60.0F;

   private ActivitySymptoms() {
   }

   public static float ventilate(float strain, float effort, float blood, float systemicInfection, float seconds) {
      strain = unit(strain);
      effort = unit(effort);
      blood = bounded(blood, 100.0F, 100.0F);
      systemicInfection = unit(systemicInfection);
      seconds = bounded(seconds, 86400.0F, 0.0F);
      float threshold = 0.45F * (1.0F - 0.45F * ramp(80.0F - blood, 0.0F, 55.0F) - 0.3F * ramp(systemicInfection, 0.25F, 0.9F));
      float target = ramp(effort, threshold, 1.0F);
      float tau = target > strain ? 30.0F : 60.0F;
      return unit(target + (strain - target) * (float)Math.exp(-seconds / tau));
   }

   public static ActivitySymptoms.Snapshot evaluate(
      float stamina, float fatigue, float ventilation, float blood, float respiratoryDepression, float systemicInfection
   ) {
      return evaluate(stamina, fatigue, ventilation, blood, respiratoryDepression, systemicInfection, 0.0F);
   }

   public static ActivitySymptoms.Snapshot evaluate(
      float stamina, float fatigue, float ventilation, float blood, float respiratoryDepression, float systemicInfection, float sedation
   ) {
      stamina = bounded(stamina, 100.0F, 100.0F);
      fatigue = bounded(fatigue, 100.0F, 0.0F);
      ventilation = unit(ventilation);
      blood = bounded(blood, 100.0F, 100.0F);
      respiratoryDepression = unit(respiratoryDepression);
      systemicInfection = unit(systemicInfection);
      sedation = unit(sedation);
      float depletion = ramp(100.0F - stamina, 40.0F, 100.0F);
      float accumulated = ramp(fatigue, 20.0F, 100.0F);
      float infectionBurden = ramp(systemicInfection, 0.25F, 0.9F);
      float bloodBurden = ramp(80.0F - blood, 0.0F, 55.0F);
      float fatigueDrowsiness = FatigueRules.drowsiness(stamina, fatigue);
      float sedativeDrowsiness = 0.8F * ramp(sedation, 0.005F, 0.2F);
      float medicalDrowsiness = 0.85F * ramp(respiratoryDepression, 0.05F, 0.8F) + 0.3F * ramp(45.0F - blood, 0.0F, 25.0F) + 0.3F * infectionBurden;
      float drowsiness = Math.max(fatigueDrowsiness, Math.max(sedativeDrowsiness, medicalDrowsiness));
      float activityBreathlessness = ramp(ventilation, 0.25F, 1.0F) * (0.55F + 0.3F * depletion + 0.15F * accumulated);
      float medicalBreathlessness = Math.max(0.9F * ramp(respiratoryDepression, 0.1F, 0.9F), 0.65F * bloodBurden + 0.6F * infectionBurden);
      return new ActivitySymptoms.Snapshot(
         drowsiness,
         activityBreathlessness + medicalBreathlessness,
         fatigueDrowsiness,
         sedativeDrowsiness,
         medicalDrowsiness,
         activityBreathlessness,
         medicalBreathlessness,
         respiratoryDepression
      );
   }

   public static ActivitySymptoms.Recovery recoverAtRest(
      float stamina, float fatigue, float exertion, float blood, float respiratoryDepression, float systemicInfection, float seconds, boolean sleeping
   ) {
      MedicalSettings defaults = new MedicalSettings();
      return recoverAtRest(
         stamina, fatigue, exertion, blood, respiratoryDepression, systemicInfection, seconds, sleeping, defaults.staminaRecovery, defaults.fatigueRecovery
      );
   }

   public static ActivitySymptoms.Recovery recoverAtRest(
      float stamina,
      float fatigue,
      float exertion,
      float blood,
      float respiratoryDepression,
      float systemicInfection,
      float seconds,
      boolean sleeping,
      float staminaRecovery,
      float fatigueRecovery
   ) {
      seconds = bounded(seconds, 86400.0F, 0.0F);
      float base = bounded(fatigueRecovery, 100.0F, 0.0F);
      FatigueRules.Reserves next = FatigueRules.step(
         stamina,
         fatigue,
         0.0F,
         1.0F,
         FatigueRules.recovery(blood, systemicInfection, respiratoryDepression),
         sleeping,
         seconds,
         0.0F,
         staminaRecovery,
         0.0F,
         base,
         base * 8.0F
      );
      float nextStamina = Math.max(bounded(stamina, 100.0F, 100.0F), next.stamina());
      return new ActivitySymptoms.Recovery(nextStamina, next.fatigue(), unit(exertion) * (float)Math.pow(0.75, seconds));
   }

   public static ActivitySymptoms.Recovery recoverAfterCompletedSleep(
      float stamina, float fatigue, float blood, float respiratoryDepression, float systemicInfection, float staminaRecovery, float fatigueRecovery
   ) {
      FatigueRules.Reserves next = FatigueRules.completedNight(stamina, fatigue, staminaRecovery, fatigueRecovery, fatigueRecovery);
      return new ActivitySymptoms.Recovery(next.stamina(), next.fatigue(), 0.0F);
   }

   public static float miningFactor(float stamina, float fatigue, boolean enabled) {
      return enabled ? FatigueRules.miningFactor(stamina, fatigue) : 1.0F;
   }

   public static float boundMiningMultiplier(float existingMultiplier) {
      float baseline = bounded(existingMultiplier, 1.0F, 1.0F);
      return baseline == 0.0F ? 0.0F : Math.max(0.05F, baseline);
   }

   public static float applyMiningFatigue(float existingMultiplier, float stamina, float fatigue, boolean enabled) {
      float baseline = bounded(existingMultiplier, 1.0F, 1.0F);
      return Math.min(baseline, Math.max(0.05F, baseline * miningFactor(stamina, fatigue, enabled)));
   }

   public static int degree(float score) {
      score = unit(score);
      return score >= 0.7F ? 3 : (score >= 0.4F ? 2 : (score >= 0.15F ? 1 : 0));
   }

   public static int degree(float score, int previousDegree) {
      score = unit(score);
      int result = degree(score);
      if (previousDegree >= 3 && score >= 0.65F) {
         return Math.max(3, result);
      } else if (previousDegree >= 2 && score >= 0.35F) {
         return Math.max(2, result);
      } else {
         return previousDegree >= 1 && score >= 0.12F ? Math.max(1, result) : result;
      }
   }

   private static float ramp(float value, float start, float end) {
      return unit((value - start) / (end - start));
   }

   private static float unit(float value) {
      return bounded(value, 1.0F, 0.0F);
   }

   private static float bounded(float value, float maximum, float fallback) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(maximum, value)) : fallback;
   }

   public record Recovery(float stamina, float fatigue, float exertion) {
      public Recovery(float stamina, float fatigue, float exertion) {
         stamina = ActivitySymptoms.bounded(stamina, 100.0F, 100.0F);
         fatigue = ActivitySymptoms.bounded(fatigue, 100.0F, 0.0F);
         exertion = ActivitySymptoms.unit(exertion);
         this.stamina = stamina;
         this.fatigue = fatigue;
         this.exertion = exertion;
      }
   }

   public record Snapshot(
      float drowsiness,
      float breathlessness,
      float fatigueDrowsiness,
      float sedativeDrowsiness,
      float medicalDrowsiness,
      float activityBreathlessness,
      float medicalBreathlessness,
      float respiratoryDepression
   ) {
      public Snapshot(
         float drowsiness,
         float breathlessness,
         float fatigueDrowsiness,
         float sedativeDrowsiness,
         float medicalDrowsiness,
         float activityBreathlessness,
         float medicalBreathlessness,
         float respiratoryDepression
      ) {
         drowsiness = ActivitySymptoms.unit(drowsiness);
         breathlessness = ActivitySymptoms.unit(breathlessness);
         fatigueDrowsiness = ActivitySymptoms.unit(fatigueDrowsiness);
         sedativeDrowsiness = ActivitySymptoms.unit(sedativeDrowsiness);
         medicalDrowsiness = ActivitySymptoms.unit(medicalDrowsiness);
         activityBreathlessness = ActivitySymptoms.unit(activityBreathlessness);
         medicalBreathlessness = ActivitySymptoms.unit(medicalBreathlessness);
         respiratoryDepression = ActivitySymptoms.unit(respiratoryDepression);
         this.drowsiness = drowsiness;
         this.breathlessness = breathlessness;
         this.fatigueDrowsiness = fatigueDrowsiness;
         this.sedativeDrowsiness = sedativeDrowsiness;
         this.medicalDrowsiness = medicalDrowsiness;
         this.activityBreathlessness = activityBreathlessness;
         this.medicalBreathlessness = medicalBreathlessness;
         this.respiratoryDepression = respiratoryDepression;
      }

      public int drowsinessDegree() {
         return ActivitySymptoms.degree(this.drowsiness);
      }

      public int breathlessnessDegree() {
         return ActivitySymptoms.degree(this.breathlessness);
      }

      public boolean drowsy() {
         return this.drowsinessDegree() > 0;
      }

      public boolean breathless() {
         return this.breathlessnessDegree() > 0;
      }
   }
}
