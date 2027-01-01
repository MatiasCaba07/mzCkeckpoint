/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

public final class AlcoholRules {
   public static final int MAX_LEVEL = 6;
   public static final float DEFAULT_DOSE = 0.16666667F;
   public static final int DEFAULT_DURATION_SECONDS = 360;
   public static final int COLLAPSE_COOLDOWN_SECONDS = 20;
   public static final int FALL_SECONDS = 2;
   public static final int FAINT_SECONDS = 3;

   private AlcoholRules() {
   }

   public static float drink(float intoxication, float dose) {
      return Math.min(1.0F, bounded(intoxication) + bounded(dose));
   }

   public static float soberSecond(float intoxication, int durationSeconds) {
      float load = bounded(intoxication);
      float decrement = 1.0F / Math.max(1, durationSeconds);
      return load <= decrement + 1.0E-6F ? 0.0F : Math.max(0.0F, load - decrement);
   }

   public static int level(float intoxication) {
      float load = bounded(intoxication);
      return load == 0.0F ? 0 : Math.max(1, Math.min(6, (int)Math.ceil(load * 6.0F - 1.0E-6F)));
   }

   public static AlcoholRules.Symptoms profile(float intoxication) {
      return switch (level(intoxication)) {
         case 1 -> new AlcoholRules.Symptoms(1, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0, false);
         case 2 -> new AlcoholRules.Symptoms(2, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0, false);
         case 3 -> new AlcoholRules.Symptoms(3, 0.75F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0, false);
         case 4 -> new AlcoholRules.Symptoms(4, 0.6F, 0.8F, 0.35F, 0.0F, 0.0F, 0.25F, 0, true);
         case 5 -> new AlcoholRules.Symptoms(5, 0.3F, 0.65F, 0.7F, 0.45F, 0.12F, 0.4F, 1, true);
         case 6 -> new AlcoholRules.Symptoms(6, 0.15F, 0.45F, 1.0F, 0.7F, 0.25F, 0.6F, 2, true);
         default -> new AlcoholRules.Symptoms(0, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0, false);
      };
   }

   public static AlcoholRules.Symptoms symptoms(float intoxication, AlcoholRules.Clock clock) {
      AlcoholRules.Symptoms base = profile(intoxication);
      if (base.level() != 0 && base.level() < 4 && clock != null && clock.visionRemainingSeconds() > 0) {
         float vision = base.level() == 1 ? 0.1F : (base.level() == 2 ? 0.15F : 0.2F);
         return new AlcoholRules.Symptoms(
            base.level(),
            base.miningSpeedMultiplier(),
            base.movementSpeedMultiplier(),
            base.nauseaIntensity(),
            base.tremorIntensity(),
            base.darkeningIntensity(),
            vision,
            base.vomitingIntensity(),
            base.sprintBlocked()
         );
      } else {
         return base;
      }
   }

   public static float visualSeverity(float intoxication, AlcoholRules.Clock clock) {
      AlcoholRules.Symptoms symptoms = symptoms(intoxication, clock);
      return Math.max(symptoms.visionIntensity(), Math.max(symptoms.darkeningIntensity(), symptoms.nauseaIntensity()));
   }

   public static AlcoholRules.Step advance(float intoxication, AlcoholRules.Clock previous, boolean conscious, RandomGenerator random) {
      Objects.requireNonNull(random, "random");
      int level = level(intoxication);
      return advance(
         intoxication,
         previous,
         conscious,
         new AlcoholRules.Rolls(
            level >= 1 && level <= 3 && conscious ? random.nextFloat() : 1.0F,
            level == 6 && conscious ? random.nextFloat() : 1.0F,
            level == 6 && conscious ? random.nextFloat() : 1.0F
         )
      );
   }

   public static AlcoholRules.Step advance(float intoxication, AlcoholRules.Clock previous, boolean conscious, AlcoholRules.Rolls rolls) {
      Objects.requireNonNull(rolls, "rolls");
      AlcoholRules.Clock old = previous == null ? AlcoholRules.Clock.EMPTY : previous;
      int level = level(intoxication);
      if (level == 0) {
         return new AlcoholRules.Step(AlcoholRules.Clock.EMPTY, 0, 0);
      } else {
         int vision = Math.max(0, old.visionRemainingSeconds() - 1);
         int visionCooldown = Math.max(0, old.visionCooldownSeconds() - 1);
         int collapseCooldown = Math.max(0, old.collapseCooldownSeconds() - 1);
         int fall = 0;
         int faint = 0;
         if (level >= 4 || !conscious) {
            vision = 0;
         }

         if (level <= 3 && conscious && vision == 0 && visionCooldown == 0) {
            float chance = level == 1 ? 0.015F : (level == 2 ? 0.02F : 0.03F);
            if (succeeds(rolls.vision(), chance)) {
               vision = level == 1 ? 2 : 3;
               visionCooldown = level == 1 ? 35 : (level == 2 ? 25 : 20);
            }
         }

         if (level == 6 && conscious && collapseCooldown == 0) {
            if (succeeds(rolls.faint(), 0.015F)) {
               faint = 3;
            } else if (succeeds(rolls.fall(), 0.05F)) {
               fall = 2;
            }

            if (fall > 0 || faint > 0) {
               collapseCooldown = 20;
            }
         }

         return new AlcoholRules.Step(new AlcoholRules.Clock(vision, visionCooldown, collapseCooldown), fall, faint);
      }
   }

   private static int seconds(Map<String, Number> data, String key, int maximum) {
      Number number = data.get(key);
      if (number == null) {
         return 0;
      } else {
         double value = number.doubleValue();
         return Double.isFinite(value) ? (int)Math.max(0.0, Math.min((double)maximum, value)) : 0;
      }
   }

   private static boolean succeeds(float roll, float probability) {
      return Float.isFinite(roll) && roll >= 0.0F && roll < probability;
   }

   private static float bounded(float value) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(1.0F, value)) : 0.0F;
   }

   public record Clock(int visionRemainingSeconds, int visionCooldownSeconds, int collapseCooldownSeconds) {
      public static final AlcoholRules.Clock EMPTY = new AlcoholRules.Clock(0, 0, 0);

      public Clock(int visionRemainingSeconds, int visionCooldownSeconds, int collapseCooldownSeconds) {
         visionRemainingSeconds = Math.max(0, Math.min(3, visionRemainingSeconds));
         visionCooldownSeconds = Math.max(0, Math.min(35, visionCooldownSeconds));
         collapseCooldownSeconds = Math.max(0, Math.min(20, collapseCooldownSeconds));
         this.visionRemainingSeconds = visionRemainingSeconds;
         this.visionCooldownSeconds = visionCooldownSeconds;
         this.collapseCooldownSeconds = collapseCooldownSeconds;
      }

      public void save(Map<String, Number> out) {
         out.put("alcoholVisionRemaining", this.visionRemainingSeconds);
         out.put("alcoholVisionCooldown", this.visionCooldownSeconds);
         out.put("alcoholCollapseCooldown", this.collapseCooldownSeconds);
      }

      public static AlcoholRules.Clock load(Map<String, Number> data) {
         return new AlcoholRules.Clock(
            AlcoholRules.seconds(data, "alcoholVisionRemaining", 3),
            AlcoholRules.seconds(data, "alcoholVisionCooldown", 35),
            AlcoholRules.seconds(data, "alcoholCollapseCooldown", 20)
         );
      }
   }

   public record Rolls(float vision, float fall, float faint) {
   }

   public record Step(AlcoholRules.Clock clock, int fallSeconds, int faintSeconds) {
   }

   public record Symptoms(
      int level,
      float miningSpeedMultiplier,
      float movementSpeedMultiplier,
      float nauseaIntensity,
      float tremorIntensity,
      float darkeningIntensity,
      float visionIntensity,
      int vomitingIntensity,
      boolean sprintBlocked
   ) {
   }
}
