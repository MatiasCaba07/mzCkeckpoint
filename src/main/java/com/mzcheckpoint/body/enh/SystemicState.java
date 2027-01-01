/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;
import java.util.random.RandomGenerator;

public final class SystemicState {
   public float stamina = 100.0F;
   public float fatigue;
   public float exertion;
   public float pulse = 72.0F;
   public float pressure = 100.0F;
   public float intoxication;
   public float respiratoryDepression;
   public float systemicInfection;
   public float ventilation;
   public boolean exhausted;
   public int collapseMark;
   public int collapseGrace;
   public boolean collapseDue;
   public boolean collapseSkip;
   public int adrenalineRemaining;
   public int adrenalineElapsed;
   public int adrenalineCooldown;
   public int alcoholCooldown;
   public AlcoholRules.Clock alcoholClock = AlcoholRules.Clock.EMPTY;

   public float adrenaline(MedicalSettings s) {
      return this.adrenalineRemaining <= 0
         ? 0.0F
         : Math.min(1.0F, (float)this.adrenalineElapsed / Math.max(1, s.adrenalineOnset))
            * Math.min(1.0F, this.adrenalineRemaining / Math.max(1.0F, Math.max(1, Math.min(86400, s.adrenalineDuration)) * 0.25F));
   }

   public boolean canAdrenaline() {
      return this.adrenalineRemaining == 0 && this.adrenalineCooldown == 0;
   }

   public boolean injectAdrenaline(MedicalSettings s) {
      if (!this.canAdrenaline()) {
         return false;
      } else {
         this.adrenalineRemaining = Math.max(1, Math.min(86400, s.adrenalineDuration));
         this.adrenalineElapsed = 0;
         this.adrenalineCooldown = this.adrenalineRemaining + Math.max(0, Math.min(86400, s.adrenalineCooldown));
         return true;
      }
   }

   public boolean canDrink() {
      return true;
   }

   public boolean drink(MedicalSettings s) {
      if (s.alcoholDose > 0.0F && Float.isFinite(s.alcoholDose)) {
         this.intoxication = AlcoholRules.drink(this.intoxication, s.alcoholDose);
         this.alcoholCooldown = 0;
         return true;
      } else {
         return false;
      }
   }

   public void tick(float activity, float blood, float circulation, float pain, float stress, float opioid, float[] infections, MedicalSettings s) {
      this.tick(activity, blood, circulation, pain, stress, opioid, infections, s, false, null);
   }

   public void tick(
      float activity,
      float blood,
      float circulation,
      float pain,
      float stress,
      float opioid,
      float[] infections,
      MedicalSettings s,
      boolean sleeping,
      InfectionSymptoms symptoms
   ) {
      activity = MedicalState.bounded(activity, 1.0F);
      blood = MedicalState.bounded(blood, 100.0F);
      circulation = MedicalState.bounded(circulation, 120.0F);
      this.exertion = MedicalState.bounded(this.exertion, 1.0F);
      this.pulse = Float.isFinite(this.pulse) ? Math.max(40.0F, Math.min(185.0F, this.pulse)) : 72.0F;
      this.pressure = Float.isFinite(this.pressure) ? MedicalState.bounded(this.pressure, 120.0F) : 100.0F;
      this.intoxication = AlcoholRules.soberSecond(this.intoxication, s.alcoholDuration);
      this.respiratoryDepression = MedicalState.bounded(
         MedicalState.bounded(opioid, 2.0F) * (0.08F + this.intoxication * MedicalState.bounded(s.alcoholOpioidRisk, 2.0F)), 1.0F
      );
      this.exertion = this.exertion + (activity - this.exertion) * 0.25F;
      this.ventilation = ActivitySymptoms.ventilate(this.ventilation, activity, blood, s.woundInfections ? this.systemicInfection : 0.0F, 1.0F);
      if (s.stamina) {
         float vulnerable = 1.0F + Math.max(0.0F, 70.0F - blood) / 70.0F;
         FatigueRules.Reserves next = FatigueRules.step(
            this.stamina,
            this.fatigue,
            activity,
            vulnerable * (1.0F + this.adrenaline(s) * 0.5F),
            FatigueRules.recovery(blood, s.woundInfections ? this.systemicInfection : 0.0F, this.respiratoryDepression),
            sleeping,
            1.0F,
            s
         );
         this.stamina = next.stamina();
         this.fatigue = next.fatigue();
         this.exhausted = FatigueRules.exhausted(this.exhausted, this.stamina);
      } else {
         this.stamina = 100.0F;
         this.fatigue = 0.0F;
         this.exhausted = false;
      }

      this.alcoholCooldown = 0;
      if (this.adrenalineCooldown > 0) {
         this.adrenalineCooldown--;
      }

      if (this.adrenalineRemaining > 0) {
         this.adrenalineRemaining--;
         this.adrenalineElapsed++;
      }

      if (!s.woundInfections) {
         this.systemicInfection = 0.0F;
      }

      float targetPulse = TraumaRules.heartRate(circulation, pain, Math.max(stress, this.adrenaline(s)), false)
         + 35.0F * this.exertion
         + (s.woundInfections && symptoms != null ? symptoms.pulseIncrease() : 0.0F);
      this.pulse = this.pulse + (Math.min(185.0F, targetPulse) - this.pulse) * 0.15F;
      float targetPressure = Math.max(
         0.0F,
         Math.min(
            120.0F,
            circulation + this.exertion * 12.0F + this.adrenaline(s) * 8.0F - (s.woundInfections && symptoms != null ? symptoms.pressureReduction() : 0.0F)
         )
      );
      this.pressure = this.pressure + (targetPressure - this.pressure) * 0.15F;
   }

   public boolean overexertion(MedicalSettings s, RandomGenerator random, boolean eligible) {
      int reached = (int)Math.floor(MedicalState.bounded(this.fatigue, 100.0F));
      this.collapseMark = Math.max(79, Math.min(this.collapseMark, reached + 2));
      boolean enabled = s.stamina && s.unconsciousness && s.overexertionCollapse;
      if (!enabled || reached < 80) {
         this.collapseDue = false;
      }

      if (this.collapseDue && this.collapseGrace > 0) {
         this.collapseGrace--;
      }

      if (enabled && eligible && !this.collapseDue && random != null) {
         while (this.collapseMark < reached) {
            this.collapseMark++;
            if (random.nextFloat() < FatigueRules.collapseChance(this.collapseMark)) {
               this.collapseDue = true;
               this.collapseGrace = Math.max(0, s.collapseDelay);
               this.collapseMark = reached;
               return true;
            }
         }

         return false;
      } else {
         this.collapseMark = Math.max(this.collapseMark, reached);
         return false;
      }
   }

   public void rested() {
      this.stamina = 100.0F;
      this.fatigue = 0.0F;
      this.exertion = 0.0F;
      this.ventilation = 0.0F;
      this.exhausted = false;
      this.collapseDue = false;
      this.collapseGrace = 0;
      this.collapseMark = 0;
   }

   public void save(Map<String, Number> out) {
      out.put("stamina", this.stamina);
      out.put("fatigue", this.fatigue);
      out.put("exertion", this.exertion);
      out.put("ventilation", this.ventilation);
      out.put("pulse", this.pulse);
      out.put("pressure", this.pressure);
      out.put("intoxication", this.intoxication);
      out.put("respiratoryDepression", this.respiratoryDepression);
      out.put("systemicInfection", this.systemicInfection);
      out.put("exhausted", this.exhausted ? 1 : 0);
      out.put("collapseMark", this.collapseMark);
      out.put("collapseGrace", this.collapseGrace);
      out.put("collapseDue", this.collapseDue ? 1 : 0);
      out.put("collapseSkip", this.collapseSkip ? 1 : 0);
      out.put("adrenalineRemaining", this.adrenalineRemaining);
      out.put("adrenalineElapsed", this.adrenalineElapsed);
      out.put("adrenalineCooldown", this.adrenalineCooldown);
      out.put("alcoholCooldown", this.alcoholCooldown);
      this.alcoholClock.save(out);
   }

   public void load(Map<String, Number> data) {
      this.stamina = data.containsKey("stamina") ? Wound.value(data, "stamina", 100.0F) : 100.0F;
      this.fatigue = Wound.value(data, "fatigue", 100.0F);
      this.exertion = Wound.value(data, "exertion", 1.0F);
      this.ventilation = Wound.value(data, "ventilation", 1.0F);
      this.pulse = data.containsKey("pulse") ? Math.max(40.0F, Wound.value(data, "pulse", 185.0F)) : 72.0F;
      this.pressure = data.containsKey("pressure") ? Wound.value(data, "pressure", 120.0F) : 100.0F;
      this.intoxication = Wound.value(data, "intoxication", 1.0F);
      this.respiratoryDepression = Wound.value(data, "respiratoryDepression", 1.0F);
      this.systemicInfection = Wound.value(data, "systemicInfection", 1.0F);
      this.exhausted = Wound.number(data, "exhausted", 1) > 0;
      this.collapseMark = Wound.number(data, "collapseMark", 100);
      this.collapseGrace = Wound.number(data, "collapseGrace", 86400);
      this.collapseDue = Wound.number(data, "collapseDue", 1) > 0;
      this.collapseSkip = Wound.number(data, "collapseSkip", 1) > 0;
      this.adrenalineRemaining = Wound.number(data, "adrenalineRemaining", 86400);
      this.adrenalineElapsed = Wound.number(data, "adrenalineElapsed", 86400);
      this.adrenalineCooldown = Wound.number(data, "adrenalineCooldown", 172800);
      this.alcoholCooldown = 0;
      this.alcoholClock = AlcoholRules.Clock.load(data);
   }
}
