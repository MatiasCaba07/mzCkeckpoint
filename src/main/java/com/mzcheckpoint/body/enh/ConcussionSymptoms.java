/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.random.RandomGenerator;

public final class ConcussionSymptoms {
   public static final ConcussionSymptoms.Snapshot NONE = new ConcussionSymptoms.Snapshot(0, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

   private ConcussionSymptoms() {
   }

   public static float acute(float ageSeconds, int baseRecoverySeconds) {
      if (Float.isFinite(ageSeconds) && !(ageSeconds >= 86400.0F)) {
         float tau = Math.max(1.0F, ConcussionRules.base(baseRecoverySeconds) * 0.25F);
         return (float)Math.exp(-Math.max(0.0F, ageSeconds) / tau);
      } else {
         return 0.0F;
      }
   }

   public static ConcussionSymptoms.Snapshot evaluate(float concussion, float ageSeconds, float tinnitus, int baseRecoverySeconds) {
      float c = ConcussionRules.unit(concussion);
      float ring = ConcussionRules.unit(tinnitus);
      if (c == 0.0F && ring == 0.0F) {
         return NONE;
      } else {
         float early = c == 0.0F ? 0.0F : acute(ageSeconds, baseRecoverySeconds);
         float signal = visualSignal(c, ageSeconds, baseRecoverySeconds);
         return new ConcussionSymptoms.Snapshot(
            ConcussionRules.level(c),
            c,
            ramp(c, 0.15F, 0.75F) * (0.65F + 0.35F * early),
            ramp(c, 0.3F, 0.85F) * early,
            ramp(c, 0.08F, 0.8F),
            ramp(c, 0.25F, 1.0F) * 0.8F,
            ramp(signal, 0.0F, 1.0F),
            ramp(signal, 0.4F, 0.85F),
            ramp(c, 0.2F, 0.8F),
            ring
         );
      }
   }

   public static float visualSignal(float concussion, float ageSeconds, int baseRecoverySeconds) {
      float c = ConcussionRules.unit(concussion);
      if (c == 0.0F) {
         return 0.0F;
      } else {
         float early = acute(ageSeconds, baseRecoverySeconds);
         return Math.min(1.0F, c + (1.0F - c) * 0.35F * early * Math.min(1.0F, c / 0.25F));
      }
   }

   public static float tinnitusOnset(float severity) {
      return 0.2F + 0.5F * ConcussionRules.unit(severity);
   }

   public static float tinnitusChance(float severity) {
      return 0.25F + 0.75F * ramp(severity, 0.15F, 0.8F);
   }

   public static boolean rings(float severity, RandomGenerator random) {
      float chance = tinnitusChance(severity);
      return random == null ? chance >= 0.5F : random.nextFloat() < chance;
   }

   public static int tinnitusSeconds(float severity, int baseRecoverySeconds) {
      return Math.max(1, Math.round(ConcussionRules.base(baseRecoverySeconds) * (0.1F + 0.55F * ConcussionRules.unit(severity))));
   }

   public static float emesisChance(float severity) {
      return ramp(severity, 0.35F, 0.95F) * 0.85F;
   }

   public static float repeatEmesisChance(float severity) {
      return ramp(severity, 0.65F, 1.0F) * 0.5F;
   }

   public static int emesisEpisodes(float severity, RandomGenerator random) {
      float first = emesisChance(severity);
      float second = repeatEmesisChance(severity);
      if (random == null ? first >= 0.5F : random.nextFloat() < first) {
         return random == null ? (second >= 0.5F ? 2 : 1) : (random.nextFloat() < second ? 2 : 1);
      } else {
         return 0;
      }
   }

   public static int emesisWindow(int baseRecoverySeconds) {
      return Math.max(5, Math.round(ConcussionRules.base(baseRecoverySeconds) * 0.6F));
   }

   static float ramp(float value, float from, float to) {
      return !Float.isFinite(value) ? 0.0F : Math.max(0.0F, Math.min(1.0F, (value - from) / (to - from)));
   }

   public record Snapshot(
      int level,
      float headache,
      float dizziness,
      float nausea,
      float cognitive,
      float drowsiness,
      float blur,
      float diplopia,
      float photophobia,
      float tinnitus
   ) {
      public float gaitReduction() {
         return 0.12F * this.dizziness;
      }

      public float attackSlowing() {
         return 0.15F * this.cognitive;
      }

      public float miningMultiplier() {
         return 1.0F - 0.2F * this.cognitive;
      }

      public boolean sprintBlocked() {
         return this.dizziness >= 0.55F;
      }

      public boolean nauseated() {
         return this.nausea >= 0.4F;
      }

      public int drowsinessDegree() {
         return ActivitySymptoms.degree(this.drowsiness);
      }

      public boolean present() {
         return this.level > 0;
      }
   }
}
