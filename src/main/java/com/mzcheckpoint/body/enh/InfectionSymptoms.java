/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;

public final class InfectionSymptoms {
   public static final int SYSTEMIC_EXPOSURE_SECONDS = 120;
   private static final String PREFIX = "infectionSymptoms.";
   private float localBurden;
   private float systemicResponse;
   private float organDysfunction;
   private float circulation = 100.0F;
   private int exposureSeconds;

   public void tickSecond(
      float[] localInfections, boolean antibioticDose, boolean strongAntibiotic, boolean wellFed, float activity, float circulation, MedicalSettings settings
   ) {
      this.tickSecond(localInfections, antibioticDose ? (strongAntibiotic ? 1.0F : 0.5F) : 0.0F, wellFed, activity, circulation, settings);
   }

   public void tickSecond(float[] localInfections, float antibioticPotency, boolean wellFed, float activity, float circulation, MedicalSettings settings) {
      boolean antibioticDose = antibioticPotency > 0.0F;
      if (!settings.woundInfections) {
         this.reset();
      } else {
         this.circulation = Float.isFinite(circulation) ? bound(circulation, 100.0F) : 100.0F;
         float exertion = bound(activity, 1.0F);
         float sum = 0.0F;
         this.localBurden = 0.0F;
         if (localInfections != null) {
            for (int i = 0; i < Math.min(8, localInfections.length); i++) {
               float infection = bound(localInfections[i], 1.0F);
               this.localBurden = Math.max(this.localBurden, infection);
               sum += Math.max(0.0F, infection - 0.65F);
            }
         }

         boolean severeSource = this.localBurden > 0.65F;
         this.exposureSeconds = severeSource ? Math.min(86400, this.exposureSeconds + 1) : Math.max(0, this.exposureSeconds - 2);
         float target = 0.0F;
         if (severeSource && this.exposureSeconds >= 120) {
            float additional = Math.max(0.0F, sum - (this.localBurden - 0.65F));
            target = bound((this.localBurden - 0.65F) / 0.35F + additional * 0.2F, 1.0F);
         }

         float treatment = settings.antibiotics && antibioticDose && this.localBurden > 0.0F
            ? bound(settings.infectionTreatment, 1.0F) * bound(antibioticPotency, 1.0F)
            : 0.0F;
         float restSupport = (wellFed ? 1.0F : 0.4F) * (1.0F - exertion * 0.5F);
         if (target > this.systemicResponse) {
            this.systemicResponse = bound(this.systemicResponse + (target - this.systemicResponse) * 0.004F - treatment * 0.6F, 1.0F);
         } else {
            this.systemicResponse = bound(this.systemicResponse - 8.0E-4F * restSupport - (this.systemicResponse - target) * 0.004F - treatment * 0.6F, 1.0F);
         }

         float inflammatoryInjury = Math.max(0.0F, this.systemicResponse - 0.55F) / 0.45F;
         float lowReserve = Math.max(0.0F, 70.0F - this.circulation) / 70.0F;
         float injury = inflammatoryInjury * 0.0016F * (1.0F + lowReserve);
         float repair = 7.0E-4F * restSupport * Math.max(0.0F, 1.0F - this.systemicResponse / 0.55F);
         this.organDysfunction = bound(this.organDysfunction + injury - repair, 1.0F);
         if (!severeSource && this.systemicResponse < 0.005F && this.organDysfunction < 0.005F) {
            this.systemicResponse = 0.0F;
            this.organDysfunction = 0.0F;
         }
      }
   }

   public InfectionSymptoms.Stage stage() {
      if (this.systemicResponse >= 0.35F && this.organDysfunction >= 0.2F) {
         return this.organDysfunction >= 0.65F && this.circulation - this.perfusionReduction() < 65.0F
            ? InfectionSymptoms.Stage.SEPTIC_SHOCK
            : InfectionSymptoms.Stage.SEPSIS;
      } else if (this.systemicResponse >= 0.15F) {
         return InfectionSymptoms.Stage.SYSTEMIC;
      } else if (!(this.organDysfunction >= 0.005F) && (!(this.localBurden <= 0.65F) || !(this.systemicResponse >= 0.005F))) {
         return this.localBurden > 0.05F ? InfectionSymptoms.Stage.LOCAL : InfectionSymptoms.Stage.NONE;
      } else {
         return InfectionSymptoms.Stage.RECOVERY;
      }
   }

   public float localBurden() {
      return this.localBurden;
   }

   public float systemicResponse() {
      return this.systemicResponse;
   }

   public float organDysfunction() {
      return this.organDysfunction;
   }

   public int exposureSeconds() {
      return this.exposureSeconds;
   }

   public float fever() {
      return bound(this.systemicResponse * 0.85F, 1.0F);
   }

   public float chills() {
      return bound(Math.max(0.0F, this.systemicResponse - 0.15F) / 0.85F, 1.0F);
   }

   public float fatigue() {
      return bound(this.localBurden * 0.08F + this.systemicResponse * 0.45F + this.organDysfunction * 0.4F, 1.0F);
   }

   public float breathlessness() {
      return bound(this.systemicResponse * 0.35F + this.organDysfunction * 0.6F, 1.0F);
   }

   public float confusion() {
      return bound(Math.max(0.0F, this.organDysfunction - 0.2F) / 0.8F, 1.0F);
   }

   public float pulseIncrease() {
      return this.systemicResponse * 30.0F + this.organDysfunction * 15.0F;
   }

   public float pressureReduction() {
      return this.systemicResponse * 5.0F + this.organDysfunction * 30.0F;
   }

   public float perfusionReduction() {
      return this.systemicResponse * 5.0F + this.organDysfunction * 35.0F;
   }

   public float movementMultiplier() {
      return Math.max(0.35F, 1.0F - this.fatigue() * 0.3F - this.organDysfunction * 0.3F);
   }

   public float healingMultiplier() {
      return Math.max(0.25F, 1.0F - this.systemicResponse * 0.35F - this.organDysfunction * 0.4F);
   }

   public void reset() {
      this.localBurden = this.systemicResponse = this.organDysfunction = 0.0F;
      this.circulation = 100.0F;
      this.exposureSeconds = 0;
   }

   public void save(Map<String, Number> out) {
      out.put("infectionSymptoms.localBurden", this.localBurden);
      out.put("infectionSymptoms.systemicResponse", this.systemicResponse);
      out.put("infectionSymptoms.organDysfunction", this.organDysfunction);
      out.put("infectionSymptoms.circulation", this.circulation);
      out.put("infectionSymptoms.exposureSeconds", this.exposureSeconds);
   }

   public void load(Map<String, Number> data) {
      this.reset();
      this.localBurden = number(data, "localBurden", 1.0F, 0.0F);
      this.systemicResponse = number(data, "systemicResponse", 1.0F, 0.0F);
      this.organDysfunction = number(data, "organDysfunction", 1.0F, 0.0F);
      this.circulation = number(data, "circulation", 100.0F, 100.0F);
      this.exposureSeconds = (int)number(data, "exposureSeconds", 86400.0F, 0.0F);
   }

   private static float number(Map<String, Number> data, String key, float maximum, float fallback) {
      Number value = data.get("infectionSymptoms." + key);
      return value != null && Float.isFinite(value.floatValue()) ? bound(value.floatValue(), maximum) : fallback;
   }

   private static float bound(float value, float maximum) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(maximum, value)) : 0.0F;
   }

   public static enum Stage {
      NONE,
      LOCAL,
      SYSTEMIC,
      SEPSIS,
      SEPTIC_SHOCK,
      RECOVERY;
   }
}
