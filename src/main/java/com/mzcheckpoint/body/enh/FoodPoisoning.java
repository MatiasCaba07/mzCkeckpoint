/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;
import java.util.random.RandomGenerator;

public final class FoodPoisoning {
   public static final float DOSE_SCALE = 1.6F;
   public static final float NAUSEA_VISIBLE = 0.35F;
   public static final float SPRINT_LIMIT = 0.5F;
   private static final int MAX_SECONDS = 4000000;
   private static final float RISE = 0.02F;
   private static final float FALL = 0.01F;
   private static final float PEAK_START = 0.2F;
   private static final float DECLINE_START = 0.55F;
   private FoodPoisoning.Source source;
   private float dose;
   private float intensity;
   private float treatment;
   private float fluid;
   private int age;
   private int incubation;
   private int cramps;
   private int illness;
   private boolean complicated;

   public boolean active() {
      return this.source != null;
   }

   public FoodPoisoning.Source source() {
      return this.source;
   }

   public float dose() {
      return this.dose;
   }

   public float intensity() {
      return this.intensity;
   }

   public float treatment() {
      return this.treatment;
   }

   public int age() {
      return this.age;
   }

   public int incubationSeconds() {
      return this.incubation;
   }

   public int crampSeconds() {
      return this.cramps;
   }

   public boolean complicated() {
      return this.complicated;
   }

   public float severity() {
      return this.active() ? 1.0F - (float)Math.exp(-this.dose / 1.6F) : 0.0F;
   }

   public int illnessSeconds() {
      return Math.max(1, Math.round(this.illness * (0.45F + 0.75F * this.severity())));
   }

   public int symptomOnset() {
      return this.incubation + this.cramps;
   }

   public float phase() {
      return this.active() && this.age >= this.symptomOnset() ? (float)(this.age - this.symptomOnset()) / this.illnessSeconds() : 0.0F;
   }

   public boolean symptomatic() {
      return this.active() && this.age >= this.symptomOnset();
   }

   public FoodPoisoning.Stage stage() {
      if (!this.active()) {
         return FoodPoisoning.Stage.NONE;
      } else if (this.age < this.incubation) {
         return FoodPoisoning.Stage.INCUBATION;
      } else if (this.age < this.symptomOnset()) {
         return FoodPoisoning.Stage.CRAMPS;
      } else {
         float x = this.phase();
         if (this.complicated && x >= 0.55F) {
            return FoodPoisoning.Stage.COMPLICATED;
         } else if (!(x >= 0.55F) && !(this.treatment >= 0.5F)) {
            return x < 0.2F && this.intensity < 0.35F ? FoodPoisoning.Stage.NAUSEA : FoodPoisoning.Stage.ACUTE;
         } else {
            return FoodPoisoning.Stage.RECOVERY;
         }
      }
   }

   public float abdominalPain() {
      if (this.active() && this.age >= this.incubation) {
         return this.age < this.symptomOnset() ? 4.0F + (float)(8 * (this.age - this.incubation)) / Math.max(1, this.cramps) : 6.0F + 26.0F * this.intensity;
      } else {
         return 0.0F;
      }
   }

   public float nausea() {
      return this.symptomatic() ? this.intensity : 0.0F;
   }

   public boolean sprintBlocked() {
      return this.symptomatic() && this.intensity >= 0.5F;
   }

   public boolean antibioticIndicated() {
      return this.symptomatic() && this.treatment < 1.0F;
   }

   public int effectLevel() {
      return !this.symptomatic() ? 0 : (this.intensity < 0.35F ? 1 : (this.intensity < 0.7F ? 2 : 3));
   }

   public float complicationDamage(FoodPoisoning.Settings s) {
      return this.complicated && this.symptomatic() && this.intensity > 0.7F ? positive(s.complicationDamage, 0.1F) * (this.intensity - 0.7F) / 0.3F : 0.0F;
   }

   public static float chance(FoodPoisoning.Source source, FoodPoisoning.Settings s) {
      return s.enabled ? Math.min(1.0F, source.chance * positive(s.chance, 10.0F)) : 0.0F;
   }

   public static int seconds(float hours, FoodPoisoning.Settings s) {
      return Math.max(1, Math.min(4000000, Math.round(hours * Math.max(0.05F, positive(s.hourSeconds, 3600.0F)))));
   }

   public boolean ingest(FoodPoisoning.Source source, float portion, FoodPoisoning.Settings s, RandomGenerator random) {
      if (s.enabled && source != null && portion > 0.0F && Float.isFinite(portion)) {
         if (random.nextFloat() >= chance(source, s)) {
            return false;
         } else {
            float load = source.dose * Math.min(2.0F, portion) * positive(s.dose, 10.0F) * (0.6F + 0.8F * random.nextFloat());
            if (!(load > 0.0F)) {
               return false;
            } else if (!this.active()) {
               this.source = source;
               this.dose = load;
               this.age = 0;
               this.intensity = this.treatment = this.fluid = 0.0F;
               this.complicated = false;
               this.incubation = Math.max(1, Math.round(seconds(between(random, source.incubationMin, source.incubationMax), s) * this.incubationFactor()));
               this.cramps = seconds(between(random, source.crampsMin, source.crampsMax), s);
               this.illness = seconds(between(random, source.illnessMin, source.illnessMax), s);
               return true;
            } else {
               if (source.invasiveness > this.source.invasiveness) {
                  this.source = source;
               }

               this.dose = Math.min(20.0F, this.dose + load);
               this.treatment = Math.min(this.treatment, 0.5F);
               if (this.age < this.incubation) {
                  int remaining = Math.round(seconds(between(random, source.incubationMin, source.incubationMax), s) * this.incubationFactor());
                  this.incubation = Math.max(this.age + 1, Math.min(this.incubation, this.age + remaining));
               } else if (this.age >= this.symptomOnset() && this.phase() > 0.2F) {
                  this.age = this.symptomOnset() + Math.round(this.illnessSeconds() * 0.2F);
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   private float incubationFactor() {
      return Math.max(0.5F, Math.min(1.0F, 1.15F - 0.15F * this.dose));
   }

   public void tickSecond(boolean antibioticDose, boolean strongAntibiotic, FoodPoisoning.Settings s) {
      this.tickSecond(antibioticDose ? (strongAntibiotic ? s.injectionTreatment : s.oralTreatment) : 0.0F, s);
   }

   public void tickSecond(float treatmentRate, FoodPoisoning.Settings s) {
      if (this.active()) {
         if (!s.enabled) {
            this.clear();
         } else {
            this.age = Math.min(4000000, this.age + 1);
            if (treatmentRate > 0.0F) {
               this.treatment = Math.min(2.0F, this.treatment + positive(treatmentRate, 1.0F));
            }

            this.complicated = this.treatment < 0.5F && this.severity() * this.source.invasiveness >= positive(s.antibioticSeverity, 1.0F);
            float target = this.target() * (1.0F - Math.min(1.0F, this.treatment));
            this.intensity = clamp(this.intensity + Math.max(-0.01F, Math.min(0.02F, target - this.intensity)), 1.0F);
            if (this.symptomatic()) {
               this.fluid = Math.min(30.0F, this.fluid + positive(s.fluidLoss, 1.0F) * (float)Math.pow(this.intensity, 1.5));
            }

            boolean cured = this.treatment >= 1.0F && (this.age < this.symptomOnset() || this.intensity <= 0.005F);
            boolean resolved = !this.complicated && this.phase() >= 1.0F && this.intensity <= 0.005F;
            if (cured || resolved) {
               this.clear();
            }
         }
      }
   }

   private float target() {
      if (this.age < this.symptomOnset()) {
         return 0.0F;
      } else {
         float x = this.phase();
         float peak = Math.max(0.1F, this.severity());
         if (x < 0.2F) {
            return 0.1F + (peak - 0.1F) * smooth(x / 0.2F);
         } else if (x < 0.55F) {
            return peak;
         } else {
            float progress = smooth((x - 0.55F) / 0.45F);
            return this.complicated ? peak + (1.0F - peak) * 0.85F * progress : peak * (1.0F - progress);
         }
      }
   }

   public void vomited(int episodeIntensity) {
      if (this.symptomatic()) {
         this.fluid = Math.min(30.0F, this.fluid + (episodeIntensity >= 2 ? 1.5F : 0.8F));
      }
   }

   public float takeFluidLoss() {
      float amount = this.fluid;
      this.fluid = 0.0F;
      return amount;
   }

   public void clear() {
      this.source = null;
      this.dose = this.intensity = this.treatment = this.fluid = 0.0F;
      this.age = this.incubation = this.cramps = this.illness = 0;
      this.complicated = false;
   }

   public void save(Map<String, Number> out) {
      out.put("foodPoisonSource", this.source == null ? 0 : this.source.ordinal() + 1);
      out.put("foodPoisonDose", this.dose);
      out.put("foodPoisonAge", this.age);
      out.put("foodPoisonIncubation", this.incubation);
      out.put("foodPoisonCramps", this.cramps);
      out.put("foodPoisonIllness", this.illness);
      out.put("foodPoisonIntensity", this.intensity);
      out.put("foodPoisonTreatment", this.treatment);
      out.put("foodPoisonFluid", this.fluid);
      out.put("foodPoisonComplicated", this.complicated ? 1 : 0);
   }

   public void load(Map<String, Number> data) {
      this.clear();
      int saved = (int)number(data, "foodPoisonSource", FoodPoisoning.Source.values().length);
      if (saved != 0) {
         this.source = FoodPoisoning.Source.values()[saved - 1];
         this.dose = number(data, "foodPoisonDose", 20.0F);
         this.age = (int)number(data, "foodPoisonAge", 4000000.0F);
         this.incubation = Math.max(1, (int)number(data, "foodPoisonIncubation", 4000000.0F));
         this.cramps = Math.max(1, (int)number(data, "foodPoisonCramps", 4000000.0F));
         this.illness = Math.max(1, (int)number(data, "foodPoisonIllness", 4000000.0F));
         this.intensity = number(data, "foodPoisonIntensity", 1.0F);
         this.treatment = number(data, "foodPoisonTreatment", 2.0F);
         this.fluid = number(data, "foodPoisonFluid", 30.0F);
         this.complicated = number(data, "foodPoisonComplicated", 1.0F) > 0.0F;
         if (!(this.dose > 0.0F)) {
            this.clear();
         }
      }
   }

   private static float between(RandomGenerator random, float minimum, float maximum) {
      return minimum + (maximum - minimum) * random.nextFloat();
   }

   private static float smooth(float value) {
      float x = clamp(value, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float clamp(float value, float maximum) {
      return Float.isFinite(value) ? Math.max(0.0F, Math.min(maximum, value)) : 0.0F;
   }

   private static float positive(float value, float maximum) {
      return clamp(value, maximum);
   }

   private static float number(Map<String, Number> data, String key, float maximum) {
      Number value = data.get(key);
      return value == null ? 0.0F : clamp(value.floatValue(), maximum);
   }

   public static final class Settings {
      public boolean enabled = true;
      public boolean poisonEffects = true;
      public float chance = 1.0F;
      public float dose = 1.0F;
      public float hourSeconds = 5.0F;
      public float antibioticSeverity = 0.6F;
      public float injectionTreatment = 0.008333334F;
      public float oralTreatment = 0.005F;
      public float fluidLoss = 0.06F;
      public float complicationDamage = 0.003F;
   }

   public static enum Source {
      POULTRY(0.3F, 1.0F, 12.0F, 60.0F, 96.0F, 168.0F, 2.0F, 6.0F, 1.0F),
      PORK(0.18F, 0.9F, 12.0F, 96.0F, 96.0F, 192.0F, 2.0F, 6.0F, 1.0F),
      BEEF(0.1F, 0.8F, 48.0F, 96.0F, 120.0F, 216.0F, 2.0F, 6.0F, 1.0F),
      MUTTON(0.12F, 0.8F, 24.0F, 96.0F, 96.0F, 168.0F, 2.0F, 6.0F, 1.0F),
      GAME(0.2F, 0.9F, 12.0F, 72.0F, 96.0F, 168.0F, 2.0F, 6.0F, 1.0F),
      FISH(0.08F, 0.6F, 4.0F, 48.0F, 24.0F, 72.0F, 1.0F, 4.0F, 0.9F),
      SPOILED(0.85F, 0.8F, 0.5F, 6.0F, 12.0F, 24.0F, 0.25F, 1.0F, 0.8F);

      public final float chance;
      public final float dose;
      public final float incubationMin;
      public final float incubationMax;
      public final float illnessMin;
      public final float illnessMax;
      public final float crampsMin;
      public final float crampsMax;
      public final float invasiveness;

      private Source(
         float chance,
         float dose,
         float incubationMin,
         float incubationMax,
         float illnessMin,
         float illnessMax,
         float crampsMin,
         float crampsMax,
         float invasiveness
      ) {
         this.chance = chance;
         this.dose = dose;
         this.incubationMin = incubationMin;
         this.incubationMax = incubationMax;
         this.illnessMin = illnessMin;
         this.illnessMax = illnessMax;
         this.crampsMin = crampsMin;
         this.crampsMax = crampsMax;
         this.invasiveness = invasiveness;
      }
   }

   public static enum Stage {
      NONE,
      INCUBATION,
      CRAMPS,
      NAUSEA,
      ACUTE,
      COMPLICATED,
      RECOVERY;
   }
}
