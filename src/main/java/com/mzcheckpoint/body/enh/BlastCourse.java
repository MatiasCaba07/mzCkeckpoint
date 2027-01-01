/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;

public final class BlastCourse {
   private float ringing;
   private float ringingStep;
   private float ringingPeak;
   private float hearingLoss;
   private float hearingStep;
   private float breathlessness;
   private float breathlessStep;
   private int blasts;

   public float ringing() {
      return this.ringing;
   }

   public float loudness() {
      return NeuroSenses.fading(this.ringing, this.ringingPeak);
   }

   public float hearingLoss() {
      return this.hearingLoss;
   }

   public float breathlessness() {
      return this.breathlessness;
   }

   public int blasts() {
      return this.blasts;
   }

   public int breathlessnessDegree() {
      return this.breathlessness <= 0.02F ? 0 : (this.breathlessness < 0.4F ? 1 : (this.breathlessness < 0.75F ? 2 : 3));
   }

   public boolean present() {
      return this.ringing > 0.0F || this.hearingLoss > 0.0F || this.breathlessness > 0.0F;
   }

   public void exposure(BlastInjuryRules.Ear ear, BlastInjuryRules.Lung lung) {
      boolean changed = false;
      if (ear != null && ear.ringing() > 0.0F) {
         float heard = Math.max(this.loudness(), MedicalState.bounded(ear.ringing(), 1.0F));
         float[] next = merge(this.ringing, this.ringingStep, ear.ringing(), ear.ringingSeconds());
         this.ringing = next[0];
         this.ringingStep = next[1];
         this.ringingPeak = NeuroSenses.peak(this.ringing, heard);
         changed = true;
      }

      if (ear != null && ear.hearingLoss() > 0.0F) {
         float[] next = merge(this.hearingLoss, this.hearingStep, ear.hearingLoss(), ear.hearingSeconds());
         this.hearingLoss = next[0];
         this.hearingStep = next[1];
         changed = true;
      }

      if (lung != null && lung.breathlessness() > 0.0F) {
         float[] next = merge(this.breathlessness, this.breathlessStep, lung.breathlessness(), lung.seconds());
         this.breathlessness = next[0];
         this.breathlessStep = next[1];
         changed = true;
      }

      if (changed) {
         this.blasts = this.blasts + 1 & 65535;
      }
   }

   private static float[] merge(float level, float step, float incoming, int seconds) {
      float target = MedicalState.bounded(incoming, 1.0F);
      float remaining = step > 0.0F ? level / step : 0.0F;
      float duration = Math.max(1.0F, Math.max((float)seconds, remaining));
      float value = Math.max(level, target);
      return new float[]{value, value / duration};
   }

   public void tickSecond() {
      this.ringing = decay(this.ringing, this.ringingStep);
      if (this.ringing == 0.0F) {
         this.ringingStep = this.ringingPeak = 0.0F;
      }

      this.hearingLoss = decay(this.hearingLoss, this.hearingStep);
      if (this.hearingLoss == 0.0F) {
         this.hearingStep = 0.0F;
      }

      this.breathlessness = decay(this.breathlessness, this.breathlessStep);
      if (this.breathlessness == 0.0F) {
         this.breathlessStep = 0.0F;
      }
   }

   private static float decay(float value, float step) {
      float next = Math.max(0.0F, value - Math.max(0.0F, step));
      return next < 1.0E-4F ? 0.0F : next;
   }

   public void clear() {
      this.ringing = this.ringingStep = this.ringingPeak = this.hearingLoss = this.hearingStep = this.breathlessness = this.breathlessStep = 0.0F;
      this.blasts = 0;
   }

   public void save(Map<String, Number> out) {
      out.put("blastRinging", this.ringing);
      out.put("blastRingingStep", this.ringingStep);
      out.put("blastRingingPeak", this.ringingPeak);
      out.put("blastHearingLoss", this.hearingLoss);
      out.put("blastHearingStep", this.hearingStep);
      out.put("blastBreathlessness", this.breathlessness);
      out.put("blastBreathlessStep", this.breathlessStep);
      out.put("blastExposures", this.blasts);
   }

   public void load(Map<String, Number> data) {
      this.clear();
      this.ringing = number(data, "blastRinging");
      this.ringingStep = this.ringing > 0.0F ? positive(number(data, "blastRingingStep"), this.ringing / 30.0F) : 0.0F;
      this.ringingPeak = this.ringing > 0.0F ? NeuroSenses.loadedPeak(this.ringing, data.get("blastRingingPeak")) : 0.0F;
      this.hearingLoss = number(data, "blastHearingLoss");
      this.hearingStep = this.hearingLoss > 0.0F ? positive(number(data, "blastHearingStep"), this.hearingLoss / 60.0F) : 0.0F;
      this.breathlessness = number(data, "blastBreathlessness");
      this.breathlessStep = this.breathlessness > 0.0F ? positive(number(data, "blastBreathlessStep"), this.breathlessness / 60.0F) : 0.0F;
      Number count = data.get("blastExposures");
      double value = count == null ? 0.0 : count.doubleValue();
      this.blasts = Double.isFinite(value) ? (int)Math.max(0.0, Math.min(65535.0, value)) : 0;
   }

   private static float positive(float value, float fallback) {
      return value > 0.0F ? value : fallback;
   }

   private static float number(Map<String, Number> data, String key) {
      Number value = data.get(key);
      double result = value == null ? 0.0 : value.doubleValue();
      return Double.isFinite(result) ? (float)Math.max(0.0, Math.min(1.0, result)) : 0.0F;
   }
}
