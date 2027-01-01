/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class FatigueRules {
   public static final float CRITICAL_EFFORT = 0.45F;
   public static final float LIGHT_EFFORT = 0.1F;
   public static final float REST_EFFORT = 0.3F;
   public static final float SLEEP_STAMINA_BOOST = 1.5F;
   public static final float CAPACITY_LOSS = 0.35F;
   public static final float MIN_MINING_FACTOR = 0.5F;
   public static final float MAX_WEAKNESS = 0.25F;
   public static final float SLEEP_RECOVERY_RATIO = 8.0F;
   public static final int EXHAUSTED_AT = 5;
   public static final int RECOVERED_AT = 25;
   public static final int COLLAPSE_FROM = 80;
   public static final int COLLAPSE_STEEP = 95;
   public static final int MAX_EXHAUSTION_LEVEL = 4;
   private static final float[] EXHAUSTION_LEVELS = new float[]{0.15F, 0.35F, 0.6F, 0.85F};

   private FatigueRules() {
   }

   public static float recovery(float blood, float systemicInfection, float respiratoryDepression) {
      return Math.max(0.2F, bounded(blood, 100.0F, 100.0F) / 100.0F) * (1.0F - 0.5F * unit(systemicInfection)) * (1.0F - 0.5F * unit(respiratoryDepression));
   }

   public static float capacity(float fatigue) {
      return 100.0F - 0.35F * bounded(fatigue, 100.0F, 0.0F);
   }

   public static float drainShare(float effort) {
      return ramp(unit(effort), 0.45F, 1.0F);
   }

   public static float loadShare(float effort) {
      return ramp(unit(effort), 0.1F, 1.0F);
   }

   public static float restShare(float effort) {
      return ramp(0.3F - unit(effort), 0.0F, 0.3F);
   }

   public static FatigueRules.Reserves step(
      float stamina, float fatigue, float effort, float drainFactor, float recovery, boolean sleeping, float seconds, MedicalSettings s
   ) {
      return step(
         stamina,
         fatigue,
         effort,
         drainFactor,
         recovery,
         sleeping,
         seconds,
         s.staminaDrain,
         s.staminaRecovery,
         s.fatigueGain,
         s.fatigueRecovery,
         s.sleepFatigueRecovery
      );
   }

   public static FatigueRules.Reserves step(
      float stamina,
      float fatigue,
      float effort,
      float drainFactor,
      float recovery,
      boolean sleeping,
      float seconds,
      float staminaDrain,
      float staminaRecovery,
      float fatigueGain,
      float fatigueRecovery,
      float sleepRecovery
   ) {
      stamina = bounded(stamina, 100.0F, 100.0F);
      fatigue = bounded(fatigue, 100.0F, 0.0F);
      effort = unit(effort);
      drainFactor = bounded(drainFactor, 10.0F, 1.0F);
      recovery = bounded(recovery, 1.0F, 1.0F);
      seconds = bounded(seconds, 86400.0F, 0.0F);
      float rest = restShare(effort) * recovery * bounded(sleeping ? sleepRecovery : fatigueRecovery, 100.0F, 0.0F);
      float nextFatigue = bounded(fatigue + (bounded(fatigueGain, 100.0F, 0.0F) * loadShare(effort) - rest) * seconds, 100.0F, 0.0F);
      float nextStamina = stamina;
      if (effort > 0.45F) {
         nextStamina = stamina - bounded(staminaDrain, 100.0F, 0.0F) * drainShare(effort) * drainFactor * seconds;
      } else {
         float cap = capacity(nextFatigue);
         float rate = bounded(staminaRecovery, 100.0F, 0.0F) / 100.0F * recovery * (1.0F - effort / 0.45F) * (sleeping ? 1.5F : 1.0F);
         if (stamina < cap) {
            nextStamina = cap - (cap - stamina) * (float)Math.exp(-rate * seconds);
         }
      }

      return new FatigueRules.Reserves(nextStamina, nextFatigue);
   }

   public static boolean exhausted(boolean previous, float stamina) {
      return previous ? stamina < 25.0F : stamina <= 5.0F;
   }

   public static FatigueRules.Reserves completedNight(float stamina, float fatigue, float staminaRecovery, float fatigueRecovery, float sleepRecovery) {
      stamina = bounded(stamina, 100.0F, 100.0F);
      fatigue = bounded(fatigue, 100.0F, 0.0F);
      float nextFatigue = !(bounded(sleepRecovery, 100.0F, 0.0F) > 0.0F) && !(bounded(fatigueRecovery, 100.0F, 0.0F) > 0.0F) ? fatigue : 0.0F;
      float nextStamina = bounded(staminaRecovery, 100.0F, 0.0F) > 0.0F ? Math.max(stamina, capacity(nextFatigue)) : stamina;
      return new FatigueRules.Reserves(nextStamina, nextFatigue);
   }

   public static float exhaustion(float stamina, float fatigue) {
      float load = smooth(ramp(bounded(fatigue, 100.0F, 0.0F), 15.0F, 100.0F));
      float depletion = ramp(40.0F - bounded(stamina, 100.0F, 100.0F), 0.0F, 40.0F);
      return unit(1.0F - (1.0F - load) * (1.0F - 0.5F * depletion));
   }

   public static int exhaustionLevel(float stamina, float fatigue) {
      float score = exhaustion(stamina, fatigue);
      int level = 0;

      for (float threshold : EXHAUSTION_LEVELS) {
         if (score >= threshold) {
            level++;
         }
      }

      return level;
   }

   public static float miningFactor(float stamina, float fatigue) {
      return 1.0F - 0.5F * exhaustion(stamina, fatigue);
   }

   public static float weakness(float stamina, float fatigue) {
      return 0.25F * (float)Math.pow(exhaustion(stamina, fatigue), 1.3);
   }

   public static float drowsiness(float stamina, float fatigue) {
      float depletion = ramp(100.0F - bounded(stamina, 100.0F, 100.0F), 40.0F, 100.0F);
      return unit(0.8F * smooth(ramp(bounded(fatigue, 100.0F, 0.0F), 40.0F, 100.0F)) * (1.0F + 0.15F * depletion));
   }

   public static float collapseChance(int percent) {
      if (percent < 80) {
         return 0.0F;
      } else {
         percent = Math.min(100, percent);
         return percent <= 95 ? (1.0F + 2.0F * (percent - 80)) / 100.0F : Math.min(1.0F, (31.0F + 10.0F * (percent - 95)) / 100.0F);
      }
   }

   public static boolean mayRest(float fatigue, float threshold) {
      return Float.isFinite(fatigue) && fatigue >= bounded(threshold, 100.0F, 100.0F);
   }

   public static boolean keepResting(float fatigue, float wake) {
      return Float.isFinite(fatigue) && fatigue > bounded(wake, 100.0F, 0.0F);
   }

   private static float smooth(float x) {
      return x * x * (3.0F - 2.0F * x);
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

   public record Reserves(float stamina, float fatigue) {
      public Reserves(float stamina, float fatigue) {
         stamina = FatigueRules.bounded(stamina, 100.0F, 100.0F);
         fatigue = FatigueRules.bounded(fatigue, 100.0F, 0.0F);
         this.stamina = stamina;
         this.fatigue = fatigue;
      }
   }
}
