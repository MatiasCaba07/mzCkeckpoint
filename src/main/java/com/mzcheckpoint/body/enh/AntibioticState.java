/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Arrays;
import java.util.Map;

public final class AntibioticState {
   private static final int MAX_COURSE_SECONDS = 86400;
   public final float[] chemicalDamage = new float[8];
   private final float[] readyHealing = new float[8];
   private int delay;
   private int remaining;
   private AntibioticState.Profile profile = AntibioticState.Profile.PILL;
   private boolean started;
   private boolean clearEffects;

   public int delay() {
      return this.delay;
   }

   public int remaining() {
      return this.delay == 0 ? this.remaining : 0;
   }

   public AntibioticState.Profile profile() {
      return this.profile;
   }

   public boolean strong() {
      return this.profile != AntibioticState.Profile.PILL;
   }

   public float potency(MedicalSettings s) {
      return switch (this.profile) {
         case PILL -> 0.5F;
         case PACK -> Math.max(0.5F, positive(s.packStrength, 1.0F));
         case INJECTION -> 1.0F;
      };
   }

   public float dosePotency(MedicalSettings s) {
      return this.willDeliverDose(s) ? this.potency(s) : 0.0F;
   }

   public float foodPoisoningRate(MedicalSettings s) {
      if (!this.willDeliverDose(s)) {
         return 0.0F;
      } else {
         return positive(switch (this.profile) {
            case PILL -> s.foodPoisoning.oralTreatment;
            case PACK -> Math.max(s.foodPoisoning.oralTreatment, s.packFoodTreatment);
            case INJECTION -> s.foodPoisoning.injectionTreatment;
         }, 1.0F);
      }
   }

   public static int onsetSeconds(AntibioticState.Profile profile, MedicalSettings s) {
      return Math.max(1, Math.min(86400, switch (profile) {
         case PILL -> s.pillDelay;
         case PACK -> s.packDelay;
         case INJECTION -> s.antibioticDelay;
      }));
   }

   public static int courseSeconds(AntibioticState.Profile profile, MedicalSettings s) {
      return Math.max(1, Math.min(86400, switch (profile) {
         case PILL -> s.pillDuration;
         case PACK -> s.packDuration;
         case INJECTION -> s.antibioticDuration;
      }));
   }

   public boolean active(MedicalSettings s) {
      return s.antibiotics && this.delay == 0 && this.remaining > 0;
   }

   public boolean willDeliverDose(MedicalSettings s) {
      return s.antibiotics && this.remaining > 0 && this.delay <= 1;
   }

   public float infectionReduction(MedicalSettings s) {
      return s.woundInfections && this.willDeliverDose(s) ? positive(s.infectionTreatment, 1.0F) * this.potency(s) : 0.0F;
   }

   public boolean canTake(MedicalSettings s) {
      return s.antibiotics && this.delay == 0 && this.remaining == 0;
   }

   public boolean take(boolean full, MedicalSettings s) {
      return this.take(full ? AntibioticState.Profile.INJECTION : AntibioticState.Profile.PILL, s);
   }

   public boolean take(AntibioticState.Profile course, MedicalSettings s) {
      if (course != null && this.canTake(s)) {
         this.profile = course;
         this.started = false;
         this.clearEffects = false;
         this.delay = onsetSeconds(course, s);
         this.remaining = courseSeconds(course, s);
         return true;
      } else {
         return false;
      }
   }

   public float suppression(MedicalSettings s) {
      return this.active(s) ? positive(this.strong() ? s.antibioticSuppression : s.pillSuppression, 1.0F) : 0.0F;
   }

   public void recordDamage(BodyPart part, float lostFraction, MedicalSettings s) {
      if (s.antibiotics && s.restrictChemicalHealing) {
         this.chemicalDamage[part.ordinal()] = MedicalState.bounded(this.chemicalDamage[part.ordinal()] + positive(lostFraction, 1.0F), 1.0F);
      }
   }

   public float healingLimit(BodyPart part, float maximum, MedicalSettings s) {
      return s.antibiotics && s.restrictChemicalHealing && !this.active(s) ? maximum * (1.0F - this.chemicalDamage[part.ordinal()]) : maximum;
   }

   public void healed(BodyPart part, float fraction, MedicalSettings s) {
      if (!s.antibiotics || !s.restrictChemicalHealing || this.active(s)) {
         this.treated(part, fraction);
      }
   }

   public void treated(BodyPart part, float fraction) {
      int i = part.ordinal();
      this.chemicalDamage[i] = Math.max(0.0F, this.chemicalDamage[i] - positive(fraction, 1.0F));
   }

   public void tick(float[] internal, float[] burns, MedicalSettings s) {
      if (positive(s.antibioticHealing, 100.0F) == 0.0F) {
         Arrays.fill(this.readyHealing, 0.0F);
      }

      if (!s.antibioticClearsHunger && !s.antibioticClearsPoison) {
         this.clearEffects = false;
      }

      if (s.antibiotics && this.remaining != 0) {
         if (this.delay <= 0 || --this.delay <= 0) {
            if (!this.started) {
               this.started = true;
               this.clearEffects = this.strong() && (s.antibioticClearsHunger || s.antibioticClearsPoison);
            }

            for (int i = 0; i < 8; i++) {
               internal[i] = Math.max(0.0F, internal[i] - positive(this.strong() ? s.antibioticInternalRecovery : s.pillInternalRecovery, 1.0F));
               if (this.strong()) {
                  if (s.burns) {
                     burns[i] = Math.max(0.0F, burns[i] - positive(s.antibioticBurnRecovery, 1.0F));
                  }

                  this.readyHealing[i] = positive(this.readyHealing[i] + positive(s.antibioticHealing, 100.0F), 100.0F);
               }
            }

            this.remaining--;
         }
      }
   }

   public boolean takeClearEffects(MedicalSettings s) {
      if (s.antibiotics && this.clearEffects) {
         this.clearEffects = false;
         return s.antibioticClearsHunger || s.antibioticClearsPoison;
      } else {
         return false;
      }
   }

   public float takeHealing(BodyPart part, MedicalSettings s) {
      if (!s.antibiotics) {
         return 0.0F;
      } else {
         int i = part.ordinal();
         float amount = this.readyHealing[i];
         this.readyHealing[i] = 0.0F;
         return positive(s.antibioticHealing, 100.0F) > 0.0F ? positive(amount, 100.0F) : 0.0F;
      }
   }

   public void save(Map<String, Number> out) {
      out.put("antibioticDelay", this.delay);
      out.put("antibioticRemaining", this.remaining);
      out.put("antibioticStrong", this.strong() ? 1 : 0);
      out.put("antibioticProfile", this.profile.ordinal());
      out.put("antibioticStarted", this.started ? 1 : 0);
      out.put("antibioticClearEffects", this.clearEffects ? 1 : 0);

      for (int i = 0; i < 8; i++) {
         out.put("chemicalDamage" + i, this.chemicalDamage[i]);
         out.put("antibioticHealing" + i, this.readyHealing[i]);
      }
   }

   public void load(Map<String, Number> data) {
      this.delay = (int)number(data, "antibioticDelay", 86400.0F);
      this.remaining = (int)number(data, "antibioticRemaining", 86400.0F);
      boolean strong = number(data, "antibioticStrong", 1.0F) > 0.0F;
      int saved = (int)number(data, "antibioticProfile", AntibioticState.Profile.values().length - 1);
      this.profile = data.containsKey("antibioticProfile")
         ? AntibioticState.Profile.values()[saved]
         : (strong ? AntibioticState.Profile.INJECTION : AntibioticState.Profile.PILL);
      this.started = number(data, "antibioticStarted", 1.0F) > 0.0F;
      this.clearEffects = number(data, "antibioticClearEffects", 1.0F) > 0.0F;
      if (this.remaining == 0) {
         this.delay = 0;
      }

      if (this.delay > 0) {
         this.started = false;
         this.clearEffects = false;
      }

      if (!this.strong()) {
         this.clearEffects = false;
      }

      for (int i = 0; i < 8; i++) {
         this.chemicalDamage[i] = number(data, "chemicalDamage" + i, 1.0F);
         this.readyHealing[i] = number(data, "antibioticHealing" + i, 100.0F);
      }
   }

   private static float number(Map<String, Number> data, String key, float maximum) {
      Number value = data.get(key);
      return value == null ? 0.0F : positive(value.floatValue(), maximum);
   }

   private static float positive(float value, float maximum) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(maximum, value)) : 0.0F;
   }

   public static enum Profile {
      PILL,
      PACK,
      INJECTION;
   }
}
