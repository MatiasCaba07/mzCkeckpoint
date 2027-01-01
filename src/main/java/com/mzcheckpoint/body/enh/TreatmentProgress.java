/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

public final class TreatmentProgress {
   private final int duration;
   private int elapsed;

   public TreatmentProgress(int duration) {
      this.duration = Math.max(1, duration);
   }

   public float fraction() {
      return (float)this.elapsed / this.duration;
   }

   public float interruptedDose() {
      return this.fraction() * 0.5F;
   }

   public float advance() {
      if (this.elapsed >= this.duration) {
         return 0.0F;
      } else {
         this.elapsed++;
         return 1.0F / this.duration;
      }
   }

   public void blood(MedicalState state, float dose, float share) {
      state.blood = MedicalState.bounded(state.blood + Math.max(0.0F, dose) * share, 100.0F);
   }

   public void saline(MedicalState state, float share) {
      state.addSaline(12.0F * share);
      state.salineHold = 120;
      state.salineCooldown = Math.max(state.salineCooldown, 60);
   }

   public void haemostasis(MedicalState state, BodyPart part, float external, float internal, float share) {
      state.reduceBleeding(part, Math.max(0.0F, external) * share, Math.max(0.0F, internal) * share);
   }
}
