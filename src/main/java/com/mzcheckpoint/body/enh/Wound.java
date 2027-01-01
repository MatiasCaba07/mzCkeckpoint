/* Adaptado de First Aid Enhanced 2.0.0 (sadcat; base FirstAid de Ichttt). GPL-3.0-only. Ver LICENSE_FIRSTAID_ENHANCED.md. */
package com.mzcheckpoint.body.enh;

import java.util.Map;

public final class Wound {
   public static final int MAX_DRESSING_LAYERS = 2;
   public static final float MAX_VESSEL = 64.0F;
   public static final float SELF_LIMITING_VESSEL = 0.5F;
   public static final float SELF_LIMITING_CLOT = 0.008F;
   public static final float HEAVY_FLOW = 0.6F;
   public final int id;
   public final BodyPart part;
   public final Wound.Kind kind;
   public InjuryOrigin origin = InjuryOrigin.UNKNOWN;
   public float depth;
   public float severity;
   public float openness;
   public float vessel;
   public float contamination;
   public float infection;
   public float healing;
   public float sutures;
   public float clot;
   public Wound.Dressing dressing = Wound.Dressing.NONE;
   public int dressingLayers;
   public float cleanliness = 1.0F;
   public float wetness;
   public float saturation;
   public float integrity = 1.0F;
   public float skinContamination = 0.2F;
   public int age;
   public int exposure;
   public float area;
   public boolean prepared;
   private float compression = 0.25F;
   private float wetPressureLoss = 0.35F;
   private float soakedPressureLoss = 0.25F;

   Wound(int id, BodyPart part, Wound.Kind kind, float severity, float vessel) {
      this.id = id;
      this.part = part;
      this.kind = kind;
      this.severity = MedicalState.bounded(severity, 1.0F);
      this.depth = injuryDepth(kind, this.severity);
      this.openness = kind == Wound.Kind.INTERNAL ? 0.0F : 1.0F;
      this.vessel = MedicalState.bounded(vessel, 64.0F);
      this.contamination = 0.0F;
   }

   static float injuryDepth(Wound.Kind kind, float severity) {
      return kind == Wound.Kind.BURN
         ? (severity >= 0.7F ? 0.8F : (severity >= 0.3F ? 0.5F : 0.2F))
         : (kind != Wound.Kind.PUNCTURE && kind != Wound.Kind.INTERNAL ? severity : Math.max(0.5F, severity));
   }

   public boolean internal() {
      return this.kind == Wound.Kind.INTERNAL;
   }

   public boolean selfLimiting() {
      InjuryOrigin.Cause cause = this.origin.cause();
      return this.internal()
         && this.healing < 1.0F
         && this.vessel <= 0.5F
         && (cause == InjuryOrigin.Cause.BLUNT || cause == InjuryOrigin.Cause.FALL || cause == InjuryOrigin.Cause.CRUSH);
   }

   public boolean open() {
      return !this.internal() && this.openness > 0.01F;
   }

   private float dressingPressure() {
      return this.dressing == Wound.Dressing.NONE
         ? 0.0F
         : this.compression * this.integrity * (1.0F - this.wetness * this.wetPressureLoss) * (1.0F - this.saturation * this.soakedPressureLoss);
   }

   public float flow() {
      if (this.healing >= 1.0F) {
         return 0.0F;
      } else {
         float pressure = this.dressingPressure();
         return this.vessel * (1.0F - this.clot) * (this.internal() ? 1.0F : this.openness * (1.0F - pressure));
      }
   }

   public float pain() {
      float tissue = this.kind == Wound.Kind.BURN ? (this.depth < 0.34F ? 0.6F : (this.depth < 0.67F ? 1.0F : 0.35F)) : 1.0F;
      return this.severity * (1.0F - this.healing) * tissue * 12.0F + this.infection * 15.0F;
   }

   public float pain(MedicalSettings s) {
      float infectionPain = s.woundInfections ? this.infection * 15.0F : 0.0F;
      if (this.kind != Wound.Kind.BURN) {
         return this.severity * (1.0F - this.healing) * 12.0F + infectionPain;
      } else {
         float sensitivity = this.depth < 0.34F ? 0.6F : (this.depth < 0.67F ? 1.0F : 0.35F);
         return s.burns
            ? s.burnPain * this.area * (1.0F - this.healing) * sensitivity * (this.dressing == Wound.Dressing.NONE ? 1.0F : 1.0F - s.burnDressingReduction)
               + infectionPain
            : infectionPain;
      }
   }

   public Wound.Stage stage() {
      return this.stage(true);
   }

   public Wound.Stage stage(boolean infectionsEnabled) {
      return (!infectionsEnabled || !(this.infection >= 0.35F)) && !(this.contamination > 0.6F)
         ? (
            this.healing > 0.05F
               ? Wound.Stage.HEALING
               : (
                  !(this.clot >= 0.8F) && !(this.sutures > 0.0F) && (!(this.dressingPressure() > 0.0F) || !(this.flow() <= 0.25F))
                     ? Wound.Stage.FRESH
                     : Wound.Stage.STABILISED
               )
         )
         : Wound.Stage.DETERIORATING;
   }

   public boolean canSuture() {
      return this.canSuture(true);
   }

   public boolean canSuture(boolean infectionsEnabled) {
      return this.sutureEligible(infectionsEnabled) && (this.openness > 1.0E-5F || this.sutures > 0.0F && this.sutures < 0.999F);
   }

   private boolean sutureEligible(boolean infectionsEnabled) {
      return this.healing < 1.0F
         && (this.kind == Wound.Kind.CUT || this.kind == Wound.Kind.LEGACY)
         && this.depth >= 0.2F
         && this.origin.cause() != InjuryOrigin.Cause.BULLET
         && this.origin.cause() != InjuryOrigin.Cause.SHRAPNEL
         && this.contamination <= 0.15F
         && (!infectionsEnabled || this.infection < 0.1F);
   }

   public boolean canFinishSuture(boolean infectionsEnabled) {
      return this.sutureEligible(infectionsEnabled) && this.sutures >= 0.999F && this.openness <= 0.001F;
   }

   public boolean canControlBleeding() {
      return !this.internal() && this.healing < 1.0F && this.flow() > 0.0F;
   }

   public float controlBleeding(float amount) {
      return this.canControlBleeding() ? this.reduceFlow(amount) : 0.0F;
   }

   float reduceFlow(float amount) {
      float before = this.flow();
      if (before > 0.0F && amount > 0.0F && !Float.isNaN(amount)) {
         this.clot = Math.min(1.0F, this.clot + (1.0F - this.clot) * Math.min(1.0F, amount / before));
         return before - this.flow();
      } else {
         return 0.0F;
      }
   }

   public boolean canRinse() {
      return !this.internal() && this.healing < 1.0F && this.contamination > 0.0F;
   }

   public boolean canCleanSkin() {
      return !this.internal() && this.healing < 1.0F && this.skinContamination > 0.0F;
   }

   public void clean(float fraction) {
      if (!this.internal() && !(this.healing >= 1.0F)) {
         this.contamination = Math.max(0.0F, this.contamination - MedicalState.bounded(fraction, 1.0F));
         if (this.contamination == 0.0F) {
            this.exposure = 0;
         }
      }
   }

   public void cleanSkin(float fraction) {
      if (!this.internal() && !(this.healing >= 1.0F)) {
         this.skinContamination = Math.max(0.0F, this.skinContamination - MedicalState.bounded(fraction, 1.0F));
      }
   }

   public void suture(float fraction) {
      this.suture(fraction, true);
   }

   public void suture(float fraction, boolean infectionsEnabled) {
      if (this.canSuture(infectionsEnabled)) {
         float applied = Math.min(Math.max(1.0F - this.sutures, this.openness), MedicalState.bounded(fraction, 1.0F));
         this.sutures = Math.min(1.0F, this.sutures + applied);
         this.openness = Math.max(0.0F, this.openness - applied);
      }
   }

   public boolean dress(Wound.Dressing type) {
      return this.dress(type, new MedicalSettings());
   }

   public boolean dress(Wound.Dressing type, MedicalSettings settings) {
      if (!this.canDress(type)) {
         return false;
      } else {
         boolean sameType = this.dressing == type;
         boolean reinforce = sameType && !this.dressingNeedsReplacement();
         this.dressingLayers = sameType ? Math.min(2, Math.max(1, this.dressingLayers) + (reinforce ? 1 : 0)) : 1;
         this.dressing = type;
         this.cleanliness = 1.0F - this.skinContamination * 0.5F;
         this.integrity = 1.0F;
         this.wetness = this.saturation = 0.0F;
         this.configureDressing(settings);
         return true;
      }
   }

   public boolean elastic(MedicalSettings settings) {
      if (!this.canDress(Wound.Dressing.BANDAGE)) {
         return false;
      } else {
         this.dress(Wound.Dressing.BANDAGE, settings);
         this.dressingLayers = 2;
         this.configureDressing(settings);
         return true;
      }
   }

   public boolean dressingNeedsReplacement() {
      return this.integrity < 0.8F
         || this.cleanliness < 0.8F && this.cleanliness < 1.0F - this.skinContamination * 0.5F - 1.0E-5F
         || this.wetness >= 0.25F
         || this.saturation >= 0.5F;
   }

   public boolean plasterFits() {
      if (!this.internal() && !(this.healing >= 1.0F)) {
         InjuryOrigin.Cause cause = this.origin.cause();
         if (cause != InjuryOrigin.Cause.BULLET && cause != InjuryOrigin.Cause.SHRAPNEL) {
            return switch (this.kind) {
               case PUNCTURE -> this.severity <= 0.25F && this.vessel <= 0.2F;
               case BURN -> this.depth < 0.34F && this.area <= 0.1F;
               default -> this.depth <= 0.3F && this.vessel <= 0.25F;
            };
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean canDress(Wound.Dressing type) {
      if (type != null && !this.internal() && !(this.healing >= 1.0F) && type != Wound.Dressing.NONE && (type != Wound.Dressing.PLASTER || this.plasterFits())) {
         if (this.dressing == Wound.Dressing.NONE || this.dressingNeedsReplacement()) {
            return true;
         } else {
            return type != this.dressing
               ? type.ordinal() > this.dressing.ordinal()
               : this.compression < 0.95F && this.flow() > 0.05F && this.dressingLayers < 2;
         }
      } else {
         return false;
      }
   }

   private void configureDressing(MedicalSettings s) {
      this.compression = MedicalState.bounded(
         this.dressing == Wound.Dressing.PRESSURE
            ? s.pressureBandagePressure
            : (this.dressing == Wound.Dressing.PLASTER ? s.plasterPressure : s.bandagePressure),
         1.0F
      );
      if (this.dressingLayers > 1) {
         this.compression = Math.max(this.compression, Math.min(0.95F, 1.0F - (1.0F - this.compression) * (1.0F - this.compression)));
      }

      this.wetPressureLoss = MedicalState.bounded(s.wetPressureLoss, 1.0F);
      this.soakedPressureLoss = MedicalState.bounded(s.soakedPressureLoss, 1.0F);
   }

   public void removeDressing() {
      this.dressing = Wound.Dressing.NONE;
      this.dressingLayers = 0;
   }

   public void contactWater(boolean sea) {
      this.contactWater(sea, new MedicalSettings());
   }

   public void contactWater(boolean sea, MedicalSettings s) {
      if (!this.internal() && this.dressing != Wound.Dressing.NONE) {
         this.wetness = Math.min(1.0F, this.wetness + 0.15F);
         this.cleanliness = Math.max(0.0F, this.cleanliness - 0.03F);
      }

      if (!this.internal()) {
         this.skinContamination = Math.min(1.0F, this.skinContamination + (sea ? s.seaWaterContamination : s.naturalWaterContamination));
      }

      if (this.open()) {
         this.contamination = Math.min(
            1.0F, this.contamination + (sea ? s.seaWaterContamination : s.naturalWaterContamination) * (this.dressing == Wound.Dressing.NONE ? 1.0F : 0.2F)
         );
      }
   }

   public void reopen(float impact) {
      if (!this.internal() && !(this.healing >= 1.0F) && !(impact < 0.1F)) {
         float amount = MedicalState.bounded(impact * (1.0F - this.healing), 1.0F);
         this.openness = Math.min(1.0F, this.openness + amount);
         this.sutures = Math.max(0.0F, this.sutures - amount);
         this.clot = Math.max(0.0F, this.clot - amount);
         this.healing = Math.max(0.0F, this.healing - amount * 0.2F);
         this.integrity = Math.max(0.0F, this.integrity - amount * 0.3F);
      }
   }

   public void tick(float coagulation, float reserve, float load, boolean antibiotic, boolean strong, MedicalSettings s) {
      this.tick(coagulation, reserve, load, antibiotic, strong, s, s.naturalHealing);
   }

   public void tick(float coagulation, float reserve, float load, boolean antibiotic, boolean strong, MedicalSettings s, boolean repairAllowed) {
      this.tick(coagulation, reserve, load, antibiotic, strong, s, repairAllowed, 1.0F);
   }

   public void tick(
      float coagulation, float reserve, float load, boolean antibiotic, boolean strong, MedicalSettings s, boolean repairAllowed, float hostHealingMultiplier
   ) {
      this.tick(coagulation, reserve, load, antibiotic ? (strong ? 1.0F : 0.5F) : 0.0F, s, repairAllowed, hostHealingMultiplier);
   }

   public void tick(
      float coagulation, float reserve, float load, float antibioticPotency, MedicalSettings s, boolean repairAllowed, float hostHealingMultiplier
   ) {
      boolean antibiotic = antibioticPotency > 0.0F;
      this.configureDressing(s);
      this.age = Math.min(2592000, this.age + 1);
      this.exposure = this.contamination > 0.0F ? Math.min(86400, this.exposure + 1) : 0;
      if (s.woundInfections) {
         float risk = this.exposure >= s.infectionIncubation ? this.contamination * s.infectionGrowth : 0.0F;
         this.infection = MedicalState.bounded(
            this.infection + risk - (antibiotic ? s.infectionTreatment * Math.min(1.0F, antibioticPotency) : (this.infection < 0.2F ? 1.0E-4F : 0.0F)), 1.0F
         );
      }

      if (this.dressing != Wound.Dressing.NONE) {
         float capacity = this.dressing == Wound.Dressing.PLASTER ? 2.0F : (this.dressing == Wound.Dressing.PRESSURE ? 30.0F : 12.0F);
         this.saturation = Math.min(1.0F, this.saturation + this.flow() / capacity);
         this.wetness = Math.max(0.0F, this.wetness - 0.005F);
         this.integrity = Math.max(0.0F, this.integrity - load * s.dressingWear);
         if (this.wetness > 0.5F && this.open()) {
            this.contamination = Math.min(1.0F, this.contamination + 5.0E-4F * (1.0F - this.cleanliness));
         }
      }

      if (!(this.vessel <= 0.25F)
         && (this.dressing != Wound.Dressing.PRESSURE || !(this.dressingPressure() > 0.0F))
         && (this.dressing == Wound.Dressing.NONE || !(this.flow() <= 0.25F))) {
         if (this.selfLimiting()) {
            this.clot = Math.min(1.0F, this.clot + 0.008F * coagulation * (1.0F - load * 0.5F));
         }
      } else {
         this.clot = Math.min(1.0F, this.clot + 0.02F * coagulation * (1.0F - load * 0.5F));
      }

      boolean burnReady = this.kind != Wound.Kind.BURN || this.depth < 0.34F || this.dressing != Wound.Dressing.NONE && (this.depth < 0.67F || this.prepared);
      boolean vascularReady = this.kind == Wound.Kind.BURN || this.depth < 0.25F || this.flow() <= 0.05F || this.clot > 0.8F;
      float activeInfection = s.woundInfections ? this.infection : 0.0F;
      if (repairAllowed && s.naturalHealing && activeInfection < 0.65F && reserve > 25.0F && burnReady && vascularReady) {
         float duration = this.kind == Wound.Kind.BURN
            ? (this.depth < 0.34F ? s.lightBurnRecovery : (this.depth < 0.67F ? s.mediumBurnRecovery : s.severeBurnRecovery))
            : s.woundHealingSeconds * (1.0F + this.severity * 3.0F);
         float rate = (1.0F - activeInfection)
            * Math.max(0.1F, reserve / 100.0F)
            * (1.0F - load * 0.5F)
            * (this.dressing == Wound.Dressing.NONE ? 1.0F : 0.5F + this.cleanliness * 0.5F)
            * MedicalState.bounded(hostHealingMultiplier, 1.0F)
            / Math.max(1.0F, duration);
         this.healing = Math.min(1.0F, this.healing + rate);
         if (!this.internal() && (this.depth < 0.25F || this.sutures > 0.95F || this.clot > 0.95F)) {
            this.openness = Math.max(0.0F, this.openness - rate * 2.0F);
         }

         if (this.internal() && this.vessel < 0.2F) {
            this.clot = Math.min(1.0F, this.clot + 0.01F * coagulation);
         }
      }

      if (this.healing >= 1.0F) {
         this.openness = this.vessel = this.contamination = 0.0F;
         this.exposure = 0;
      }
   }

   void save(Map<String, Number> out, String p) {
      out.put(p + "id", this.id);
      out.put(p + "part", this.part.ordinal());
      out.put(p + "kind", this.kind.ordinal());
      out.put(p + "cause", this.origin.cause().ordinal());
      out.put(p + "located", this.origin.located() ? 1 : 0);
      out.put(p + "x", this.origin.x());
      out.put(p + "y", this.origin.y());
      out.put(p + "z", this.origin.z());
      out.put(p + "depth", this.depth);
      out.put(p + "severity", this.severity);
      out.put(p + "open", this.openness);
      out.put(p + "vessel", this.vessel);
      out.put(p + "contamination", this.contamination);
      out.put(p + "infection", this.infection);
      out.put(p + "healing", this.healing);
      out.put(p + "sutures", this.sutures);
      out.put(p + "clot", this.clot);
      out.put(p + "dressing", this.dressing.ordinal());
      out.put(p + "clean", this.cleanliness);
      out.put(p + "wet", this.wetness);
      out.put(p + "dressingLayers", this.dressingLayers);
      out.put(p + "saturation", this.saturation);
      out.put(p + "integrity", this.integrity);
      out.put(p + "age", this.age);
      out.put(p + "exposure", this.exposure);
      out.put(p + "skinContamination", this.skinContamination);
      out.put(p + "area", this.area);
      out.put(p + "prepared", this.prepared ? 1 : 0);
      out.put(p + "compression", this.compression);
      out.put(p + "wetPressureLoss", this.wetPressureLoss);
      out.put(p + "soakedPressureLoss", this.soakedPressureLoss);
   }

   static Wound load(Map<String, Number> data, String p) {
      int id = number(data, p + "id", Integer.MAX_VALUE);
      int part = number(data, p + "part", 100);
      int kind = number(data, p + "kind", 100);
      if (id != 0 && part < 8 && kind < Wound.Kind.values().length) {
         Wound w = new Wound(id, BodyPart.of(part), Wound.Kind.values()[kind], value(data, p + "severity", 1.0F), value(data, p + "vessel", 64.0F));
         int cause = number(data, p + "cause", 100);
         w.origin = new InjuryOrigin(
            cause < InjuryOrigin.Cause.values().length ? InjuryOrigin.Cause.values()[cause] : InjuryOrigin.Cause.UNKNOWN,
            number(data, p + "located", 1) > 0,
            data.getOrDefault(p + "x", 0).floatValue(),
            data.getOrDefault(p + "y", 0).floatValue(),
            data.getOrDefault(p + "z", 0).floatValue()
         );
         w.depth = value(data, p + "depth", 1.0F);
         w.openness = value(data, p + "open", 1.0F);
         w.contamination = value(data, p + "contamination", 1.0F);
         w.infection = value(data, p + "infection", 1.0F);
         w.healing = value(data, p + "healing", 1.0F);
         w.sutures = value(data, p + "sutures", 1.0F);
         w.clot = value(data, p + "clot", 1.0F);
         w.dressing = Wound.Dressing.values()[number(data, p + "dressing", Wound.Dressing.values().length - 1)];
         w.dressingLayers = w.dressing == Wound.Dressing.NONE
            ? 0
            : (data.containsKey(p + "dressingLayers") ? Math.max(1, number(data, p + "dressingLayers", 2)) : 1);
         w.cleanliness = value(data, p + "clean", 1.0F);
         w.wetness = value(data, p + "wet", 1.0F);
         w.saturation = value(data, p + "saturation", 1.0F);
         w.integrity = value(data, p + "integrity", 1.0F);
         w.age = number(data, p + "age", 2592000);
         w.exposure = number(data, p + "exposure", 86400);
         w.skinContamination = data.containsKey(p + "skinContamination") ? value(data, p + "skinContamination", 1.0F) : w.contamination;
         w.area = value(data, p + "area", 1.0F);
         w.prepared = number(data, p + "prepared", 1) > 0;
         w.compression = data.containsKey(p + "compression")
            ? value(data, p + "compression", 1.0F)
            : (w.dressing == Wound.Dressing.PRESSURE ? 0.85F : (w.dressing == Wound.Dressing.PLASTER ? 0.1F : 0.25F));
         w.wetPressureLoss = data.containsKey(p + "wetPressureLoss") ? value(data, p + "wetPressureLoss", 1.0F) : 0.35F;
         w.soakedPressureLoss = data.containsKey(p + "soakedPressureLoss") ? value(data, p + "soakedPressureLoss", 1.0F) : 0.25F;
         if (w.internal()) {
            w.dressing = Wound.Dressing.NONE;
            w.dressingLayers = 0;
            w.openness = 0.0F;
         }

         return w;
      } else {
         return null;
      }
   }

   static float value(Map<String, Number> data, String key, float max) {
      return MedicalState.bounded(data.getOrDefault(key, 0).floatValue(), max);
   }

   static int number(Map<String, Number> data, String key, int max) {
      double v = data.getOrDefault(key, 0).doubleValue();
      return Double.isFinite(v) ? (int)Math.max(0.0, Math.min((double)max, v)) : 0;
   }

   public static enum Dressing {
      NONE,
      PLASTER,
      BANDAGE,
      PRESSURE;
   }

   public static enum Kind {
      CUT,
      PUNCTURE,
      INTERNAL,
      BURN,
      LEGACY;
   }

   public static enum Stage {
      FRESH,
      STABILISED,
      HEALING,
      DETERIORATING;
   }
}
